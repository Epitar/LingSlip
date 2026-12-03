package com.lingslip.app.editor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkdownCodecTest {

    @Test
    fun `herb table is four columns and centered`() {
        val items = listOf(
            PrescriptionItem("黄芪", "15", "g"),
            PrescriptionItem("附子", "10", "g", "先煎"),
            PrescriptionItem("当归", "9", "g"),
            PrescriptionItem("川芎", "6", "g"),
            PrescriptionItem("白芍", "12", "g")
        )
        val table = Blocks.herbTable(items)
        assertEquals(2, table.rows.size)
        assertTrue(table.rows.all { it.size == 4 })
        assertEquals("黄芪 15g", table.rows[0][0])
        assertEquals("附子 10g （先煎）", table.rows[0][1])
        assertEquals("", table.rows[1][3])

        val md = MarkdownCodec.serialize(listOf(table))
        assertTrue(md.contains("| :---: | :---: | :---: | :---: |"))
        assertTrue(md.contains("| 黄芪 15g | 附子 10g （先煎） | 当归 9g | 川芎 6g |"))
        assertTrue(md.contains("| 白芍 12g |  |  |  |"))

        val parsed = MarkdownCodec.parse(md)
        val parsedTable = parsed.filter { it.type == BlockType.TABLE }.first()
        assertEquals(4, parsedTable.rows[0].size)
        assertEquals("附子 10g （先煎）", parsedTable.rows[0][1])
        assertEquals("白芍 12g", parsedTable.rows[1][0])
    }

    @Test
    fun `inline bold and italic round trip`() {
        val block = Block(
            type = BlockType.PARAGRAPH,
            text = "舌淡红，苔薄白",
            spans = listOf(Span(0, 3, bold = true), Span(4, 6, italic = true))
        )
        val md = MarkdownCodec.serialize(listOf(block))
        assertTrue(md.contains("**舌淡红**，*苔薄*白"))

        val back = MarkdownCodec.parse(md).first()
        assertEquals("舌淡红，苔薄白", back.text)
        assertTrue(back.spans.any { it.bold && back.text.substring(it.start, it.end) == "舌淡红" })
        assertTrue(back.spans.any { it.italic && back.text.substring(it.start, it.end) == "苔薄" })
    }

    @Test
    fun `acupoints use chinese enumeration comma`() {
        assertEquals("合谷、百会、足三里", Blocks.acupointText(listOf("合谷", "百会", "足三里")))
        val block = Blocks.paragraph(Blocks.acupointText(listOf("合谷", "百会")))
        assertEquals("合谷、百会", MarkdownCodec.parse(MarkdownCodec.serialize(listOf(block))).first().text)
    }

    @Test
    fun `headings lists quotes and dividers round trip`() {
        val blocks = listOf(
            Blocks.heading(1, "初诊"),
            Blocks.heading(2, "主诉"),
            Block(type = BlockType.BULLET, text = "乏力"),
            Block(type = BlockType.QUOTE, text = "《伤寒论》"),
            Block(type = BlockType.DIVIDER)
        )
        val parsed = MarkdownCodec.parse(MarkdownCodec.serialize(blocks))
        assertEquals(BlockType.H1, parsed[0].type)
        assertEquals("初诊", parsed[0].text)
        assertEquals(BlockType.H2, parsed[1].type)
        assertEquals(BlockType.BULLET, parsed[2].type)
        assertEquals(BlockType.QUOTE, parsed[3].type)
        assertEquals(BlockType.DIVIDER, parsed[4].type)
    }

    @Test
    fun `table cells escape pipes`() {
        val table = Blocks.table(listOf(listOf("a|b", "c"), listOf("d", "e")))
        val md = MarkdownCodec.serialize(listOf(table))
        assertTrue(md.contains("a\\|b"))
        val parsed = MarkdownCodec.parse(md).first { it.type == BlockType.TABLE }
        assertEquals("a|b", parsed.rows[0][0])
    }

    @Test
    fun `western table is two centered columns and skips blank fields`() {
        val items = listOf(
            WesternItem("阿莫西林", "胶囊", "0.25g", "2盒"),
            WesternItem("布洛芬", "片剂", "", "1盒"),
            WesternItem("维生素C", "", "", "")
        )
        val table = Blocks.westernTable(items)
        assertEquals(3, table.rows.size)
        assertTrue(table.rows.all { it.size == 2 })
        assertEquals("阿莫西林", table.rows[0][0])
        assertEquals("胶囊 0.25g 2盒", table.rows[0][1])
        assertEquals("片剂 1盒", table.rows[1][1])
        assertEquals("", table.rows[2][1])

        val md = MarkdownCodec.serialize(listOf(table))
        assertTrue(md.contains("| :---: | :---: |"))
        assertTrue(md.contains("| 布洛芬 | 片剂 1盒 |"))
        val parsed = MarkdownCodec.parse(md).first { it.type == BlockType.TABLE }
        assertEquals(2, parsed.rows[0].size)
        assertEquals("胶囊 0.25g 2盒", parsed.rows[0][1])
    }

    @Test
    fun `empty paragraph block survives round trip`() {
        val blocks = listOf(
            Blocks.heading(1, "复诊模板"),
            Blocks.paragraph(),
            Blocks.paragraph("正文内容")
        )
        val md = MarkdownCodec.serialize(blocks)
        assertTrue(md.contains(MarkdownCodec.EMPTY_PARAGRAPH))

        val parsed = MarkdownCodec.parse(md)
        assertEquals(3, parsed.size)
        assertEquals(BlockType.PARAGRAPH, parsed[1].type)
        assertEquals("", parsed[1].text)
        assertEquals("正文内容", parsed[2].text)
    }
}
