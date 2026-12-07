package com.lingslip.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CategoryOrderTest {

    @Test
    fun `display joins major and minor with bullet`() {
        assertEquals("补虚药 • 补气药", CategoryOrder.display("补虚药·补气药"))
        assertEquals("化痰止咳平喘药 • 化痰药", CategoryOrder.display("化痰止咳平喘药·化痰药"))
    }

    @Test
    fun `display keeps bare major untouched`() {
        assertEquals("消食药", CategoryOrder.display("消食药"))
        assertEquals("理气药", CategoryOrder.display("理气药"))
    }

    @Test
    fun `sorted follows textbook major order`() {
        val sorted = CategoryOrder.sorted(
            listOf("消食药", "补虚药·补气药", "解表药·发散风寒药", "安神药·重镇安神药")
        )
        assertEquals("解表药·发散风寒药", sorted[0])
        assertEquals("消食药", sorted[1])
        assertEquals("安神药·重镇安神药", sorted[2])
        assertEquals("补虚药·补气药", sorted[3])
    }

    @Test
    fun `unknown category sorts last but is kept`() {
        val sorted = CategoryOrder.sorted(listOf("自拟分类", "解表药"))
        assertEquals(listOf("解表药", "自拟分类"), sorted)
    }
}

class CategoryAssetsTest {

    private fun herbCategories(): List<Pair<String, String>> {
        val file = File("src/main/assets/catalog/herbs.json")
        assertTrue("herbs.json missing: " + file.absolutePath, file.exists())
        val text = file.readText(Charsets.UTF_8)
        val nameRegex = Regex("\"name\"\\s*:\\s*\"([^\"]*)\"")
        val categoryRegex = Regex("\"category\"\\s*:\\s*\"([^\"]*)\"")
        val names = nameRegex.findAll(text).map { it.groupValues[1] }.toList()
        val categories = categoryRegex.findAll(text).map { it.groupValues[1] }.toList()
        assertEquals(names.size, categories.size)
        return names.zip(categories)
    }

    @Test
    fun `every builtin herb has a real category`() {
        val herbs = herbCategories()
        assertTrue("herb count " + herbs.size, herbs.size >= 600)
        val empty = herbs.filter { it.second.isBlank() }
        val other = herbs.filter { it.second.trim() == "其他" }
        assertEquals(empty.toString(), 0, empty.size)
        assertEquals(other.toString(), 0, other.size)
    }

    @Test
    fun `processed herbs inherit their textbook category`() {
        val map = herbCategories().toMap()
        assertEquals("化痰止咳平喘药·温化寒痰药", map["法半夏"])
        assertEquals("补虚药·补气药", map["炒白术"])
        assertEquals("安神药·重镇安神药", map["煅龙骨"])
        assertEquals("活血化瘀药·活血止痛药", map["姜黄"])
    }

    @Test
    fun `all categories split into major and optional minor`() {
        val bad = herbCategories().map { it.second }.distinct()
            .filter { it.contains("·") && it.split("·").size != 2 }
        assertEquals("bad categories: " + bad, 0, bad.size)
    }
}
