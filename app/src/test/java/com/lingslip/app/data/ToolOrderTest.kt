package com.lingslip.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ToolOrderTest {

    @Test
    fun `default order covers every toolbar id`() {
        assertEquals(20, ToolOrder.ids.size)
        assertEquals("有序列表", ToolOrder.labels["ordered"])
        assertEquals("无序列表", ToolOrder.labels["bullet"])
        assertTrue(
            ToolOrder.ids.indexOf("ordered") == ToolOrder.ids.indexOf("bullet") + 1
        )
        assertEquals(ToolOrder.ids.toSet(), ToolOrder.labels.keys.toSet())
        listOf("paragraph", "bold", "table", "image", "herb", "acupoint").forEach {
            assertEquals(it, ToolOrder.ids.first { id -> id == it })
        }
    }

    @Test
    fun `saved order is preserved and missing ids appended`() {
        val parsed = ToolOrder.parse("herb,bold,table")
        assertEquals(listOf("herb", "bold", "table"), parsed.take(3))
        assertEquals(ToolOrder.ids.toSet(), parsed.toSet())
        assertEquals(ToolOrder.ids.size, parsed.size)
    }

    @Test
    fun `unknown and duplicate ids are ignored`() {
        val parsed = ToolOrder.parse("camera,camera,unknown,,acupoint")
        assertEquals("camera", parsed.first())
        assertEquals("acupoint", parsed[1])
        assertEquals(ToolOrder.ids.size, parsed.size)
        assertEquals(ToolOrder.ids.toSet(), parsed.toSet())
    }

    @Test
    fun `missing ordered is inserted right after bullet`() {
        val parsed = ToolOrder.parse("paragraph,bullet,quote")
        assertEquals("bullet", parsed[1])
        assertEquals("ordered", parsed[2])
        assertEquals("quote", parsed[3])
    }

    @Test
    fun `blank value falls back to default order`() {
        assertEquals(ToolOrder.ids, ToolOrder.parse(""))
        assertEquals(ToolOrder.ids, ToolOrder.parse("   "))
    }

    @Test
    fun `labels are human readable chinese`() {
        assertEquals("中药处方", ToolOrder.label("herb"))
        assertEquals("针灸处方", ToolOrder.label("acupoint"))
        assertEquals("西药处方", ToolOrder.label("western"))
        assertEquals("未知", ToolOrder.label("未知"))
        assertEquals(ToolOrder.ids.toSet(), ToolOrder.labels.keys.toSet())
        // 设置页与工具栏都不得出现英文 key（如 western / herb）。
        assertTrue(ToolOrder.labels.values.none { v -> v.any { it in 'a'..'z' || it in 'A'..'Z' } })
    }
}
