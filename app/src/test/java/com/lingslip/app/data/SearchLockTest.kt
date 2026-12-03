package com.lingslip.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchLockTest {

    private fun record(id: Long, title: String, content: String, patient: String = "张三", doctor: String = "李医生"): RecordDetail {
        val now = 1_700_000_000_000L + id
        return RecordDetail(
            record = RecordEntity(
                id = id,
                teacherId = 1,
                patientId = 1,
                visitTime = now,
                title = title,
                content = content,
                createdAt = now,
                updatedAt = now
            ),
            patientName = patient,
            teacherName = doctor
        )
    }

    private fun titles(list: List<RecordDetail>): List<String> = list.map { it.record.title }

    @Test
    fun chineseQueryMatchesTitleAndContent() {
        val records = listOf(
            record(1, "复诊", "头痛好转，黄芪 15g"),
            record(2, "初诊", "咳嗽三天")
        )
        assertEquals(listOf("复诊"), titles(SearchLock.filter(records, "黄芪")))
        assertEquals(listOf("初诊"), titles(SearchLock.filter(records, "咳嗽")))
        assertEquals(listOf("复诊"), titles(SearchLock.filter(records, "复诊")))
    }

    @Test
    fun pinyinOnlyMatchesTitleNotContent() {
        val records = listOf(
            record(1, "白术", "方中黄芪 15g"),
            record(2, "咳嗽", "白术 10g")
        )
        assertEquals(listOf("白术"), titles(SearchLock.filter(records, "baizhu")))
        assertEquals(listOf("白术"), titles(SearchLock.filter(records, "bz")))
    }

    @Test
    fun neverFallsBackToPatientOrDoctorName() {
        val records = listOf(record(1, "复诊", "无特殊"))
        assertTrue(SearchLock.filter(records, "zhangsan").isEmpty())
        assertTrue(SearchLock.filter(records, "张三").isEmpty())
        assertTrue(SearchLock.filter(records, "lisheng").isEmpty())
        assertTrue(SearchLock.filter(records, "李医生").isEmpty())
    }

    @Test
    fun emptyQueryKeepsLockedSet() {
        val records = listOf(record(1, "甲", ""), record(2, "乙", ""))
        assertEquals(listOf("甲", "乙"), titles(SearchLock.filter(records, "  ")))
    }
}
