package com.lingslip.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchIsolationTest {

    private fun detail(title: String, content: String, patient: String = "张三", teacher: String = "李医生"): RecordDetail {
        val record = RecordEntity(
            id = 1L,
            teacherId = 1L,
            patientId = 1L,
            visitTime = 0L,
            title = title,
            content = content,
            createdAt = 0L,
            updatedAt = 0L
        )
        return RecordDetail(record = record, patientName = patient, teacherName = teacher)
    }

    @Test
    fun `patient and doctor names never match the record search`() {
        val list = listOf(detail("复诊记录", "舌淡红，脉细"))
        assertTrue(SearchLock.filter(list, "张三").isEmpty())
        assertTrue(SearchLock.filter(list, "李医生").isEmpty())
    }

    @Test
    fun `chinese query matches title and body`() {
        val list = listOf(detail("复诊记录", "舌淡红，脉细"))
        assertEquals(1, SearchLock.filter(list, "舌淡红").size)
        assertEquals(1, SearchLock.filter(list, "复诊").size)
    }

    @Test
    fun `latin query only matches titles`() {
        val list = listOf(detail("FollowUp", "舌淡红，脉细"))
        assertEquals(1, SearchLock.filter(list, "foll").size)
        assertEquals(0, SearchLock.filter(list, "fu").size)
    }
}
