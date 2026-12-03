package com.lingslip.app.editor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * 校验 `assets/guide.md` 能被病历编辑器同一套 Markdown 解析器还原：
 * 标题层级、加粗与 GFM 表格都必须在只读渲染前就解析成结构化块。
 */
class GuideAssetTest {

    private fun parseGuide(): List<Block> {
        val candidates = listOf(
            File("src/main/assets/guide.md"),
            File("app/src/main/assets/guide.md")
        )
        val file = candidates.firstOrNull { it.exists() }
        assertTrue("guide.md 未找到", file != null)
        return MarkdownCodec.parse(file!!.readText())
    }

    @Test
    fun titleAndSectionsAreHeadings() {
        val blocks = parseGuide()
        val h1 = blocks.filter { it.type == BlockType.H1 }
        assertTrue("应至少有一个一级标题", h1.any { it.text.contains("青苓笺使用指南") })
        val sections = blocks.filter { it.type == BlockType.H2 }.map { it.text }
        assertTrue(sections.any { it.contains("设置页") })
        assertTrue(sections.any { it.contains("分享与收件箱") })
    }

    @Test
    fun herbTableIsFourColumnsCentered() {
        val tables = parseGuide().filter { it.type == BlockType.TABLE }
        assertTrue("至少应解析出两张表格，实际 ${tables.size}", tables.size >= 2)
        val herb = tables.first { it.rows.first().size == 4 }
        assertEquals("中药表应为 4 列", 4, herb.rows.first().size)
        assertTrue("中药表至少两行", herb.rows.size >= 2)
        assertTrue(herb.rows.flatten().any { it.contains("人参") })
    }

    @Test
    fun westernTableIsTwoColumns() {
        val tables = parseGuide().filter { it.type == BlockType.TABLE }
        val western = tables.first { it.rows.first().size == 2 }
        assertEquals(2, western.rows.first().size)
        assertTrue(western.rows.flatten().any { it.contains("硝酸甘油") })
    }

    @Test
    fun boldMarkersBecomeSpans() {
        val blocks = parseGuide()
        val target = blocks.first { it.text.startsWith("主题设置") }
        assertTrue("主题设置应带加粗区段", target.spans.any { it.bold })
        assertTrue("加粗不应残留星号", !target.text.contains("**"))
    }
}
