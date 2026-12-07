package com.lingslip.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CategorySourceTest {

    private val catalog = Catalog(
        herbs = listOf(Herb("麻黄", "ma huang", "解表药·发散风寒药")),
        meridians = listOf(Meridian("手太阴肺经", listOf("中府"))),
        decoctions = emptyList(),
        units = emptyList(),
        western = listOf(
            WesternMed("阿莫西林", "胶囊", "0.25g", "1盒", "amxl", "抗感染药"),
            WesternMed("布洛芬", "片剂", "0.2g", "1盒", "blf", "解热镇痛药")
        ),
        patent = listOf(
            WesternMed("参苏丸", "丸剂", "6g", "1盒", "ssw", "解表类"),
            WesternMed("六味地黄丸", "丸剂", "9g", "1盒", "lwdhw", "补益类")
        )
    )

    @Test
    fun `western categories never contain patent categories`() {
        val cats = CatalogLayer.categories("western", catalog, emptyList())
        assertEquals(listOf("抗感染药", "解热镇痛药"), cats)
        assertFalse(cats.contains("解表类"))
        assertFalse(cats.contains("补益类"))
    }

    @Test
    fun `patent categories never contain western categories`() {
        val cats = CatalogLayer.categories("patent", catalog, emptyList())
        assertEquals(listOf("解表类", "补益类"), cats)
        assertFalse(cats.contains("抗感染药"))
    }

    @Test
    fun `herb and acupoint categories come from their own source`() {
        assertEquals(listOf("解表药·发散风寒药"), CatalogLayer.categories("herb", catalog, emptyList()))
        assertEquals(listOf("手太阴肺经"), CatalogLayer.categories("acupoint", catalog, emptyList()))
    }

    @Test
    fun `ordered categories follow the chip sequence and push unknowns last`() {
        val west = listOf("解热镇痛药", "抗感染药")
        val entries = west.map { SortableEntry(it, it, it) }
        val sequence = CatalogSorting.categorySequence("western", entries)
        val ordered = CatalogSorting.orderedCategories(
            "western",
            listOf("解表类", "解热镇痛药", "抗感染药"),
            sequence
        )
        assertEquals(listOf("抗感染药", "解热镇痛药", "解表类"), ordered)
    }

    @Test
    fun `category sequence is exactly the grouped key order used by chips`() {
        val entries = listOf(
            SortableEntry("阿莫西林", "a mo xi lin", "抗感染药"),
            SortableEntry("布洛芬", "bu luo fen", "解热镇痛药")
        )
        val groupedKeys = CatalogSorting.grouped("western", entries).map { it.first }
        val sequence = CatalogSorting.categorySequence("western", entries)
        assertEquals(groupedKeys, sequence)
        assertTrue(sequence.isNotEmpty())
    }
}
