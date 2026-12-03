package com.lingslip.app.editor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BlockBackspaceTest {

    @Test
    fun `list like blocks can downgrade`() {
        listOf(BlockType.BULLET, BlockType.NUMBER, BlockType.TODO, BlockType.QUOTE).forEach {
            assertTrue("$it should downgrade", BlockBackspace.canDowngrade(it))
        }
    }

    @Test
    fun `paragraph cannot downgrade and is deleted instead`() {
        assertFalse(BlockBackspace.canDowngrade(BlockType.PARAGRAPH))
        assertTrue(BlockBackspace.shouldDelete(BlockType.PARAGRAPH))
        assertFalse(BlockBackspace.shouldDelete(BlockType.BULLET))
    }

    @Test
    fun `downgrade keeps text but clears checked state`() {
        val todo = Block(type = BlockType.TODO, text = "", checked = true)
        val result = BlockBackspace.downgrade(todo)
        assertEquals(BlockType.PARAGRAPH, result.type)
        assertEquals("", result.text)
        assertFalse(result.checked)
    }
}
