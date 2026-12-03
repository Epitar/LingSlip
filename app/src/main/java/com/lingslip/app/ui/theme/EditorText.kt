package com.lingslip.app.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.isSpecified
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lingslip.app.LingSlipApp
import com.lingslip.app.data.AppSettings

/**
 * 病历编辑器（正文、Markdown 预览、处方表格）的独立字体与字号。
 *
 * 与界面字体分开配置：界面字体走 MaterialTheme.typography，
 * 编辑器通过这两个 CompositionLocal 覆盖，互不影响。
 */
val LocalEditorFontFamily = staticCompositionLocalOf<FontFamily?> { null }
val LocalEditorScale = staticCompositionLocalOf { 1f }

@Composable
fun editorTextStyle(style: TextStyle): TextStyle {
    val family = LocalEditorFontFamily.current
    val scale = LocalEditorScale.current
    val safe = scale.coerceIn(0.7f, 1.8f)
    return style.copy(
        fontFamily = family ?: style.fontFamily,
        fontSize = if (style.fontSize.isSpecified) style.fontSize * safe else style.fontSize,
        lineHeight = if (style.lineHeight.isSpecified) style.lineHeight * safe else style.lineHeight
    )
}

/** 为编辑器区域提供用户选择的编辑器字体与字号。 */
@Composable
fun EditorFontScope(app: LingSlipApp, content: @Composable () -> Unit) {
    val settings by app.settings.settings.collectAsStateWithLifecycle(initialValue = AppSettings())
    val family = remember(settings.editorFontFile) {
        val name = settings.editorFontFile
        val file = if (name.isNullOrBlank()) null else app.files.fontFile(name).takeIf { it.exists() }
        fontFamilyOf(file)
    }
    CompositionLocalProvider(
        LocalEditorFontFamily provides family,
        LocalEditorScale provides settings.editorFontScale,
        content = content
    )
}
