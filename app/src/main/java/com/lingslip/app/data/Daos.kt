package com.lingslip.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TeacherDao {
    @Query(
        """SELECT t.*, (SELECT COUNT(*) FROM patients p WHERE p.teacherId = t.id AND p.deletedAt IS NULL AND p.isInInbox = 0) AS patientCount
           FROM teachers t WHERE t.deletedAt IS NULL AND t.isInInbox = 0 ORDER BY t.updatedAt DESC, t.id DESC"""
    )
    fun observeAll(): Flow<List<TeacherWithCount>>

    @Query("SELECT * FROM teachers WHERE id = :id AND deletedAt IS NULL AND isInInbox = 0")
    fun observeById(id: Long): Flow<TeacherEntity?>

    @Query("SELECT * FROM teachers WHERE id = :id AND deletedAt IS NULL AND isInInbox = 0")
    suspend fun byId(id: Long): TeacherEntity?

    @Query("SELECT * FROM teachers WHERE deletedAt IS NULL AND isInInbox = 0 ORDER BY name")
    suspend fun all(): List<TeacherEntity>

    @Query("SELECT id, name FROM teachers WHERE deletedAt IS NULL AND isInInbox = 0")
    suspend fun names(): List<NameRow>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(teacher: TeacherEntity): Long

    @Update
    suspend fun update(teacher: TeacherEntity)

    @Query("DELETE FROM teachers WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM teachers WHERE deletedAt IS NULL AND isInInbox = 0 AND name LIKE '%' || :q || '%' ORDER BY name LIMIT 50")
    suspend fun search(q: String): List<TeacherEntity>

    /** 医生详情页的局部搜索：只看这位老师名下的患者姓名。 */
    @Query(
        """SELECT * FROM patients
           WHERE teacherId = :teacherId AND deletedAt IS NULL AND isInInbox = 0 AND name LIKE '%' || :q || '%'
           ORDER BY name"""
    )
    suspend fun searchPatients(teacherId: Long, q: String): List<PatientEntity>

    @Query("SELECT COUNT(*) FROM teachers WHERE deletedAt IS NULL AND isInInbox = 0")
    suspend fun count(): Int
}

@Dao
interface PatientDao {
    @Query(
        """SELECT p.*,
                  (SELECT COUNT(*) FROM records r WHERE r.patientId = p.id AND r.deletedAt IS NULL AND r.isInInbox = 0) AS recordCount,
                  (SELECT MAX(r.visitTime) FROM records r WHERE r.patientId = p.id AND r.deletedAt IS NULL AND r.isInInbox = 0) AS lastVisit
           FROM patients p WHERE p.teacherId = :teacherId AND p.deletedAt IS NULL AND p.isInInbox = 0
           ORDER BY p.updatedAt DESC, p.id DESC"""
    )
    fun observeByTeacher(teacherId: Long): Flow<List<PatientWithCount>>

    @Query("SELECT * FROM patients WHERE id = :id AND deletedAt IS NULL AND isInInbox = 0")
    fun observeById(id: Long): Flow<PatientEntity?>

    @Query("SELECT * FROM patients WHERE id = :id AND deletedAt IS NULL AND isInInbox = 0")
    suspend fun byId(id: Long): PatientEntity?

    @Query("SELECT * FROM patients WHERE deletedAt IS NULL AND isInInbox = 0 ORDER BY name")
    suspend fun all(): List<PatientEntity>

    @Query("SELECT id, name, teacherId FROM patients WHERE deletedAt IS NULL AND isInInbox = 0")
    suspend fun names(): List<PatientNameRow>

    @Query("SELECT id, name, teacherId FROM patients WHERE teacherId = :teacherId AND deletedAt IS NULL AND isInInbox = 0")
    suspend fun namesOfTeacher(teacherId: Long): List<PatientNameRow>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(patient: PatientEntity): Long

    @Update
    suspend fun update(patient: PatientEntity)

    @Query("DELETE FROM patients WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT COUNT(*) FROM patients WHERE deletedAt IS NULL AND isInInbox = 0")
    suspend fun count(): Int

    @Query("SELECT * FROM patients WHERE teacherId = :teacherId AND name = :name AND deletedAt IS NULL AND isInInbox = 0 LIMIT 1")
    suspend fun findByName(teacherId: Long, name: String): PatientEntity?

    @Query(
        """SELECT p.*, t.name AS teacherName FROM patients p
           JOIN teachers t ON t.id = p.teacherId
           WHERE p.deletedAt IS NULL AND p.isInInbox = 0 AND p.name LIKE '%' || :q || '%' ORDER BY p.name LIMIT 50"""
    )
    suspend fun search(q: String): List<PatientDetail>
}

@Dao
interface RecordDao {
    @Query("SELECT * FROM records WHERE patientId = :patientId AND deletedAt IS NULL AND isInInbox = 0 ORDER BY visitTime DESC, createdAt DESC, id DESC")
    fun observeByPatient(patientId: Long): Flow<List<RecordEntity>>

    @Query("SELECT * FROM records WHERE id = :id AND deletedAt IS NULL AND isInInbox = 0")
    fun observeById(id: Long): Flow<RecordEntity?>

    @Query("SELECT * FROM records WHERE id = :id AND deletedAt IS NULL AND isInInbox = 0")
    suspend fun byId(id: Long): RecordEntity?

    @Query(
        """SELECT r.*, p.name AS patientName, t.name AS teacherName
           FROM records r
           JOIN patients p ON p.id = r.patientId
           JOIN teachers t ON t.id = r.teacherId
           WHERE r.id = :id AND r.deletedAt IS NULL AND r.isInInbox = 0"""
    )
    fun observeDetail(id: Long): Flow<RecordDetail?>

    @Query(
        """SELECT r.*, p.name AS patientName, t.name AS teacherName
           FROM records r
           JOIN patients p ON p.id = r.patientId
           JOIN teachers t ON t.id = r.teacherId
           WHERE r.deletedAt IS NULL AND r.isInInbox = 0
           ORDER BY r.visitTime DESC LIMIT :limit"""
    )
    fun observeRecent(limit: Int = 20): Flow<List<RecordDetail>>

    @Insert
    suspend fun insert(record: RecordEntity): Long

    @Update
    suspend fun update(record: RecordEntity)

    @Query("DELETE FROM records WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM records WHERE deletedAt IS NULL AND isInInbox = 0 ORDER BY id")
    suspend fun all(): List<RecordEntity>

    @Query("SELECT id, title, teacherId, patientId FROM records WHERE deletedAt IS NULL AND isInInbox = 0")
    suspend fun titles(): List<RecordTitleRow>

    @Query("SELECT id, title, teacherId, patientId FROM records WHERE teacherId = :teacherId AND deletedAt IS NULL AND isInInbox = 0")
    suspend fun titlesOfTeacher(teacherId: Long): List<RecordTitleRow>

    @Query("SELECT COUNT(*) FROM records WHERE deletedAt IS NULL AND isInInbox = 0")
    suspend fun count(): Int

    @Query("UPDATE records SET updatedAt = :time WHERE id = :id")
    suspend fun touch(id: Long, time: Long = System.currentTimeMillis())

    /** 关键字搜索：中文按子串匹配（LIKE），并支持标题/正文。 */
    @Query(
        """SELECT r.*, p.name AS patientName, t.name AS teacherName
           FROM records r
           JOIN patients p ON p.id = r.patientId
           JOIN teachers t ON t.id = r.teacherId
           WHERE r.deletedAt IS NULL AND r.isInInbox = 0 AND (
                 r.title LIKE '%' || :q || '%'
              OR r.content LIKE '%' || :q || '%'
              )
           ORDER BY r.visitTime DESC LIMIT 100"""
    )
    suspend fun search(q: String): List<RecordDetail>

    /** 医生详情页的局部搜索：该老师名下病历的标题/正文，以及患者姓名。 */
    @Query(
        """SELECT r.*, p.name AS patientName, t.name AS teacherName
           FROM records r
           JOIN patients p ON p.id = r.patientId
           JOIN teachers t ON t.id = r.teacherId
           WHERE r.teacherId = :teacherId AND r.deletedAt IS NULL AND r.isInInbox = 0 AND (
                 r.title LIKE '%' || :q || '%'
              OR r.content LIKE '%' || :q || '%'
              OR p.name LIKE '%' || :q || '%'
              )
           ORDER BY r.visitTime DESC LIMIT 100"""
    )
    suspend fun searchByTeacher(teacherId: Long, q: String): List<RecordDetail>

    @Query("SELECT DISTINCT r.patientId FROM records r WHERE r.teacherId = :teacherId AND r.deletedAt IS NULL AND r.isInInbox = 0")
    suspend fun patientIdsOfTeacher(teacherId: Long): List<Long>

    @Query(
        """SELECT r.*, p.name AS patientName, t.name AS teacherName
           FROM records r
           JOIN patients p ON p.id = r.patientId
           JOIN teachers t ON t.id = r.teacherId
           WHERE r.deletedAt IS NULL AND r.isInInbox = 0
           ORDER BY r.visitTime ASC, r.id ASC"""
    )
    suspend fun allDetails(): List<RecordDetail>

    @Query("UPDATE records SET mdPath = :path WHERE id = :id")
    suspend fun setMdPath(id: Long, path: String)

    @Query("SELECT * FROM records WHERE deletedBatch = :batch")
    suspend fun byDeletedBatch(batch: String): List<RecordEntity>

    /** 某位老师名下尚未删除的病历，用于软删除时把病历文件移入回收站。 */
    @Query("SELECT * FROM records WHERE teacherId = :teacherId AND deletedAt IS NULL AND isInInbox = 0")
    suspend fun allForTeacher(teacherId: Long): List<RecordEntity>

    /** 含软删除记录，彻底删除老师时用于清理文件。 */
    @Query("SELECT * FROM records WHERE teacherId = :teacherId AND isInInbox = 0")
    suspend fun everyForTeacher(teacherId: Long): List<RecordEntity>

    /** 某位患者名下尚未删除的病历。 */
    @Query("SELECT * FROM records WHERE patientId = :patientId AND deletedAt IS NULL AND isInInbox = 0")
    suspend fun allForPatient(patientId: Long): List<RecordEntity>

    /** 含软删除记录，彻底删除患者时用于清理文件。 */
    @Query("SELECT * FROM records WHERE patientId = :patientId AND isInInbox = 0")
    suspend fun everyForPatient(patientId: Long): List<RecordEntity>

    /** 同时拥有全部给定标签的病历（AND 交集）。 */
    @Query(
        """
        SELECT r.*, p.name AS patientName, t.name AS teacherName
        FROM records r
        JOIN patients p ON p.id = r.patientId
        JOIN teachers t ON t.id = r.teacherId
        WHERE r.deletedAt IS NULL AND r.isInInbox = 0 AND r.id IN (
            SELECT rt.recordId FROM record_tags rt
            WHERE rt.tagId IN (:tagIds)
            GROUP BY rt.recordId
            HAVING COUNT(DISTINCT rt.tagId) = :count
        )
        ORDER BY r.visitTime DESC, r.createdAt DESC, r.id DESC
        """
    )
    suspend fun byAllTags(tagIds: List<Long>, count: Int): List<RecordDetail>

    @Query("SELECT * FROM records WHERE deletedAt IS NOT NULL AND isInInbox = 0 AND deletedAt < :cutoff")
    suspend fun expired(cutoff: Long): List<RecordEntity>
}

@Dao
interface TagDao {
    @Query(
        """SELECT tag.*, (SELECT COUNT(*) FROM record_tags rt JOIN records r ON r.id = rt.recordId
                         WHERE rt.tagId = tag.id AND r.deletedAt IS NULL AND r.isInInbox = 0) AS recordCount
           FROM tags tag
           WHERE EXISTS (
                 SELECT 1 FROM record_tags rt JOIN records r ON r.id = rt.recordId
                 WHERE rt.tagId = tag.id AND r.deletedAt IS NULL AND r.isInInbox = 0
           )
           ORDER BY tag.name"""
    )
    fun observeAll(): Flow<List<TagWithCount>>

    @Query("SELECT * FROM tags ORDER BY name")
    suspend fun all(): List<TagEntity>

    /** 标签库：包含暂时没有被病历引用的标签，供「标签管理」使用。 */
    @Query(
        """SELECT tag.*, (SELECT COUNT(*) FROM record_tags rt JOIN records r ON r.id = rt.recordId
                         WHERE rt.tagId = tag.id AND r.deletedAt IS NULL AND r.isInInbox = 0) AS recordCount
           FROM tags tag ORDER BY tag.name"""
    )
    fun observeLibrary(): Flow<List<TagWithCount>>

    @Query("UPDATE tags SET name = :name WHERE id = :id")
    suspend fun rename(id: Long, name: String)

    @Query("SELECT tag.* FROM tags tag JOIN record_tags rt ON rt.tagId = tag.id WHERE rt.recordId = :recordId ORDER BY tag.name")
    fun observeForRecord(recordId: Long): Flow<List<TagEntity>>

    @Query("SELECT tag.* FROM tags tag JOIN record_tags rt ON rt.tagId = tag.id WHERE rt.recordId = :recordId ORDER BY tag.name")
    suspend fun forRecord(recordId: Long): List<TagEntity>

    @Query("SELECT * FROM tags WHERE name = :name LIMIT 1")
    suspend fun findByName(name: String): TagEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(tag: TagEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(tag: TagEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCross(ref: RecordTagCrossRef)

    @Query("DELETE FROM record_tags WHERE recordId = :recordId")
    suspend fun clearForRecord(recordId: Long)

    @Query("DELETE FROM record_tags WHERE recordId = :recordId AND tagId = :tagId")
    suspend fun removeCross(recordId: Long, tagId: Long)

    @Query("DELETE FROM tags WHERE id = :id")
    suspend fun delete(id: Long)

    @Transaction
    suspend fun setTags(recordId: Long, names: List<String>) {
        clearForRecord(recordId)
        names.map { it.trim() }.filter { it.isNotEmpty() }.distinct().forEach { name ->
            val existing = findByName(name)
            val id = existing?.id ?: insert(TagEntity(name = name))
            if (id > 0) insertCross(RecordTagCrossRef(recordId, id))
        }
    }
}

@Dao
interface TemplateDao {
    @Query("SELECT * FROM templates WHERE deletedAt IS NULL ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<TemplateEntity>>

    @Query("SELECT * FROM templates WHERE id = :id AND deletedAt IS NULL")
    suspend fun byId(id: Long): TemplateEntity?

    @Insert
    suspend fun insert(template: TemplateEntity): Long

    @Update
    suspend fun update(template: TemplateEntity)

    @Query("DELETE FROM templates WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT COUNT(*) FROM templates WHERE deletedAt IS NULL")
    suspend fun count(): Int

    @Query("SELECT * FROM templates WHERE name = :name AND deletedAt IS NULL")
    suspend fun byName(name: String): List<TemplateEntity>
}

@Dao
interface CustomDataDao {
    @Query("SELECT * FROM custom_herbs ORDER BY name")
    fun observeHerbs(): Flow<List<CustomHerbEntity>>

    @Query("SELECT * FROM custom_herbs ORDER BY name")
    suspend fun herbs(): List<CustomHerbEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertHerb(herb: CustomHerbEntity): Long

    @Query("DELETE FROM custom_herbs WHERE id = :id")
    suspend fun deleteHerb(id: Long)

    @Query("SELECT * FROM custom_units ORDER BY id")
    fun observeUnits(): Flow<List<CustomUnitEntity>>

    @Query("SELECT * FROM custom_units ORDER BY id")
    suspend fun units(): List<CustomUnitEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertUnit(unit: CustomUnitEntity): Long

    @Query("DELETE FROM custom_units WHERE id = :id")
    suspend fun deleteUnit(id: Long)

    @Query("SELECT * FROM custom_acupoints ORDER BY meridian, name")
    fun observeAcupoints(): Flow<List<CustomAcupointEntity>>

    @Query("SELECT * FROM custom_acupoints ORDER BY meridian, name")
    suspend fun acupoints(): List<CustomAcupointEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAcupoint(point: CustomAcupointEntity): Long

    @Query("DELETE FROM custom_acupoints WHERE id = :id")
    suspend fun deleteAcupoint(id: Long)

    @Query("SELECT * FROM custom_decoctions ORDER BY id")
    fun observeDecoctions(): Flow<List<CustomDecoctionEntity>>

    @Query("SELECT * FROM custom_decoctions ORDER BY id")
    suspend fun decoctions(): List<CustomDecoctionEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertDecoction(decoction: CustomDecoctionEntity): Long

    @Query("DELETE FROM custom_decoctions WHERE id = :id")
    suspend fun deleteDecoction(id: Long)
}

@Dao
interface CustomMedDao {
    @Query("SELECT * FROM custom_meds ORDER BY name")
    fun observeAll(): Flow<List<CustomMedEntity>>

    @Query("SELECT * FROM custom_meds ORDER BY name")
    suspend fun all(): List<CustomMedEntity>

    @Query("SELECT * FROM custom_meds WHERE name = :name LIMIT 1")
    suspend fun findByName(name: String): CustomMedEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(med: CustomMedEntity): Long

    @Update
    suspend fun update(med: CustomMedEntity)

    @Query("DELETE FROM custom_meds WHERE name = :name")
    suspend fun deleteByName(name: String)
}

@Dao
interface DraftDao {
    @Query("SELECT * FROM prescription_drafts WHERE recordId = :recordId AND kind = :kind LIMIT 1")
    suspend fun get(recordId: Long, kind: String): PrescriptionDraftEntity?

    @Query("SELECT * FROM prescription_drafts WHERE recordId = :recordId")
    fun observeForRecord(recordId: Long): Flow<List<PrescriptionDraftEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(draft: PrescriptionDraftEntity)

    @Query("DELETE FROM prescription_drafts WHERE recordId = :recordId AND kind = :kind")
    suspend fun clear(recordId: Long, kind: String)

    @Query("DELETE FROM prescription_drafts WHERE recordId = :recordId")
    suspend fun clearRecord(recordId: Long)
}

/** 回收站：软删除、按批次恢复 / 彻底删除 / 过期清理。 */
@Dao
interface TrashDao {
    @Query(
        """SELECT 'teacher' AS type, t.id AS id, t.name AS title,
                  COALESCE(t.department, '') AS subtitle, t.deletedAt AS deletedAt,
                  COALESCE(t.deletedBatch, '') AS batch
           FROM teachers t WHERE t.deletedAt IS NOT NULL AND t.isInInbox = 0
           UNION ALL
           SELECT 'patient', p.id, p.name, COALESCE(t.name, ''), p.deletedAt, COALESCE(p.deletedBatch, '')
           FROM patients p LEFT JOIN teachers t ON t.id = p.teacherId WHERE p.deletedAt IS NOT NULL AND p.isInInbox = 0
           UNION ALL
           SELECT 'record', r.id, r.title, COALESCE(p.name, ''), r.deletedAt, COALESCE(r.deletedBatch, '')
           FROM records r LEFT JOIN patients p ON p.id = r.patientId WHERE r.deletedAt IS NOT NULL AND r.isInInbox = 0
           UNION ALL
           SELECT 'template', tpl.id, tpl.name, COALESCE(tpl.description, ''), tpl.deletedAt, COALESCE(tpl.deletedBatch, '')
           FROM templates tpl WHERE tpl.deletedAt IS NOT NULL
           ORDER BY deletedAt DESC"""
    )
    fun observeTrash(): Flow<List<TrashItem>>

    @Query(
        """SELECT 'teacher' AS type, t.id AS id, t.name AS title,
                  COALESCE(t.department, '') AS subtitle, t.deletedAt AS deletedAt,
                  COALESCE(t.deletedBatch, '') AS batch
           FROM teachers t WHERE t.deletedAt IS NOT NULL AND t.isInInbox = 0
           UNION ALL
           SELECT 'patient', p.id, p.name, COALESCE(t.name, ''), p.deletedAt, COALESCE(p.deletedBatch, '')
           FROM patients p LEFT JOIN teachers t ON t.id = p.teacherId WHERE p.deletedAt IS NOT NULL AND p.isInInbox = 0
           UNION ALL
           SELECT 'record', r.id, r.title, COALESCE(p.name, ''), r.deletedAt, COALESCE(r.deletedBatch, '')
           FROM records r LEFT JOIN patients p ON p.id = r.patientId WHERE r.deletedAt IS NOT NULL AND r.isInInbox = 0
           UNION ALL
           SELECT 'template', tpl.id, tpl.name, COALESCE(tpl.description, ''), tpl.deletedAt, COALESCE(tpl.deletedBatch, '')
           FROM templates tpl WHERE tpl.deletedAt IS NOT NULL
           ORDER BY deletedAt DESC"""
    )
    suspend fun trash(): List<TrashItem>

    @Query("SELECT COUNT(*) FROM teachers WHERE deletedAt IS NOT NULL AND isInInbox = 0")
    suspend fun countTeachers(): Int

    @Query("SELECT COUNT(*) FROM patients WHERE deletedAt IS NOT NULL AND isInInbox = 0")
    suspend fun countPatients(): Int

    @Query("SELECT COUNT(*) FROM records WHERE deletedAt IS NOT NULL AND isInInbox = 0")
    suspend fun countRecords(): Int

    @Query("SELECT COUNT(*) FROM templates WHERE deletedAt IS NOT NULL")
    suspend fun countTemplates(): Int

    @Transaction
    suspend fun softDeleteTeacher(id: Long, time: Long, batch: String) {
        markTeacher(id, time, batch)
        markPatientsOfTeacher(id, time, batch)
        markRecordsOfTeacher(id, time, batch)
    }

    @Transaction
    suspend fun softDeletePatient(id: Long, time: Long, batch: String) {
        markPatient(id, time, batch)
        markRecordsOfPatient(id, time, batch)
    }

    @Query("UPDATE teachers SET deletedAt = :time, deletedBatch = :batch WHERE id = :id AND deletedAt IS NULL")
    suspend fun markTeacher(id: Long, time: Long, batch: String)

    @Query("UPDATE patients SET deletedAt = :time, deletedBatch = :batch WHERE teacherId = :teacherId AND deletedAt IS NULL")
    suspend fun markPatientsOfTeacher(teacherId: Long, time: Long, batch: String)

    @Query("UPDATE records SET deletedAt = :time, deletedBatch = :batch WHERE teacherId = :teacherId AND deletedAt IS NULL")
    suspend fun markRecordsOfTeacher(teacherId: Long, time: Long, batch: String)

    @Query("UPDATE patients SET deletedAt = :time, deletedBatch = :batch WHERE id = :id AND deletedAt IS NULL")
    suspend fun markPatient(id: Long, time: Long, batch: String)

    @Query("UPDATE records SET deletedAt = :time, deletedBatch = :batch WHERE patientId = :patientId AND deletedAt IS NULL")
    suspend fun markRecordsOfPatient(patientId: Long, time: Long, batch: String)

    @Query("UPDATE records SET deletedAt = :time, deletedBatch = :batch WHERE id IN (:ids)")
    suspend fun markRecords(ids: List<Long>, time: Long, batch: String)

    @Query("UPDATE records SET deletedAt = :time, deletedBatch = :batch WHERE id = :id AND deletedAt IS NULL")
    suspend fun markRecord(id: Long, time: Long, batch: String)

    @Query("UPDATE templates SET deletedAt = :time, deletedBatch = :batch WHERE id = :id AND deletedAt IS NULL")
    suspend fun markTemplate(id: Long, time: Long, batch: String)

    @Transaction
    suspend fun restoreBatch(batch: String) {
        restoreTeachers(batch)
        restorePatients(batch)
        restoreRecords(batch)
        restoreTemplates(batch)
    }

    @Query("UPDATE teachers SET deletedAt = NULL, deletedBatch = NULL WHERE deletedBatch = :batch")
    suspend fun restoreTeachers(batch: String)

    @Query("UPDATE patients SET deletedAt = NULL, deletedBatch = NULL WHERE deletedBatch = :batch")
    suspend fun restorePatients(batch: String)

    @Query("UPDATE records SET deletedAt = NULL, deletedBatch = NULL WHERE deletedBatch = :batch")
    suspend fun restoreRecords(batch: String)

    @Query("UPDATE templates SET deletedAt = NULL, deletedBatch = NULL WHERE deletedBatch = :batch")
    suspend fun restoreTemplates(batch: String)

    @Query("DELETE FROM records WHERE id = :id AND deletedAt IS NOT NULL")
    suspend fun purgeRecord(id: Long)

    @Query("DELETE FROM patients WHERE id = :id AND deletedAt IS NOT NULL")
    suspend fun purgePatient(id: Long)

    @Query("DELETE FROM teachers WHERE id = :id AND deletedAt IS NOT NULL")
    suspend fun purgeTeacher(id: Long)

    @Query("DELETE FROM templates WHERE id = :id AND deletedAt IS NOT NULL")
    suspend fun purgeTemplate(id: Long)

    @Transaction
    suspend fun purgeBatch(batch: String) {
        purgeRecordsBatch(batch)
        purgePatientsBatch(batch)
        purgeTeachersBatch(batch)
        purgeTemplatesBatch(batch)
    }

    @Query("DELETE FROM records WHERE deletedBatch = :batch")
    suspend fun purgeRecordsBatch(batch: String)

    @Query("DELETE FROM patients WHERE deletedBatch = :batch")
    suspend fun purgePatientsBatch(batch: String)

    @Query("DELETE FROM teachers WHERE deletedBatch = :batch")
    suspend fun purgeTeachersBatch(batch: String)

    @Query("DELETE FROM templates WHERE deletedBatch = :batch")
    suspend fun purgeTemplatesBatch(batch: String)

    @Transaction
    suspend fun purgeExpired(cutoff: Long) {
        purgeRecordsExpired(cutoff)
        purgePatientsExpired(cutoff)
        purgeTeachersExpired(cutoff)
        purgeTemplatesExpired(cutoff)
    }

    @Query("DELETE FROM records WHERE deletedAt IS NOT NULL AND deletedAt < :cutoff")
    suspend fun purgeRecordsExpired(cutoff: Long)

    @Query("DELETE FROM patients WHERE deletedAt IS NOT NULL AND deletedAt < :cutoff")
    suspend fun purgePatientsExpired(cutoff: Long)

    @Query("DELETE FROM teachers WHERE deletedAt IS NOT NULL AND deletedAt < :cutoff")
    suspend fun purgeTeachersExpired(cutoff: Long)

    @Query("DELETE FROM templates WHERE deletedAt IS NOT NULL AND deletedAt < :cutoff")
    suspend fun purgeTemplatesExpired(cutoff: Long)
}

/** 内置目录覆盖层：kind = herb / acupoint / unit / decoction / western。 */
@Dao
interface CatalogOverrideDao {
    @Query("SELECT * FROM catalog_overrides")
    fun observeAll(): Flow<List<CatalogOverrideEntity>>

    @Query("SELECT * FROM catalog_overrides")
    suspend fun all(): List<CatalogOverrideEntity>

    @Query("SELECT * FROM catalog_overrides WHERE kind = :kind")
    fun observeByKind(kind: String): Flow<List<CatalogOverrideEntity>>

    @Query("SELECT * FROM catalog_overrides WHERE kind = :kind AND name = :name LIMIT 1")
    suspend fun find(kind: String, name: String): CatalogOverrideEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(override: CatalogOverrideEntity)

    @Query("DELETE FROM catalog_overrides WHERE kind = :kind AND name = :name")
    suspend fun delete(kind: String, name: String)

    @Query("UPDATE catalog_overrides SET category = :category WHERE kind = :kind AND name = :name")
    suspend fun updateCategory(kind: String, name: String, category: String)

    @Query("DELETE FROM catalog_overrides WHERE kind = :kind")
    suspend fun clearKind(kind: String)

    @Query("DELETE FROM catalog_overrides")
    suspend fun clearAll()
}

/** ?? / ????????????? medications ?? */
@Dao
interface MedicationDao {
    @Query("SELECT * FROM medications WHERE deleted = 0 AND hidden = 0 AND kind = :kind ORDER BY genericName")
    fun observeActive(kind: String = "western"): Flow<List<MedicationEntity>>

    @Query("SELECT * FROM medications WHERE deleted = 0 ORDER BY genericName")
    fun observeAll(): Flow<List<MedicationEntity>>

    @Query("SELECT * FROM medications WHERE deleted = 0 AND hidden = 0 AND kind = :kind")
    suspend fun allActive(kind: String = "western"): List<MedicationEntity>

    @Query("SELECT * FROM medications WHERE id IN (:ids)")
    suspend fun byIds(ids: List<Long>): List<MedicationEntity>

    @Query("SELECT * FROM medications WHERE id = :id")
    suspend fun byId(id: Long): MedicationEntity?

    @Query("SELECT COUNT(*) FROM medications WHERE builtin = 1 AND kind = :kind")
    suspend fun builtinCount(kind: String = "western"): Int

    @Query("SELECT * FROM medications WHERE genericName = :name LIMIT 1")
    suspend fun findByName(name: String): MedicationEntity?

    @Query("SELECT * FROM medications WHERE brandNames != ''")
    suspend fun withBrands(): List<MedicationEntity>

    @Query("UPDATE medications SET brandNames = :brands, brandPinyin = :pinyin WHERE id = :id")
    suspend fun updateBrands(id: Long, brands: String, pinyin: String)

    @Query("SELECT * FROM medications WHERE genericName = :name AND kind = :kind LIMIT 1")
    suspend fun findByKindAndName(name: String, kind: String): MedicationEntity?

    @Insert
    suspend fun insert(med: MedicationEntity): Long

    @Insert
    suspend fun insertAll(items: List<MedicationEntity>)

    @Update
    suspend fun update(med: MedicationEntity)

    @Query("UPDATE medications SET hidden = :hidden, updatedAt = :now WHERE id = :id")
    suspend fun setHidden(id: Long, hidden: Boolean, now: Long)

    @Query("UPDATE medications SET deleted = 1, updatedAt = :now WHERE id = :id")
    suspend fun softDelete(id: Long, now: Long)

    @Query("UPDATE medications SET deleted = 0, hidden = :hidden, updatedAt = :now WHERE id = :id")
    suspend fun restore(id: Long, hidden: Boolean, now: Long)

    @Query("DELETE FROM medications WHERE id = :id AND builtin = 0")
    suspend fun deleteCustom(id: Long)

    @Query("DELETE FROM medications WHERE kind = :kind AND builtin = 0")
    suspend fun deleteCustomKind(kind: String)

    @Query("UPDATE medications SET hidden = 0, deleted = 0, updatedAt = :now WHERE kind = :kind AND builtin = 1")
    suspend fun restoreBuiltinKind(kind: String, now: Long)

    @androidx.room.Transaction
    suspend fun resetKind(kind: String, now: Long) {
        deleteCustomKind(kind)
        restoreBuiltinKind(kind, now)
    }

    @Query("UPDATE medications SET usageCount = usageCount + 1 WHERE id = :id")
    suspend fun touchUsage(id: Long)
}

/** 目录条目的多别名（含拼音），按 kind + name 归属。 */
@Dao
interface CatalogAliasDao {
    @Query("SELECT * FROM catalog_aliases")
    fun observeAll(): Flow<List<CatalogAliasEntity>>

    @Query("SELECT * FROM catalog_aliases")
    suspend fun all(): List<CatalogAliasEntity>

    @Query("SELECT * FROM catalog_aliases WHERE kind = :kind AND name = :name ORDER BY alias")
    suspend fun forEntry(kind: String, name: String): List<CatalogAliasEntity>

    @Query("SELECT * FROM catalog_aliases WHERE kind = :kind ORDER BY name, alias")
    suspend fun forKind(kind: String): List<CatalogAliasEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(rows: List<CatalogAliasEntity>)

    @Query("DELETE FROM catalog_aliases WHERE kind = :kind AND name = :name AND alias = :alias")
    suspend fun delete(kind: String, name: String, alias: String)

    @Query("DELETE FROM catalog_aliases WHERE kind = :kind AND name = :name")
    suspend fun clearEntry(kind: String, name: String)

    @Query("DELETE FROM catalog_aliases WHERE kind = :kind")
    suspend fun clearKind(kind: String)
}

/** 分享收件箱：暂存外部导入的分享包，移入主列表后标记 moved。 */
@Dao
interface InboxDao {
    @Query("SELECT * FROM inbox_items WHERE status = 'pending' ORDER BY createdAt DESC")
    fun observePending(): Flow<List<InboxItemEntity>>

    @Query("SELECT * FROM inbox_items WHERE status = 'pending' ORDER BY createdAt DESC")
    suspend fun pending(): List<InboxItemEntity>

    @Query("SELECT * FROM inbox_items WHERE id = :id")
    suspend fun byId(id: Long): InboxItemEntity?

    @Query("SELECT COUNT(*) FROM inbox_items WHERE status = 'pending'")
    fun observePendingCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: InboxItemEntity): Long

    @Query("UPDATE inbox_items SET packagePath = :path WHERE id = :id")
    suspend fun markPath(id: Long, path: String)

    @Query("UPDATE inbox_items SET status = 'moved' WHERE id = :id")
    suspend fun markMoved(id: Long)

    @Query("UPDATE inbox_items SET status = :status WHERE id = :id")
    suspend fun setStatus(id: Long, status: String)

    @Query("DELETE FROM inbox_items WHERE id = :id")
    suspend fun delete(id: Long)

    // ---------- 收件箱数据的隔离查询（不参与主列表） ----------
    @Query("SELECT * FROM teachers WHERE isInInbox = 1 AND deletedAt IS NULL ORDER BY inboxBatch DESC, name")
    suspend fun inboxTeachers(): List<TeacherEntity>

    @Query("SELECT * FROM patients WHERE isInInbox = 1 AND deletedAt IS NULL ORDER BY teacherId, name")
    suspend fun inboxPatients(): List<PatientEntity>

    @Query("SELECT * FROM records WHERE isInInbox = 1 AND deletedAt IS NULL ORDER BY patientId, visitTime DESC")
    suspend fun inboxRecords(): List<RecordEntity>

    @Query("SELECT * FROM records WHERE isInInbox = 1 AND inboxBatch = :batch")
    suspend fun inboxRecordsOfBatch(batch: String): List<RecordEntity>

    @Query("SELECT COUNT(*) FROM teachers WHERE isInInbox = 1 AND inboxBatch = :batch")
    suspend fun countInboxTeachers(batch: String): Int

    @Query("SELECT COUNT(*) FROM patients WHERE isInInbox = 1 AND inboxBatch = :batch")
    suspend fun countInboxPatients(batch: String): Int

    @Query("SELECT COUNT(*) FROM records WHERE isInInbox = 1 AND inboxBatch = :batch")
    suspend fun countInboxRecords(batch: String): Int

    @Query("UPDATE teachers SET isInInbox = 0, inboxBatch = NULL WHERE inboxBatch = :batch AND isInInbox = 1")
    suspend fun releaseTeachers(batch: String)

    @Query("UPDATE patients SET isInInbox = 0, inboxBatch = NULL WHERE inboxBatch = :batch AND isInInbox = 1")
    suspend fun releasePatients(batch: String)

    @Query("UPDATE records SET isInInbox = 0, inboxBatch = NULL WHERE inboxBatch = :batch AND isInInbox = 1")
    suspend fun releaseRecords(batch: String)

    @Query("DELETE FROM records WHERE inboxBatch = :batch AND isInInbox = 1")
    suspend fun purgeInboxRecords(batch: String)

    @Query("DELETE FROM patients WHERE inboxBatch = :batch AND isInInbox = 1")
    suspend fun purgeInboxPatients(batch: String)

    @Query("DELETE FROM teachers WHERE inboxBatch = :batch AND isInInbox = 1")
    suspend fun purgeInboxTeachers(batch: String)

    @Transaction
    suspend fun releaseBatch(batch: String) {
        releaseTeachers(batch)
        releasePatients(batch)
        releaseRecords(batch)
    }

    @Transaction
    suspend fun purgeBatch(batch: String) {
        purgeInboxRecords(batch)
        purgeInboxPatients(batch)
        purgeInboxTeachers(batch)
    }
}

