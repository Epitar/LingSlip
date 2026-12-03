package com.lingslip.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Locale

class MarkdownDocsTest {

    private val visit = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA)
        .parse("2026-11-07 09:42")!!.time

    private fun record(title: String = "初诊 头痛", content: String = "主诉：头痛三天。") = RecordEntity(
        id = 7,
        teacherId = 1,
        patientId = 2,
        visitTime = visit,
        title = title,
        content = content,
        createdAt = visit,
        updatedAt = visit
    )

    @Test
    fun `file name uses visit time and sanitized title`() {
        val name = MarkdownDocs.fileName(record("初诊：头痛/发热"))
        assertEquals("20261107_0942_初诊：头痛_发热.md", name)
        assertFalse(name.contains("/"))
        assertFalse(name.contains("\\"))
    }

    @Test
    fun `blank title falls back and long title is truncated`() {
        assertEquals("20261107_0942_病历.md", MarkdownDocs.fileName(record("   ")))
        val long = MarkdownDocs.fileName(record("很".repeat(120)))
        val titlePart = long.removePrefix("20261107_0942_").removeSuffix(".md")
        assertEquals(40, titlePart.length)
    }

    @Test
    fun `segment removes reserved characters and collapses spaces`() {
        assertEquals("a_b_c_d", MarkdownDocs.safeSegment("a/b:c*d"))
        assertEquals("李 老师", MarkdownDocs.safeSegment("  李   老师  "))
        assertEquals("未命名", MarkdownDocs.safeSegment("..."))
    }

    @Test
    fun `duplicate names get record id suffix`() {
        assertEquals("20261107_0942_初诊 头痛_7.md", MarkdownDocs.dedupeName("20261107_0942_初诊 头痛.md", 7))
    }

    @Test
    fun `front matter carries metadata and keeps body`() {
        val doc = MarkdownDocs.document(record(), "李老师", "王阿姨", listOf("头痛", "复诊"))
        assertTrue(doc.startsWith("---\napp: 青苓笺\n"))
        assertTrue(doc.contains("teacher: 李老师"))
        assertTrue(doc.contains("patient: 王阿姨"))
        assertTrue(doc.contains("visit: \"2026-11-07 09:42\""))
        assertTrue(doc.contains("visitEpoch: $visit"))
        assertTrue(doc.contains("tags: [头痛, 复诊]"))
        assertTrue(doc.endsWith("---\n\n主诉：头痛三天。\n"))
    }

    @Test
    fun `yaml values with punctuation are quoted`() {
        val doc = MarkdownDocs.document(record(title = "复诊: 好转"), "李老师", "王阿姨", emptyList())
        assertTrue(doc.contains("title: \"复诊: 好转\""))
    }
}
