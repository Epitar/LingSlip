package com.lingslip.app.data

import java.util.Locale

/**
 * 双轨搜索的拼音匹配器。
 *
 * 拼音轨只用于「医生姓名 / 患者姓名 / 病历标题」，不做正文匹配；
 * 中文轨交给 SQL 的 LIKE/Room 查询处理。
 *
 * 匹配规则（与处方检索保持一致）：
 * 1. 首字母严格前缀：`hs` 只匹配 `hua shi`，不会匹配 `chi shao`；
 * 2. 全拼前缀：`huas` / `huash` / `huashi` 都能命中；
 * 3. 混合前缀：从任意音节开始，逐个音节取「首字母」或「完整音节前缀」，
 *    例如 `mhu` → `ma huang`、`bz` → `bai zhu`。
 */
object Phonetics {

    /** 查询是否只包含 ASCII 字母/数字/空格（即拼音或首字母输入）。 */
    fun isLatin(query: String): Boolean {
        val q = query.trim()
        if (q.isEmpty()) return false
        var hasLetter = false
        q.forEach { ch ->
            when {
                ch.code in 48..57 -> Unit
                ch.code in 65..90 || ch.code in 97..122 -> hasLetter = true
                ch == ' ' || ch == '\'' || ch == '-' || ch == '\u2019' -> Unit
                else -> return false
            }
        }
        return hasLetter
    }

    /**
     * @param space 把姓名转换为空格音节（默认走 Polyphone/ICU，测试可注入固定值）。
     */
    fun matches(
        name: String,
        query: String,
        space: (String) -> String = { Polyphone.spaceOf(Polyphone.syllables(it)) }
    ): Boolean {
        val raw = query.trim()
        if (raw.isEmpty()) return false
        // 中文轨：直接按原文包含匹配（与 SQL LIKE 语义一致）。
        if (name.contains(raw, ignoreCase = true)) return true
        val q = compact(query)
        if (q.isEmpty()) return false
        val syllables = space(name)
            .lowercase(Locale.ROOT)
            .split(' ')
            .filter { it.isNotEmpty() }
        if (syllables.isEmpty()) return false
        val compactName = syllables.joinToString("")
        val initials = syllables.mapNotNull { it.firstOrNull() }.joinToString("")
        if (initials.startsWith(q)) return true
        if (compactName.startsWith(q)) return true
        if (mixedPrefix(syllables, q)) return true
        return containsAtBoundary(syllables, q)
    }

    /**
     * 全拼包含，但起止都必须落在音节边界上：
     * `banxia` → `fa ban xia` 命中；`anxia` 从半个音节开始，不命中。
     */
    fun containsAtBoundary(syllables: List<String>, query: String): Boolean {
        val q = compact(query)
        if (q.isEmpty()) return false
        for (start in syllables.indices) {
            val sb = StringBuilder()
            var index = start
            while (index < syllables.size && sb.length < q.length + 24) {
                sb.append(syllables[index].lowercase(Locale.ROOT).filter { it.isLetterOrDigit() })
                if (sb.startsWith(q)) return true
                index++
            }
        }
        return false
    }

    /**
     * 混合前缀 DP：`dp[i]` 表示前 i 个查询字符能否由「已消费的音节序列」匹配。
     * 每个音节可以消费为：首字母一个字符，或该音节任意长度的前缀。
     */
    fun mixedPrefix(syllables: List<String>, query: String): Boolean {
        val q = compact(query)
        if (q.isEmpty() || syllables.isEmpty()) return false
        var dp = BooleanArray(q.length + 1)
        dp[0] = true
        for (raw in syllables) {
            val syllable = raw.lowercase(Locale.ROOT).filter { it.isLetterOrDigit() }
            if (syllable.isEmpty()) continue
            val next = BooleanArray(q.length + 1)
            for (i in 0..q.length) {
                if (!dp[i]) continue
                if (i < q.length && syllable[0] == q[i]) next[i + 1] = true
                var k = 1
                while (k <= syllable.length && i + k <= q.length) {
                    if (q.regionMatches(i, syllable, 0, k)) next[i + k] = true
                    k++
                }
            }
            dp = next
            if (dp.none { it }) return false
        }
        return dp[q.length]
    }

    private fun compact(text: String): String =
        text.lowercase(Locale.ROOT).filter { it.isLetterOrDigit() }
}
