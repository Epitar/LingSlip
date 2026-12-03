package com.lingslip.app.data

import com.lingslip.app.editor.WesternItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.7.2 验收用例：用户给出的 6 条严苛搜索用例固化在单测里，防止再次回退。
 *
 * 说明：单测运行在纯 JVM，没有 android.icu，因此这里直接给出「空格拼音 / 首字母 / 紧凑拼音」，
 * 真实设备上这些字段由 assets 数据提供（662 味中药已全部预生成），或由 ICU 兜底生成。
 */
class SearchAcceptanceTest {

    private fun herb(
        name: String,
        space: String,
        alias: String = ""
    ): Boolean = CatalogLayer.matches(
        entryName = name,
        alias = alias,
        query = "",
        pinyinFull = space.replace(" ", ""),
        pinyinInitial = space.split(" ").joinToString("") { it.take(1) },
        pinyinSpace = space
    )

    private fun hit(name: String, space: String, query: String, alias: String = ""): Boolean {
        val full = space.replace(" ", "")
        val initial = space.split(" ").joinToString("") { it.take(1) }
        return CatalogLayer.matches(name, alias, query, full, initial, space)
    }

    @Test
    fun `mixed prefix mhu finds ma huang and mhg finds ma huang gen`() {
        assertTrue(hit("麻黄", "ma huang", "mhu"))
        assertTrue(hit("麻黄根", "ma huang gen", "mhg"))
        assertTrue(hit("麻黄根", "ma huang gen", "mahuanggen"))
        assertTrue(hit("麻黄", "ma huang", "mahuang"))
    }

    @Test
    fun `strict initials hs finds hua shi and never chi shao`() {
        assertTrue(hit("滑石", "hua shi", "hs"))
        assertFalse(hit("赤芍", "chi shao", "hs"))
        assertFalse(hit("赤芍", "chi shao", "hs ")) // 尾随空格也要先 trim
    }

    @Test
    fun `bz finds bai zhu`() {
        assertTrue(hit("白术", "bai zhu", "bz"))
        assertTrue(hit("白术", "bai zhu", "baizhu"))
        assertTrue(hit("白术", "bai zhu", "bai zhu"))
        assertTrue(hit("麸炒白术", "fu chao bai zhu", "bz"))
    }

    @Test
    fun `full pinyin contains at syllable boundary finds fa ban xia`() {
        assertTrue(hit("法半夏", "fa ban xia", "banxia"))
        assertTrue(hit("法半夏", "fa ban xia", "ban xia"))
        // 音节边界内不允许从半个音节开始：banxia 不能靠「anxia」命中。
        assertFalse(hit("法半夏", "fa ban xia", "anxia"))
    }

    @Test
    fun `tylenol matches brand and display switches to chinese brand`() {
        val med = MedicationEntity(
            kind = "western",
            genericName = "对乙酰氨基酚",
            englishName = "Paracetamol",
            brandNames = "泰诺林 Tylenol,百服宁 Bufferin",
            pinyinSpace = "dui yi xian an ji fen",
            pinyinInitial = "dyxajf",
            pinyinCompact = "duiyixiananjifen",
            builtin = true
        )
        val index = MedIndex(listOf(med))
        val hits = index.search("tylenol")
        assertTrue(hits.isNotEmpty())
        assertEquals(MedIndex.FIELD_BRAND, hits.first().matchedField)
        val item = WesternItem(
            name = med.genericName,
            english = med.englishName,
            brands = med.brandNames,
            mode = 1,
            selectedBrand = hits.first().matchedBrand
        )
        assertEquals("泰诺林", item.displayName)
    }

    @Test
    fun `custom brand amoxil is searchable and shows chinese brand`() {
        val med = MedicationEntity(
            kind = "western",
            genericName = "阿莫西林",
            englishName = "Amoxicillin",
            brandNames = "阿莫仙 Amoxil",
            pinyinSpace = "a mo xi lin",
            pinyinInitial = "amxl",
            pinyinCompact = "amoxilin",
            builtin = false
        )
        val index = MedIndex(listOf(med))
        val hits = index.search("amoxil")
        assertTrue(hits.isNotEmpty())
        val item = WesternItem(
            name = med.genericName,
            brands = med.brandNames,
            mode = 1,
            selectedBrand = hits.first().matchedBrand
        )
        assertEquals("阿莫仙", item.displayName)
        assertTrue(index.search("amxl").isNotEmpty())
        assertTrue(index.search("阿莫仙").isNotEmpty())
    }

    @Test
    fun `herb helper self-check`() {
        assertTrue(herb("滑石", "hua shi"))
    }

    @Test
    fun `brand pinyin initials enbp find en bi pu and insert name`() {
        val med = MedicationEntity(
            id = 1,
            kind = "western",
            genericName = "丁苯酞",
            englishName = "Butylphthalide",
            brandNames = "恩必普",
            pinyinSpace = "ding ben tai",
            pinyinInitial = "dbt",
            pinyinCompact = "dingbentai",
            brandPinyin = "en bi pu",
            category = "神经",
            form = "胶囊",
            spec = "0.1g",
            amount = "1盒",
            builtin = true
        )
        val index = MedIndex(listOf(med))
        assertTrue(index.search("enbp").any { it.matchedField == MedIndex.FIELD_BRAND })
        assertTrue(index.search("en bi pu").any { it.matchedField == MedIndex.FIELD_BRAND })
        assertEquals("恩必普", WesternItem(name = "丁苯酞", mode = 1, selectedBrand = "恩必普").displayName)
    }
}
