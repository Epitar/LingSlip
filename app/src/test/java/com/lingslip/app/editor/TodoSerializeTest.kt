package com.lingslip.app.editor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 待办块的 Markdown 序列化与反解析。 */
class TodoSerializeTest {

    @Test
    fun uncheckedTodoSerializes() {
        val block = Block(type = BlockType.TODO, text = "交代忌口", checked = false)
        val md = MarkdownCodec.serialize(listOf(block))
        assertEquals("- [ ] 交代忌口", md.trim())
    }

    @Test
    fun checkedTodoSerializes() {
        val block = Block(type = BlockType.TODO, text = "称重", checked = true)
        val md = MarkdownCodec.serialize(listOf(block))
        assertEquals("- [x] 称重", md.trim())
    }

    @Test
    fun roundTripKeepsCheckedState() {
        val md = "- [ ] 甲\n- [x] 乙"
        val parsed = MarkdownCodec.parse(md)
        assertEquals(2, parsed.size)
        assertTrue(parsed.all { it.type == BlockType.TODO })
        assertFalse(parsed[0].checked)
        assertTrue(parsed[1].checked)
        assertEquals("乙", parsed[1].text)
    }

    @Test
    fun checkedTodoHasStrikeStyleInRender() {
        // 渲染层用 checked 决定删除线/灰色，序列化不应把 ~~ 混入正文。
        val md = MarkdownCodec.serialize(
            listOf(Block(type = BlockType.TODO, text = "复诊", checked = true))
        )
        assertFalse(md.contains("~~"))
        assertTrue(md.contains("- [x] 复诊"))
    }
}
