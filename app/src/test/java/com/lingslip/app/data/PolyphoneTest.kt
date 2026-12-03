package com.lingslip.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * 多音字修复的回归测试：既验证运行期 [Polyphone]，也验证 assets 里预生成的拼音
 * 已经被 tools/regenerate_pinyin.py 洗过一遍（参苏丸 ssw、肺力咳 flk…）。
 */
class PolyphoneTest {

    @Test
    fun shenAndKeAreForced() {
        assertEquals(listOf("shen", "su", "wan"), Polyphone.syllables("参苏丸"))
        assertEquals(listOf("dang", "shen"), Polyphone.syllables("党参"))
        // JVM 单测没有 Android ICU，只有词表/单字覆盖可断言；整串校验在 assets 用例里。
        val feiLiKe = Polyphone.syllables("肺力咳合剂")
        assertTrue("咳 应读 ke 而不是 hai：$feiLiKe", feiLiKe.contains("ke"))
        assertFalse(feiLiKe.contains("hai"))
        // 其它常见多音字：术 zhu、朴 po、柏 bo（黄柏）
        assertEquals(listOf("bai", "zhu"), Polyphone.syllables("白术"))
        assertEquals(listOf("hou", "po"), Polyphone.syllables("厚朴"))
        assertEquals(listOf("huang", "bo"), Polyphone.syllables("黄柏"))
    }

    @Test
    fun assetPinyinIsRegenerated() {
        val patent = File("src/main/assets/catalog/patent.json").readText(Charsets.UTF_8)
        val western = File("src/main/assets/catalog/western.json").readText(Charsets.UTF_8)
        val herbText = File("src/main/assets/catalog/herbs.json").readText(Charsets.UTF_8)

        assertEquals("shen su wan", pinyinOf(patent, "参苏丸"))
        assertTrue(pinyinOf(western, "肺力咳合剂").startsWith("fei li ke"))
        assertFalse(patent.contains("\"can su "))
        assertFalse(western.contains("\"hai he "))
        assertFalse(herbText.contains("\"bai shu\""))
    }

    private fun pinyinOf(json: String, name: String): String {
        val match = Regex(
            "\"name\"\\s*:\\s*\"" + Regex.escape(name) + "\"[^}]*?\"pinyin\"\\s*:\\s*\"([^\"]*)\""
        ).find(json)
        assertTrue("assets 中未找到 $name", match != null)
        return match!!.groupValues[1]
    }
}
