package com.lingslip.app.data

/** 目录条目（中药 / 腧穴 / 单位 / 煎法 / 西药 / 中成药）叠加用户覆盖后的视图。 */
data class HerbEntry(
    val name: String,
    /** 展示用拼音（可为用户输入的原始音节串，如 "bai zhu"）。 */
    val pinyin: String = "",
    /** 归一化全拼（baizhu），只用于检索。 */
    val pinyinFull: String = "",
    /** 空格分隔的音节串（bai zhu），用于混合前缀 DP 与音节边界包含。 */
    val pinyinSpace: String = "",
    val alias: String = "",
    val aliases: List<String> = emptyList(),
    val category: String = "",
    /** 仅当用户在「内置与自定义数据」中显式配置了默认剂量时才非空。 */
    val defaultDose: String = "",
    val defaultDecoction: String = "",
    val builtin: Boolean = true,
    val hidden: Boolean = false,
    /** 首字母串（bz），只用于严格首字母检索。 */
    val initials: String = ""
)

data class PointEntry(
    val name: String,
    val meridian: String,
    val alias: String = "",
    val aliases: List<String> = emptyList(),
    val builtin: Boolean = true,
    val hidden: Boolean = false,
    val pinyin: String = "",
    val pinyinFull: String = "",
    val pinyinSpace: String = "",
    val initials: String = ""
)

data class NameEntry(
    val name: String,
    val alias: String = "",
    val builtin: Boolean = true,
    val hidden: Boolean = false
)

data class WesternEntry(
    val name: String,
    /** 展示用：内置剂型（来自 assets，未配置也会显示在检索结果/管理页）。 */
    val form: String = "",
    val spec: String = "",
    val amount: String = "",
    /** 录入默认值：西药/中成药默认带出内置库或覆盖层的剂型/规格/数量。 */
    val defaultForm: String = "",
    val defaultSpec: String = "",
    val defaultAmount: String = "",
    val initials: String = "",
    val pinyin: String = "",
    val pinyinFull: String = "",
    val alias: String = "",
    val aliases: List<String> = emptyList(),
    val category: String = "",
    val builtin: Boolean = true,
    val hidden: Boolean = false,
    /** western = 西药，patent = 中成药 */
    val kind: String = "western"
)

/**
 * 内置 assets + 用户覆盖层 + 用户自定义项 的合并规则。
 *
 * 覆盖层只按 (kind, name) 记录别名、默认剂量、默认煎法、剂型规格数量、拼音、
 * 是否隐藏/删除；内置原始数据永远保留，因此「恢复默认」只需删除对应覆盖行。
 */
object CatalogLayer {

    fun herbs(
        catalog: Catalog,
        overrides: List<CatalogOverrideEntity>,
        customs: List<CustomHerbEntity>,
        aliases: Map<String, List<String>> = emptyMap()
    ): List<HerbEntry> {
        val map = overrides.filter { it.kind == "herb" }.associateBy { it.name }
        val builtins = catalog.herbs.mapNotNull { herb ->
            val o = map[herb.name]
            if (o?.deleted == true) return@mapNotNull null
            val parts = pinyinParts(
                o,
                fallbackFull = herb.pinyin.ifBlank { Pinyin.full(herb.name) },
                fallbackInitial = herb.initials.ifBlank { Pinyin.initials(herb.name) },
                fallbackSpace = herb.pinyin
            )
            HerbEntry(
                name = herb.name,
                pinyin = parts.display,
                pinyinFull = parts.full,
                pinyinSpace = parts.space,
                alias = o?.alias.orEmpty(),
                aliases = aliases[herb.name].orEmpty(),
                category = o?.category?.trim().orEmpty()
                    .takeUnless { it.isBlank() || it == "其他" }
                    ?: herb.category.ifBlank { "其他" },
                defaultDose = o?.defaultDose?.trim().orEmpty(),
                defaultDecoction = o?.decoction.orEmpty(),
                builtin = true,
                hidden = o?.hidden == true,
                initials = parts.initial
            )
        }
        val custom = customs.mapNotNull { c ->
            val o = map[c.name]
            if (o?.deleted == true) return@mapNotNull null
            val parts = pinyinParts(
                o,
                fallbackFull = Pinyin.full(c.name),
                fallbackInitial = Pinyin.initials(c.name)
            )
            HerbEntry(
                name = c.name,
                pinyin = parts.display,
                pinyinFull = parts.full,
                pinyinSpace = parts.space,
                alias = o?.alias.orEmpty(),
                category = o?.category?.trim().orEmpty()
                    .takeUnless { it.isBlank() || it == "其他" }
                    ?: c.category.ifBlank { "自定义" },
                defaultDose = o?.defaultDose?.trim().orEmpty(),
                defaultDecoction = o?.decoction.orEmpty(),
                builtin = false,
                hidden = o?.hidden == true,
                initials = parts.initial
            )
        }
        return builtins + custom
    }

    fun points(
        catalog: Catalog,
        overrides: List<CatalogOverrideEntity>,
        customs: List<CustomAcupointEntity>,
        aliases: Map<String, List<String>> = emptyMap()
    ): List<PointEntry> {
        val map = overrides.filter { it.kind == "acupoint" }.associateBy { it.name }
        val builtins = catalog.meridians.flatMap { m ->
            m.points.mapNotNull { p ->
                val o = map[p]
                if (o?.deleted == true) return@mapNotNull null
                val assetSpace = catalog.pointPinyin[p].orEmpty()
                val parts = pinyinParts(
                    o,
                    fallbackFull = assetSpace.replace(" ", "").ifBlank { Pinyin.full(p) },
                    fallbackInitial = Pinyin.initialsFrom(assetSpace).ifBlank { Pinyin.initials(p) },
                    fallbackSpace = assetSpace
                )
                PointEntry(
                    name = p,
                    meridian = o?.category?.ifBlank { m.name } ?: m.name,
                    alias = o?.alias.orEmpty(),
                    aliases = aliases[p].orEmpty(),
                    builtin = true,
                    hidden = o?.hidden == true,
                    pinyin = parts.display,
                    pinyinFull = parts.full,
                    pinyinSpace = parts.space,
                    initials = parts.initial
                )
            }
        }
        val custom = customs.mapNotNull { c ->
            val o = map[c.name]
            if (o?.deleted == true) return@mapNotNull null
            val fallbackFull = c.pinyinFull.ifBlank {
                c.pinyin.ifBlank { Pinyin.full(c.name) }
            }
            val fallbackInitial = c.pinyinInitial.ifBlank {
                if (c.pinyin.isNotBlank()) Pinyin.initialsFrom(c.pinyin) else Pinyin.initials(c.name)
            }
            val parts = pinyinParts(o, fallbackFull, fallbackInitial, c.pinyin)
            PointEntry(
                name = c.name,
                meridian = o?.category?.ifBlank { c.meridian }.orEmpty().ifBlank { "自定义" },
                alias = o?.alias.orEmpty(),
                aliases = aliases[c.name].orEmpty(),
                builtin = false,
                hidden = o?.hidden == true,
                pinyin = parts.display,
                pinyinFull = parts.full,
                pinyinSpace = parts.space,
                initials = parts.initial
            )
        }
        return builtins + custom
    }

    /**
     * 返回某一类目的真实分类集合（已应用覆盖层与自定义条目），供分类选择器使用。
     * 与主界面分组同源：西药只含西药分类，中成药只含中成药分类。
     */
    fun categories(
        kind: String,
        catalog: Catalog,
        overrides: List<CatalogOverrideEntity>,
        customMeds: List<CustomMedEntity> = emptyList(),
        customHerbs: List<CustomHerbEntity> = emptyList(),
        customPoints: List<CustomAcupointEntity> = emptyList()
    ): List<String> = when (kind) {
        "herb" -> herbs(catalog, overrides, customHerbs).map { it.category }
        "western" -> western(catalog, overrides, customMeds).map { it.category }
        "patent" -> patents(catalog, overrides, customMeds).map { it.category }
        "acupoint" -> points(catalog, overrides, customPoints).map { it.meridian }
        else -> emptyList()
    }.map { it.trim() }.filter { it.isNotEmpty() }.distinct()

    fun units(
        catalog: Catalog,
        overrides: List<CatalogOverrideEntity>,
        customs: List<CustomUnitEntity>,
        aliases: Map<String, List<String>> = emptyMap()
    ): List<NameEntry> = names(catalog.units, "unit", overrides, customs.map { it.name }, aliases)

    fun decoctions(
        catalog: Catalog,
        overrides: List<CatalogOverrideEntity>,
        customs: List<CustomDecoctionEntity>,
        aliases: Map<String, List<String>> = emptyMap()
    ): List<NameEntry> = names(catalog.decoctions, "decoction", overrides, customs.map { it.name }, aliases)

    fun western(
        catalog: Catalog,
        overrides: List<CatalogOverrideEntity>,
        customs: List<CustomMedEntity>,
        aliases: Map<String, List<String>> = emptyMap()
    ): List<WesternEntry> = meds(catalog.western, "western", overrides, customs, aliases)

    fun patents(
        catalog: Catalog,
        overrides: List<CatalogOverrideEntity>,
        customs: List<CustomMedEntity>,
        aliases: Map<String, List<String>> = emptyMap()
    ): List<WesternEntry> = meds(catalog.patent, "patent", overrides, customs, aliases)

    private fun meds(
        builtin: List<WesternMed>,
        kind: String,
        overrides: List<CatalogOverrideEntity>,
        customs: List<CustomMedEntity>,
        aliases: Map<String, List<String>> = emptyMap()
    ): List<WesternEntry> {
        val map = overrides.filter { it.kind == kind }.associateBy { it.name }
        val builtins = builtin.mapNotNull { med ->
            val o = map[med.name]
            if (o?.deleted == true) return@mapNotNull null
            val form = o?.form?.ifBlank { null } ?: med.form
            val spec = o?.spec?.ifBlank { null } ?: med.spec
            val amount = o?.amount?.ifBlank { null } ?: med.amount
            // 资产里的拼音由 tools/regenerate_pinyin.py 统一生成，优先使用它：
            // 不依赖设备 ICU，也保证分类内 A-Z 排序在多音字修复后依然稳定。
            val parts = pinyinParts(
                o,
                med.pinyin.ifBlank { Pinyin.full(med.name) },
                med.initials.ifBlank { Pinyin.initials(med.name) }
            )
            WesternEntry(
                name = med.name,
                form = form,
                spec = spec,
                amount = amount,
                defaultForm = form,
                defaultSpec = spec,
                defaultAmount = amount,
                initials = parts.initial,
                pinyin = parts.display,
                pinyinFull = parts.full,
                alias = o?.alias.orEmpty(),
                aliases = aliases[med.name].orEmpty(),
                category = o?.category?.trim().orEmpty()
                    .takeUnless { it.isBlank() || it == "其他" }
                    ?: med.category.ifBlank { "其他" },
                builtin = true,
                hidden = o?.hidden == true,
                kind = kind
            )
        }
        val custom = customs.filter { it.kind == kind || (kind == "western" && it.kind.isBlank()) }.mapNotNull { c ->
            val o = map[c.name]
            if (o?.deleted == true) return@mapNotNull null
            val form = o?.form?.ifBlank { null } ?: c.form
            val spec = o?.spec?.ifBlank { null } ?: c.spec
            val amount = o?.amount?.ifBlank { null } ?: c.amount
            val fallbackFull = c.pinyinFull.ifBlank { c.pinyin.ifBlank { Pinyin.full(c.name) } }
            val fallbackInitial = c.pinyinInitial.ifBlank {
                if (c.pinyin.isNotBlank()) Pinyin.initialsFrom(c.pinyin) else Pinyin.initials(c.name)
            }
            val parts = pinyinParts(o, fallbackFull, fallbackInitial)
            WesternEntry(
                name = c.name,
                form = form,
                spec = spec,
                amount = amount,
                defaultForm = form,
                defaultSpec = spec,
                defaultAmount = amount,
                initials = parts.initial,
                pinyin = parts.display,
                pinyinFull = parts.full,
                alias = o?.alias.orEmpty(),
                category = c.category.ifBlank { "自定义" },
                builtin = false,
                hidden = o?.hidden == true,
                kind = kind
            )
        }
        return builtins + custom
    }

    private fun names(
        builtinNames: List<String>,
        kind: String,
        overrides: List<CatalogOverrideEntity>,
        customs: List<String>,
        aliases: Map<String, List<String>> = emptyMap()
    ): List<NameEntry> {
        val map = overrides.filter { it.kind == kind }.associateBy { it.name }
        val builtins = builtinNames.mapNotNull { name ->
            val o = map[name]
            if (o?.deleted == true) return@mapNotNull null
            NameEntry(name, o?.alias.orEmpty(), true, o?.hidden == true)
        }
        val custom = customs.mapNotNull { name ->
            val o = map[name]
            if (o?.deleted == true) return@mapNotNull null
            NameEntry(name, o?.alias.orEmpty(), false, o?.hidden == true)
        }
        return builtins + custom
    }

    /**
     * 拼音检索规则（v1.7 起严格化）：
     * - 汉字/别名：包含匹配；
     * - 字母输入：与首字母串**完全相等**（hs 只命中 hs），或与全拼**前缀匹配**
     *   （huas / huash / huashi 命中 huashi）；
     * - 不再做“字母子序列”匹配，避免 hs 误命中 chishao。
     */
    fun matches(
        entryName: String,
        alias: String,
        query: String,
        pinyinFull: String = "",
        pinyinInitial: String = "",
        pinyinSpace: String = "",
        aliases: List<String> = emptyList()
    ): Boolean {
        val q = query.trim()
        if (q.isEmpty()) return true
        if (entryName.contains(q, ignoreCase = true)) return true
        // ???????/?????????????????/???/????????
        val aliasList = (if (aliases.isNotEmpty()) aliases else alias.split(',', '?', '?', ';', '?'))
            .map { it.trim() }.filter { it.isNotEmpty() }
        if (aliasList.any { it.contains(q, ignoreCase = true) }) return true
        if (aliasList.any { aliasHits(it, q) }) return true
        if (alias.isNotBlank() && alias.contains(q, ignoreCase = true)) return true
        var lettersOnly = true
        val compact = buildString {
            q.lowercase().forEach { ch ->
                when {
                    ch in 'a'..'z' -> append(ch)
                    ch.isWhitespace() || ch == '\'' || ch == '?' || ch == '?' || ch == '-' -> Unit
                    else -> lettersOnly = false
                }
            }
        }
        if (!lettersOnly || compact.isEmpty()) return false
        val full = pinyinFull.lowercase().replace(" ", "").replace("'", "")
        val initial = pinyinInitial.lowercase().replace(" ", "")
        // ??????hs ??? huashi?????????????? chishao?
        if (initial.isNotEmpty() && initial == compact) return true
        // ?????huas / huash / huashi ???? huashi?
        if (full.isNotEmpty() && full.startsWith(compact)) return true
        val syllables = Pinyin.syllables(pinyinSpace)
        if (syllables.isNotEmpty()) {
            // ?????mhu ? ma huang?mhg ? ma huang gen?
            if (matchMixedPrefix(compact, syllables)) return true
            // ??????????????????banxia ? fa ban xia?
            if (full.isNotEmpty() && containsAtSyllableBoundary(full, compact, syllables)) return true
        }
        return false
    }

    /** ????????????????????????????????? */
    private fun aliasHits(aliasText: String, compact: String): Boolean {
        if (compact.isEmpty()) return false
        // 别名可能是中文（如「阿莫灵」）或中英混排：先按单元转成音节，再统一匹配。
        val space = if (aliasText.any { AliasUnits.isHan(it) }) {
            Pinyin.suggestSyllables(aliasText)
        } else {
            Pinyin.syllables(aliasText).joinToString(" ")
        }
        if (space.isBlank()) return false
        val full = space.replace(" ", "")
        val initial = Pinyin.initialsFrom(space)
        if (initial.isNotEmpty() && initial == compact) return true
        if (full.startsWith(compact)) return true
        val syllables = Pinyin.syllables(space)
        if (matchMixedPrefix(compact, syllables)) return true
        if (containsAtSyllableBoundary(full, compact, syllables)) return true
        return false
    }

    private fun matchMixedPrefix(query: String, syllables: List<String>): Boolean {
        // ?????????????????fu chao bai zhu???? bz ???
        for (start in syllables.indices) {
            var positions = setOf(0)
            for (syl in syllables.subList(start, syllables.size)) {
                if (syl.isEmpty()) continue
                val next = HashSet<Int>()
                for (pos in positions) {
                    if (pos >= query.length) continue
                    if (query[pos] == syl[0]) next.add(pos + 1)
                    val max = minOf(syl.length, query.length - pos)
                    for (k in 1..max) {
                        if (query.regionMatches(pos, syl, 0, k)) next.add(pos + k)
                    }
                }
                if (query.length in next) return true
                positions = next
                if (positions.isEmpty()) break
            }
        }
        return false
    }

    private fun containsAtSyllableBoundary(full: String, query: String, syllables: List<String>): Boolean {
        var offset = 0
        val boundaries = HashSet<Int>()
        for (syl in syllables) { boundaries.add(offset); offset += syl.length }
        boundaries.add(offset)
        for (start in boundaries) {
            if (!full.startsWith(query, start)) continue
            val end = start + query.length
            if (end == full.length || end in boundaries) return true
        }
        return false
    }

    private data class Parts(val display: String, val full: String, val initial: String, val space: String)

    private fun pinyinParts(
        o: CatalogOverrideEntity?,
        fallbackFull: String,
        fallbackInitial: String,
        fallbackSpace: String = ""
    ): Parts {
        val raw = o?.pinyin?.trim().orEmpty()
        if (raw.isNotEmpty()) {
            val full = o?.pinyinFull?.trim().orEmpty().ifBlank { Pinyin.fullFrom(raw) }
            val initial = o?.pinyinInitial?.trim().orEmpty().ifBlank { Pinyin.initialsFrom(raw) }
            return Parts(raw, full.lowercase(), initial.lowercase(), raw)
        }
        val full = o?.pinyinFull?.trim().orEmpty().ifBlank {
            fallbackFull.lowercase().replace(" ", "").replace("'", "")
        }
        val initial = o?.pinyinInitial?.trim().orEmpty().ifBlank {
            fallbackInitial.lowercase().replace(" ", "")
        }
        val space = o?.pinyin?.trim().orEmpty().ifBlank { fallbackSpace.trim() }
        return Parts(space.ifBlank { full }, full, initial, space)
    }
}
