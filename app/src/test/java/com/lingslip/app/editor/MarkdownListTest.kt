package com.lingslip.app.editor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Markdown 多行列表：每一行都必须带前缀，并能解析回独立块。 */
class MarkdownListTest {

    @Test
    fun multilineBulletSerializesEveryLine() {
        val block = Block(type = BlockType.BULLET, text = "头痛\n失眠")
        val md = MarkdownCodec.serialize(listOf(block))
        assertTrue(md.contains("- 头痛"))
        assertTrue(md.contains("- 失眠"))
        val parsed = MarkdownCodec.parse(md)
        assertEquals(2, parsed.size)
        assertEquals(listOf("头痛", "失眠"), parsed.map { it.text })
        assertTrue(parsed.all { it.type == BlockType.BULLET })
    }

    @Test
    fun multilineOrderedSerializesWithNumbers() {
        val block = Block(type = BlockType.NUMBER, text = "初诊\n复诊\n三诊")
        val md = MarkdownCodec.serialize(listOf(block))
        assertTrue(md.contains("1. 初诊"))
        assertTrue(md.contains("2. 复诊"))
        assertTrue(md.contains("3. 三诊"))
        val parsed = MarkdownCodec.parse(md)
        assertEquals(3, parsed.size)
        assertTrue(parsed.all { it.type == BlockType.NUMBER })
    }

    @Test
    fun orderedNumbersContinueAcrossBlocks() {
        val first = Block(type = BlockType.NUMBER, text = "甲")
        val second = Block(type = BlockType.NUMBER, text = "乙")
        val md = MarkdownCodec.serialize(listOf(first, second))
        assertTrue(md.contains("1. 甲"))
        assertTrue(md.contains("2. 乙"))
    }

    @Test
    fun quoteKeepsOneMarkerPerLine() {
        val block = Block(type = BlockType.QUOTE, text = "甲\n乙")
        val md = MarkdownCodec.serialize(listOf(block))
        assertTrue(md.contains("> 甲"))
        assertTrue(md.contains("> 乙"))
        val parsed = MarkdownCodec.parse(md)
        assertEquals(2, parsed.size)
        assertTrue(parsed.all { it.type == BlockType.QUOTE })
    }
}
