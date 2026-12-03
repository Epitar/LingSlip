package com.lingslip.app.data

import android.net.Uri
import androidx.core.content.FileProvider
import com.lingslip.app.LingSlipApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

/**
 * 局部分享包：只包含医疗数据（医生/患者/病历/标签）与附件，
 * 不含设置、字体与数据库文件，避免把设备配置带给他人。
 */
class ShareManager(private val app: LingSlipApp) {

    data class SharePreview(
        val fileName: String,
        val createdAt: Long,
        val doctors: Int,
        val patients: Int,
        val records: Int,
        val files: Int,
        val inboxId: Long = 0
    )

    private val inboxDir = File(app.filesDir, "inbox").apply { mkdirs() }

    /** 导出所选病历为分享包，返回写入的字节数。 */
    suspend fun export(recordIds: List<Long>, uri: Uri): Result<Long> = withContext(Dispatchers.IO) {
        runCatching {
            val records = recordIds.mapNotNull { app.repository.records.byId(it) }
            if (records.isEmpty()) error("没有可分享的病历")
            val teacherIds = records.map { it.teacherId }.distinct()
            val patientIds = records.map { it.patientId }.distinct()
            val teachers = teacherIds.mapNotNull { app.repository.teachers.byId(it) }
            val patients = patientIds.mapNotNull { app.repository.patients.byId(it) }
            val tags = records.flatMap { app.repository.recordTags(it.id).map { t -> t.name } }.distinct()

            val root = JSONObject()
            root.put("format", "lingslip-share")
            root.put("version", 1)
            root.put("createdAt", System.currentTimeMillis())
            root.put("app", "青苓笺")
            root.put("doctors", JSONArray().apply {
                teachers.forEach { t ->
                    put(JSONObject().apply {
                        put("name", t.name); put("note", t.note); put("clinic", t.clinic)
                        put("schedule", t.schedule); put("department", t.department)
                        put("title", t.title);
                    })
                }
            })
            root.put("patients", JSONArray().apply {
                patients.forEach { p ->
                    put(JSONObject().apply {
                        put("name", p.name); put("gender", p.gender); put("age", p.age)
                        put("note", p.note); put("doctor", teachers.firstOrNull { it.id == p.teacherId }?.name ?: "")
                    })
                }
            })
            root.put("tags", JSONArray(tags))
            root.put("records", JSONArray().apply {
                records.forEach { r ->
                    put(JSONObject().apply {
                        put("title", r.title)
                        put("content", r.content)
                        put("visitTime", r.visitTime)
                        put("doctor", teachers.firstOrNull { it.id == r.teacherId }?.name ?: "")
                        put("patient", patients.firstOrNull { it.id == r.patientId }?.name ?: "")
                        put("tags", JSONArray(app.repository.recordTags(r.id).map { t -> t.name }))
                    })
                }
            })

            val temp = File(app.cacheDir, "share").apply { mkdirs(); listFiles()?.forEach { it.delete() } }
            val zip = File(temp, "青苓笺分享-" + System.currentTimeMillis() + ".zip")
            var copied = 0
            ZipOutputStream(zip.outputStream().buffered()).use { out ->
                out.putNextEntry(ZipEntry("data.json"))
                out.write(root.toString().toByteArray(Charsets.UTF_8))
                out.closeEntry()
                val files = records.flatMap { r ->
                    Regex("attachments/([A-Za-z0-9_.%-]+)").findAll(r.content).map { it.groupValues[1] }.toList()
                }.distinct()
                files.forEach { name ->
                    val f = app.files.attachmentFile(name)
                    if (f.isFile) {
                        out.putNextEntry(ZipEntry("attachments/$name"))
                        f.inputStream().use { it.copyTo(out) }
                        out.closeEntry()
                        copied++
                    }
                }
            }
            app.contentResolver.openOutputStream(uri)?.use { os ->
                zip.inputStream().use { it.copyTo(os) }
            } ?: error("无法写入所选位置")
            zip.delete()
            (zip.length() + copied).toLong().coerceAtLeast(1L)
        }
    }

    /** 生成分享包到缓存目录，供系统分享面板使用。 */
    suspend fun exportToCache(recordIds: List<Long>): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val records = recordIds.mapNotNull { app.repository.records.byId(it) }
            if (records.isEmpty()) error("没有可分享的病历")
            val teacherIds = records.map { it.teacherId }.distinct()
            val patientIds = records.map { it.patientId }.distinct()
            val teachers = teacherIds.mapNotNull { app.repository.teachers.byId(it) }
            val patients = patientIds.mapNotNull { app.repository.patients.byId(it) }
            val root = JSONObject()
            root.put("format", "lingslip-share")
            root.put("version", 1)
            root.put("createdAt", System.currentTimeMillis())
            root.put("app", "青苓笺")
            root.put("doctors", JSONArray().apply {
                teachers.forEach { t -> put(JSONObject().apply { put("name", t.name); put("department", t.department) }) }
            })
            root.put("patients", JSONArray().apply {
                patients.forEach { p2 ->
                    put(JSONObject().apply {
                        put("name", p2.name); put("gender", p2.gender); put("age", p2.age)
                        put("doctor", teachers.firstOrNull { it.id == p2.teacherId }?.name ?: "")
                    })
                }
            })
            root.put("records", JSONArray().apply {
                records.forEach { r ->
                    put(JSONObject().apply {
                        put("title", r.title); put("content", r.content); put("visitTime", r.visitTime)
                        put("doctor", teachers.firstOrNull { it.id == r.teacherId }?.name ?: "")
                        put("patient", patients.firstOrNull { it.id == r.patientId }?.name ?: "")
                        put("tags", JSONArray(app.repository.recordTags(r.id).map { it.name }))
                    })
                }
            })
            val temp = File(app.cacheDir, "share").apply { mkdirs() }
            temp.listFiles()?.forEach { it.delete() }
            val zip = File(temp, "青苓笺分享-" + System.currentTimeMillis() + ".zip")
            ZipOutputStream(zip.outputStream().buffered()).use { out ->
                out.putNextEntry(ZipEntry("data.json"))
                out.write(root.toString().toByteArray(Charsets.UTF_8))
                out.closeEntry()
                records.flatMap { r ->
                    Regex("attachments/([A-Za-z0-9_.%-]+)").findAll(r.content).map { it.groupValues[1] }.toList()
                }.distinct().forEach { name ->
                    val f = app.files.attachmentFile(name)
                    if (f.isFile) {
                        out.putNextEntry(ZipEntry("attachments/$name"))
                        f.inputStream().use { it.copyTo(out) }
                        out.closeEntry()
                    }
                }
            }
            zip
        }
    }

    /** 把分享包接收入收件箱，不写入主数据。 */
    suspend fun receive(uri: Uri): Result<SharePreview> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = app.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: error("无法读取分享包")
            val temp = File(app.cacheDir, "inbox_tmp.zip")
            temp.writeBytes(raw)
            val preview = inspect(temp)
            val id = app.repository.inbox.insert(
                InboxItemEntity(
                    fileName = temp.name,
                    displayName = preview.fileName,
                    packagePath = "",
                    counts = JSONObject().apply {
                        put("doctors", preview.doctors); put("patients", preview.patients)
                        put("records", preview.records); put("files", preview.files)
                    }.toString(),
                    createdAt = System.currentTimeMillis()
                )
            )
            val dest = File(inboxDir, "inbox_$id.zip")
            temp.copyTo(dest, overwrite = true)
            temp.delete()
            app.repository.inbox.markPath(id, dest.absolutePath)
            preview.copy(inboxId = id)
        }
    }

    /** 解析分享包（zip 或未压缩 data.json）。 */
    fun inspect(file: File): SharePreview {
        val text = readData(file)
        val root = JSONObject(text)
        val fmt = root.optString("format")
        require(fmt == "lingslip-share") { "不是青苓笺分享包" }
        val doctors = root.optJSONArray("doctors")?.length() ?: 0
        val patients = root.optJSONArray("patients")?.length() ?: 0
        val records = root.optJSONArray("records")?.length() ?: 0
        val files = if (file.name.endsWith(".zip")) {
            ZipFile(file).use { z -> z.entries().asSequence().count { it.name.startsWith("attachments/") } }
        } else 0
        return SharePreview(
            fileName = file.name,
            createdAt = root.optLong("createdAt"),
            doctors = doctors,
            patients = patients,
            records = records,
            files = files
        )
    }

    private fun readData(file: File): String {
        if (file.name.endsWith(".json")) return file.readText(Charsets.UTF_8)
        ZipFile(file).use { z ->
            val entry = z.getEntry("data.json") ?: error("分享包缺少 data.json")
            return z.getInputStream(entry).use { it.readBytes().toString(Charsets.UTF_8) }
        }
    }

    /** 把收件箱条目导入主数据，返回导入的病历数。 */
    suspend fun moveIn(inboxId: Long): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val item = app.repository.inbox.byId(inboxId) ?: error("收件箱条目不存在")
            val zipFile = File(item.packagePath)
            require(zipFile.isFile) { "分享包文件已丢失" }
            val data = readData(zipFile)
            val root = JSONObject(data)
            val records = root.optJSONArray("records") ?: JSONArray()
            var count = 0
            val attMap = extractAttachments(zipFile)
            for (i in 0 until records.length()) {
                val r = records.getJSONObject(i)
                val doctorName = r.optString("doctor").ifBlank { "分享导入" }
                val patientName = r.optString("patient").ifBlank { "分享患者" }
                val teacherId = findOrCreateTeacher(doctorName)
                val patientId = findOrCreatePatient(teacherId, patientName)
                var content = r.optString("content")
                attMap.forEach { (old, new) -> content = content.replace("attachments/$old", "attachments/$new") }
                val tags = r.optJSONArray("tags")?.let { arr ->
                    (0 until arr.length()).map { arr.optString(it) }.filter { it.isNotBlank() }
                } ?: emptyList()
                app.repository.saveRecord(
                    id = null,
                    teacherId = teacherId,
                    patientId = patientId,
                    visitTime = r.optLong("visitTime", System.currentTimeMillis()),
                    title = r.optString("title"),
                    content = content,
                    tagNames = tags,
                    storageTreeUri = app.repository.storageTreeUri
                )
                count++
            }
            zipFile.delete()
            app.repository.inbox.delete(inboxId)
            count
        }
    }

    suspend fun deleteForever(inboxId: Long): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val item = app.repository.inbox.byId(inboxId) ?: return@runCatching
            File(item.packagePath).takeIf { it.isFile }?.delete()
            app.repository.inbox.delete(inboxId)
        }
    }

    private fun extractAttachments(zipFile: File): Map<String, String> {
        val map = mutableMapOf<String, String>()
        if (!zipFile.name.endsWith(".zip")) return map
        ZipFile(zipFile).use { z ->
            z.entries().asSequence().filter { it.name.startsWith("attachments/") }.forEach { entry ->
                val name = entry.name.removePrefix("attachments/")
                val ext = name.substringAfterLast('.', "bin")
                val newName = "att_" + System.currentTimeMillis() + "_" + (100..999).random() + "." + ext
                val dest = app.files.attachmentFile(newName)
                z.getInputStream(entry).use { input -> dest.outputStream().use { input.copyTo(it) } }
                map[name] = newName
            }
        }
        return map
    }

    private suspend fun findOrCreateTeacher(name: String): Long {
        val existing = app.repository.teachers.search(name).firstOrNull { it.name == name }
        if (existing != null) return existing.id
        return app.repository.addTeacher(name, "", "", "", "", "")
    }

    private suspend fun findOrCreatePatient(teacherId: Long, name: String): Long {
        val existing = app.repository.patients.findByName(teacherId, name)?.id
        if (existing != null) return existing
        return app.repository.addPatient(teacherId, name, "", "", "")
    }

    /** 通过系统分享面板发送分享包（微信/QQ 等由系统列出）。 */
    fun shareIntent(uri: Uri, title: String): android.content.Intent {
        val send = android.content.Intent(android.content.Intent.ACTION_SEND)
        send.type = "application/zip"
        send.putExtra(android.content.Intent.EXTRA_STREAM, uri)
        send.putExtra(android.content.Intent.EXTRA_SUBJECT, title)
        send.addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
        return android.content.Intent.createChooser(send, "分享病历")
    }

    fun uriFor(file: File): Uri =
        FileProvider.getUriForFile(app, "${app.packageName}.fileprovider", file)
}
