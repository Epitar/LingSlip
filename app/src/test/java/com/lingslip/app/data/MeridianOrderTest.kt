package com.lingslip.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MeridianOrderTest {

    @Test
    fun `meridians follow the twelve-channel flow then ren du and extra points`() {
        val expected = listOf(
            "手太阴肺经", "手阳明大肠经", "足阳明胃经", "足太阴脾经",
            "手少阴心经", "手太阳小肠经", "足太阳膀胱经", "足少阴肾经",
            "手厥阴心包经", "手少阳三焦经", "足少阳胆经", "足厥阴肝经",
            "任脉", "督脉", "经外奇穴"
        )
        assertEquals(expected, CatalogSorting.MERIDIANS)
        assertEquals(15, CatalogSorting.MERIDIANS.size)
        assertTrue(
            CatalogSorting.MERIDIANS.indexOf("任脉") < CatalogSorting.MERIDIANS.indexOf("督脉")
        )
    }

    @Test
    fun `ordered categories sort by channel flow regardless of input order`() {
        val shuffled = listOf("督脉", "手太阴肺经", "足厥阴肝经", "任脉", "手阳明大肠经")
        val ordered = CatalogSorting.orderedCategories("acupoint", shuffled, emptyList())
        assertEquals(
            listOf("手太阴肺经", "手阳明大肠经", "足厥阴肝经", "任脉", "督脉"),
            ordered
        )
    }

    @Test
    fun `empty sequence still keeps channel order`() {
        val ordered = CatalogSorting.orderedCategories(
            "acupoint",
            listOf("经外奇穴", "手太阴肺经", "足厥阴肝经"),
            emptyList()
        )
        assertEquals(listOf("手太阴肺经", "足厥阴肝经", "经外奇穴"), ordered)
    }

    @Test
    fun `custom meridians stay after the standard sequence`() {
        val ordered = CatalogSorting.orderedCategories(
            "acupoint",
            listOf("督脉", "自定义经络", "手太阴肺经"),
            emptyList()
        )
        assertEquals(listOf("手太阴肺经", "督脉", "自定义经络"), ordered)
    }
}
