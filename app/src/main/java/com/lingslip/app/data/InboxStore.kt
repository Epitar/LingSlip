package com.lingslip.app.data

import com.lingslip.app.LingSlipApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.zip.ZipFile

/**
 * 分享收件箱的隔离实现。
 *
 * 关键约定：
 * 1. 导入只写 isInInbox = 1 的行，主列表 / 搜索 / 标签统计全部过滤这些行；
 * 2. 所有对象使用自增新 id，父子关系用「名称 → 新 id」表重映射，绝不复用分享包里的 id；
 * 3. 附件解压到私有目录时生成新文件名，并替换 Markdown 中的本地路径；
 * 4. 移入主列表时才做同名去重并解除隔离；彻底删除会物理删除附件与 .md。
 */
class InboxStore(private val app: LingSlipApp) {

    private val db get() = app.database
    private val inbox get() = app.repository.inbox
    private val files get() = app.files
    private val attachmentPattern = Regex("attachments/([A-Za-z0-9_.%\\-]+)")

    /** 把分享包解包并写入收件箱（隔离行）。返回导入的病历数量。 */
    suspend fun importToInbox(inboxId: Long): Result<Int> = withContext(Dispatchers.IO) {
        if (countInboxRecords(inboxId) > 0) return@withContext Result.success(0)
        runCatching {
            val item = inbox.byId(inboxId) ?: error("收件箱条目不存在")
            val zip = File(item.packagePath)
            require(zip.isFile) { "分享包文件已丢失" }
            val batch = item.id.toString()
            val root = readData(zip)
            val attMap = extractAttachments(zip)

            val doctorIds = LinkedHashMap<String, Long>()
            val doctors = root.optJSONArray("doctors") ?: JSONArray()
            for (i in 0 until doctors.length()) {
                val d = doctors.getJSONObject(i)
                val name = d.optString("name").ifBlank { "分享医生" }
                if (doctorIds.containsKey(name)) continue
                doctorIds[name] = db.teacherDao().insert(
                    TeacherEntity(
                        name = name,
                        note = d.optString("note"),
                        clinic = d.optString("clinic"),
                        schedule = d.optString("schedule"),
                        department = d.optString("department"),
                        title = d.optString("title"),
                                    isInInbox = true,
                        inboxBatch = batch
                    )
                )
            }

            val patientIds = LinkedHashMap<String, Long>()
            val patients = root.optJSONArray("patients") ?: JSONArray()
            for (i in 0 until patients.length()) {
                val p = patients.getJSONObject(i)
                val doctorName = p.optString("doctor")
                val teacherId = doctorIds[doctorName]
                    ?: doctorIds.values.firstOrNull()
                    ?: error("分享包缺少医生信息")
                val name = p.optString("name").ifBlank { "分享患者" }
                val key = "$doctorName|$name|${p.optString("gender")}|${p.optString("age")}"
                if (patientIds.containsKey(key)) continue
                patientIds[key] = db.patientDao().insert(
                    PatientEntity(
                        teacherId = teacherId,
                        name = name,
                        gender = p.optString("gender"),
                        age = p.optString("age"),
                        note = p.optString("note"),
                        isInInbox = true,
                        inboxBatch = batch
                    )
                )
            }

            val records = root.optJSONArray("records") ?: JSONArray()
            var count = 0
            for (i in 0 until records.length()) {
                val r = records.getJSONObject(i)
                val doctorName = r.optString("doctor")
                val patientName = r.optString("patient")
                val teacherId = doctorIds[doctorName]
                    ?: doctorIds.values.firstOrNull()
                    ?: error("分享包缺少医生信息")
                val patientKey = patientIds.keys.firstOrNull { it.startsWith("$doctorName|$patientName|") }
                val patientId = patientKey?.let { patientIds[it] }
                    ?: patientIds.values.firstOrNull()
                    ?: error("分享包缺少患者信息")
                var content = r.optString("content")
                attMap.forEach { (old, new) -> content = content.replace("attachments/$old", "attachments/$new") }
                val recordId = db.recordDao().insert(
                    RecordEntity(
                        teacherId = teacherId,
                        patientId = patientId,
                        visitTime = r.optLong("visitTime", System.currentTimeMillis()),
                        title = r.optString("title").ifBlank { "未命名病历" },
                        content = content,
                        isInInbox = true,
                        inboxBatch = batch
                    )
                )
                val tagArr = r.optJSONArray("tags") ?: JSONArray()
                val names = (0 until tagArr.length()).map { tagArr.optString(it) }.filter { it.isNotBlank() }
                db.tagDao().setTags(recordId, names)
                count++
            }
            inbox.setStatus(inboxId, "imported")
            count
        }
    }

    /** 把整批收件箱数据移入主列表（解除隔离），并做同名去重。 */
    suspend fun releaseToMain(inboxId: Long): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val item = inbox.byId(inboxId) ?: error("收件箱条目不存在")
            val batch = item.id.toString()
            val doctors = inbox.inboxTeachers().filter { it.inboxBatch == batch }
            val patients = inbox.inboxPatients().filter { it.inboxBatch == batch }
            val records = inbox.inboxRecordsOfBatch(batch)

            // 先把隔离标记解除，让后续“去重查询”能看到这些行并排除自身。
            inbox.releaseBatch(batch)

            doctors.forEach { doctor ->
                val candidate = uniqueDoctorName(doctor.name, doctor.id)
                if (candidate != doctor.name) db.teacherDao().update(doctor.copy(name = candidate))
            }
            patients.forEach { patient ->
                val candidate = uniquePatientName(patient.teacherId, patient.name, patient.gender, patient.age, patient.id)
                if (candidate != patient.name) db.patientDao().update(patient.copy(name = candidate))
            }
            records.forEach { record ->
                val candidate = uniqueTitle(record.patientId, record.title, record.id)
                val saved = if (candidate != record.title) {
                    record.copy(title = candidate, isInInbox = false, inboxBatch = null)
                } else {
                    record.copy(isInInbox = false, inboxBatch = null)
                }
                db.recordDao().update(saved)
                app.repository.syncMarkdown(saved.id, app.repository.storageTreeUri)
            }
            File(item.packagePath).takeIf { it.isFile }?.delete()
            inbox.delete(inboxId)
            records.size
        }
    }

    /** 彻底删除整批收件箱数据：物理删除附件、病历行、医生/患者行与分享包。 */
    suspend fun purge(inboxId: Long): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val item = inbox.byId(inboxId) ?: return@runCatching
            val batch = item.id.toString()
            inbox.inboxRecordsOfBatch(batch).forEach { record ->
                attachmentPattern.findAll(record.content).forEach { m ->
                    files.deleteAttachment(m.groupValues[1])
                }
                if (record.mdPath.isNotBlank()) {
                    app.repository.mdStore.deleteRelative(record.mdPath, app.repository.storageTreeUri)
                }
            }
            inbox.purgeBatch(batch)
            File(item.packagePath).takeIf { it.isFile }?.delete()
            inbox.delete(inboxId)
        }
    }

    /** 收件箱中某批次包含的病历数量，用于 UI 展示。 */
    suspend fun recordCount(inboxId: Long): Int {
        val item = inbox.byId(inboxId) ?: return 0
        return inbox.countInboxRecords(item.id.toString())
    }

    // ---------- internals ----------

    private fun readData(zip: File): JSONObject {
        ZipFile(zip).use { z ->
            val entry = z.getEntry("data.json") ?: z.getEntry("share.json")
                ?: error("分享包缺少 data.json")
            val text = z.getInputStream(entry).use { it.readBytes().toString(Charsets.UTF_8) }
            val root = JSONObject(text)
            val fmt = root.optString("format")
            require(fmt == "lingslip-share") { "不是青苓笺分享包" }
            return root
        }
    }

    private fun extractAttachments(zip: File): Map<String, String> {
        val map = LinkedHashMap<String, String>()
        ZipFile(zip).use { z ->
            z.entries().asSequence()
                .filter { it.name.startsWith("attachments/") && !it.isDirectory }
                .forEach { entry ->
                    val old = entry.name.removePrefix("attachments/")
                    val ext = old.substringAfterLast('.', "bin").lowercase()
                    val newName = "att_" + System.currentTimeMillis() + "_" + (100..999).random() + "." + ext
                    val dest = files.attachmentFile(newName)
                    z.getInputStream(entry).use { input ->
                        dest.outputStream().use { input.copyTo(it) }
                    }
                    map[old] = newName
                }
        }
        return map
    }

    private suspend fun uniqueDoctorName(base: String, excludeId: Long): String {
        val taken = db.teacherDao().all().filter { it.id != excludeId }.map { it.name }.toSet()
        if (base !in taken) return base
        var n = 1
        while ("$base（$n）" in taken) n++
        return "$base（$n）"
    }

    private suspend fun uniquePatientName(
        teacherId: Long,
        base: String,
        gender: String,
        age: String,
        excludeId: Long
    ): String {
        val peers = db.patientDao().all()
            .filter { it.teacherId == teacherId && it.id != excludeId }
        if (peers.none { it.name == base }) return base
        if (peers.none { it.name == base && it.gender == gender && it.age == age }) return base
        var n = 1
        while (peers.any { it.name == "$base（$n）" }) n++
        return "$base（$n）"
    }

    private suspend fun uniqueTitle(patientId: Long, base: String, excludeId: Long): String {
        val taken = db.recordDao().allForPatient(patientId)
            .filter { it.id != excludeId }
            .map { it.title }
            .toSet()
        if (base !in taken) return base
        var n = 1
        while ("$base（$n）" in taken) n++
        return "$base（$n）"
    }
    suspend fun countInboxRecords(inboxId: Long): Int =
        withContext(Dispatchers.IO) { app.repository.inbox.inboxRecordsOfBatch(inboxId.toString()).size }

}
