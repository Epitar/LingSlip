package com.lingslip.app.ui.components

import com.lingslip.app.data.RecordEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class CalendarMonthTest {

    private fun record(id: Long, visitTime: Long) = RecordEntity(
        id = id,
        teacherId = 1,
        patientId = 1,
        visitTime = visitTime,
        title = "t$id",
        content = ""
    )

    private fun millis(year: Int, month: Int, day: Int): Long = Calendar.getInstance().apply {
        clear()
        set(year, month, day, 9, 0, 0)
    }.timeInMillis

    @Test
    fun `grid always has forty two cells`() {
        val cells = CalendarMonth.build(2026, 10, emptySet())
        assertEquals(42, cells.size)
    }

    @Test
    fun `november 2026 starts on sunday with six leading blanks`() {
        // 2026-11-01 是周日；周一为第一列，因此前面补 6 格。
        val cells = CalendarMonth.build(2026, 10, emptySet())
        assertEquals(6, cells.indexOfFirst { it.inMonth })
        assertEquals(1, cells[6].dayOfMonth)
        assertTrue(cells.take(6).none { it.inMonth })
        assertEquals(30, cells.count { it.inMonth })
    }

    @Test
    fun `leap year february has twenty nine days`() {
        val cells = CalendarMonth.build(2024, 1, emptySet())
        assertEquals(29, cells.count { it.inMonth })
    }

    @Test
    fun `visit keys mark only visit days`() {
        val records = listOf(record(1, millis(2026, 10, 9)), record(2, millis(2026, 10, 9)))
        val keys = CalendarMonth.visitKeys(records)
        assertEquals(setOf("2026-11-09"), keys)
    }

    @Test
    fun `latest month follows last visit`() {
        val records = listOf(record(1, millis(2026, 0, 5)), record(2, millis(2026, 10, 20)))
        val (year, month) = CalendarMonth.latestMonth(records)
        assertEquals(2026, year)
        assertEquals(10, month)
    }

    @Test
    fun `empty records fall back to current month`() {
        val now = Calendar.getInstance()
        val (year, month) = CalendarMonth.latestMonth(emptyList())
        assertEquals(now.get(Calendar.YEAR), year)
        assertEquals(now.get(Calendar.MONTH), month)
    }
}
