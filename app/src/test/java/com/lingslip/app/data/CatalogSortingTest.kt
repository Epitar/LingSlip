package com.lingslip.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogSortingTest {
    private fun e(n: String, p: String = n, c: String = "解表药") = SortableEntry(n, p, c)

    @Test fun herbWithinCategoryUsesAssetOrder() {
        val index = mapOf("麻黄" to 0, "桂枝" to 1, "紫苏叶" to 2)
        val out = CatalogSorting.ordered("herb", listOf(e("紫苏叶"), e("麻黄"), e("桂枝")), index)
        assertEquals(listOf("麻黄", "桂枝", "紫苏叶"), out.map { it.name })
    }

    @Test fun customEntriesGoLastAlphabetically() {
        val index = mapOf("麻黄" to 0, "桂枝" to 1)
        val out = CatalogSorting.ordered("herb", listOf(e("阿胶"), e("桂枝"), e("麻黄"), e("白芷")), index)
        assertEquals(listOf("麻黄", "桂枝", "白芷", "阿胶"), out.map { it.name })
    }

    @Test fun westernKeepsAlphabetical() {
        val out = CatalogSorting.ordered("western", listOf(e("布洛芬", "buluofen"), e("阿莫西林", "amoxilin")), mapOf("布洛芬" to 0))
        assertEquals(listOf("阿莫西林", "布洛芬"), out.map { it.name })
    }

    @Test fun meridianOrderStartsWithLungAndHasFifteen() {
        assertTrue(CatalogSorting.MERIDIANS.size >= 15)
        assertEquals("手太阴肺经", CatalogSorting.MERIDIANS.first())
        val lung = CatalogSorting.MERIDIANS.indexOf("手太阴肺经")
        val large = CatalogSorting.MERIDIANS.indexOf("手阳明大肠经")
        val stomach = CatalogSorting.MERIDIANS.indexOf("足阳明胃经")
        assertTrue(lung < large && large < stomach)
    }

    @Test fun patentWithinCategorySortsByPinyinAscending() {
        val index = mapOf("参苏丸" to 0, "感冒清热颗粒" to 1, "银翘解毒片" to 2)
        val entries = listOf(
            e("参苏丸", "shen su wan", "解表药"),
            e("感冒清热颗粒", "gan mao qing re ke li", "解表药"),
            e("银翘解毒片", "yin qiao jie du pian", "解表药")
        )
        // 资产顺序不得干扰：即使 assetIndex 把参苏丸放首位，也要按拼音重排。
        val groups = CatalogSorting.grouped("patent", entries, index)
        val out = groups.first().second
        assertEquals(listOf("感冒清热颗粒", "参苏丸", "银翘解毒片"), out.map { it.name })
        assertTrue(out.map { it.letter }.zipWithNext().all { (a, b) -> a <= b })
    }

    @Test fun westernCategoryIgnoresAssetIndexAndSortsAZ() {
        val entries = listOf(
            e("布洛芬", "bu luo fen", "解热镇痛药"),
            e("阿莫西林", "a mo xi lin", "抗感染药"),
            e("对乙酰氨基酚", "dui yi xian an ji fen", "解热镇痛药")
        )
        val out = CatalogSorting.ordered("western", entries, mapOf("布洛芬" to 0, "阿莫西林" to 1))
        assertEquals(listOf("阿莫西林", "布洛芬", "对乙酰氨基酚"), out.map { it.name })
    }

    @Test fun blankPinyinFallsBackToNameInsteadOfAssetOrder() {
        val entries = listOf(e("参苏丸", "", "解表药"), e("麻黄", "", "解表药"))
        val out = CatalogSorting.ordered("patent", entries, mapOf("参苏丸" to 0))
        assertEquals(setOf("参苏丸", "麻黄"), out.map { it.name }.toSet())
    }
}
