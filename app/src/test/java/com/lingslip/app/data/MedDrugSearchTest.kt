package com.lingslip.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 阶段二回归：旧库里商品名/拼音为空导致的「db / gp / enbp 搜不到」问题。
 * 这里直接给足拼音与商品名，锁定「混合前缀 + 商品名首字母」两条链路。
 */
class MedDrugSearchTest {

    private fun med(
        name: String,
        space: String,
        brands: String = "",
        brandPinyin: String = ""
    ): MedicationEntity {
        val syllables = space.split(" ").filter { it.isNotBlank() }
        return MedicationEntity(
            kind = "western",
            genericName = name,
            brandNames = brands,
            brandPinyin = brandPinyin,
            pinyinSpace = space,
            pinyinInitial = syllables.joinToString("") { it.take(1) },
            pinyinCompact = syllables.joinToString(""),
            builtin = true
        )
    }

    @Test
    fun `mixed prefix db finds ding ben tai`() {
        val index = MedIndex(listOf(med("丁苯酞", "ding ben tai", "恩必普", "en bi pu")))
        assertTrue(index.search("db").any { it.med.genericName == "丁苯酞" })
        assertTrue(index.search("dbt").any { it.med.genericName == "丁苯酞" })
        assertTrue(index.search("dingben").any { it.med.genericName == "丁苯酞" })
    }

    @Test
    fun `mixed prefix gp finds gui pi wan`() {
        val index = MedIndex(listOf(med("归脾丸", "gui pi wan")))
        assertTrue(index.search("gp").any { it.med.genericName == "归脾丸" })
    }

    @Test
    fun `brand initial enbp finds ding ben tai and reports brand`() {
        val index = MedIndex(listOf(med("丁苯酞", "ding ben tai", "恩必普", "en bi pu")))
        val hit = index.search("enbp").firstOrNull { it.med.genericName == "丁苯酞" }
        assertTrue(hit != null)
        assertEquals(MedIndex.FIELD_BRAND, hit!!.matchedField)
        assertEquals("恩必普", hit.matchedBrand)
    }

    @Test
    fun `strict initials do not cross match`() {
        val index = MedIndex(listOf(med("滑石", "hua shi"), med("赤芍", "chi shao")))
        val names = index.search("hs").map { it.med.genericName }
        assertTrue(names.contains("滑石"))
        assertTrue(!names.contains("赤芍"))
    }


    @Test
    fun settingsPageSearchReturnsDingBenTaiForDb() {
        // 设置页与处方页共用 medSearchNames；这条断言防止设置页再退回名称 contains。
        val meds = listOf(med("丁苯酞", "ding ben tai", "恩必普", "en bi pu"))
        val names = medSearchNames(meds, emptyMap<String, List<NameTag>>(), "db")
        assertTrue(names.contains("丁苯酞"))
    }

}
