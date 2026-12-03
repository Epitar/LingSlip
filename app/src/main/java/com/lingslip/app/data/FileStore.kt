package com.lingslip.app.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

/**
 * 私有目录文件管理：附件（图片/视频）与导入字体。
 * 所有文件都保存在应用私有目录内，随备份一起导出。
 */
class FileStore(context: Context) {
    private val appContext = context.applicationContext
    val attachmentsDir: File = File(appContext.filesDir, "attachments").apply { mkdirs() }
    val fontsDir: File = File(appContext.filesDir, "fonts").apply { mkdirs() }

    fun attachmentFile(name: String): File = File(attachmentsDir, name)

    fun fontFile(name: String): File = File(fontsDir, name)

    fun listFonts(): List<File> =
        fontsDir.listFiles { f -> f.isFile && f.name.lowercase().let { it.endsWith(".ttf") || it.endsWith(".otf") } }
            ?.sortedBy { it.name.lowercase() } ?: emptyList()

    suspend fun importAttachment(uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val mime = appContext.contentResolver.getType(uri)
            val displayName = queryDisplayName(uri)
            val ext = extensionOf(mime, displayName)
            val name = "att_" + System.currentTimeMillis() + "_" + UUID.randomUUID().toString().take(6) + "." + ext
            val target = File(attachmentsDir, name)
            appContext.contentResolver.openInputStream(uri)?.use { input ->
                target.outputStream().use { output -> input.copyTo(output) }
            } ?: return@runCatching null
            name
        }.getOrNull()
    }

    suspend fun importFont(uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val displayName = queryDisplayName(uri) ?: "font.ttf"
            val ext = if (displayName.lowercase().endsWith(".otf")) "otf" else "ttf"
            val base = displayName.substringBeforeLast('.').ifBlank { "font" }
                .replace(Regex("[^A-Za-z0-9_\\-\\u4e00-\\u9fa5]"), "_").take(24)
            val name = "${base}_${System.currentTimeMillis().toString().takeLast(6)}.$ext"
            val target = File(fontsDir, name)
            appContext.contentResolver.openInputStream(uri)?.use { input ->
                target.outputStream().use { output -> input.copyTo(output) }
            } ?: return@runCatching null
            name
        }.getOrNull()
    }

    /** 复制附件为新的私有文件，返回新文件名；源文件不存在时返回 null。 */
    fun duplicateAttachment(name: String): String? = runCatching {
        val src = File(attachmentsDir, name)
        if (!src.isFile) return@runCatching null
        val ext = src.extension.ifBlank { "bin" }
        val target = File(attachmentsDir, "att_" + System.currentTimeMillis() + "_" + (100..999).random() + "." + ext)
        src.copyTo(target, overwrite = false)
        target.name
    }.getOrNull()

    fun deleteAttachment(name: String) {
        runCatching { attachmentFile(name).delete() }
    }

    // ---------- 附件回收站 ----------
    private val attachmentTrashDir: File
        get() = File(appContext.filesDir, "回收站/attachments").apply { mkdirs() }

    fun trashAttachment(name: String): Boolean = runCatching {
        val source = attachmentFile(name)
        if (!source.exists()) return@runCatching false
        source.renameTo(File(attachmentTrashDir, name))
    }.getOrDefault(false)

    fun restoreAttachment(name: String): Boolean = runCatching {
        val source = File(attachmentTrashDir, name)
        if (!source.exists()) return@runCatching false
        source.renameTo(attachmentFile(name))
    }.getOrDefault(false)

    fun deleteTrashedAttachment(name: String) {
        runCatching { File(attachmentTrashDir, name).delete() }
    }

    /** 附件是否仍在私有附件目录或回收站中（用于判断是否需要在批量删除时移动文件）。 */
    fun attachmentExists(name: String): Boolean =
        attachmentFile(name).exists() || File(attachmentTrashDir, name).exists()

    fun deleteFont(name: String) {
        runCatching { fontFile(name).delete() }
    }

    private fun queryDisplayName(uri: Uri): String? = runCatching {
        appContext.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
        }
    }.getOrNull()

    private fun extensionOf(mime: String?, displayName: String?): String {
        val fromName = displayName?.substringAfterLast('.', "")?.lowercase()
        if (!fromName.isNullOrBlank() && fromName.length in 2..5) return fromName
        return when {
            mime == null -> "bin"
            mime.startsWith("image/jpeg") -> "jpg"
            mime.startsWith("image/png") -> "png"
            mime.startsWith("image/webp") -> "webp"
            mime.startsWith("image/gif") -> "gif"
            mime.startsWith("video/mp4") -> "mp4"
            mime.startsWith("video") -> "mp4"
            mime.startsWith("audio") -> "m4a"
            else -> "bin"
        }
    }
}
