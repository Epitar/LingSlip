package com.lingslip.app.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Article
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.lingslip.app.LingSlipApp
import com.lingslip.app.data.AppSettings
import com.lingslip.app.data.VisitTimes
import com.lingslip.app.ui.screens.AboutScreen
import com.lingslip.app.ui.screens.InboxScreen
import com.lingslip.app.ui.screens.BackupScreen
import com.lingslip.app.ui.screens.CustomDataScreen
import com.lingslip.app.ui.screens.FontSettingsScreen
import com.lingslip.app.ui.screens.PatientDetailScreen
import com.lingslip.app.ui.screens.RecordDetailScreen
import com.lingslip.app.ui.screens.RecordEditScreen
import com.lingslip.app.ui.screens.SearchScreen
import com.lingslip.app.ui.screens.SettingsScreen
import com.lingslip.app.ui.screens.TagLibraryScreen
import com.lingslip.app.ui.screens.TeacherDetailScreen
import com.lingslip.app.ui.screens.TeacherListScreen
import com.lingslip.app.ui.screens.GuideScreen
import com.lingslip.app.ui.screens.TemplateEditScreen
import com.lingslip.app.ui.screens.StorageSettingsScreen
import com.lingslip.app.ui.screens.TemplateListScreen
import com.lingslip.app.ui.screens.ToolbarOrderScreen
import com.lingslip.app.ui.screens.TrashScreen
import com.lingslip.app.ui.screens.ThemeSettingsScreen
import com.lingslip.app.ui.theme.LingSlipTheme
import com.lingslip.app.ui.theme.Palettes
import com.lingslip.app.ui.theme.fontFamilyOf
import androidx.compose.runtime.getValue

data class NavDestination(val route: String, val label: String, val icon: ImageVector)

val MainDestinations = listOf(
    NavDestination("teachers", "医生", Icons.Outlined.People),
    NavDestination("templates", "模板", Icons.Outlined.Article),
    NavDestination("settings", "设置", Icons.Outlined.Settings)
)

@Composable
fun MainNavigationBar(nav: NavController, current: String) {
    NavigationBar {
        MainDestinations.forEach { destination ->
            NavigationBarItem(
                selected = current == destination.route,
                onClick = {
                    if (current != destination.route) {
                        nav.navigate(destination.route) {
                            popUpTo(nav.graph.startDestinationId) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                },
                icon = { Icon(destination.icon, contentDescription = destination.label) },
                label = { Text(destination.label) }
            )
        }
    }
}

@Composable
fun LingSlipRoot(app: LingSlipApp) {
    val settings by app.settings.settings.collectAsStateWithLifecycle(initialValue = AppSettings())
    val preset = remember(settings.themePreset) { Palettes.byId(settings.themePreset) }
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (settings.darkMode) {
        1 -> false
        2 -> true
        else -> systemDark
    }
    LaunchedEffect(settings.timeFormat) { VisitTimes.apply(settings.timeFormat) }
    LaunchedEffect(settings.storageTreeUri) {
        app.repository.storageTreeUri = settings.storageTreeUri
    }
    // 回收站到期自动清理：每次启动或保留天数变化时执行一次
    LaunchedEffect(settings.trashDays) {
        runCatching { app.repository.purgeExpired(settings.trashDays, settings.storageTreeUri) }
    }
    val uiFontName = settings.uiFontFile ?: settings.fontFile
    val fontFamily = remember(uiFontName) {
        if (uiFontName.isNullOrBlank()) return@remember null
        runCatching { fontFamilyOf(app.files.fontFile(uiFontName)) }.getOrNull()
    }

    LingSlipTheme(
        preset = preset,
        darkTheme = darkTheme,
        fontFamily = fontFamily,
        fontScale = settings.uiFontScale
    ) {
        var showSplash by rememberSaveable { mutableStateOf(true) }
        SideEffect { app.uiReady = true }
        Box(Modifier.fillMaxSize()) {
        val nav = rememberNavController()
        key(app.dataVersion) {
            NavHost(navController = nav, startDestination = "teachers") {
                composable("teachers") { TeacherListScreen(app, nav) }
                composable(
                    "teacher/{teacherId}",
                    arguments = listOf(navArgument("teacherId") { type = NavType.LongType })
                ) { entry ->
                    TeacherDetailScreen(app, nav, entry.arguments?.getLong("teacherId") ?: 0L)
                }
                composable(
                    "patient/{patientId}",
                    arguments = listOf(navArgument("patientId") { type = NavType.LongType })
                ) { entry ->
                    PatientDetailScreen(app, nav, entry.arguments?.getLong("patientId") ?: 0L)
                }
                composable(
                    "record/{recordId}",
                    arguments = listOf(navArgument("recordId") { type = NavType.LongType })
                ) { entry ->
                    RecordDetailScreen(app, nav, entry.arguments?.getLong("recordId") ?: 0L)
                }
                composable(
                    "record_edit/{recordId}/{patientId}",
                    arguments = listOf(
                        navArgument("recordId") { type = NavType.LongType },
                        navArgument("patientId") { type = NavType.LongType }
                    )
                ) { entry ->
                    RecordEditScreen(
                        app = app,
                        nav = nav,
                        recordId = entry.arguments?.getLong("recordId") ?: 0L,
                        patientId = entry.arguments?.getLong("patientId") ?: 0L
                    )
                }
                composable("search") { SearchScreen(app, nav) }
                composable("templates") { TemplateListScreen(app, nav) }
        composable("tags") { TagLibraryScreen(app, nav) }
                composable(
                    "template_edit/{templateId}",
                    arguments = listOf(navArgument("templateId") { type = NavType.LongType })
                ) { entry ->
                    TemplateEditScreen(app, nav, entry.arguments?.getLong("templateId") ?: 0L)
                }
                composable("settings") { SettingsScreen(app, nav) }
                composable("theme") { ThemeSettingsScreen(app, nav) }
                composable("fonts") { FontSettingsScreen(app, nav) }
                composable("custom_data") { CustomDataScreen(app, nav) }
                composable("storage") { StorageSettingsScreen(app, nav) }
                composable("toolbar") { ToolbarOrderScreen(app, nav) }
                composable("trash") { TrashScreen(app, nav) }
                composable("backup") { BackupScreen(app, nav) }
composable("inbox") { InboxScreen(app, nav) }
                            composable("about") { AboutScreen(app, nav) }
                            composable("guide") { GuideScreen(app, nav) }
            }
        }
        }
        if (showSplash) {
            SplashOverlay(dark = darkTheme, onFinished = { showSplash = false })
        }
    }
}
