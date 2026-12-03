package com.lingslip.app.editor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 回车/粘贴的块拆分纯逻辑。 */
class BlockSplitTest {

    @Test
    fun splitParagraphCreatesTwoBlocks() {
        val block = Blocks.paragraph("abcdef")
        val pair = BlockSplitter.split(block, 3, nextId = "b2")
        requireNotNull(pair)
        assertEquals("abc", pair.first.text)
        assertEquals("def", pair.second.text)
        assertEquals(BlockType.PARAGRAPH, pair.second.type)
        assertEquals("b2", pair.second.id)
    }

    @Test
    fun splitBulletKeepsListType() {
        val block = Block(type = BlockType.BULLET, text = "头痛")
        val pair = BlockSplitter.split(block, 1, nextId = "b2")
        requireNotNull(pair)
        assertEquals("头", pair.first.text)
        assertEquals("痛", pair.second.text)
        assertEquals(BlockType.BULLET, pair.second.type)
    }

    @Test
    fun emptyListItemExitsToListFreeParagraph() {
        val block = Block(type = BlockType.BULLET, text = "")
        assertNull(BlockSplitter.split(block, 0))
        assertTrue(BlockSplitter.shouldExit(block))
    }

    @Test
    fun splitShiftsSpans() {
        val block = Blocks.paragraph("黄芪 15g").copy(
            spans = listOf(Span(0, 2, bold = true))
        )
        val pair = BlockSplitter.split(block, 3, nextId = "b2")
        requireNotNull(pair)
        assertEquals(listOf(Span(0, 2, bold = true)), pair.first.spans)
        assertTrue(pair.second.spans.isEmpty())
    }

    @Test
    fun pasteMultilineSplitsIntoBlocks() {
        val block = Blocks.paragraph("")
        val blocks = BlockSplitter.splitLines(block, "甲\r\n乙\n丙")
        assertEquals(3, blocks.size)
        assertEquals(listOf("甲", "乙", "丙"), blocks.map { it.text })
    }

    @Test
    fun headingSplitFallsBackToParagraph() {
        val block = Blocks.heading(1, "主诉")
        val pair = BlockSplitter.split(block, 2, nextId = "b2")
        requireNotNull(pair)
        assertEquals(BlockType.H1, pair.first.type)
        assertEquals(BlockType.PARAGRAPH, pair.second.type)
    }
}
