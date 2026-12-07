package com.lingslip.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FontDownload
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import kotlin.math.roundToInt
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Image
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.lingslip.app.data.ToolOrder
import com.lingslip.app.data.Polyphone
import com.lingslip.app.BuildConfig
import com.lingslip.app.LingSlipApp
import com.lingslip.app.data.AppSettings
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.saveable.rememberSaveable
import com.lingslip.app.data.CatalogSortMode
import com.lingslip.app.data.CatalogSorting
import com.lingslip.app.data.SortableEntry
import com.lingslip.app.ui.components.ALPHABET
import com.lingslip.app.ui.components.CatalogDraft
import com.lingslip.app.ui.components.CatalogEntryFormDialog
import com.lingslip.app.ui.components.CatalogEntryFields
import com.lingslip.app.ui.components.CategoryChipRow
import com.lingslip.app.ui.components.rememberCategoryOptions
import com.lingslip.app.ui.components.CategoryHeader
import com.lingslip.app.ui.components.LetterIndexBar
import com.lingslip.app.data.CatalogLayer
import com.lingslip.app.data.MedTags
import com.lingslip.app.data.medSearchNames
import com.lingslip.app.data.AliasUnits
import com.lingslip.app.data.Pinyin
import com.lingslip.app.data.NameTag
import com.lingslip.app.data.VisitTimes
import com.lingslip.app.ui.components.AddFab
import com.lingslip.app.data.DEFAULT_TOOL_ORDER
import com.lingslip.app.data.Stats
import com.lingslip.app.ui.ConfirmDialog
import com.lingslip.app.ui.InfoCard
import com.lingslip.app.ui.MainNavigationBar
import com.lingslip.app.ui.SectionTitle
import com.lingslip.app.ui.ToolGlyph
import com.lingslip.app.ui.theme.Palettes
import com.lingslip.app.ui.theme.fontFamilyOf
import com.lingslip.app.ui.theme.ThemeColors
import com.lingslip.app.ui.theme.ThemeFamily
import com.lingslip.app.ui.theme.ThemePreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(app: LingSlipApp, nav: NavController) {
    val settings by app.settings.settings.collectAsStateWithLifecycle(initialValue = AppSettings())
    val stats by produceState<Stats?>(initialValue = null) {
        value = withContext(Dispatchers.IO) { runCatching { app.repository.stats() }.getOrNull() }
    }
    var showTimeDialog by remember { mutableStateOf(false) }
    val preset = Palettes.byId(settings.themePreset)
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = { TopAppBar(title = { Text("设置", fontWeight = FontWeight.SemiBold) }) },
        bottomBar = { MainNavigationBar(nav, "settings") }
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 8.dp)
        ) {
            item {
                SectionTitle("外观")
                SettingsCard {
                    SettingsRow(
                        Icons.Outlined.Palette,
                        "主题设置",
                        ""
                    ) { nav.navigate("theme") }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsRow(
                        Icons.Outlined.FontDownload,
                        "字体与字号",
                        ""
                    ) { nav.navigate("fonts") }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsRow(
                        Icons.Outlined.Description,
                        "就诊时间格式",
                        VisitTimes.label(settings.timeFormat)
                    ) { showTimeDialog = true }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsRow(
                        Icons.Outlined.Tune,
                        "编辑器工具栏",
                        ""
                    ) { nav.navigate("toolbar") }
                }
            }

            item {
                Spacer(Modifier.height(14.dp))
                SectionTitle("数据")
                SettingsCard {
                    SettingsRow(
                        Icons.Outlined.Folder,
                        "数据存储目录",
                        if (settings.storageTreeUri.isNullOrBlank()) "应用私有目录（默认）" else "已选择外部文件夹"
                    ) { nav.navigate("storage") }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsRow(Icons.Outlined.Science, "内置与自定义数据", "") {
                        nav.navigate("custom_data")
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsRow(Icons.Outlined.Backup, "备份与恢复", "") { nav.navigate("backup") }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsRow(Icons.Outlined.Delete, "回收站", "") {
                        nav.navigate("trash")
                    }
                }
            }

            item {
                Spacer(Modifier.height(14.dp))
                SectionTitle("本地数据概况")
                InfoCard {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        StatItem("医生", stats?.teachers)
                        StatItem("患者", stats?.patients)
                        StatItem("病历", stats?.records)
                        StatItem("模板", stats?.templates)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "建议定期导出备份",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                Spacer(Modifier.height(14.dp))
                SectionTitle("其他")
                SettingsCard {
                    SettingsRow(Icons.Outlined.Info, "关于青苓笺", "版本 " + BuildConfig.VERSION_NAME) { nav.navigate("about") }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (showTimeDialog) {
        AlertDialog(
            onDismissRequest = { showTimeDialog = false },
            title = { Text("就诊时间格式") },
            text = {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                    VisitTimes.patterns.forEach { pattern ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    scope.launch {
                                        app.settings.setTimeFormat(pattern.id)
                                        VisitTimes.apply(pattern.id)
                                    }
                                    showTimeDialog = false
                                }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = settings.timeFormat == pattern.id,
                                onClick = {
                                    scope.launch {
                                        app.settings.setTimeFormat(pattern.id)
                                        VisitTimes.apply(pattern.id)
                                    }
                                    showTimeDialog = false
                                }
                            )
                            Text(pattern.label, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showTimeDialog = false }) { Text("关闭") } }
        )
    }
}

@Composable
private fun StatItem(label: String, value: Int?) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value?.toString() ?: "—", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun SettingsCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column { content() }
    }
}

@Composable
fun SettingsRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle.isNotBlank()) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Text("›", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.outline)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeSettingsScreen(app: LingSlipApp, nav: NavController) {
    val settings by app.settings.settings.collectAsStateWithLifecycle(initialValue = AppSettings())
    val scope = rememberCoroutineScope()
    val selected = Palettes.byId(settings.themePreset)
    var family by remember(selected.family) { mutableStateOf(selected.family) }
    val presets = when (family) {
        ThemeFamily.QINGLING -> Palettes.qinglingSeries
        ThemeFamily.MONET -> listOf(Palettes.monetDynamic) + Palettes.monet
        ThemeFamily.MACARON -> Palettes.macaron
        ThemeFamily.MORANDI -> Palettes.morandi
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("主题设置", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = { nav.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回")
                    }
                }
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            Spacer(Modifier.height(6.dp))
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                listOf(0 to "跟随系统", 1 to "浅色", 2 to "深色").forEach { (mode, label) ->
                    FilterChip(
                        selected = settings.darkMode == mode,
                        onClick = { scope.launch { app.settings.setDarkMode(mode) } },
                        label = { Text(label) }
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                ThemeFamily.entries.forEach { item ->
                    FilterChip(
                        selected = family == item,
                        onClick = {
                            family = item
                            val firstOfFamily = when (item) {
                                ThemeFamily.QINGLING -> Palettes.qingling
                                ThemeFamily.MONET -> Palettes.monet.first()
                                ThemeFamily.MACARON -> Palettes.macaron.first()
                                ThemeFamily.MORANDI -> Palettes.morandi.first()
                            }
                            if (Palettes.byId(settings.themePreset).family != item) {
                                scope.launch {
                                    app.settings.setThemeFamily(firstOfFamily.family.name)
                                    app.settings.setThemePreset(firstOfFamily.id)
                                }
                            }
                        },
                        label = { Text(item.label, fontSize = MaterialTheme.typography.labelMedium.fontSize) }
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                family.description,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.outline
            )
            Spacer(Modifier.height(12.dp))
            presets.forEach { preset ->
                PresetCard(
                    preset = preset,
                    selected = preset.id == selected.id,
                    darkMode = settings.darkMode,
                    onSelect = {
                        scope.launch {
                            app.settings.setThemeFamily(preset.family.name)
                            app.settings.setThemePreset(preset.id)
                        }
                    }
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "系统取色需 Android 12+ 支持",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.outline
            )
            Spacer(Modifier.height(30.dp))
        }
    }
}

@Composable
private fun PresetCard(preset: ThemePreset, selected: Boolean, darkMode: Int, onSelect: () -> Unit) {
    val light = ThemeColors.lightScheme(preset)
    val dark = ThemeColors.darkScheme(preset)
    Card(
        onClick = onSelect,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
            .then(
                if (selected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp))
                else Modifier
            ),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(preset.label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                val desc = when {
                    preset.isDynamic -> "Android 12+ 动态取色，低版本自动回退"
                    darkMode == 2 -> "深色预览"
                    else -> ""
                }
                if (desc.isNotBlank()) {
                    Text(
                        desc,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(light.primary, light.secondary, light.tertiary, light.primaryContainer, light.surfaceVariant)
                        .forEach { color -> Swatch(color) }
                }
                Spacer(Modifier.height(5.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(dark.primary, dark.secondary, dark.tertiary, dark.primaryContainer, dark.surfaceVariant)
                        .forEach { color -> Swatch(color) }
                }
            }
            Spacer(Modifier.width(10.dp))
            if (selected) {
                Icon(Icons.Outlined.Check, contentDescription = "已选择", tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun Swatch(color: Color) {
    Box(Modifier.size(26.dp).clip(RoundedCornerShape(8.dp)).background(color))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FontSettingsScreen(app: LingSlipApp, nav: NavController) {
    val settings by app.settings.settings.collectAsStateWithLifecycle(initialValue = AppSettings())
    val scope = rememberCoroutineScope()
    var fonts by remember { mutableStateOf<List<File>>(emptyList()) }
    var message by remember { mutableStateOf<String?>(null) }
    var pendingDelete by remember { mutableStateOf<File?>(null) }
    var importTarget by remember { mutableStateOf("ui") }

    androidx.compose.runtime.LaunchedEffect(Unit) { fonts = app.files.listFonts() }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val name = app.files.importFont(uri)
                if (name == null) {
                    message = "字体导入失败，请确认文件为 TTF/OTF 格式"
                } else {
                    fonts = app.files.listFonts()
                    if (importTarget == "editor") {
                        app.settings.setEditorFontFile(name)
                        message = "已导入并应用到病历编辑器「" + name + "」"
                    } else {
                        app.settings.setUiFontFile(name)
                        message = "已导入并应用到界面「" + name + "」"
                    }
                }
            }
        }
    }

    val uiName = settings.uiFontFile
    val uiFamily = remember(uiName) {
        if (uiName.isNullOrBlank()) null else runCatching { fontFamilyOf(app.files.fontFile(uiName)) }.getOrNull()
    }
    val editorFamily = remember(settings.editorFontFile) {
        val name = settings.editorFontFile
        if (name.isNullOrBlank()) null else runCatching { fontFamilyOf(app.files.fontFile(name)) }.getOrNull()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("字体与字号", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = { nav.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            Text(
                "界面字体影响导航、列表、按钮与设置页；编辑器字体只影响病历正文、Markdown 预览与处方表格，两者互不覆盖。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            Spacer(Modifier.height(16.dp))
            FontSectionHeader("界面字体", "当前：" + (uiName ?: "系统默认")) {
                importTarget = "ui"
                runCatching { picker.launch(arrayOf("font/*", "application/octet-stream", "*/*")) }
            }
            FontRow(
                title = "系统默认字体",
                subtitle = "跟随系统界面字体",
                selected = uiName.isNullOrBlank(),
                onClick = { scope.launch { app.settings.setUiFontFile(null) } }
            )
            fonts.forEach { file ->
                FontRow(
                    title = file.nameWithoutExtension,
                    subtitle = file.name + " · " + (file.length() / 1024) + " KB",
                    selected = uiName == file.name,
                    onClick = { scope.launch { app.settings.setUiFontFile(file.name) } },
                    onDelete = { pendingDelete = file }
                )
            }
            if (fonts.isEmpty()) {
                Text(
                    "尚未导入字体，请点右上角「导入」",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
            FontScaleStepper(
                label = "界面字号",
                percent = (settings.uiFontScale * 100).toInt(),
                min = 80,
                max = 150
            ) { pct -> scope.launch { app.settings.setUiFontScale(pct / 100f) } }
            Card(
                Modifier.fillMaxWidth().padding(top = 4.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Text(
                    "界面预览：青苓笺 · 医生 / 患者 / 病历",
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontFamily = uiFamily,
                        fontSize = 16.sp * settings.uiFontScale
                    ),
                    modifier = Modifier.padding(14.dp)
                )
            }

            Spacer(Modifier.height(24.dp))
            FontSectionHeader("病历编辑器字体", "当前：" + (settings.editorFontFile ?: "系统默认")) {
                importTarget = "editor"
                runCatching { picker.launch(arrayOf("font/*", "application/octet-stream", "*/*")) }
            }
            FontRow(
                title = "系统默认字体",
                subtitle = "编辑区使用系统字体",
                selected = settings.editorFontFile.isNullOrBlank(),
                onClick = { scope.launch { app.settings.setEditorFontFile(null) } }
            )
            fonts.forEach { file ->
                FontRow(
                    title = file.nameWithoutExtension,
                    subtitle = file.name + " · " + (file.length() / 1024) + " KB",
                    selected = settings.editorFontFile == file.name,
                    onClick = { scope.launch { app.settings.setEditorFontFile(file.name) } },
                    onDelete = { pendingDelete = file }
                )
            }
            Spacer(Modifier.height(10.dp))
            FontScaleStepper(
                label = "编辑器字号",
                percent = (settings.editorFontScale * 100).toInt(),
                min = 80,
                max = 160
            ) { pct -> scope.launch { app.settings.setEditorFontScale(pct / 100f) } }
            Card(
                Modifier.fillMaxWidth().padding(top = 4.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(Modifier.padding(14.dp)) {
                    Text(
                        "主诉：头痛三日，伴恶风。",
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontFamily = editorFamily,
                            fontSize = 16.sp * settings.editorFontScale,
                            lineHeight = 24.sp * settings.editorFontScale
                        )
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "黄芪 15g · 附子 10g （先煎）",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = editorFamily,
                            fontSize = 14.sp * settings.editorFontScale,
                            textAlign = TextAlign.Center
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            message?.let {
                Spacer(Modifier.height(10.dp))
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.height(30.dp))
        }
    }

    pendingDelete?.let { file ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("删除字体") },
            text = { Text("删除「" + file.name + "」？正在使用的一方会恢复系统默认字体。") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        if (uiName == file.name) app.settings.setUiFontFile(null)
                        if (settings.editorFontFile == file.name) app.settings.setEditorFontFile(null)
                        app.files.deleteFont(file.name)
                        fonts = app.files.listFonts()
                        pendingDelete = null
                    }
                }) { Text("删除") }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("取消") } }
        )
    }
}

@Composable
private fun FontScaleStepper(
    label: String,
    percent: Int,
    min: Int,
    max: Int,
    onChange: (Int) -> Unit
) {
    val rounded = ((percent / 10f).roundToInt() * 10).coerceIn(min, max)
    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
            TextButton(onClick = { onChange((rounded - 10).coerceAtLeast(min)) }, enabled = rounded > min) {
                Text("−10%")
            }
            Text(
                rounded.toString() + "%",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.widthIn(min = 56.dp),
                textAlign = TextAlign.Center
            )
            TextButton(onClick = { onChange((rounded + 10).coerceAtMost(max)) }, enabled = rounded < max) {
                Text("+10%")
            }
        }
        Slider(
            value = rounded.toFloat(),
            onValueChange = { raw ->
                val pct = ((raw / 10f).roundToInt() * 10).coerceIn(min, max)
                if (pct != rounded) onChange(pct)
            },
            valueRange = min.toFloat()..max.toFloat(),
            steps = ((max - min) / 10) - 1
        )
    }
}

@Composable
private fun FontSectionHeader(title: String, subtitle: String, onImport: () -> Unit) {    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        TextButton(onClick = onImport) { Text("导入") }
    }
}

@Composable
private fun FontRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    onDelete: (() -> Unit)? = null
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            RadioButton(selected = selected, onClick = onClick)
            Column(Modifier.weight(1f).padding(start = 6.dp)) {
                Text(title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (onDelete != null) {
                IconButton(onClick = onDelete) {
                    Icon(Icons.Outlined.Delete, contentDescription = "删除", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CustomDataScreen(app: LingSlipApp, nav: NavController) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var tab by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf("") }
    var pendingDelete by remember { mutableStateOf<(() -> Unit)?>(null) }
    pendingDelete?.let { action ->
        ConfirmDialog(
            title = "删除条目",
            message = "确定要删除该条目吗？",
            confirmLabel = "删除",
            destructive = true,
            onDismiss = { pendingDelete = null },
            onConfirm = { action(); pendingDelete = null }
        )
    }
    val customHerbs by app.repository.custom.observeHerbs().collectAsStateWithLifecycle(emptyList())
    val customUnits by app.repository.custom.observeUnits().collectAsStateWithLifecycle(emptyList())
    val customPoints by app.repository.custom.observeAcupoints().collectAsStateWithLifecycle(emptyList())
    val customDecoctions by app.repository.custom.observeDecoctions().collectAsStateWithLifecycle(emptyList())
    val overrides by app.repository.observeCatalogOverrides().collectAsStateWithLifecycle(emptyList())
    val scope = rememberCoroutineScope()
    val customMeds by app.repository.observeCustomMeds().collectAsStateWithLifecycle(emptyList())
    val tabs = listOf("中药", "西药", "中成药", "腧穴", "单位", "煎法")
    val kinds = listOf("herb", "western", "patent", "acupoint", "unit", "decoction")

    val aliasRows by app.repository.observeCatalogAliases().collectAsStateWithLifecycle(emptyList())
    val medsAll by app.meds.observeAll().collectAsStateWithLifecycle(emptyList())
    var pinyinEditOpen by remember { mutableStateOf(false) }
    var editName by remember { mutableStateOf("") }
    var editAlias by remember { mutableStateOf("") }
    var editPinyin by remember { mutableStateOf("") }
    var editDose by remember { mutableStateOf("") }
    var editDecoction by remember { mutableStateOf("") }
    var editForm by remember { mutableStateOf("") }
    var editSpec by remember { mutableStateOf("") }
    var editAmount by remember { mutableStateOf("") }
    var editCategory by remember { mutableStateOf("") }
    var editOpen by remember { mutableStateOf(false) }
    var editAliasTags by remember { mutableStateOf<List<NameTag>>(emptyList()) }
    var editBrandTags by remember { mutableStateOf<List<NameTag>>(emptyList()) }
    var tagEditOpen by remember { mutableStateOf(false) }
    var tagEditIsBrand by remember { mutableStateOf(false) }
    var tagEditIndex by remember { mutableIntStateOf(-1) }
    var tagEditName by remember { mutableStateOf("") }
    var tagEditPinyin by remember { mutableStateOf("") }
    var tagInput by remember { mutableStateOf("") }
    var brandInput by remember { mutableStateOf("") }
    var addOpen by remember { mutableStateOf(false) }
    var addDraft by remember { mutableStateOf(CatalogDraft()) }
    var sortMode by rememberSaveable { mutableStateOf(CatalogSortMode.CATEGORY) }
    var sortMenuOpen by remember { mutableStateOf(false) }

    val herbs = remember(customHerbs, overrides) { CatalogLayer.herbs(app.catalog, overrides, customHerbs) }
    val points = remember(customPoints, overrides) { CatalogLayer.points(app.catalog, overrides, customPoints) }
    val units = remember(customUnits, overrides) { CatalogLayer.units(app.catalog, overrides, customUnits) }
    val decoctions = remember(customDecoctions, overrides) { CatalogLayer.decoctions(app.catalog, overrides, customDecoctions) }
    val westernMeds = remember(customMeds, overrides) { CatalogLayer.western(app.catalog, overrides, customMeds) }
    val patentMeds = remember(customMeds, overrides) { CatalogLayer.patents(app.catalog, overrides, customMeds) }

    val formOptions = remember(customMeds, overrides) {
        (app.catalog.western.map { it.form } + app.catalog.patent.map { it.form } +
            customMeds.map { it.form } + overrides.filter { it.kind == "western" || it.kind == "patent" }.map { it.form })
            .filter { it.isNotBlank() }.distinct().sorted()
    }
    val decoctionOptions = remember(customDecoctions, overrides) {
        (decoctions.map { it.name } + overrides.filter { it.kind == "decoction" }.map { it.decoction })
            .filter { it.isNotBlank() }.distinct().sorted()
    }
    // 分类候选严格按类目取数：与病历编辑器共用 rememberCategoryOptions，顺序同主界面 Chip。
    val herbCategoryOptions = rememberCategoryOptions(app, "herb")
    val westernCategoryOptions = rememberCategoryOptions(app, "western")
    val patentCategoryOptions = rememberCategoryOptions(app, "patent")
    val acupointCategoryOptions = rememberCategoryOptions(app, "acupoint")
    val categoriesByKind = mapOf(
        "herb" to herbCategoryOptions,
        "western" to westernCategoryOptions,
        "patent" to patentCategoryOptions,
        "acupoint" to acupointCategoryOptions
    )

    val searchNames = remember(query, medsAll, aliasRows, tab) {
        if (query.isBlank() || (tab != 1 && tab != 2)) null
        else {
            val kind = kinds[tab]
            val base = medsAll.filter { it.kind == kind && !it.deleted }
            val aliasMap = aliasRows.filter { it.kind == kind }
                .groupBy { it.name }
                .mapValues { (_, rows) -> rows.map { NameTag(it.alias, it.pinyin) } }
            medSearchNames(base, aliasMap, query)
        }
    }

    fun save(
        kind: String,
        name: String,
        alias: String = "",
        dose: String = "",
        dec: String = "",
        form: String = "",
        spec: String = "",
        amount: String = "",
        pinyin: String = "",
        category: String = "",
        hidden: Boolean = false,
        deleted: Boolean = false,
        tagList: List<NameTag>? = null
    ) {
        scope.launch {
            app.repository.setCatalogOverride(
                kind = kind,
                name = name,
                alias = alias,
                defaultDose = dose,
                decoction = dec,
                form = form,
                spec = spec,
                amount = amount,
                pinyin = pinyin,
                category = category,
                hidden = hidden,
                deleted = deleted
            )
            app.repository.setAliasTags(
                kind, name, tagList ?: splitAliases(alias).map { NameTag(it) }
            )
            // 拼音不是“展示字段”而是搜索索引的一部分：覆盖层之外必须写回 medications，
            // 否则内存索引重建后读到的仍是旧音节，搜索自然不生效。
            if ((kind == "western" || kind == "patent") && pinyin.isNotBlank()) {
                medsAll.firstOrNull { it.genericName == name }?.let { med ->
                    app.meds.updatePinyin(med.id, pinyin)
                }
            }
            app.meds.invalidate()
        }
    }

    fun openEditor(kind: String, name: String) {
        val o = overrides.firstOrNull { it.kind == kind && it.name == name }
        editName = name
        editAlias = aliasRows.filter { it.kind == kind && it.name == name }
            .joinToString("?") { it.alias }
            .ifBlank { o?.alias.orEmpty() }
        editPinyin = o?.pinyin.orEmpty().ifBlank {
            when (kind) {
                "herb" -> app.catalog.herbs.firstOrNull { it.name == name }?.pinyin.orEmpty()
                "acupoint" -> app.catalog.pointPinyin[name].orEmpty()
                else -> medsAll.firstOrNull { it.genericName == name && it.kind == kind }
                    ?.pinyinSpace.orEmpty()
            }
        }.ifBlank { Polyphone.spaceOf(Polyphone.syllables(name)) }
        editDose = o?.defaultDose.orEmpty()
        editDecoction = o?.decoction.orEmpty()
        editForm = o?.form.orEmpty()
        editSpec = o?.spec.orEmpty()
        editAmount = o?.amount.orEmpty()
        editCategory = o?.category.orEmpty().ifBlank {
            when (kind) {
                "herb" -> app.catalog.herbs.firstOrNull { it.name == name }?.category.orEmpty()
                "acupoint" -> points.firstOrNull { it.name == name }?.meridian.orEmpty()
                else -> medsAll.firstOrNull { it.genericName == name }?.category.orEmpty()
            }
        }
        editAliasTags = aliasRows.filter { it.kind == kind && it.name == name }
            .map { NameTag(it.alias, it.pinyin) }
        // 商品名已并入别名（逻辑废弃），此处不再单独读取。
        editBrandTags = emptyList()
        val med = if (kind == "western" || kind == "patent") {
            medsAll.firstOrNull { it.genericName == name }
        } else null
        if (med != null) {
            if (editForm.isBlank()) editForm = med.form
            if (editSpec.isBlank()) editSpec = med.spec
            if (editAmount.isBlank()) editAmount = med.amount
        }
        tagInput = ""
        editOpen = true
    }

    Scaffold(
        floatingActionButton = {
            AddFab(onClick = { addOpen = true }, contentDescription = "新增" + tabs[tab])
        },
        topBar = {
            TopAppBar(
                title = { Text("内置与自定义数据", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = { nav.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    TextButton(onClick = {
                        scope.launch { app.repository.clearCatalogOverrides(kinds[tab]) }
                    }) { Text("恢复默认") }
                }
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            ScrollableTabRow(selectedTabIndex = tab, edgePadding = 8.dp) {
                tabs.forEachIndexed { index, label ->
                    Tab(selected = tab == index, onClick = { tab = index; query = "" }, text = { Text(label) })
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                androidx.compose.material3.OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("支持拼音、首字母检索") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                if (kinds[tab] !in setOf("unit", "decoction")) {
                    Box {
                        IconButton(onClick = { sortMenuOpen = true }) {
                            Text("⇅", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        }
                        DropdownMenu(expanded = sortMenuOpen, onDismissRequest = { sortMenuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text("A-Z 排序") },
                                onClick = { sortMode = CatalogSortMode.ALPHABET; sortMenuOpen = false }
                            )
                            DropdownMenuItem(
                                text = { Text("按分类排序") },
                                onClick = { sortMode = CatalogSortMode.CATEGORY; sortMenuOpen = false }
                            )
                        }
                    }
                }
            }
            val q = query.trim()
            var selectedCategory by remember { mutableStateOf<String?>(null) }
            val listState = androidx.compose.foundation.lazy.rememberLazyListState()

            val currentRows: List<CatalogRowUi> = when (kinds[tab]) {
                "herb" -> herbs
                    .filter { CatalogLayer.matches(it.name, it.alias, q, it.pinyinFull, it.initials, it.pinyin) }
                    .map { item ->
                        CatalogRowUi(
                            name = item.name, alias = (item.alias + "、" + (medsAll.firstOrNull { it.genericName == item.name }?.let { com.lingslip.app.data.MedTags.namesOf(com.lingslip.app.data.MedTags.brands(it)) } ?: "")).trim('、'), pinyin = item.pinyin,
                            category = item.category, builtin = item.builtin, hidden = item.hidden,
                            key = "herb:" + item.name,
                            onEdit = { openEditor("herb", item.name) },
                            onToggle = {
                                if (item.builtin) {
                                    save("herb", item.name, item.alias, "", item.defaultDecoction, category = item.category, hidden = !item.hidden)
                                } else {
                                    scope.launch { app.repository.setCatalogHidden("herb", item.name, !item.hidden) }
                                }
                            },
                            onDelete = {
                                if (item.builtin) scope.launch { app.repository.deleteCatalogEntry("herb", item.name) }
                                else scope.launch { customHerbs.firstOrNull { it.name == item.name }?.let { app.repository.custom.deleteHerb(it.id) } }
                            },
                            onRestore = { scope.launch { app.repository.clearCatalogOverride("herb", item.name) } }
                        )
                    }
                "western", "patent" -> {
                    val list = if (tab == 1) westernMeds else patentMeds
                    val kind = kinds[tab]
                    list.filter { item -> searchNames == null || item.name in searchNames }
                        .map { item ->
                            CatalogRowUi(
                                name = item.name, alias = (item.alias + "、" + (medsAll.firstOrNull { it.genericName == item.name }?.let { com.lingslip.app.data.MedTags.namesOf(com.lingslip.app.data.MedTags.brands(it)) } ?: "")).trim('、'), pinyin = item.pinyin,
                                category = item.category, builtin = item.builtin, hidden = item.hidden,
                                key = kind + ":" + item.name,
                                onEdit = { openEditor(kind, item.name) },
                                onToggle = {
                                    if (item.builtin) {
                                        save(kind, item.name, item.alias, form = item.form, spec = item.spec, amount = item.amount, pinyin = item.pinyin, hidden = !item.hidden)
                                    } else {
                                        scope.launch { customMeds.firstOrNull { it.name == item.name && it.kind == kind }?.let { app.repository.deleteCustomMed(it.name) } }
                                    }
                                },
                                onDelete = {
                                    if (item.builtin) scope.launch { app.repository.deleteCatalogEntry(kind, item.name) }
                                    else scope.launch { customMeds.firstOrNull { it.name == item.name && it.kind == kind }?.let { app.repository.deleteCustomMed(it.name) } }
                                },
                                onRestore = { scope.launch { app.repository.clearCatalogOverride(kind, item.name) } }
                            )
                        }
                }
                "unit" -> units
                    .filter { CatalogLayer.matches(it.name, it.alias, q) }
                    .map { item ->
                        CatalogRowUi(
                            name = item.name, alias = item.alias, pinyin = "", category = "剂量单位",
                            builtin = item.builtin, hidden = item.hidden, key = "unit:" + item.name,
                            onEdit = { openEditor("unit", item.name) },
                            onToggle = {
                                if (item.builtin) save("unit", item.name, item.alias, hidden = !item.hidden)
                                else scope.launch { app.repository.setCatalogHidden("unit", item.name, !item.hidden) }
                            },
                            onDelete = {
                                if (item.builtin) scope.launch { app.repository.deleteCatalogEntry("unit", item.name) }
                                else scope.launch { customUnits.firstOrNull { it.name == item.name }?.let { app.repository.custom.deleteUnit(it.id) } }
                            },
                            onRestore = { scope.launch { app.repository.clearCatalogOverride("unit", item.name) } }
                        )
                    }
                "acupoint" -> points
                    .filter { CatalogLayer.matches(it.name, it.alias, q, it.pinyinFull, it.initials, it.pinyin) }
                    .map { item ->
                        CatalogRowUi(
                            name = item.name, alias = (item.alias + "、" + (medsAll.firstOrNull { it.genericName == item.name }?.let { com.lingslip.app.data.MedTags.namesOf(com.lingslip.app.data.MedTags.brands(it)) } ?: "")).trim('、'), pinyin = item.pinyin, category = item.meridian,
                            builtin = item.builtin, hidden = item.hidden, key = "acupoint:" + item.name,
                            onEdit = { openEditor("acupoint", item.name) },
                            onToggle = {
                                if (item.builtin) save("acupoint", item.name, item.alias, pinyin = item.pinyin, hidden = !item.hidden)
                                else scope.launch { app.repository.setCatalogHidden("acupoint", item.name, !item.hidden) }
                            },
                            onDelete = {
                                if (item.builtin) scope.launch { app.repository.deleteCatalogEntry("acupoint", item.name) }
                                else scope.launch { customPoints.firstOrNull { it.name == item.name }?.let { app.repository.custom.deleteAcupoint(it.id) } }
                            },
                            onRestore = { scope.launch { app.repository.clearCatalogOverride("acupoint", item.name) } }
                        )
                    }
                else -> decoctions
                    .filter { CatalogLayer.matches(it.name, it.alias, q) }
                    .map { item ->
                        CatalogRowUi(
                            name = item.name, alias = item.alias, pinyin = "", category = "特殊煎煮法",
                            builtin = item.builtin, hidden = item.hidden, key = "decoction:" + item.name,
                            onEdit = { openEditor("decoction", item.name) },
                            onToggle = {
                                if (item.builtin) save("decoction", item.name, item.alias, hidden = !item.hidden)
                                else scope.launch { customDecoctions.firstOrNull { it.name == item.name }?.let { app.repository.custom.deleteDecoction(it.id) } }
                            },
                            onDelete = {
                                if (item.builtin) scope.launch { app.repository.deleteCatalogEntry("decoction", item.name) }
                                else scope.launch { customDecoctions.firstOrNull { it.name == item.name }?.let { app.repository.custom.deleteDecoction(it.id) } }
                            },
                            onRestore = { scope.launch { app.repository.clearCatalogOverride("decoction", item.name) } }
                        )
                    }
            }

            val rowByName = currentRows.associateBy { it.name }
            val entries = currentRows.map { SortableEntry(it.name, it.pinyin, it.category) }
            val alphabetRows = CatalogSorting.alphabetical(entries)
            val assetIndex = remember(kinds[tab], app.catalog) {
                when (kinds[tab]) {
                    "herb" -> app.catalog.herbs.mapIndexed { i, h -> h.name to i }.toMap()
                    "acupoint" -> app.catalog.meridians.flatMap { it.points }.mapIndexed { i, n -> n to i }.toMap()
                    else -> emptyMap()
                }
            }
            val groups = CatalogSorting.grouped(kinds[tab], entries, assetIndex)
            val groupRows = groups.map { (category, list) -> category to list.mapNotNull { rowByName[it.name] } }
            val lettersPresent = alphabetRows.map { it.letter }.toSet()
            val letterStart = CatalogSorting.letterIndex(entries)
            val activeGroups = if (selectedCategory == null) groupRows else groupRows.filter { it.first == selectedCategory }
            val groupStart = mutableMapOf<String, Int>()
            run {
                var cursor = 0
                activeGroups.forEach { (category, list) ->
                    groupStart[category] = cursor
                    cursor += 1 + list.size
                }
            }
            androidx.compose.runtime.LaunchedEffect(sortMode) {
                selectedCategory = null
                runCatching { listState.scrollToItem(0) }
            }
            val canSort = kinds[tab] !in setOf("unit", "decoction")

            if (canSort && sortMode == CatalogSortMode.CATEGORY) {
                CategoryChipRow(
                    categories = listOf("全部") +
                        CatalogSorting.categorySequence(kinds[tab], entries),
                    selected = selectedCategory ?: "全部",
                    onPick = { category ->
                        selectedCategory = if (category == "全部" || selectedCategory == category) null else category
                        groupStart[selectedCategory]?.let { target ->
                            scope.launch { listState.animateScrollToItem(target) }
                        }
                    }
                )
            }

            Box(Modifier.fillMaxSize()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    if (!canSort || sortMode == CatalogSortMode.ALPHABET) {
                        items(alphabetRows, key = { "az:" + it.name }) { entry ->
                            val row = rowByName[entry.name] ?: return@items
                            CatalogManageRow(
                                name = row.name, alias = row.alias, pinyin = row.pinyin,
                                subtitle = CatalogSorting.normalizeCategory(kinds[tab], row.category),
                                builtin = row.builtin, hidden = row.hidden,
                                onEdit = row.onEdit, onToggle = row.onToggle,
                                onDelete = { pendingDelete = row.onDelete }, onRestore = row.onRestore
                            )
                        }
                    } else {
                        activeGroups.forEach { (category, list) ->
                            item(key = "h:" + category) {
                                CategoryHeader(category)
                            }
                            items(list, key = { "grp:" + it.key }) { row ->
                                CatalogManageRow(
                                    name = row.name, alias = row.alias, pinyin = row.pinyin,
                                    subtitle = CatalogSorting.normalizeCategory(kinds[tab], row.category),
                                    builtin = row.builtin, hidden = row.hidden,
                                    onEdit = row.onEdit, onToggle = row.onToggle,
                                    onDelete = { pendingDelete = row.onDelete }, onRestore = row.onRestore
                                )
                            }
                        }
                    }
                }
                if (canSort && sortMode == CatalogSortMode.ALPHABET) {
                    LetterIndexBar(
                        letters = ALPHABET,
                        enabled = lettersPresent,
                        selected = null,
                        onLetter = { letter ->
                            letterStart[letter]?.let { target ->
                                scope.launch { listState.animateScrollToItem(target) }
                            }
                        },
                        modifier = Modifier.align(Alignment.CenterEnd)
                    )
                }
            }
        }
    }

    if (pinyinEditOpen) {
        SyllableEditorDialog(
            name = editName,
            initial = editPinyin,
            onDismiss = { pinyinEditOpen = false },
            onConfirm = { editPinyin = it }
        )
    }
    if (tagEditOpen) {
        TagEditorDialog(
            name = tagEditName,
            initialPinyin = tagEditPinyin,
            onDismiss = { tagEditOpen = false },
            onConfirm = { newName, newPinyin ->
                if (tagEditIsBrand) {
                    editBrandTags = editBrandTags.toMutableList().also { list ->
                        if (tagEditIndex in list.indices) list[tagEditIndex] = NameTag(newName, newPinyin)
                    }
                } else {
                    editAliasTags = editAliasTags.toMutableList().also { list ->
                        if (tagEditIndex in list.indices) list[tagEditIndex] = NameTag(newName, newPinyin)
                    }
                }
                tagEditOpen = false
            }
        )
    }
    if (editOpen) {
        val kind = kinds[tab]
        val current = overrides.firstOrNull { it.kind == kind && it.name == editName }
        CatalogEntryFormDialog(
            kind = kind,
            title = "编辑「" + editName + "」",
            initial = CatalogDraft(),
            draft = CatalogDraft(
                name = editName,
                aliases = editAliasTags,
                brands = editBrandTags,
                pinyin = editPinyin,
                category = editCategory,
                decoction = editDecoction,
                form = editForm,
                spec = editSpec,
                amount = editAmount
            ),
            onDraftChange = { draft ->
                editName = draft.name
                editAliasTags = draft.aliases
                editBrandTags = draft.brands
                editPinyin = draft.pinyin
                editCategory = draft.category
                editDecoction = draft.decoction
                editForm = draft.form
                editSpec = draft.spec
                editAmount = draft.amount
            },
            categories = categoriesByKind[kind].orEmpty(),
            decoctions = decoctionOptions,
            forms = formOptions,
            nameEditable = false,
            onEditPinyin = { pinyinEditOpen = true },
            onEditTag = { isBrand, index ->
                tagEditIsBrand = isBrand
                tagEditIndex = index
                val tag = if (isBrand) editBrandTags.getOrNull(index) else editAliasTags.getOrNull(index)
                if (tag != null) {
                    tagEditName = tag.name
                    tagEditPinyin = tag.pinyin
                    tagEditOpen = true
                }
            },
            titleAction = {
                IconButton(onClick = { pinyinEditOpen = true }) {
                    Icon(
                        Icons.Outlined.Edit,
                        contentDescription = "修改拼音",
                        modifier = Modifier.size(18.dp)
                    )
                }
            },
            onDismiss = { editOpen = false },
            onConfirm = { data ->
                save(
                    kind = kind,
                    name = editName,
                    alias = data.aliases.joinToString("、") { it.name },
                    dose = "",
                    dec = data.decoction,
                    form = data.form,
                    spec = data.spec,
                    amount = data.amount,
                    pinyin = data.pinyin,
                    category = data.category,
                    hidden = current?.hidden == true,
                    deleted = current?.deleted == true,
                    tagList = data.aliases
                )
                if (tab == 1 || tab == 2) {
                    medsAll.firstOrNull { it.genericName == editName }?.let { med ->
                        scope.launch {
                            app.meds.update(
                                med = med, generic = med.genericName, english = med.englishName,
                                brands = MedTags.namesOf(data.aliases),
                                brandPinyin = MedTags.pinyinOf(data.aliases),
                                form = data.form.ifBlank { med.form },
                                spec = data.spec.ifBlank { med.spec },
                                amount = data.amount.ifBlank { med.amount },
                                category = data.category.ifBlank { med.category }
                            )
                        }
                    }
                }
                editOpen = false
            }
        )
    }

    if (addOpen) {
        CatalogEntryFormDialog(
            kind = kinds[tab],
            title = "新增" + tabs[tab],
            initial = addDraft,
            draft = addDraft,
            onDraftChange = { addDraft = it },
            categories = categoriesByKind[kinds[tab]].orEmpty(),
            decoctions = decoctionOptions,
            forms = formOptions,
            onDismiss = { addOpen = false },
            onConfirm = { data ->
                val name = data.name.trim()
                if (name.isNotEmpty()) {
                    scope.launch {
                        when (kinds[tab]) {
                            "herb" -> {
                                val auto = app.catalog.herbs.firstOrNull { it.name == name }?.pinyin
                                    .orEmpty()
                                    .ifBlank { Polyphone.spaceOf(Polyphone.syllables(name)) }
                                app.repository.addCustomHerb(name, data.category.ifBlank { "其他" })
                                if (data.aliases.isNotEmpty()) {
                                    app.repository.setAliasTags("herb", name, data.aliases)
                                }
                                save(
                                    kind = "herb",
                                    name = name,
                                    alias = data.aliases.joinToString("、") { it.name },
                                    dose = "",
                                    dec = data.decoction,
                                    pinyin = auto,
                                    category = data.category.ifBlank { "其他" }
                                )
                            }
                            "western", "patent" -> {
                                val auto = Polyphone.spaceOf(Polyphone.syllables(name))
                                app.meds.add(
                                    name,
                                    kinds[tab],
                                    form = data.form,
                                    spec = data.spec,
                                    amount = data.amount,
                                    category = data.category.ifBlank { "自定义" }
                                )
                                if (data.aliases.isNotEmpty()) {
                                    app.repository.setAliasTags(kinds[tab], name, data.aliases)
                                }
                                app.meds.setAliasCache(
                                    kinds[tab], name, data.aliases.map { it.name }
                                )
                                save(
                                    kind = kinds[tab],
                                    name = name,
                                    pinyin = auto,
                                    form = data.form,
                                    spec = data.spec,
                                    amount = data.amount,
                                    category = data.category.ifBlank { "自定义" }
                                )
                            }
                            "unit" -> app.repository.addCustomUnit(name)
                            "acupoint" -> {
                                val auto = app.catalog.pointPinyin[name].orEmpty()
                                    .ifBlank { Polyphone.spaceOf(Polyphone.syllables(name)) }
                                app.repository.addCustomAcupoint(
                                    name,
                                    data.category.ifBlank { "自定义" }
                                )
                                if (data.aliases.isNotEmpty()) {
                                    app.repository.setAliasTags("acupoint", name, data.aliases)
                                }
                            }
                            else -> app.repository.addCustomDecoction(name)
                        }
                        app.meds.invalidate()
                        addDraft = CatalogDraft()
                        addOpen = false
                        android.widget.Toast.makeText(
                            context,
                            "已自动生成拼音，若检索有误请前往编辑修改",
                            android.widget.Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        )
    }
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
private fun CatalogManageRow(
    name: String,
    alias: String,
    pinyin: String,
    subtitle: String,
    builtin: Boolean,
    hidden: Boolean,
    showAliasInline: Boolean = false,
    showPinyin: Boolean = false,
    onEdit: () -> Unit,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
    onRestore: () -> Unit
) {    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Row(
            Modifier.padding(start = 14.dp, top = 6.dp, bottom = 6.dp, end = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    name,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val firstAlias = alias.split('、', ',', '，').firstOrNull { it.isNotBlank() }
                if (firstAlias != null || subtitle.isNotBlank() || !builtin || hidden) {
                    FlowRow(
                        modifier = Modifier.padding(top = 3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        if (firstAlias != null) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier.widthIn(max = 260.dp)
                            ) {
                                Text(
                                    firstAlias,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (subtitle.isNotBlank()) {
                            Text(
                                (if (firstAlias != null) "· " else "") + subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (!builtin) {
                            Text(
                                "自定义",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                        if (hidden) {
                            Text(
                                "已隐藏",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
                if (showPinyin && pinyin.isNotBlank()) {
                    Text(
                        "拼音 " + pinyin,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Outlined.Edit, contentDescription = "编辑", modifier = Modifier.size(17.dp))
            }
            TextButton(onClick = onToggle, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp)) {
                Text(if (hidden) "启用" else "隐藏", fontSize = 11.sp)
            }
            TextButton(onClick = onDelete, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp)) {
                Text("删除", fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
            }
            if (builtin) {
                TextButton(onClick = onRestore, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp)) {
                    Text("重置", fontSize = 11.sp)
                }
            }
        }
    }

}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StorageSettingsScreen(app: LingSlipApp, nav: NavController) {
    val settings by app.settings.settings.collectAsStateWithLifecycle(initialValue = AppSettings())
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }

    val treeLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
        }
        busy = true
        scope.launch {
            app.settings.setStorageTreeUri(uri.toString())
            app.repository.storageTreeUri = uri.toString()
            val count = withContext(Dispatchers.IO) {
                runCatching { app.repository.syncAllMarkdown(uri.toString()) }.getOrDefault(0)
            }
            message = "已选择外部目录，并同步 " + count + " 份病历为 .md 文件。"
            busy = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("数据存储目录", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = { nav.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(8.dp))
            InfoCard {
                Text("当前目录", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                Text(
                    settings.storageTreeUri ?: "应用私有目录（默认，无需选择）",
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "当前目录：应用私有目录（默认）。选择外部文件夹后，每份病历会自动保存为 .md 格式。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(12.dp))
            SettingsCard {
                SettingsRow(
                    Icons.Outlined.Folder,
                    "选择文件夹",
                    "通过系统文件选择器（SAF），无需存储权限"
                ) { treeLauncher.launch(null) }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingsRow(
                    Icons.Outlined.Backup,
                    "立即重新同步",
                    "把全部病历重新写入当前目录"
                ) {
                    busy = true
                    scope.launch {
                        val uri = settings.storageTreeUri
                        val count = withContext(Dispatchers.IO) {
                            runCatching { app.repository.syncAllMarkdown(uri) }.getOrDefault(0)
                        }
                        message = "已同步 " + count + " 份病历。"
                        busy = false
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingsRow(
                    Icons.Outlined.Delete,
                    "改用应用私有目录",
                    "保留数据库数据，仅停止向外部目录写入"
                ) {
                    scope.launch {
                        app.settings.setStorageTreeUri(null)
                        app.repository.storageTreeUri = null
                        message = "已切换回应用私有目录。"
                    }
                }
            }
            if (busy) {
                Spacer(Modifier.height(12.dp))
                androidx.compose.material3.LinearProgressIndicator(Modifier.fillMaxWidth())
            }
            if (message.isNotBlank()) {
                Spacer(Modifier.height(12.dp))
                Text(message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.height(16.dp))
            Text(
                "提示：若外部 .md 被修改，点击「立即重新同步」将以本软件数据覆盖。",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.outline
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToolbarOrderScreen(app: LingSlipApp, nav: NavController) {
    val settings by app.settings.settings.collectAsStateWithLifecycle(initialValue = AppSettings())
    val scope = rememberCoroutineScope()
    val labels = ToolOrder.labels
    val order = remember(settings.toolOrder) { parseToolbarOrder(settings.toolOrder) }
    val disabled = remember(settings.disabledTools) { ToolOrder.parseDisabled(settings.disabledTools) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("编辑器工具栏", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = { nav.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    TextButton(onClick = {
                        scope.launch { app.settings.setToolOrder(DEFAULT_TOOL_ORDER) }
                    }) { Text("恢复默认") }
                }
            )
        }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            Text(
                "调整工具栏的显示与排序。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 8.dp)
            )
            order.forEachIndexed { index, id ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                ) {
                    Row(Modifier.padding(horizontal = 14.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        ToolGlyph(id, modifier = Modifier.width(44.dp), size = 22.dp)
                        Spacer(Modifier.width(10.dp))
                        Text(labels[id] ?: id, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        Switch(
                            checked = id !in disabled,
                            onCheckedChange = { on ->
                                val set = disabled.toMutableSet()
                                if (on) set.remove(id) else set.add(id)
                                scope.launch {
                                    app.settings.setDisabledTools(set.joinToString(","))
                                }
                            }
                        )
                        IconButton(
                            onClick = {
                                if (index > 0) {
                                    val list = order.toMutableList()
                                    val item = list.removeAt(index)
                                    list.add(index - 1, item)
                                    scope.launch { app.settings.setToolOrder(list.joinToString(",")) }
                                }
                            },
                            enabled = index > 0
                        ) { Text("↑") }
                        IconButton(
                            onClick = {
                                if (index < order.lastIndex) {
                                    val list = order.toMutableList()
                                    val item = list.removeAt(index)
                                    list.add(index + 1, item)
                                    scope.launch { app.settings.setToolOrder(list.joinToString(",")) }
                                }
                            },
                            enabled = index < order.lastIndex
                        ) { Text("↓") }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

private fun parseToolbarOrder(raw: String): List<String> = ToolOrder.parse(raw)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AboutScreen(app: LingSlipApp, nav: NavController) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("关于青苓笺", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = { nav.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(24.dp))
            Image(
                painter = painterResource(com.lingslip.app.R.drawable.ic_app_logo),
                contentDescription = "青苓笺图标",
                modifier = Modifier.size(112.dp).clip(RoundedCornerShape(26.dp))
            )
            Spacer(Modifier.height(12.dp))
            Text("青苓笺", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
            Text("青衿习案，指下成笺", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            Text("版本 v" + BuildConfig.VERSION_NAME, style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(16.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OfflineCapsule(Icons.Outlined.Security, "完全离线")
                OfflineCapsule(Icons.Outlined.Block, "无广告")
                OfflineCapsule(Icons.Outlined.Lock, "数据本地")
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "应用未声明网络权限，所有数据仅保存在本地，绝不上传。",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.outlineVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(18.dp))
            Column(Modifier.fillMaxWidth()) {
                AboutEntry(
                    icon = Icons.Outlined.HelpOutline,
                    label = "使用指南"
                ) {
                    nav.navigate("guide")
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                AboutLink("开源仓库", "Epitar/LingSlip", "https://github.com/Epitar/LingSlip", Icons.Outlined.Code)
                AboutLink("作者主页", "Epitar", "https://github.com/Epitar", Icons.Outlined.Person)
            }
            Spacer(Modifier.height(18.dp))
            Text(
                "本应用面向医学生学习使用，所记录内容不构成医疗建议。",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.outline,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "开源协议：GPL-3.0 License",
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.outlineVariant,
                textAlign = TextAlign.Center
            )
            Text(
                "Copyright © 2026 Epitar",
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.outlineVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(36.dp))
        }
    }
}


@Composable
private fun OfflineCapsule(icon: ImageVector, label: String) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                icon,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AboutEntry(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.width(10.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun AboutLink(label: String, value: String, url: String, icon: ImageVector) {
    val context = LocalContext.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable {
                runCatching {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                }
            }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.width(10.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(76.dp)
        )
        Text(
            value,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f)
        )
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp)
        )
    }
}

/** ????????????????????? */
private fun splitAliases(raw: String): List<String> =
    raw.split(',', '，', '、', ';', '；').map { it.trim() }.filter { it.isNotEmpty() }.distinct()

@Composable
private fun SyllableEditorDialog(
    name: String,
    initial: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    // 槽位按「最小单元」生成：汉字逐字一框，英文整词一框，绝不混排。
    val units = remember(name) { AliasUnits.units(name) }
    val preset = remember(name, initial) {
        val tokens = Polyphone.fromRaw(initial)
        val suggested = Polyphone.fromRaw(Pinyin.suggestSyllables(name))
        if (tokens.size == units.size) tokens
        else units.mapIndexed { index, _ ->
            tokens.getOrNull(index).orEmpty().ifBlank { suggested.getOrNull(index).orEmpty() }
        }
    }
    val values = remember(name, initial) {
        mutableStateListOf<String>().apply {
            for (i in units.indices) add(preset.getOrElse(i) { "" })
        }
    }
    val spaced = values.filter { it.isNotBlank() }.joinToString(" ")
    val valid = units.isEmpty() ||
        (values.size == units.size && values.all { it.isNotBlank() && it.all(Char::isLetter) })
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("逐字修改拼音") },
        text = {
            Column {
                Text("汉字逐字、英文整词填写音节，保存后用于全拼与首字母检索。", style = MaterialTheme.typography.labelSmall)
                Spacer(Modifier.height(8.dp))
                units.forEachIndexed { index, unit ->
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Text(unit, modifier = Modifier.width(56.dp))
                        androidx.compose.material3.OutlinedTextField(
                            value = values[index],
                            onValueChange = { input ->
                                val clean = input.lowercase().filter { it in 'a'..'z' }
                                values[index] = clean
                            },
                            singleLine = true,
                            label = { Text("音节") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                }
            }
        },
        confirmButton = {
            TextButton(enabled = valid, onClick = { onConfirm(spaced); onDismiss() }) { Text("保存") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}

@Composable
private fun TagEditorDialog(
    name: String,
    initialPinyin: String,
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit
) {
    var text by remember(name) { mutableStateOf(name) }
    // 与别名编辑器一致：汉字逐字、英文整词，避免把整串塞进一个音节框。
    val units = remember(text) { AliasUnits.units(text) }
    val values = remember(text, initialPinyin) {
        mutableStateListOf<String>().apply {
            val tokens = Polyphone.fromRaw(initialPinyin)
            val preset = if (tokens.size == units.size) tokens else Polyphone.fromRaw(Pinyin.suggestSyllables(text))
            for (i in units.indices) add(preset.getOrElse(i) { "" })
        }
    }
    val spaced = values.filter { it.isNotBlank() }.joinToString(" ")
    val valid = text.isNotBlank() && units.isNotEmpty() &&
        (values.size == units.size && values.all { it.isNotBlank() && it.all(Char::isLetter) })
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("编辑「" + name + "」") },
        text = {
            Column {
                androidx.compose.material3.OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("名称") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Text("逐字拼音", style = MaterialTheme.typography.labelSmall)
                Spacer(Modifier.height(4.dp))
                units.forEachIndexed { index, unit ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(unit, modifier = Modifier.width(56.dp))
                        if (unit.all { AliasUnits.isHan(it) }) {
                            androidx.compose.material3.OutlinedTextField(
                                value = values[index],
                                onValueChange = { input ->
                                    val clean = input.lowercase().filter { it in 'a'..'z' }
                                    values[index] = clean
                                },
                                singleLine = true,
                                label = { Text("音节") },
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            androidx.compose.material3.OutlinedTextField(
                                value = values[index],
                                onValueChange = { },
                                readOnly = true,
                                singleLine = true,
                                label = { Text("英文按整词") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                }
            }
        },
        confirmButton = {
            TextButton(enabled = valid, onClick = { onConfirm(text.trim(), spaced) }) { Text("保存") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}

@Composable
private fun AddCatalogEntryDialog(
    kind: String,
    tabLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (name: String, form: String, spec: String, amount: String, category: String, meridian: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var form by remember { mutableStateOf("") }
    var spec by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }
    var meridian by remember { mutableStateOf("") }
    val isMed = kind == "western" || kind == "patent"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("新增" + tabLabel) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("名称") },
                    singleLine = true
                )
                if (kind == "herb") {
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text("功效分类（可选）") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = amount,
                        onValueChange = { amount = it },
                        label = { Text("默认剂量（可选）") },
                        singleLine = true
                    )
                }
                if (isMed) {
                    OutlinedTextField(
                        value = form,
                        onValueChange = { form = it },
                        label = { Text("剂型（可选）") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = spec,
                        onValueChange = { spec = it },
                        label = { Text("规格（可选）") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = amount,
                        onValueChange = { amount = it },
                        label = { Text("数量（可选）") },
                        singleLine = true
                    )
                }
                if (kind == "acupoint") {
                    OutlinedTextField(
                        value = meridian,
                        onValueChange = { meridian = it },
                        label = { Text("经络（可选）") },
                        singleLine = true
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(name.trim(), form.trim(), spec.trim(), amount.trim(), category.trim(), meridian.trim()) },
                enabled = name.isNotBlank()
            ) { Text("添加") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}

private data class CatalogRowUi(
    val name: String,
    val alias: String,
    val pinyin: String,
    val category: String,
    val builtin: Boolean,
    val hidden: Boolean,
    val key: String,
    val onEdit: () -> Unit,
    val onToggle: () -> Unit,
    val onDelete: () -> Unit,
    val onRestore: () -> Unit
)
