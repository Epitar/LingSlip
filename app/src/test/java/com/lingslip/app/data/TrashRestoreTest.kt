package com.lingslip.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 回收站「智能连带恢复」的单元测试：
 * 只选下级时必须自动补回仍在回收站的上级，上级缺失时必须失败。
 */
class TrashRestoreTest {

    private val nodes = listOf(
        // 已删除的树：医生 1 → 患者 10 → 病历 100
        TrashNode(TrashKind.TEACHER, 1L, null, deleted = true),
        TrashNode(TrashKind.PATIENT, 10L, 1L, deleted = true),
        TrashNode(TrashKind.RECORD, 100L, 10L, deleted = true),
        // 正常存在的树：医生 2 → 患者 20 → 病历 200
        TrashNode(TrashKind.TEACHER, 2L, null, deleted = false),
        TrashNode(TrashKind.PATIENT, 20L, 2L, deleted = false),
        TrashNode(TrashKind.RECORD, 200L, 20L, deleted = false),
        // 孤儿：患者 30 的医生 3 已被彻底删除
        TrashNode(TrashKind.PATIENT, 30L, 3L, deleted = true)
    )

    @Test
    fun restoringPatientRestoresItsTeacherFirst() {
        val plan = TrashPlanner.plan(listOf(TrashKind.PATIENT to 10L), nodes)
        assertEquals(listOf(1L), plan.teacherIds)
        assertEquals(listOf(10L), plan.patientIds)
        assertEquals(listOf(100L), plan.recordIds)
        assertTrue(plan.failures.isEmpty())
        assertEquals(3, plan.restoreCount)
    }

    @Test
    fun restoringRecordRestoresWholeChain() {
        val plan = TrashPlanner.plan(listOf(TrashKind.RECORD to 100L), nodes)
        assertEquals(listOf(1L), plan.teacherIds)
        assertEquals(listOf(10L), plan.patientIds)
        assertEquals(listOf(100L), plan.recordIds)
    }

    @Test
    fun restoringRecordWithLiveParentsDoesNotTouchThem() {
        val plan = TrashPlanner.plan(listOf(TrashKind.RECORD to 200L), nodes)
        assertTrue(plan.teacherIds.isEmpty())
        assertTrue(plan.patientIds.isEmpty())
        assertEquals(listOf(200L), plan.recordIds)
    }

    @Test
    fun restoringTeacherCascadesPatientsAndRecords() {
        val plan = TrashPlanner.plan(listOf(TrashKind.TEACHER to 1L), nodes)
        assertEquals(listOf(1L), plan.teacherIds)
        assertEquals(listOf(10L), plan.patientIds)
        assertEquals(listOf(100L), plan.recordIds)
    }

    @Test
    fun orphanPatientReportsMissingParent() {
        val plan = TrashPlanner.plan(listOf(TrashKind.PATIENT to 30L), nodes)
        assertEquals(listOf(TrashPlanner.MISSING_PARENT_MESSAGE), plan.failures)
        assertTrue(plan.patientIds.isEmpty())
        assertEquals(0, plan.restoreCount)
    }

    @Test
    fun multipleSelectionsAreDeduplicated() {
        val plan = TrashPlanner.plan(
            listOf(TrashKind.PATIENT to 10L, TrashKind.RECORD to 100L, TrashKind.TEACHER to 1L),
            nodes
        )
        assertEquals(listOf(1L), plan.teacherIds)
        assertEquals(listOf(10L), plan.patientIds)
        assertEquals(listOf(100L), plan.recordIds)
    }
}
