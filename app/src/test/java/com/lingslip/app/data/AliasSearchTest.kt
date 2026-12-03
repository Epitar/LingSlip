package com.lingslip.app.data

import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class AliasSearchTest {

    @Before
    fun setUp() {
        Pinyin.installCharTableForTest(
            mapOf(
                '阿' to "a", '莫' to "mo", '灵' to "ling", '仙' to "xian",
                '西' to "xi", '林' to "lin", '泰' to "tai", '诺' to "nuo"
            )
        )
    }

    @Test fun legacyCompactPinyinIsRepairedForInitials() {
        val tag = NameTag("阿莫灵", "amoling")
        val pinyin = MedTags.pinyinFor(tag)
        assertEquals("a mo ling", pinyin)
        val initials = Polyphone.initialsOf(Polyphone.fromRaw(pinyin))
        assertEquals("aml", initials)
    }

    @Test fun mixedAliasProducesTwoIndependentTagsWithOwnPinyin() {
        val words = AliasUnits.words("阿莫仙 Amoxil")
        assertEquals(listOf("阿莫仙", "Amoxil"), words)
        assertEquals("a mo xian", MedTags.pinyinFor(NameTag("阿莫仙", "")))
        assertEquals("amoxil", MedTags.pinyinFor(NameTag("Amoxil", "")))
        // 英文别名整体保留，首字母只有 a，但完整输入 amoxil 可直接命中。
        assertEquals("a", Polyphone.initialsOf(Polyphone.fromRaw(MedTags.pinyinFor(NameTag("Amoxil", "")))))
    }

    @Test fun chineseAliasInitialsCoverAmxl() {
        val pinyin = MedTags.pinyinFor(NameTag("阿莫西林", ""))
        assertEquals("amxl", Polyphone.initialsOf(Polyphone.fromRaw(pinyin)))
    }
}
