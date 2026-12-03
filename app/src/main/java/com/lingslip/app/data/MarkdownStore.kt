package com.lingslip.app.data

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 与 Android 无关的 Markdown 命名 / 文件头生成逻辑，便于单元测试。
 *
 * 文件名固定为 `yyyyMMdd_HHmm_标题.md`；老师、患者目录名与标题都会做非法字符清洗，
 * 保证在 SAF 提供的文档提供器（含 Windows 风格文件名限制）上也能创建。
 */
object MarkdownDocs {

    private val illegal = Regex("[\\\\/:*?\"<>|\\u0000-\\u001F]")
    private val spaces = Regex("\\s+")

    /** 文件名安全化：去掉路径分隔符、非法字符与控制字符。 */
    fun safeSegment(raw: String): String {
        val cleaned = raw
            .replace(illegal, "_")
            .replace(spaces, " ")
            .trim()
            .trim('.', ' ')
        return cleaned.ifBlank { "未命名" }
    }

    fun fileName(record: RecordEntity): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.CHINA).format(Date(record.visitTime))
        val title = safeSegment(record.title.ifBlank { "病历" }).take(40)
        return "${stamp}_$title.md"
    }

    fun dedupeName(base: String, id: Long): String {
        val stem = base.removeSuffix(".md")
        return "${stem}_$id.md"
    }

    /** 生成 YAML Front Matter + 正文，脱离数据库也能读懂单篇病历。 */
    fun document(
        record: RecordEntity,
        teacherName: String,
        patientName: String,
        tags: List<String>
    ): String {
        val stamp = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.CHINA)
        val meta = buildString {
            append("---\n")
            append("app: 青苓笺\n")
            append("teacher: ").append(yaml(teacherName)).append('\n')
            append("patient: ").append(yaml(patientName)).append('\n')
            append("visit: ").append(yaml(VisitTimes.format(record.visitTime, "yyyy-MM-dd HH:mm"))).append('\n')
            append("visitEpoch: ").append(record.visitTime).append('\n')
            append("title: ").append(yaml(record.title)).append('\n')
            append("tags: [").append(tags.joinToString(", ") { yaml(it) }).append("]\n")
            append("created: ").append(stamp.format(Date(record.createdAt))).append('\n')
            append("updated: ").append(stamp.format(Date(record.updatedAt))).append('\n')
            append("---\n\n")
        }
        return meta + record.content.trimEnd() + "\n"
    }

    /** YAML 标量的最小安全转义。 */
    private fun yaml(value: String): String {
        val needsQuote = value.isEmpty() ||
            value.any { it in ":#[]{}\"'`,&*!|>%@`\n\r\t" } ||
            value != value.trim() ||
            value.toDoubleOrNull() != null ||
            value == "true" || value == "false" || value == "null"
        if (!needsQuote) return value
        val escaped = value.replace("\\", "\\\\").replace("\"", "\\\"")
            .replace("\n", "\\n").replace("\r", "")
        return "\"$escaped\""
    }
}

/**
 * 把病历同步为「老师/患者/时间_标题.md」。
 *
 * - 未选择自定义目录时写入应用私有目录 files/records；
 * - 选择 SAF 目录后写入该目录，并通过持久化 URI 权限长期访问；
 * - 数据库仍是唯一索引，mdPath 记录最近一次写入的相对路径；
 * - 写入失败只影响文件副本，数据库保存不受影响，可在设置中重新同步。
 */
class MarkdownStore(private val context: Context) {

    companion object {
        const val TRASH_DIR = "回收站"
    }

    private val privateRoot: File
        get() = File(context.filesDir, "records").apply { mkdirs() }

    suspend fun write(
        record: RecordEntity,
        teacherName: String,
        patientName: String,
        tags: List<String>,
        treeUri: String?
    ): String? = withContext(Dispatchers.IO) {
        val body = MarkdownDocs.document(record, teacherName, patientName, tags)
        val safeTeacher = MarkdownDocs.safeSegment(teacherName)
        val safePatient = MarkdownDocs.safeSegment(patientName)
        val baseName = MarkdownDocs.fileName(record)
        if (treeUri.isNullOrBlank()) {
            writePrivate(safeTeacher, safePatient, baseName, record, body)
        } else {
            writeTree(Uri.parse(treeUri), safeTeacher, safePatient, baseName, record, body)
        }
    }

    /** 删除上一版本留下的旧文件（改名、改时间后路径变化时调用）。 */
    suspend fun deleteRelative(relative: String?, treeUri: String?) = withContext(Dispatchers.IO) {
        if (relative.isNullOrBlank()) return@withContext
        val parts = relative.split('/')
        if (parts.size < 3) return@withContext
        if (treeUri.isNullOrBlank()) {
            File(privateRoot, relative).delete()
        } else {
            val tree = DocumentFile.fromTreeUri(context, Uri.parse(treeUri)) ?: return@withContext
            val dir = tree.findFile(parts[0])?.findFile(parts[1]) ?: return@withContext
            dir.findFile(parts[2])?.delete()
        }
    }

    /**
     * 软删除：把病历 .md 移入存储目录下的「回收站」，保留原始相对路径结构，
     * 恢复时可按同一路径移回。数据库中的 mdPath 不变。
     */
    suspend fun moveToTrash(relative: String?, treeUri: String?): Boolean = withContext(Dispatchers.IO) {
        if (relative.isNullOrBlank()) return@withContext false
        val parts = relative.split('/').filter { it.isNotBlank() }
        if (parts.size < 3) return@withContext false
        if (treeUri.isNullOrBlank()) {
            val source = File(privateRoot, relative)
            if (!source.exists()) return@withContext false
            val target = File(File(privateRoot, TRASH_DIR), relative)
            target.parentFile?.mkdirs()
            source.renameTo(target)
        } else {
            val tree = DocumentFile.fromTreeUri(context, Uri.parse(treeUri)) ?: return@withContext false
            var dir = tree
            for (name in parts.dropLast(1)) {
                dir = dir.findFile(name)?.takeIf { it.isDirectory } ?: return@withContext false
            }
            val file = dir.findFile(parts.last()) ?: return@withContext false
            var trashDir = findOrCreate(tree, TRASH_DIR) ?: return@withContext false
            for (name in parts.dropLast(1)) {
                trashDir = findOrCreate(trashDir, name) ?: return@withContext false
            }
            val moved = trashDir.findFile(parts.last())
                ?: trashDir.createFile("text/markdown", parts.last())
                ?: return@withContext false
            val bytes = context.contentResolver.openInputStream(file.uri)?.use { it.readBytes() }
                ?: return@withContext false
            context.contentResolver.openOutputStream(moved.uri, "wt")?.use { it.write(bytes) }
            file.delete()
        }
    }

    /** 从回收站恢复 .md 到原路径。 */
    suspend fun restoreFromTrash(relative: String?, treeUri: String?): Boolean = withContext(Dispatchers.IO) {
        if (relative.isNullOrBlank()) return@withContext false
        val parts = relative.split('/').filter { it.isNotBlank() }
        if (parts.size < 3) return@withContext false
        if (treeUri.isNullOrBlank()) {
            val source = File(File(privateRoot, TRASH_DIR), relative)
            if (!source.exists()) return@withContext false
            val target = File(privateRoot, relative)
            target.parentFile?.mkdirs()
            source.renameTo(target)
        } else {
            val tree = DocumentFile.fromTreeUri(context, Uri.parse(treeUri)) ?: return@withContext false
            var trashDir = tree.findFile(TRASH_DIR)?.takeIf { it.isDirectory } ?: return@withContext false
            for (name in parts.dropLast(1)) {
                trashDir = trashDir.findFile(name)?.takeIf { it.isDirectory } ?: return@withContext false
            }
            val file = trashDir.findFile(parts.last()) ?: return@withContext false
            var dir = tree
            for (name in parts.dropLast(1)) {
                dir = findOrCreate(dir, name) ?: return@withContext false
            }
            val target = dir.findFile(parts.last())
                ?: dir.createFile("text/markdown", parts.last())
                ?: return@withContext false
            val bytes = context.contentResolver.openInputStream(file.uri)?.use { it.readBytes() }
                ?: return@withContext false
            context.contentResolver.openOutputStream(target.uri, "wt")?.use { it.write(bytes) }
            file.delete()
        }
    }

    /** 彻底删除回收站中的 .md。 */
    suspend fun deleteInTrash(relative: String?, treeUri: String?): Boolean = withContext(Dispatchers.IO) {
        if (relative.isNullOrBlank()) return@withContext false
        val parts = relative.split('/').filter { it.isNotBlank() }
        if (parts.size < 3) return@withContext false
        if (treeUri.isNullOrBlank()) {
            File(File(privateRoot, TRASH_DIR), relative).delete()
        } else {
            val tree = DocumentFile.fromTreeUri(context, Uri.parse(treeUri)) ?: return@withContext false
            var dir = tree.findFile(TRASH_DIR) ?: return@withContext false
            for (name in parts.dropLast(1)) {
                dir = dir.findFile(name) ?: return@withContext false
            }
            dir.findFile(parts.last())?.delete() ?: false
        }
    }

    /** 供“同步全部病历”使用，返回成功写入数量。 */
    suspend fun writeAll(
        rows: List<RecordDetail>,
        tagsOf: suspend (Long) -> List<String>,
        treeUri: String?
    ): Int {
        var ok = 0
        for (row in rows) {
            val path = write(
                row.record,
                row.teacherName,
                row.patientName,
                tagsOf(row.record.id),
                treeUri
            )
            if (path != null) ok++
        }
        return ok
    }

    private fun writePrivate(
        teacher: String,
        patient: String,
        baseName: String,
        record: RecordEntity,
        body: String
    ): String {
        val dir = File(File(privateRoot, teacher), patient).apply { mkdirs() }
        var name = baseName
        var file = File(dir, name)
        if (file.exists() && record.mdPath != "$teacher/$patient/$name") {
            name = MarkdownDocs.dedupeName(baseName, record.id)
            file = File(dir, name)
        }
        file.writeText(body, Charsets.UTF_8)
        return "$teacher/$patient/$name"
    }

    private fun writeTree(
        uri: Uri,
        teacher: String,
        patient: String,
        baseName: String,
        record: RecordEntity,
        body: String
    ): String? {
        val tree = DocumentFile.fromTreeUri(context, uri) ?: return null
        if (!tree.canWrite()) return null
        val teacherDir = findOrCreate(tree, teacher) ?: return null
        val patientDir = findOrCreate(teacherDir, patient) ?: return null
        var name = baseName
        var existing = patientDir.findFile(name)
        val relative = "$teacher/$patient/$name"
        if (existing != null && record.mdPath != relative) {
            name = MarkdownDocs.dedupeName(baseName, record.id)
            existing = patientDir.findFile(name)
        }
        val file = existing ?: patientDir.createFile("text/markdown", name) ?: return null
        context.contentResolver.openOutputStream(file.uri, "wt")?.use { out ->
            out.write(body.toByteArray(Charsets.UTF_8))
        } ?: return null
        return "$teacher/$patient/$name"
    }

    private fun findOrCreate(parent: DocumentFile, name: String): DocumentFile? {
        parent.findFile(name)?.let { if (it.isDirectory) return it }
        return parent.createDirectory(name)
    }
}
