package com.lingslip.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * v0.1.3：内置数据源里的品牌别名必须一条一个字符串。
 * 历史上存在「阿莫仙 Amoxil」这类中文 + 空格 + 英文的连体别名，
 * 会把两个品牌塞进一个 Tag，并让 brandPinyin 与品牌数量错位。
 */
class AssetBrandSplitTest {

    private val western = File("src/main/assets/catalog/western.json").readText(Charsets.UTF_8)
    private val patent = File("src/main/assets/catalog/patent.json").readText(Charsets.UTF_8)

    private val brandsRegex = Regex("\"brands\"\\s*:\\s*\"([^\"]*)\"")
    private val brandPinyinRegex = Regex("\"brandPinyin\"\\s*:\\s*\"([^\"]*)\"")

    @Test
    fun `raw brand strings contain no whitespace separated aliases`() {
        (brandsRegex.findAll(western) + brandsRegex.findAll(patent)).forEach { match ->
            val tokens = match.groupValues[1]
                .split(',', '，')
                .map { it.trim() }
                .filter { it.isNotEmpty() }
            tokens.forEach { token ->
                assertFalse("品牌别名仍含空白：[$token]", token.any { it.isWhitespace() })
            }
        }
    }

    @Test
    fun `amoxicillin exposes three independent aliases`() {
        val brands = brandsOf(western, "阿莫西林")
        assertEquals(listOf("阿莫仙", "Amoxil", "阿莫灵"), brands)
    }

    @Test
    fun `brand pinyin is left for runtime so it stays aligned with split aliases`() {
        val block = blockOf(western, "阿莫西林")
        val pinyin = brandPinyinRegex.find(block)?.groupValues?.get(1).orEmpty()
        assertTrue("brandPinyin 应由播种逻辑逐条生成", pinyin.isBlank())
    }

    @Test
    fun `no alias mixes chinese and latin in one token`() {
        (brandsRegex.findAll(western) + brandsRegex.findAll(patent)).forEach { match ->
            match.groupValues[1]
                .split(',', '，')
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .forEach { token ->
                    val hasHan = token.any { it.code in 0x4E00..0x9FFF }
                    val hasLatin = token.any { it in 'A'..'Z' || it in 'a'..'z' }
                    assertFalse("中英混在同一个别名：[$token]", hasHan && hasLatin)
                }
        }
    }

    private fun blockOf(text: String, name: String): String =
        text.substringAfter("\"name\": \"$name\"").take(700)

    private fun brandsOf(text: String, name: String): List<String> {
        val block = blockOf(text, name)
        val raw = brandsRegex.find(block)?.groupValues?.get(1) ?: ""
        return raw.split(',', '，').map { it.trim() }.filter { it.isNotEmpty() }
    }
}
