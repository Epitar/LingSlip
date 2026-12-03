package com.lingslip.app.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 拼音轨匹配：严格首字母、全拼前缀、混合前缀（不做子序列）。 */
class PhoneticsTest {

    private val space = { name: String ->
        when (name) {
            "滑石" -> "hua shi"
            "赤芍" -> "chi shao"
            "麻黄" -> "ma huang"
            "麻黄根" -> "ma huang gen"
            "法半夏" -> "fa ban xia"
            "白术" -> "bai zhu"
            "麸炒白术" -> "fu chao bai zhu"
            else -> ""
        }
    }

    @Test
    fun latinDetection() {
        assertTrue(Phonetics.isLatin("hs"))
        assertTrue(Phonetics.isLatin("hua shi"))
        assertTrue(Phonetics.isLatin("HuangQi2"))
        assertFalse(Phonetics.isLatin("滑石"))
        assertFalse(Phonetics.isLatin("hs滑"))
        assertFalse(Phonetics.isLatin("   "))
    }

    @Test
    fun initialsAreStrict() {
        assertTrue(Phonetics.matches("滑石", "hs", space))
        assertTrue(Phonetics.matches("滑石", "h", space))
        assertFalse(Phonetics.matches("赤芍", "hs", space))
    }

    @Test
    fun fullPinyinPrefix() {
        assertTrue(Phonetics.matches("滑石", "huas", space))
        assertTrue(Phonetics.matches("滑石", "hua shi", space))
        assertTrue(Phonetics.matches("滑石", "huashi", space))
        assertFalse(Phonetics.matches("滑石", "shih", space))
    }

    @Test
    fun mixedPrefix() {
        assertTrue(Phonetics.matches("麻黄", "mhu", space))
        assertTrue(Phonetics.matches("麻黄根", "mhg", space))
        assertTrue(Phonetics.matches("白术", "bz", space))
        assertTrue(Phonetics.matches("麸炒白术", "fcbz", space))
        assertTrue(Phonetics.matches("法半夏", "fbx", space))
    }

    @Test
    fun syllableBoundaryContains() {
        assertTrue(Phonetics.matches("法半夏", "banxia", space))
        assertFalse(Phonetics.matches("法半夏", "anxia", space))
    }

    @Test
    fun chineseSubstringStillWorks() {
        assertTrue(Phonetics.matches("麸炒白术", "白术", space))
        assertFalse(Phonetics.matches("麸炒白术", "白芍", space))
    }
}
