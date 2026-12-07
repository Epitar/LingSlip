package com.lingslip.app.data

import java.util.Locale

enum class CatalogSortMode { ALPHABET, CATEGORY }

/** 排序/索引用的最小条目。 */
data class SortableEntry(
    val name: String,
    val pinyin: String = "",
    val category: String = ""
) {
    val letter: Char
        get() {
            val first = pinyin.trim().firstOrNull()?.uppercaseChar()
            return if (first != null && first in 'A'..'Z') first else '#'
        }
}

/**
 * 内置数据集的排序与分组规则。
 * 分类顺序由产品固定，未识别的分类统一落到「其他」。
 */
object CatalogSorting {

    private val HERB_CATEGORIES = listOf(
        "解表药", "清热药", "泻下药", "祛风湿药", "化湿药", "利水渗湿药",
        "温里药", "理气药", "消食药", "驱虫药", "止血药", "活血化瘀药",
        "化痰止咳平喘药", "安神药", "平肝息风药", "开窍药", "补虚药", "收涩药",
        "涌吐药", "攻毒杀虫止痒药", "拔毒化腐生肌药"
    )

    private val WESTERN_CATEGORIES = listOf(
        "抗感染药", "解热镇痛药", "心血管系统药", "消化系统药", "呼吸系统药",
        "内分泌药", "神经系统药", "泌尿系统药", "血液系统药", "抗过敏药",
        "维生素与营养药", "皮肤科药", "眼科耳鼻喉药"
    )

    private val PATENT_CATEGORIES = listOf(
        "解表类", "清热类", "泻下类", "祛风湿类", "理气类", "消食类",
        "止血类", "活血类", "补益类", "安神类"
    )

    /** 十二经流注次序，其后为任脉、督脉、经外奇穴。 */
    val MERIDIANS = listOf(
        "手太阴肺经", "手阳明大肠经", "足阳明胃经", "足太阴脾经",
        "手少阴心经", "手太阳小肠经", "足太阳膀胱经", "足少阴肾经",
        "手厥阴心包经", "手少阳三焦经", "足少阳胆经", "足厥阴肝经",
        "任脉", "督脉", "经外奇穴"
    )

    fun categoriesFor(kind: String): List<String> = when (kind) {
        "herb" -> HERB_CATEGORIES
        "western" -> WESTERN_CATEGORIES
        "patent" -> PATENT_CATEGORIES
        "acupoint" -> MERIDIANS
        else -> emptyList()
    }

    /** 中药/中成药取「·」前的功效大类，其余原样。 */
    fun normalizeCategory(kind: String, raw: String): String {
        val text = raw.trim()
        if (text.isEmpty()) return "其他"
        val head = text.split('·', '・', '•').first().trim().ifEmpty { text }
        if (kind != "herb" && kind != "patent" && kind != "western" && kind != "acupoint") return text
        return if (head in categoriesFor(kind)) head else "其他"
    }

    fun alphabetical(entries: List<SortableEntry>): List<SortableEntry> =
        entries.sortedWith(
            compareBy<SortableEntry> { if (it.letter == '#') 1 else 0 }
                .thenBy { it.letter }
                .thenBy { it.pinyin.lowercase(Locale.ROOT) }
                .thenBy { it.name }
        )

    fun letterIndex(entries: List<SortableEntry>): Map<Char, Int> {
        val result = linkedMapOf<Char, Int>()
        alphabetical(entries).forEachIndexed { index, entry ->
            result.getOrPut(entry.letter) { index }
        }
        return result
    }

    /** 按分类固定顺序分组，组内按字母序；空分类不输出。 */
    /** 分类内按 assets 顺序（教材/流注），自定义条目排尾并按拼音。 */
    fun ordered(kind: String, entries: List<SortableEntry>, index: Map<String, Int> = emptyMap()): List<SortableEntry> {
        // 西药 / 中成药不沿用教材或资产顺序：分类内部必须严格按拼音 A-Z，
        // 且拼音为空时退回名称，避免整组都落到 '#' 而退化为资产顺序。
        if (kind == "western" || kind == "patent") return alphabeticalByPinyin(entries)
        if (index.isEmpty()) return alphabetical(entries)
        return entries.sortedWith(
            compareBy<SortableEntry> { index[it.name] ?: Int.MAX_VALUE }
                .thenBy { it.pinyin.lowercase(Locale.ROOT) }
                .thenBy { it.name }
        )
    }

    private fun alphabeticalByPinyin(entries: List<SortableEntry>): List<SortableEntry> =
        entries.sortedWith(
            compareBy<SortableEntry> { if (it.letter == '#') 1 else 0 }
                .thenBy { it.letter }
                .thenBy { it.pinyin.ifBlank { it.name }.lowercase(Locale.ROOT) }
                .thenBy { it.name }
        )

    /** 与主界面 FilterChip 完全一致的分类顺序（即分组结果的 key 顺序）。 */
    fun categorySequence(
        kind: String,
        entries: List<SortableEntry>,
        index: Map<String, Int> = emptyMap()
    ): List<String> = grouped(kind, entries, index).map { it.first }

    /**
     * 把某类目的原始分类按 [sequence] 排序；未出现在序列中的分类排最后。
     * 中药保持教材大纲顺序，其余同类内按名称。
     */
    fun orderedCategories(
        kind: String,
        categories: List<String>,
        sequence: List<String>
    ): List<String> {
        if (kind == "acupoint") {
            // 腧穴：严格按十二经流注 + 任/督/奇穴；自定义经络排在标准序列之后并按名称排序。
            val meridianRank = MERIDIANS.withIndex().associate { it.value to it.index }
            return categories.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
                .sortedWith(compareBy<String> { meridianRank[it] ?: MERIDIANS.size }.thenBy { it })
        }
        val position = sequence.withIndex().associate { it.value to it.index }
        val comparator = compareBy<String> { raw ->
            val norm = normalizeCategory(kind, raw)
            position[norm] ?: sequence.size
        }.thenBy {
            if (kind == "herb") CategoryOrder.display(it) else it
        }
        return categories.map { it.trim() }.filter { it.isNotEmpty() }.distinct().sortedWith(comparator)
    }

    fun grouped(kind: String, entries: List<SortableEntry>, index: Map<String, Int> = emptyMap()): List<Pair<String, List<SortableEntry>>> {
        val order = categoriesFor(kind)
        val buckets = linkedMapOf<String, MutableList<SortableEntry>>()
        entries.forEach { entry ->
            val key = normalizeCategory(kind, entry.category)
            buckets.getOrPut(key) { mutableListOf() }.add(entry)
        }
        val sortedKeys = buckets.keys.sortedWith(
            compareBy<String> { key ->
                val idx = order.indexOfFirst { key.startsWith(it) || it.startsWith(key) }
                if (idx >= 0) idx else order.size
            }.thenBy { it }
        )
        return sortedKeys.map { key -> key to ordered(kind, buckets.getValue(key), index) }
    }
}
