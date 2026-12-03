package com.lingslip.app.data

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/**
 * 回收站的按条目操作：与 TrashDao 的「按批次」不同，这里全部按单条 id 处理，
 * 避免一次删除/恢复整批数据，并保证级联删除时不留下孤儿。
 */
@Dao
interface TrashCascadeDao {

    @Query("SELECT * FROM teachers")
    suspend fun allTeachersAny(): List<TeacherEntity>

    @Query("SELECT * FROM patients")
    suspend fun allPatientsAny(): List<PatientEntity>

    @Query("SELECT * FROM records")
    suspend fun allRecordsAny(): List<RecordEntity>

    @Query("SELECT * FROM templates")
    suspend fun allTemplatesAny(): List<TemplateEntity>

    @Query("UPDATE teachers SET deletedAt = NULL, deletedBatch = NULL WHERE id = :id")
    suspend fun restoreTeacher(id: Long)

    @Query("UPDATE patients SET deletedAt = NULL, deletedBatch = NULL WHERE id = :id")
    suspend fun restorePatient(id: Long)

    @Query("UPDATE records SET deletedAt = NULL, deletedBatch = NULL WHERE id = :id")
    suspend fun restoreRecord(id: Long)

    @Query("UPDATE templates SET deletedAt = NULL, deletedBatch = NULL WHERE id = :id")
    suspend fun restoreTemplate(id: Long)

    @Query("SELECT * FROM records WHERE teacherId = :teacherId")
    suspend fun recordsOfTeacherAny(teacherId: Long): List<RecordEntity>

    @Query("SELECT * FROM records WHERE patientId = :patientId")
    suspend fun recordsOfPatientAny(patientId: Long): List<RecordEntity>

    @Query("DELETE FROM records WHERE teacherId = :teacherId")
    suspend fun deleteRecordsOfTeacher(teacherId: Long)

    @Query("DELETE FROM patients WHERE teacherId = :teacherId")
    suspend fun deletePatientsOfTeacher(teacherId: Long)

    @Query("DELETE FROM teachers WHERE id = :id")
    suspend fun deleteTeacher(id: Long)

    @Query("DELETE FROM records WHERE patientId = :patientId")
    suspend fun deleteRecordsOfPatient(patientId: Long)

    @Query("DELETE FROM patients WHERE id = :id")
    suspend fun deletePatient(id: Long)

    @Query("DELETE FROM records WHERE id = :id")
    suspend fun deleteRecord(id: Long)

    @Query("DELETE FROM templates WHERE id = :id")
    suspend fun deleteTemplate(id: Long)

    @Transaction
    suspend fun purgeTeacherCascade(id: Long) {
        deleteRecordsOfTeacher(id)
        deletePatientsOfTeacher(id)
        deleteTeacher(id)
    }

    @Transaction
    suspend fun purgePatientCascade(id: Long) {
        deleteRecordsOfPatient(id)
        deletePatient(id)
    }
}

/** 收件箱列表：已导入(imported)与待确认(pending)都要显示。 */
@Dao
interface InboxListDao {
    @Query("SELECT * FROM inbox_items WHERE status IN ('pending', 'imported') ORDER BY createdAt DESC")
    fun observeItems(): Flow<List<InboxItemEntity>>

    @Query("SELECT COUNT(*) FROM inbox_items WHERE status IN ('pending', 'imported')")
    fun observeItemCount(): Flow<Int>
}
