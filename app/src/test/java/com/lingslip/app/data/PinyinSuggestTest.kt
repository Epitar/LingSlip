package com.lingslip.app.data

import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class PinyinSuggestTest {

    @Before
    fun setUp() {
        // JVM 上没有 android.icu，注入与 assets/catalog/char_pinyin.tsv 同源的字符表。
        Pinyin.installCharTableForTest(
            mapOf(
                '阿' to "a", '莫' to "mo", '灵' to "ling", '仙' to "xian",
                '苏' to "su", '丸' to "wan", '参' to "shen", '咳' to "ke"
            )
        )
    }

    @Test fun chineseIsSplitPerCharacter() {
        assertEquals("a mo ling", Pinyin.suggestSyllables("阿莫灵"))
    }

    @Test fun englishWordStaysWhole() {
        assertEquals("amoxil", Pinyin.suggestSyllables("Amoxil"))
    }

    @Test fun mixedTextSplitsChinesePerCharAndEnglishPerWord() {
        assertEquals("a mo xian amoxil", Pinyin.suggestSyllables("阿莫仙 Amoxil"))
    }

    @Test fun polyphoneOverridesStillWin() {
        assertEquals("shen", Polyphone.syllables("参").first())
        assertEquals("ke", Polyphone.syllables("咳").first())
    }
}
