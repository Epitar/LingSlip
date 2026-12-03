package com.lingslip.app.data

import java.util.Locale

/**
 * 一条搜索命中。
 *
 * [tier] 越小越优先；[matchedField] 记录命中字段，用于插入后默认显示搜索到的名称
 * （例如搜「泰诺林」插入后默认显示别名，而不是通用名）。
 */
data class MedHit(
    val med: MedicationEntity,
    val tier: Int,
    val matchedField: String,
    val matchedBrand: String = "",
    val matchedAlias: String = ""
)

/**
 * 西药 / 中成药的内存检索索引。
 *
 * 索引只依赖 [MedicationEntity] 里已经算好的拼音字段，因此可以在 JVM 单元测试中
 * 直接构造验证；匹配不做任何 SQL LIKE，从根本上避免「hs 命中赤芍」。
 */
class MedIndex(
    meds: List<MedicationEntity>,
    aliases: Map<String, List<NameTag>> = emptyMap()
) {

    private val items = meds
    private val names = meds.map { it.genericName.lowercase(Locale.ROOT) }
    private val english = meds.map { it.englishName.lowercase(Locale.ROOT) }
    private val brandTags = meds.map { MedTags.brands(it) }
    private val aliasTags = meds.map { aliases[it.genericName].orEmpty() }
    private val initials = meds.map { it.pinyinInitial.lowercase(Locale.ROOT) }
    private val compacts = meds.map { it.pinyinCompact.lowercase(Locale.ROOT) }
    private val syllableList = meds.map { med ->
        med.pinyinSpace.split(' ').filter { it.isNotBlank() }
    }
    private val sortedInitial = items.indices.sortedBy { initials[it] }.toIntArray()
    private val sortedCompact = items.indices.sortedBy { compacts[it] }.toIntArray()
    private val sortedName = items.indices.sortedBy { names[it] }.toIntArray()
    private val sortedEnglish = items.indices.sortedBy { english[it] }.toIntArray()

    val size: Int get() = items.size

    fun search(raw: String, limit: Int = 200): List<MedHit> {
        val q = normalize(raw)
        if (q.isEmpty()) return emptyList()
        val compactQ = q.filter { it.isLetterOrDigit() }
        if (compactQ.isEmpty()) return emptyList()
        val hasHan = q.any(::isHan)
        val best = HashMap<Int, MedHit>()

        fun offer(index: Int, tier: Int, field: String, brand: String = "", alias: String = "") {
            val current = best[index]
            if (current == null || tier < current.tier) {
                best[index] = MedHit(items[index], tier, field, brand, alias)
            }
        }

        if (hasHan) {
            for (i in items.indices) {
                val name = names[i]
                if (name == q) offer(i, TIER_EXACT, FIELD_GENERIC)
                else if (name.startsWith(q)) offer(i, TIER_NAME_PREFIX, FIELD_GENERIC)
                else if (name.contains(q)) offer(i, TIER_CONTAINS, FIELD_GENERIC)
                for (tag in brandTags[i]) {
                    val tier = tagTier(q, compactQ, hasHan = true, tag = tag)
                    if (tier >= 0) offer(i, tier, FIELD_BRAND, brand = tag.name)
                }
                for (tag in aliasTags[i]) {
                    val tier = tagTier(q, compactQ, hasHan = true, tag = tag)
                    if (tier >= 0) offer(i, tier, FIELD_ALIAS, alias = tag.name)
                }
            }
            return rank(best, limit)
        }

        // 完全匹配
        for (i in items.indices) {
            if (names[i] == q) offer(i, TIER_EXACT, FIELD_GENERIC)
            if (english[i] == q) offer(i, TIER_EXACT, FIELD_ENGLISH)
        }
        for (i in items.indices) {
            for (tag in brandTags[i]) {
                val tier = tagTier(q, compactQ, hasHan = false, tag = tag)
                if (tier >= 0) offer(i, tier, FIELD_BRAND, brand = tag.name)
            }
            for (tag in aliasTags[i]) {
                val tier = tagTier(q, compactQ, hasHan = false, tag = tag)
                if (tier >= 0) offer(i, tier, FIELD_ALIAS, alias = tag.name)
            }
        }

        // 英文 / 名称前缀
        rangeOf(sortedEnglish, english, q)?.forEach { i ->
            if (english[i].isNotEmpty()) offer(i, TIER_NAME_PREFIX, FIELD_ENGLISH)
        }
        rangeOf(sortedName, names, q)?.forEach { offer(it, TIER_NAME_PREFIX, FIELD_GENERIC) }
        for (i in items.indices) {
            for (tag in brandTags[i]) {
                val tier = tagTier(q, compactQ, hasHan = false, tag = tag)
                if (tier >= 0) offer(i, tier, FIELD_BRAND, brand = tag.name)
            }
            for (tag in aliasTags[i]) {
                val tier = tagTier(q, compactQ, hasHan = false, tag = tag)
                if (tier >= 0) offer(i, tier, FIELD_ALIAS, alias = tag.name)
            }
        }

        // 首字母严格前缀（不是 contains）
        rangeOf(sortedInitial, initials, q)?.forEach { offer(it, TIER_INITIAL, FIELD_GENERIC) }

        // 全拼前缀
        rangeOf(sortedCompact, compacts, compactQ)?.forEach { offer(it, TIER_FULL_PREFIX, FIELD_GENERIC) }

        // 混合前缀：取首字母桶，再做 DP
        if (compactQ.length >= 2) {
            rangeOf(sortedCompact, compacts, compactQ.substring(0, 1))?.forEach { i ->
                if (matchMixed(compactQ, syllableList[i]) > 0) {
                    offer(i, TIER_MIXED, FIELD_GENERIC)
                }
            }
        }

        // 全拼包含（必须落在音节边界）
        if (compactQ.length >= 3) {
            for (i in items.indices) {
                if (compactQ.length >= compacts[i].length) continue
                if (containsAtBoundary(compacts[i], compactQ, syllableList[i])) {
                    offer(i, TIER_CONTAINS, FIELD_GENERIC)
                }
            }
        }

        // 别名 / 别名包含（含全拼音节边界）
        for (i in items.indices) {
            for (tag in brandTags[i]) {
                val tier = tagTier(q, compactQ, hasHan = false, tag = tag)
                if (tier >= 0) offer(i, tier, FIELD_BRAND, brand = tag.name)
            }
            for (tag in aliasTags[i]) {
                val tier = tagTier(q, compactQ, hasHan = false, tag = tag)
                if (tier >= 0) offer(i, tier, FIELD_ALIAS, alias = tag.name)
            }
        }

        return rank(best, limit)
    }

    /**
     * 单个别名 / 别名的匹配等级；-1 表示不匹配。
     *
     * 汉字输入只做字面比较；拉丁输入额外比较该名称自己的拼音（空格音节、紧凑全拼、
     * 首字母、混合前缀、音节边界包含），因此 `enbp` 能命中「恩必普 en bi pu」。
     */
    private fun tagTier(q: String, compactQ: String, hasHan: Boolean, tag: NameTag): Int {
        val text = tag.name.lowercase(Locale.ROOT)
        if (text == q) return TIER_EXACT
        if (text.startsWith(q)) return TIER_NAME_PREFIX
        if (!hasHan && compactQ.isNotEmpty()) {
            val syllables = MedTags.pinyinFor(tag).lowercase(Locale.ROOT)
                .split(' ').filter { it.isNotBlank() }
            if (syllables.isNotEmpty()) {
                val compact = syllables.joinToString("")
                val initials = syllables.mapNotNull { it.firstOrNull() }.joinToString("")
                if (compact == compactQ) return TIER_EXACT
                if (compact.startsWith(compactQ)) return TIER_NAME_PREFIX
                if (initials.startsWith(compactQ)) return TIER_INITIAL
                if (compactQ.length >= 2 && matchMixed(compactQ, syllables) > 0) return TIER_MIXED
                if (compactQ.length >= 3 && containsAtBoundary(compact, compactQ, syllables)) {
                    return TIER_CONTAINS
                }
            }
        }
        if (text.contains(q)) return TIER_CONTAINS
        return -1
    }

    private fun rank(best: Map<Int, MedHit>, limit: Int): List<MedHit> = best.values
        .sortedWith(
            compareBy<MedHit>(
                { it.tier },
                { -it.med.usageCount },
                { it.med.genericName.length },
                { it.med.id }
            )
        )
        .take(limit)

    private fun rangeOf(sorted: IntArray, keys: List<String>, prefix: String): List<Int>? {
        if (prefix.isEmpty()) return null
        var lo = 0
        var hi = sorted.size
        while (lo < hi) {
            val mid = (lo + hi) ushr 1
            if (keys[sorted[mid]] < prefix) lo = mid + 1 else hi = mid
        }
        val start = lo
        var end = start
        while (end < sorted.size && keys[sorted[end]].startsWith(prefix)) end++
        // 排序数组里存的是排序位置，必须映射回条目下标，否则命中会串行错乱。
        return if (start < end) (start until end).map { sorted[it] } else null
    }

    companion object {
        const val TIER_EXACT = 0
        const val TIER_NAME_PREFIX = 10
        const val TIER_INITIAL = 20
        const val TIER_FULL_PREFIX = 30
        const val TIER_MIXED = 40
        const val TIER_CONTAINS = 50

        const val FIELD_GENERIC = "GENERIC"
        const val FIELD_BRAND = "BRAND"
        const val FIELD_ENGLISH = "ENGLISH"
        const val FIELD_ALIAS = "ALIAS"

        fun normalize(raw: String): String = raw.trim().lowercase(Locale.ROOT)
            .replace(Regex("[\\u3000\\s]+"), " ")

        /**
         * 混合前缀 DP：查询可以逐音节取「首字母」或「全拼前缀」。
         *
         * 返回消耗到的音节数，0 表示不匹配。例如 `mhu` 对 `ma huang` 返回 2，
         * `mhg` 对 `ma huang gen` 返回 3，`hs` 对 `chishao` 返回 0。
         */
        fun matchMixed(query: String, syllables: List<String>): Int {
            if (query.isEmpty() || syllables.isEmpty()) return 0
            val m = query.length
            var prev = BooleanArray(m + 1).also { it[0] = true }
            var best = 0
            for (j in syllables.indices) {
                val syl = syllables[j]
                if (syl.isEmpty()) break
                val cur = BooleanArray(m + 1)
                for (i in 0..m) {
                    if (!prev[i]) continue
                    if (i < m && query[i] == syl[0]) cur[i + 1] = true
                    val maxL = minOf(syl.length, m - i)
                    for (len in 1..maxL) {
                        if (query.regionMatches(i, syl, 0, len)) cur[i + len] = true
                    }
                }
                if (cur[m]) best = j + 1
                prev = cur
            }
            return best
        }

        /** 全拼包含，且起止都必须落在音节边界，避免半音节误命中。 */
        fun containsAtBoundary(compact: String, query: String, syllables: List<String>): Boolean {
            if (query.isEmpty() || compact.isEmpty()) return false
            val boundaries = HashSet<Int>()
            var pos = 0
            boundaries.add(0)
            for (s in syllables) {
                pos += s.length
                boundaries.add(pos)
            }
            var from = 0
            while (from <= compact.length - query.length) {
                val p = compact.indexOf(query, from)
                if (p < 0) return false
                if (boundaries.contains(p) && boundaries.contains(p + query.length)) return true
                from = p + 1
            }
            return false
        }

        private fun isHan(ch: Char): Boolean =
            Character.UnicodeScript.of(ch.code) == Character.UnicodeScript.HAN
    }
}

/**
 * 数据集页与处方页共用的搜索入口。
 *
 * 设置页曾经自己写过滤（名称 contains），导致 db / enbp 这类混合前缀在设置页失效；
 * 统一走 MedIndex 后，两处结果一致。
 */
fun medSearchNames(
    meds: List<MedicationEntity>,
    aliases: Map<String, List<NameTag>> = emptyMap(),
    query: String,
    limit: Int = 500
): Set<String> = MedIndex(meds, aliases).search(query, limit).map { it.med.genericName }.toSet()
