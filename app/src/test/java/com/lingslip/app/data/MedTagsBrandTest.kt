package com.lingslip.app.data

import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

/** 三个独立别名各自拥有拼音：中文逐字、英文整词。 */
class MedTagsBrandTest {

    @Before
    fun setUp() {
        // JVM 没有 android.icu：注入与 assets/catalog/char_pinyin.tsv 同源的字符表。
        Pinyin.installCharTableForTest(
            mapOf('阿' to "a", '莫' to "mo", '灵' to "ling", '仙' to "xian", '西' to "xi", '林' to "lin")
        )
    }

    private val med = MedicationEntity(
        genericName = "阿莫西林",
        brandNames = "阿莫仙,Amoxil,阿莫灵",
        brandPinyin = "a mo xian|amoxil|a mo ling",
        pinyinSpace = "a mo xi lin",
        pinyinInitial = "amxl",
        pinyinCompact = "amoxilin"
    )

    @Test
    fun `brand list keeps one tag per alias`() {
        val tags = MedTags.brands(med)
        assertEquals(3, tags.size)
        assertEquals(listOf("阿莫仙", "Amoxil", "阿莫灵"), tags.map { it.name })
    }

    @Test
    fun `chinese alias initials are aml`() {
        val tag = MedTags.brands(med).first { it.name == "阿莫灵" }
        val syllables = Polyphone.fromRaw(MedTags.pinyinFor(tag))
        assertEquals("a mo ling", syllables.joinToString(" "))
        assertEquals("aml", Polyphone.initialsOf(syllables))
    }

    @Test
    fun `english alias stays a whole word`() {
        val tag = MedTags.brands(med).first { it.name == "Amoxil" }
        assertEquals("amoxil", MedTags.pinyinFor(tag))
    }

    @Test
    fun `legacy compact alias is repaired on read`() {
        val legacy = med.copy(brandNames = "阿莫灵", brandPinyin = "amoling")
        val tag = MedTags.brands(legacy).single()
        assertEquals("a mo ling", MedTags.pinyinFor(tag))
    }
}
