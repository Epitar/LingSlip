package com.lingslip.app.data

import kotlinx.coroutines.flow.Flow
import java.util.UUID

/** 医生详情页局部搜索的结果：命中的患者与该老师名下命中的病历。 */
data class TeacherSearchResult(
    val patients: List<PatientEntity>,
    val records: List<RecordDetail>
)

/** 回收站中的一条选择（类型 + id），用于单选/多选恢复与彻底删除。 */
data class TrashSelection(val kind: TrashKind, val id: Long)

data class RestoreResult(val restored: Int, val failures: List<String>)

class Repository(
    private val db: AppDatabase,
    /** 供收件箱彻底删除时清理外部 .md 文件。 */
    internal val mdStore: MarkdownStore,
    private val files: FileStore
) {
    val teachers = db.teacherDao()
    val patients = db.patientDao()
    val records = db.recordDao()
    val tags = db.tagDao()
    val templates = db.templateDao()
    val custom = db.customDataDao()
    val catalogOverrides = db.catalogOverrideDao()
    val customMeds = db.customMedDao()
    val drafts = db.draftDao()
    val trash = db.trashDao()
    val catalogAliases = db.catalogAliasDao()
    val inbox = db.inboxDao()
    val inboxList = db.inboxListDao()
    val trashCascade = db.trashCascadeDao()

    /** 当前生效的外部存储目录（由根 Composable 随设置同步），供后台删除等场景使用。 */
    @Volatile
    var storageTreeUri: String? = null

    // ---------- 老师 ----------
    fun observeTeachers(): Flow<List<TeacherWithCount>> = teachers.observeAll()
    fun observeTeacher(id: Long): Flow<TeacherEntity?> = teachers.observeById(id)
    suspend fun getTeacher(id: Long): TeacherEntity? = teachers.byId(id)

    suspend fun addTeacher(
        name: String,
        note: String = "",
        clinic: String = "",
        schedule: String = "",
        department: String = "",
        title: String = ""
    ): Long = teachers.insert(
        TeacherEntity(
            name = name.trim(),
            note = note.trim(),
            clinic = clinic.trim(),
            schedule = schedule.trim(),
            department = department.trim(),
            title = title.trim()
        )
    )

    suspend fun updateTeacher(teacher: TeacherEntity) =
        teachers.update(
            teacher.copy(
                name = teacher.name.trim(),
                note = teacher.note.trim(),
                clinic = teacher.clinic.trim(),
                schedule = teacher.schedule.trim(),
                department = teacher.department.trim(),
                title = teacher.title.trim(),
                updatedAt = System.currentTimeMillis()
            )
        )

    /** 按姓名查找未删除的医生（同名时取第一个，供防呆比对）。 */
    suspend fun findTeacherByName(name: String): TeacherEntity? =
        teachers.all().firstOrNull { it.name == name.trim() }

    fun traitsOf(teacher: TeacherEntity): DoctorTraits =
        DoctorTraits(teacher.department, teacher.clinic, teacher.schedule)

    /** 同名医生追加「(1)」「(2)」后缀，直到与同特征医生不冲突。 */
    suspend fun uniqueDoctorName(
        name: String,
        department: String,
        clinic: String,
        schedule: String,
        excludeId: Long = 0
    ): String {
        val base = name.trim()
        val incoming = DoctorTraits(department, clinic, schedule)
        var candidate = base
        var index = 1
        while (teachers.all().any {
                it.id != excludeId && it.name == candidate && DoctorDedupe.isSameDoctor(traitsOf(it), incoming)
            }
        ) {
            candidate = "$base($index)"
            index++
        }
        return candidate
    }

    suspend fun deleteTeacher(id: Long) {
        val batch = newBatch()
        records.allForTeacher(id).forEach { trashRecordFiles(it) }
        trash.softDeleteTeacher(id, System.currentTimeMillis(), batch)
    }

    // ---------- 患者 ----------
    fun observePatients(teacherId: Long): Flow<List<PatientWithCount>> = patients.observeByTeacher(teacherId)
    fun observePatient(id: Long): Flow<PatientEntity?> = patients.observeById(id)
    suspend fun getPatient(id: Long): PatientEntity? = patients.byId(id)

    suspend fun addPatient(
        teacherId: Long,
        name: String,
        gender: String = "",
        age: String = "",
        note: String = "",
        department: String = "",
        wardBed: String = "",
        dedupeSuffix: Boolean = false
    ): Long {
        val finalName = if (dedupeSuffix) uniquePatientName(teacherId, name, gender, age) else name.trim()
        return patients.insert(
            PatientEntity(
                teacherId = teacherId,
                name = finalName,
                gender = gender,
                age = age,
                note = note.trim(),
                department = department.trim(),
                wardBed = wardBed.trim()
            )
        )
    }

    fun traitsOf(patient: PatientEntity): PatientTraits = PatientTraits(
        gender = patient.gender,
        age = patient.age,
        department = patient.department,
        wardBed = patient.wardBed
    )

    suspend fun updatePatient(patient: PatientEntity) =
        patients.update(patient.copy(name = patient.name.trim(), updatedAt = System.currentTimeMillis()))

    /** 同一医生下同名患者去重：同名同特征加序号，不同特征允许并存。 */
    suspend fun uniquePatientName(teacherId: Long, base: String, gender: String, age: String): String {
        val trimmed = base.trim().ifEmpty { "未命名患者" }
        val peers = patients.all().filter { it.teacherId == teacherId && it.deletedAt == null }
        var candidate = trimmed
        var index = 1
        while (peers.any { it.name == candidate && it.gender == gender && it.age == age }) {
            candidate = trimmed + "（" + index + "）"
            index++
        }
        return candidate
    }

    /** 把患者移动到另一位医生名下，同步病历归属与 Markdown 路径。 */
    suspend fun movePatient(id: Long, targetTeacherId: Long): Boolean {
        val patient = patients.byId(id) ?: return false
        if (patient.teacherId == targetTeacherId) return false
        val now = System.currentTimeMillis()
        val newName = uniquePatientName(targetTeacherId, patient.name, patient.gender, patient.age)
        patients.update(patient.copy(teacherId = targetTeacherId, name = newName, updatedAt = now))
        records.everyForPatient(id).forEach { record ->
            records.update(record.copy(teacherId = targetTeacherId, updatedAt = now))
            syncMarkdown(record.id, storageTreeUri)
        }
        return true
    }

    /** 复制患者及其全部病历（附件深拷贝）到目标医生。 */
    suspend fun copyPatient(id: Long, targetTeacherId: Long): Long {
        val patient = patients.byId(id) ?: return 0
        val now = System.currentTimeMillis()
        val newId = patients.insert(
            patient.copy(
                id = 0,
                teacherId = targetTeacherId,
                name = uniquePatientName(targetTeacherId, patient.name, patient.gender, patient.age),
                createdAt = now,
                updatedAt = now
            )
        )
        records.everyForPatient(id).forEach { record ->
            copyRecord(record.id, newId, targetTeacherId)
        }
        return newId
    }

    /** 合并患者：把来源患者的全部病历并入目标患者，随后删除来源患者行。 */
    suspend fun mergePatient(sourceId: Long, targetId: Long): Boolean {
        if (sourceId == targetId) return false
        val source = patients.byId(sourceId) ?: return false
        val target = patients.byId(targetId) ?: return false
        val now = System.currentTimeMillis()
        records.everyForPatient(sourceId).forEach { record ->
            val title = uniqueTitle(targetId, record.title, record.id)
            records.update(
                record.copy(patientId = targetId, teacherId = target.teacherId, title = title, updatedAt = now)
            )
            syncMarkdown(record.id, storageTreeUri)
        }
        patients.delete(sourceId)
        return true
    }

    /** 某医生名下全部病历 id（分享用）。 */
    suspend fun recordIdsOfTeacher(teacherId: Long): List<Long> =
        records.everyForTeacher(teacherId).map { it.id }

    /** 某患者名下全部病历 id（分享用）。 */
    suspend fun recordIdsOfPatient(patientId: Long): List<Long> =
        records.everyForPatient(patientId).map { it.id }

    /** 查找同医生下同名患者，供新建时特征比对。 */
    suspend fun findPatientByName(teacherId: Long, name: String): PatientEntity? =
        patients.all().firstOrNull {
            it.teacherId == teacherId && it.deletedAt == null && it.name == name.trim()
        }

    suspend fun deletePatient(id: Long) {
        val batch = newBatch()
        records.allForPatient(id).forEach { trashRecordFiles(it) }
        trash.softDeletePatient(id, System.currentTimeMillis(), batch)
    }

    // ---------- 病历 ----------
    fun observeRecords(patientId: Long): Flow<List<RecordEntity>> = records.observeByPatient(patientId)
    fun observeRecord(id: Long): Flow<RecordEntity?> = records.observeById(id)
    fun observeRecordDetail(id: Long): Flow<RecordDetail?> = records.observeDetail(id)
    suspend fun getRecord(id: Long): RecordEntity? = records.byId(id)

    suspend fun saveRecord(
        id: Long?,
        teacherId: Long,
        patientId: Long,
        visitTime: Long,
        title: String,
        content: String,
        tagNames: List<String>,
        storageTreeUri: String? = null
    ): Long {
        val now = System.currentTimeMillis()
        val recordId = if (id == null) {
            records.insert(
                RecordEntity(
                    teacherId = teacherId,
                    patientId = patientId,
                    visitTime = visitTime,
                    title = title.trim(),
                    content = content,
                    createdAt = now,
                    updatedAt = now
                )
            )
        } else {
            val old = records.byId(id) ?: return id
            records.update(
                old.copy(
                    teacherId = teacherId,
                    patientId = patientId,
                    visitTime = visitTime,
                    title = title.trim(),
                    content = content,
                    updatedAt = now
                )
            )
            id
        }
        tags.setTags(recordId, tagNames)
        patients.byId(patientId)?.let { patients.update(it.copy(updatedAt = now)) }
        teachers.byId(teacherId)?.let { teachers.update(it.copy(updatedAt = now)) }
        syncMarkdown(recordId, storageTreeUri)
        return recordId
    }

    /**
     * 把单条病历写入外部 .md（或私有目录）。数据库是索引，文件是可带走的副本；
     * 写入失败不影响数据库保存，只在下次同步时重试。
     */
    suspend fun syncMarkdown(recordId: Long, storageTreeUri: String?): String? {
        val target = storageTreeUri ?: this.storageTreeUri
        val record = records.byId(recordId) ?: return null
        val teacherName = teachers.byId(record.teacherId)?.name ?: "未命名医生"
        val patientName = patients.byId(record.patientId)?.name ?: "未命名患者"
        val tagList = tags.forRecord(recordId).map { it.name }
        val oldPath = record.mdPath
        val newPath = mdStore.write(record, teacherName, patientName, tagList, target)
        if (newPath != null) {
            records.setMdPath(recordId, newPath)
            if (oldPath.isNotBlank() && oldPath != newPath) mdStore.deleteRelative(oldPath, target)
        }
        return newPath
    }

    /** 同步全部病历，返回成功写入的数量。 */
    suspend fun syncAllMarkdown(storageTreeUri: String?): Int {
        val target = storageTreeUri ?: this.storageTreeUri
        var ok = 0
        for (row in records.allDetails()) {
            val path = mdStore.write(
                row.record,
                row.teacherName,
                row.patientName,
                tags.forRecord(row.record.id).map { it.name },
                target
            )
            if (path != null) {
                records.setMdPath(row.record.id, path)
                ok++
            }
        }
        return ok
    }

    /**
     * 移入回收站：.md 与正文中引用的附件一起移入存储目录的「回收站」，
     * 数据库行只做软删除；恢复时按同一路径移回，彻底删除时再清理文件。
     */
    suspend fun deleteRecord(id: Long) {
        records.byId(id)?.let { trashRecordFiles(it) }
        trash.markRecord(id, System.currentTimeMillis(), newBatch())
    }

    /** 批量删除：只生成一个回收站批次，文件逐个移入回收站后统一标记。 */
    suspend fun deleteRecords(ids: List<Long>): Int {
        val picked = BulkDelete.plan(ids)
        if (picked.isEmpty()) return 0
        val now = System.currentTimeMillis()
        val batch = newBatch()
        picked.forEach { id -> records.byId(id)?.let { trashRecordFiles(it) } }
        trash.markRecords(picked, now, batch)
        return picked.size
    }

    suspend fun recordTags(recordId: Long): List<TagEntity> = tags.forRecord(recordId)

    /** 全局搜索页的多标签 AND 筛选。 */
    suspend fun recordsForTags(tagIds: List<Long>): List<RecordDetail> =
        if (tagIds.isEmpty()) emptyList() else records.byAllTags(tagIds, tagIds.size)

    suspend fun renameTag(id: Long, name: String) = tags.rename(id, name.trim())

    fun observeTags(): Flow<List<TagWithCount>> = tags.observeAll()
    fun observeTagLibrary(): Flow<List<TagWithCount>> = tags.observeLibrary()
    fun observeTagsForRecord(recordId: Long): Flow<List<TagEntity>> = tags.observeForRecord(recordId)
    suspend fun addTag(name: String): Long = tags.insertIgnore(TagEntity(name = name.trim()))
    suspend fun deleteTag(id: Long) = tags.delete(id)

    // ---------- 模板 ----------
    fun observeTemplates(): Flow<List<TemplateEntity>> = templates.observeAll()
    suspend fun getTemplate(id: Long): TemplateEntity? = templates.byId(id)
    suspend fun saveTemplate(
        id: Long?,
        name: String,
        description: String,
        content: String
    ): TemplateSaveResult {
        val base = name.trim().ifBlank { "未命名模板" }
        val desc = description.trim()
        // 只有“名称 + 说明”完全相同的模板才加序号；同名不同说明允许并存。
        val duplicate = templates.byName(base).any {
            it.id != (id ?: -1L) && it.description.trim() == desc
        }
        val finalName = if (duplicate) uniqueTemplateName(base, desc) else base
        val now = System.currentTimeMillis()
        return try {
            val savedId = if (id == null) {
                templates.insert(
                    TemplateEntity(
                        name = finalName,
                        description = desc,
                        content = content,
                        createdAt = now,
                        updatedAt = now
                    )
                )
            } else {
                val old = templates.byId(id)
                if (old == null) 0L else {
                    templates.update(old.copy(name = finalName, description = desc, content = content, updatedAt = now))
                    id
                }
            }
            TemplateSaveResult(savedId, finalName, duplicate && savedId > 0L)
        } catch (t: Throwable) {
            TemplateSaveResult(0L, finalName, false)
        }
    }

    /** 仅在“名称 + 说明”同时重复时生成序号。 */
    private suspend fun uniqueTemplateName(base: String, description: String): String {
        var index = 1
        while (index <= 999) {
            val candidate = "$base ($index)"
            val clash = templates.byName(candidate).any { it.description.trim() == description }
            if (!clash) return candidate
            index++
        }
        return "$base (${System.currentTimeMillis()})"
    }

    suspend fun deleteTemplate(id: Long) = trash.markTemplate(id, System.currentTimeMillis(), newBatch())

    // ---------- 回收站 ----------
    fun observeTrash(): Flow<List<TrashItem>> = trash.observeTrash()
    suspend fun trashItems(): List<TrashItem> = trash.trash()

    suspend fun restoreBatch(batch: String) {
        records.byDeletedBatch(batch).forEach { row ->
            if (row.mdPath.isNotBlank()) mdStore.restoreFromTrash(row.mdPath, storageTreeUri)
            attachmentNames(row.content).forEach { files.restoreAttachment(it) }
        }
        trash.restoreBatch(batch)
    }

    /** 彻底删除：先清理回收站中的 .md 与附件，再删数据库行（含级联）。 */
    suspend fun purgeBatch(batch: String, treeUri: String? = null) {
        val target = treeUri ?: storageTreeUri
        records.byDeletedBatch(batch).forEach { row ->
            if (row.mdPath.isNotBlank()) mdStore.deleteInTrash(row.mdPath, target)
            attachmentNames(row.content).forEach { files.deleteTrashedAttachment(it) }
        }
        trash.purgeBatch(batch)
    }

    /** 清理超过保留期的回收站对象，返回清理数量。 */
    suspend fun purgeExpired(days: Int, treeUri: String? = null): Int {
        val cutoff = System.currentTimeMillis() - days.coerceAtLeast(1) * 86_400_000L
        val target = treeUri ?: storageTreeUri
        records.expired(cutoff).forEach { row ->
            if (row.mdPath.isNotBlank()) mdStore.deleteInTrash(row.mdPath, target)
            attachmentNames(row.content).forEach { files.deleteTrashedAttachment(it) }
        }
        val before = trash.trash().size
        trash.purgeExpired(cutoff)
        val after = trash.trash().size
        return (before - after).coerceAtLeast(0)
    }

    // ---------- 病历物理文件 ----------

    private val attachmentPattern = Regex("attachments/([A-Za-z0-9_.%-]+)")

    private fun attachmentNames(content: String): Set<String> =
        attachmentPattern.findAll(content).map { it.groupValues[1] }
            .filter { files.attachmentExists(it) }
            .toSet()

    private suspend fun trashRecordFiles(record: RecordEntity) {
        if (record.mdPath.isNotBlank()) mdStore.moveToTrash(record.mdPath, storageTreeUri)
        attachmentNames(record.content).forEach { files.trashAttachment(it) }
    }

    /** 复制病历到目标患者（含附件深拷贝、标签、命名去重）。 */
    suspend fun copyRecord(recordId: Long, targetPatientId: Long, targetTeacherId: Long): Long {
        val src = records.byId(recordId) ?: return 0L
        val now = System.currentTimeMillis()
        var content = src.content
        attachmentPattern.findAll(src.content).toList().forEach { m ->
            val old = m.groupValues[1]
            val copy = files.duplicateAttachment(old)
            if (copy != null) content = content.replace("attachments/$old", "attachments/$copy")
        }
        val title = uniqueTitle(targetPatientId, src.title, 0L)
        val newId = records.insert(
            src.copy(
                id = 0,
                teacherId = targetTeacherId,
                patientId = targetPatientId,
                title = title,
                content = content,
                createdAt = now,
                updatedAt = now,
                mdPath = ""
            )
        )
        tags.setTags(newId, tags.forRecord(recordId).map { it.name })
        syncMarkdown(newId, storageTreeUri)
        touchPatientAndTeacher(targetPatientId, targetTeacherId, now)
        return newId
    }

    /** 移动病历到目标患者（保留内容与附件，重写 Markdown 路径）。 */
    suspend fun moveRecord(recordId: Long, targetPatientId: Long, targetTeacherId: Long): Boolean {
        val src = records.byId(recordId) ?: return false
        val title = uniqueTitle(targetPatientId, src.title, recordId)
        val now = System.currentTimeMillis()
        records.update(src.copy(patientId = targetPatientId, teacherId = targetTeacherId, title = title, updatedAt = now))
        if (src.mdPath.isNotBlank()) mdStore.deleteRelative(src.mdPath, storageTreeUri)
        syncMarkdown(recordId, storageTreeUri)
        touchPatientAndTeacher(targetPatientId, targetTeacherId, now)
        return true
    }

    private suspend fun touchPatientAndTeacher(patientId: Long, teacherId: Long, now: Long) {
        patients.byId(patientId)?.let { patients.update(it.copy(updatedAt = now)) }
        teachers.byId(teacherId)?.let { teachers.update(it.copy(updatedAt = now)) }
    }

    /** 同一患者下标题去重：重名追加「（1）」「（2）」… */
    private suspend fun uniqueTitle(patientId: Long, base: String, excludeId: Long): String {
        val taken = records.allForPatient(patientId).filter { it.id != excludeId }.map { it.title }.toSet()
        if (base !in taken) return base
        var n = 1
        while ("$base（$n）" in taken) n++
        return "$base（$n）"
    }

    /**
     * 按条目恢复（单选或多选）。会先把仍在回收站的上级一并恢复，保证树结构完整；
     * 上级已被彻底删除时返回失败信息，不恢复该条目。
     */
    suspend fun restoreItems(selections: List<TrashSelection>): RestoreResult {
        val nodes = buildList {
            trashCascade.allTeachersAny().forEach {
                add(TrashNode(TrashKind.TEACHER, it.id, null, it.deletedAt != null))
            }
            trashCascade.allPatientsAny().forEach {
                add(TrashNode(TrashKind.PATIENT, it.id, it.teacherId, it.deletedAt != null))
            }
            trashCascade.allRecordsAny().forEach {
                add(TrashNode(TrashKind.RECORD, it.id, it.patientId, it.deletedAt != null))
            }
            trashCascade.allTemplatesAny().forEach {
                add(TrashNode(TrashKind.TEMPLATE, it.id, null, it.deletedAt != null))
            }
        }
        val plan = TrashPlanner.plan(selections.map { it.kind to it.id }, nodes)
        val recordsById = trashCascade.allRecordsAny().associateBy { it.id }
        plan.recordIds.forEach { id -> recordsById[id]?.let { restoreRecordFiles(it) } }
        plan.teacherIds.forEach { trashCascade.restoreTeacher(it) }
        plan.patientIds.forEach { trashCascade.restorePatient(it) }
        plan.recordIds.forEach { trashCascade.restoreRecord(it) }
        plan.templateIds.forEach { trashCascade.restoreTemplate(it) }
        return RestoreResult(plan.restoreCount, plan.failures)
    }

    /** 按条目彻底删除；删除医生/患者时连带其名下病历与患者，并清理回收站附件。 */
    suspend fun purgeItems(selections: List<TrashSelection>, treeUri: String? = null): Int {
        val target = treeUri ?: storageTreeUri
        var removed = 0
        selections.distinctBy { it.kind to it.id }.forEach { selection ->
            when (selection.kind) {
                TrashKind.TEACHER -> {
                    val rows = trashCascade.recordsOfTeacherAny(selection.id)
                    rows.forEach { purgeRecordFiles(it, target) }
                    trashCascade.purgeTeacherCascade(selection.id)
                    removed += rows.size + 1
                }
                TrashKind.PATIENT -> {
                    val rows = trashCascade.recordsOfPatientAny(selection.id)
                    rows.forEach { purgeRecordFiles(it, target) }
                    trashCascade.purgePatientCascade(selection.id)
                    removed += rows.size + 1
                }
                TrashKind.RECORD -> {
                    trashCascade.allRecordsAny().firstOrNull { it.id == selection.id }
                        ?.let { purgeRecordFiles(it, target) }
                    trashCascade.deleteRecord(selection.id)
                    removed += 1
                }
                TrashKind.TEMPLATE -> {
                    trashCascade.deleteTemplate(selection.id)
                    removed += 1
                }
            }
        }
        return removed
    }

    private suspend fun restoreRecordFiles(record: RecordEntity) {
        if (record.mdPath.isNotBlank()) mdStore.restoreFromTrash(record.mdPath, storageTreeUri)
        attachmentNames(record.content).forEach { files.restoreAttachment(it) }
    }

    private suspend fun purgeRecordFiles(record: RecordEntity, target: String?) {
        if (record.mdPath.isNotBlank()) mdStore.deleteInTrash(record.mdPath, target)
        attachmentNames(record.content).forEach {
            files.deleteTrashedAttachment(it)
            files.deleteAttachment(it)
        }
    }

    // ---------- 处方草稿 ----------
    suspend fun getDraft(recordId: Long, kind: String): String? =
        drafts.get(recordId, kind)?.payload

    suspend fun saveDraft(recordId: Long, kind: String, payload: String) {
        if (recordId <= 0L) return
        if (payload.isBlank() || payload == "[]") {
            drafts.clear(recordId, kind)
        } else {
            drafts.upsert(PrescriptionDraftEntity(recordId, kind, payload, System.currentTimeMillis()))
        }
    }

    suspend fun clearDraft(recordId: Long, kind: String) = drafts.clear(recordId, kind)
    suspend fun clearDrafts(recordId: Long) = drafts.clearRecord(recordId)

    // ---------- 自定义数据 ----------
    suspend fun addCustomHerb(name: String, category: String = ""): Long =
        custom.insertHerb(CustomHerbEntity(name = name.trim(), category = category))
    suspend fun addCustomUnit(name: String): Long = custom.insertUnit(CustomUnitEntity(name = name.trim()))
    suspend fun addCustomAcupoint(name: String, meridian: String = "自定义"): Long =
        custom.insertAcupoint(CustomAcupointEntity(name = name.trim(), meridian = meridian))
    suspend fun addCustomDecoction(name: String): Long = custom.insertDecoction(CustomDecoctionEntity(name = name.trim()))

    fun observeCustomMeds(): Flow<List<CustomMedEntity>> = customMeds.observeAll()
    suspend fun addCustomMed(
        name: String,
        form: String = "",
        spec: String = "",
        amount: String = "",
        pinyin: String = "",
        category: String = "自定义",
        kind: String = "western"
    ): Long =
        customMeds.insert(
            CustomMedEntity(
                name = name.trim(),
                form = form.trim(),
                spec = spec.trim(),
                amount = amount.trim(),
                pinyin = pinyin,
                category = category,
                kind = kind
            )
        )
    suspend fun updateCustomMed(med: CustomMedEntity) = customMeds.update(med)
    suspend fun deleteCustomMed(name: String) = customMeds.deleteByName(name)

    // ---------- 内置目录覆盖层 ----------
    fun observeCatalogOverrides(): Flow<List<CatalogOverrideEntity>> = catalogOverrides.observeAll()

    suspend fun setCatalogOverride(
        kind: String,
        name: String,
        alias: String = "",
        defaultDose: String = "",
        decoction: String = "",
        form: String = "",
        spec: String = "",
        amount: String = "",
        pinyin: String = "",
        category: String = "",
        hidden: Boolean = false,
        deleted: Boolean = false
    ) = catalogOverrides.upsert(
        CatalogOverrideEntity(
            kind = kind,
            name = name,
            alias = alias.trim(),
            defaultDose = defaultDose.trim(),
            decoction = decoction.trim(),
            form = form.trim(),
            spec = spec.trim(),
            amount = amount.trim(),
            pinyin = pinyin.trim(),
            category = category.trim(),
            hidden = hidden,
            deleted = deleted,
            updatedAt = System.currentTimeMillis()
        )
    )

    /** 内置条目“删除”：写入覆盖层 deleted 标记，可从“恢复默认”找回。 */
    suspend fun deleteCatalogEntry(kind: String, name: String) {
        val existing = catalogOverrides.find(kind, name)
        catalogOverrides.upsert(
            (existing ?: CatalogOverrideEntity(kind = kind, name = name)).copy(
                deleted = true,
                hidden = true,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    /** 仅切换隐藏状态，保留别名、拼音、默认剂量等既有覆盖字段。 */
    suspend fun setCatalogHidden(kind: String, name: String, hidden: Boolean) {
        val existing = catalogOverrides.find(kind, name)
        catalogOverrides.upsert(
            (existing ?: CatalogOverrideEntity(kind = kind, name = name)).copy(
                hidden = hidden,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun clearCatalogOverride(kind: String, name: String) = catalogOverrides.delete(kind, name)

    suspend fun clearCatalogOverrides(kind: String) = catalogOverrides.clearKind(kind)

    // ---------- 多别名 ----------
    fun observeCatalogAliases(): Flow<List<CatalogAliasEntity>> = catalogAliases.observeAll()

    suspend fun catalogAliases(kind: String): Map<String, List<String>> =
        catalogAliases.forKind(kind).groupBy { it.name }
            .mapValues { row -> AliasUnits.flatten(row.value.map { it.alias }) }

    suspend fun aliasesOf(kind: String, name: String): List<String> =
        AliasUnits.flatten(catalogAliases.forEntry(kind, name).map { it.alias })

    /** 带拼音的别名列表，供数据集 Tag 展示与搜索索引使用。 */
    suspend fun aliasTags(kind: String): Map<String, List<NameTag>> =
        catalogAliases.forKind(kind).groupBy { it.name }
            .mapValues { row -> row.value.flatMap { normalizeTag(NameTag(it.alias, it.pinyin)) }.distinctBy { it.name } }

    suspend fun aliasTagsOf(kind: String, name: String): List<NameTag> =
        catalogAliases.forEntry(kind, name).flatMap { normalizeTag(NameTag(it.alias, it.pinyin)) }
            .distinctBy { it.name }

    /**
     * 把历史别名清洗成「独立中文词 + 独立英文词」，并按最小单元补齐拼音。
     * 已有拼音 token 数与单元数一致时尊重用户手填，否则按当前规则重新推导。
     */
    private fun normalizeTag(tag: NameTag): List<NameTag> = AliasUnits.words(tag.name).map { word ->
        val units = AliasUnits.units(word)
        val tokens = Polyphone.fromRaw(tag.pinyin)
        val pinyin = if (tokens.size == units.size && units.isNotEmpty()) {
            Polyphone.spaceOf(tokens)
        } else {
            Pinyin.suggestSyllables(word)
        }
        NameTag(word, pinyin)
    }

    /** 启动时执行一次幂等清洗：拆分中英混排别名并重算缺失拼音。 */
    /**
     * 一次性自愈：v1.0.4 曾把内置中药的空分类写成「其他」，遮住了 assets 的原始分类。
     * 只处理 assets 中确实存在、且分类非空的内置药；真正的自定义药一律不动。
     */
    suspend fun healHerbCategories(herbs: List<Herb>) {
        val byName = herbs.associateBy { it.name }
        for (o in catalogOverrides.all()) {
            if (o.kind != "herb") continue
            val asset = byName[o.name] ?: continue
            if (asset.category.isBlank()) continue
            if (o.category.isBlank() || o.category.trim() == "其他") {
                catalogOverrides.updateCategory("herb", o.name, asset.category)
            }
        }
    }

    /** 仅清理西药/中成药覆盖层里被误写成「其他」的分类，置空表示回退 assets。 */
    suspend fun sanitizeMedCategories() {
        for (o in catalogOverrides.all()) {
            if (o.kind != "western" && o.kind != "patent") continue
            if (o.category.trim() == "其他") {
                catalogOverrides.updateCategory(o.kind, o.name, "")
            }
        }
    }

    suspend fun normalizeAliases(): Int {
        val rows = catalogAliases.all()
        if (rows.isEmpty()) return 0
        var changed = 0
        rows.groupBy { it.kind to it.name }.forEach { (key, group) ->
            val current = group.map { it.alias to it.pinyin }
            val normalized = group.flatMap { normalizeTag(NameTag(it.alias, it.pinyin)) }
                .distinctBy { it.name }
            val target = normalized.map { it.name to it.pinyin }
            if (target != current) {
                catalogAliases.clearEntry(key.first, key.second)
                if (normalized.isNotEmpty()) {
                    catalogAliases.insert(
                        normalized.map {
                            CatalogAliasEntity(kind = key.first, name = key.second, alias = it.name, pinyin = it.pinyin)
                        }
                    )
                }
                val existing = catalogOverrides.find(key.first, key.second)
                if (existing != null) {
                    catalogOverrides.upsert(
                        existing.copy(alias = normalized.joinToString("、") { it.name }, updatedAt = System.currentTimeMillis())
                    )
                }
                changed++
            }
        }
        return changed
    }

    /** 覆盖某条目的全部别名（含每条拼音）；空列表等价于清空。 */
    suspend fun setAliasTags(kind: String, name: String, tags: List<NameTag>) {
        val clean = tags
            .flatMap { normalizeTag(it) }
            .filter { it.name.isNotEmpty() }
            .distinctBy { it.name }
        catalogAliases.clearEntry(kind, name)
        if (clean.isNotEmpty()) {
            catalogAliases.insert(
                clean.map { CatalogAliasEntity(kind = kind, name = name, alias = it.name, pinyin = it.pinyin) }
            )
        }
        val existing = catalogOverrides.find(kind, name)
        catalogOverrides.upsert(
            (existing ?: CatalogOverrideEntity(kind = kind, name = name)).copy(
                alias = clean.joinToString("、") { it.name },
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    /** 覆盖某条目的全部别名；空列表等价于清空。 */
    suspend fun setAliases(kind: String, name: String, aliases: List<String>) {
        setAliasTags(kind, name, aliases.map { NameTag(it.trim()) })
    }

    // ---------- 搜索 ----------
    suspend fun search(raw: String): List<SearchHit> {
        val q = raw.trim()
        if (q.isEmpty()) return emptyList()
        if (Phonetics.isLatin(q)) return searchPhonetic(q)
        val out = mutableListOf<SearchHit>()
        teachers.search(q).forEach { t ->
            out += SearchHit("teacher", t.id, t.name, "跟诊医生", t.id, 0, 0, "")
        }
        patients.search(q).forEach { p ->
            out += SearchHit("patient", p.patient.id, p.patient.name, "患者 · ${p.teacherName}", p.patient.teacherId, p.patient.id, 0, "")
        }
        records.search(q).forEach { d ->
            val snippet = snippetOf(d.record.content, q)
            out += SearchHit(
                "record", d.record.id, d.record.title.ifBlank { "未命名病历" },
                "${d.teacherName} · ${d.patientName}", d.record.teacherId, d.record.patientId,
                d.record.id, snippet
            )
        }
        return out
    }

    // ---------- 医生详情页局部搜索 ----------
    /** 只在这位老师名下搜索：患者姓名、病历标题/正文（含患者姓名）。 */
    suspend fun searchInTeacher(teacherId: Long, raw: String): TeacherSearchResult {
        val q = raw.trim()
        if (q.isEmpty()) return TeacherSearchResult(emptyList(), emptyList())
        if (!Phonetics.isLatin(q)) {
            return TeacherSearchResult(
                patients = teachers.searchPatients(teacherId, q),
                records = records.searchByTeacher(teacherId, q)
            )
        }
        // 拼音轨：只匹配患者姓名与病历标题，不进入正文。
        val patientsHit = patients.namesOfTeacher(teacherId)
            .filter { Phonetics.matches(it.name, q) }
            .mapNotNull { patients.byId(it.id) }
        val recordsHit = records.titlesOfTeacher(teacherId)
            .filter { Phonetics.matches(it.title, q) }
            .mapNotNull { row ->
                val record = records.byId(row.id) ?: return@mapNotNull null
                RecordDetail(
                    record = record,
                    patientName = patients.byId(row.patientId)?.name ?: "未命名患者",
                    teacherName = teachers.byId(row.teacherId)?.name ?: "未命名医生"
                )
            }
        return TeacherSearchResult(patients = patientsHit, records = recordsHit)
    }

    /** 拼音轨全局搜索：医生姓名 / 患者姓名 / 病历标题；中文轨仍走 SQL LIKE。 */
    private suspend fun searchPhonetic(q: String): List<SearchHit> {
        val out = mutableListOf<SearchHit>()
        teachers.names().filter { Phonetics.matches(it.name, q) }.forEach { row ->
            out += SearchHit("teacher", row.id, row.name, "医生", row.id, 0, 0, "")
        }
        patients.names().filter { Phonetics.matches(it.name, q) }.forEach { row ->
            val teacherName = teachers.byId(row.teacherId)?.name ?: "医生"
            out += SearchHit(
                "patient", row.id, row.name, "患者 · $teacherName",
                row.teacherId, row.id, 0, ""
            )
        }
        records.titles().filter { Phonetics.matches(it.title, q) }.forEach { row ->
            val teacherName = teachers.byId(row.teacherId)?.name ?: ""
            val patientName = patients.byId(row.patientId)?.name ?: ""
            out += SearchHit(
                "record", row.id, row.title.ifBlank { "未命名病历" },
                "$teacherName · $patientName", row.teacherId, row.patientId, row.id, ""
            )
        }
        return out
    }

    private fun snippetOf(content: String, q: String): String {
        val clean = content.replace(Regex("[#>*`|\\-]"), " ").replace(Regex("\\s+"), " ").trim()
        val idx = clean.indexOf(q, ignoreCase = true)
        if (idx < 0) return clean.take(60)
        val start = (idx - 18).coerceAtLeast(0)
        val end = (idx + q.length + 30).coerceAtMost(clean.length)
        return "…" + clean.substring(start, end) + "…"
    }

    suspend fun stats(): Stats = Stats(
        teachers = teachers.count(),
        patients = patients.count(),
        records = records.count(),
        templates = templates.count(),
        tags = tags.all().size
    )

    private fun newBatch(): String = UUID.randomUUID().toString()
}

/** 模板保存结果：finalName 为去重后的实际名称，renamed 表示是否自动加了序号。 */
data class TemplateSaveResult(val id: Long, val finalName: String, val renamed: Boolean)
