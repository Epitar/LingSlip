package com.lingslip.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MedSearchTest {

    private fun med(name: String): MedicationEntity {
        val syllables = Polyphone.syllables(name)
        return MedicationEntity(
            kind = "western",
            genericName = name,
            pinyinSpace = Polyphone.spaceOf(syllables),
            pinyinInitial = Polyphone.initialsOf(syllables),
            pinyinCompact = Polyphone.compactOf(syllables),
            builtin = true
        )
    }

    private val index = MedIndex(
        listOf(
            med("滑石"),
            med("赤芍"),
            med("法半夏"),
            med("麻黄"),
            med("麻黄根"),
            med("黄芪")
        )
    )

    @Test
    fun `polyphone table keeps medical readings`() {
        assertEquals(listOf("bai", "zhu"), Polyphone.syllables("白术"))
        assertEquals(listOf("cang", "zhu"), Polyphone.syllables("苍术"))
        assertEquals(listOf("chuan", "xiong"), Polyphone.syllables("川芎"))
        assertEquals(listOf("e", "jiao"), Polyphone.syllables("阿胶"))
        assertEquals(listOf("hou", "po"), Polyphone.syllables("厚朴"))
        assertEquals(listOf("jie", "geng"), Polyphone.syllables("桔梗"))
    }

    @Test
    fun `strict initials never match another name`() {
        val hits = index.search("hs")
        assertTrue(hits.any { it.med.genericName == "滑石" })
        assertFalse(hits.any { it.med.genericName == "赤芍" })
    }

    @Test
    fun `full pinyin accepts compact and spaced forms`() {
        listOf("huashi", "hua shi", "huas", "huash").forEach { q ->
            val hits = index.search(q)
            assertTrue("query=$q", hits.any { it.med.genericName == "滑石" })
        }
    }

    @Test
    fun `full pinyin contains honours syllable boundary`() {
        assertTrue(index.search("banxia").any { it.med.genericName == "法半夏" })
        assertTrue(index.search("ban xia").any { it.med.genericName == "法半夏" })
    }

    @Test
    fun `mixed prefix uses initials then full syllables`() {
        assertTrue(index.search("mhu").any { it.med.genericName == "麻黄" })
        assertTrue(index.search("mhg").any { it.med.genericName == "麻黄根" })
        assertTrue(index.search("mahuang").any { it.med.genericName == "麻黄" })
    }

    @Test
    fun `exact generic ranks before prefix matches`() {
        val hits = index.search("麻黄")
        assertEquals("麻黄", hits.first().med.genericName)
        assertTrue(hits.any { it.med.genericName == "麻黄根" })
    }

    @Test
    fun `brand and english search are supported`() {
        val brand = MedicationEntity(
            kind = "western",
            genericName = "对乙酰氨基酚",
            englishName = "Paracetamol",
            brandNames = "泰诺林,百服宁",
            pinyinSpace = "dui yi xian an ji fen",
            pinyinInitial = "dyxajf",
            pinyinCompact = "duiyixiananjifen",
            brandPinyin = "tai nuo lin|bai fu ning",
            builtin = true
        )
        val idx = MedIndex(listOf(brand))
        assertTrue(idx.search("泰诺林").any { it.med.genericName == "对乙酰氨基酚" })
        assertTrue(idx.search("tylenol").isEmpty())
        assertTrue(idx.search("paracetamol").any { it.med.genericName == "对乙酰氨基酚" })
        assertTrue(idx.search("tnl").any { it.matchedField == MedIndex.FIELD_BRAND })
    }
}
