package com.lingslip.app.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "settings")

/** 病历编辑工具栏默认顺序（用逗号分隔的稳定 id 保存）。 */
const val DEFAULT_TOOL_ORDER =
    "paragraph,h1,h2,bullet,ordered,quote,divider,bold,italic,underline,strike,todo,table,image,video,camera,herb,acupoint,western,patent"

data class AppSettings(
    val themeFamily: String = "QINGLING",
    val themePreset: String = "qingling",
    val darkMode: Int = 0, // 0 跟随系统, 1 浅色, 2 深色
    /** 旧字段，保留用于兼容旧备份；新版本分别写入 uiFontFile / editorFontFile。 */
    val fontFile: String? = null,
    val uiFontFile: String? = null,
    val editorFontFile: String? = null,
    /** 界面字号缩放，1.0 为默认。 */
    val uiFontScale: Float = 1.0f,
    /** 病历编辑器字号缩放，1.0 为默认。 */
    val editorFontScale: Float = 1.0f,
    val lastTeacherId: Long = 0L,
    val lastPatientId: Long = 0L,
    /** 用户通过 SAF 选择的病历目录；为空表示使用应用私有目录。 */
    val storageTreeUri: String? = null,
    /** 就诊时间展示格式，见 VisitTimes.patterns。 */
    val timeFormat: String = "yyyy-MM-dd HH:mm",
    val toolOrder: String = DEFAULT_TOOL_ORDER,
    val disabledTools: String = "",
    /** 回收站保留天数。 */
    val trashDays: Int = 30
)

class SettingsStore(private val context: Context) {
    private object Keys {
        val themeFamily = stringPreferencesKey("theme_family")
        val themePreset = stringPreferencesKey("theme_preset")
        val darkMode = intPreferencesKey("dark_mode")
        val fontFile = stringPreferencesKey("font_file")
        val uiFontFile = stringPreferencesKey("ui_font_file")
        val editorFontFile = stringPreferencesKey("editor_font_file")
        /** 是否显式设置过分组字体；未设置时回退到旧版单一 font_file，但清除后不会复活。 */
        val uiFontSet = booleanPreferencesKey("ui_font_set")
        val editorFontSet = booleanPreferencesKey("editor_font_set")
        val uiFontScale = floatPreferencesKey("ui_font_scale")
        val editorFontScale = floatPreferencesKey("editor_font_scale")
        val lastTeacher = stringPreferencesKey("last_teacher")
        val lastPatient = stringPreferencesKey("last_patient")
        val storageTreeUri = stringPreferencesKey("storage_tree_uri")
        val timeFormat = stringPreferencesKey("time_format")
        val toolOrder = stringPreferencesKey("tool_order")
    val disabledTools = stringPreferencesKey("disabled_tools")
        val trashDays = intPreferencesKey("trash_days")
    }

    val settings: Flow<AppSettings> = context.dataStore.data.map { p ->
        AppSettings(
            themeFamily = p[Keys.themeFamily] ?: "QINGLING",
            themePreset = p[Keys.themePreset] ?: "qingling",
            darkMode = p[Keys.darkMode] ?: 0,
            fontFile = p[Keys.fontFile],
            uiFontFile = if (p[Keys.uiFontSet] == true) p[Keys.uiFontFile] else p[Keys.fontFile],
            editorFontFile = if (p[Keys.editorFontSet] == true) p[Keys.editorFontFile] else p[Keys.fontFile],
            uiFontScale = p[Keys.uiFontScale] ?: 1.0f,
            editorFontScale = p[Keys.editorFontScale] ?: 1.0f,
            lastTeacherId = p[Keys.lastTeacher]?.toLongOrNull() ?: 0L,
            lastPatientId = p[Keys.lastPatient]?.toLongOrNull() ?: 0L,
            storageTreeUri = p[Keys.storageTreeUri],
            timeFormat = p[Keys.timeFormat] ?: "yyyy-MM-dd HH:mm",
            toolOrder = p[Keys.toolOrder] ?: DEFAULT_TOOL_ORDER,
        disabledTools = p[Keys.disabledTools] ?: "",
            trashDays = (p[Keys.trashDays] ?: 30).coerceIn(1, 3650)
        )
    }

    suspend fun setThemeFamily(family: String) = context.dataStore.edit { it[Keys.themeFamily] = family }
    suspend fun setThemePreset(preset: String) = context.dataStore.edit { it[Keys.themePreset] = preset }
    suspend fun setDarkMode(mode: Int) = context.dataStore.edit { it[Keys.darkMode] = mode }

    suspend fun setUiFontFile(name: String?) = context.dataStore.edit { p ->
        p[Keys.uiFontSet] = true
        if (name == null) p.remove(Keys.uiFontFile) else p[Keys.uiFontFile] = name
    }

    suspend fun setEditorFontFile(name: String?) = context.dataStore.edit { p ->
        p[Keys.editorFontSet] = true
        if (name == null) p.remove(Keys.editorFontFile) else p[Keys.editorFontFile] = name
    }

    /** 兼容旧备份的单一字体字段：同时应用到界面与编辑器。 */
    suspend fun setFontFile(name: String?) {
        setUiFontFile(name)
        setEditorFontFile(name)
    }

    suspend fun setUiFontScale(scale: Float) =
        context.dataStore.edit { it[Keys.uiFontScale] = scale.coerceIn(0.8f, 1.5f) }

    suspend fun setEditorFontScale(scale: Float) =
        context.dataStore.edit { it[Keys.editorFontScale] = scale.coerceIn(0.8f, 1.6f) }

    suspend fun rememberTeacher(id: Long) = context.dataStore.edit { it[Keys.lastTeacher] = id.toString() }
    suspend fun rememberPatient(id: Long) = context.dataStore.edit { it[Keys.lastPatient] = id.toString() }

    suspend fun setStorageTreeUri(uri: String?) = context.dataStore.edit { p ->
        if (uri == null) p.remove(Keys.storageTreeUri) else p[Keys.storageTreeUri] = uri
    }

    suspend fun setTimeFormat(pattern: String) = context.dataStore.edit { it[Keys.timeFormat] = pattern }

    suspend fun setToolOrder(order: String) = context.dataStore.edit { it[Keys.toolOrder] = order }

    suspend fun setDisabledTools(disabled: String) =
        context.dataStore.edit { it[Keys.disabledTools] = disabled }

    suspend fun setTrashDays(days: Int) = context.dataStore.edit { it[Keys.trashDays] = days.coerceIn(1, 3650) }
}
