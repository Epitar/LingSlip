package com.lingslip.app.data

/**
 * 一个可显示的「名称」：通用名之外的别名 / 别名，带自己的音节拼音。
 *
 * 拼音用空格分隔（例如 "en bi pu"），与数据库中已有的 pinyinSpace 约定一致。
 */
data class NameTag(
    val name: String,
    val pinyin: String = ""
) {
    fun compact(): String = pinyin.filter { it.isLetterOrDigit() }.lowercase()

    fun initials(): String = pinyin.split(' ')
        .mapNotNull { it.firstOrNull()?.lowercaseChar() }
        .joinToString("")
}

/**
 * 别名的存储格式（[com.lingslip.app.data.MedicationEntity.brandNames] 与 `brandPinyin`）：
 * 名称用逗号分隔、拼音用 `|` 分隔，两者按顺序一一对应；旧数据拼音缺项时按需推导。
 *
 * 这里把「解析 / 序列化」收在一处，避免列表、表单、索引三处各自 split 造成错位。
 */
object MedTags {

    fun brands(med: MedicationEntity): List<NameTag> {
        val names = med.brandNames.split(',', '，')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        if (names.isEmpty()) return emptyList()
        val pinyins = med.brandPinyin.split('|').map { it.trim() }
        return names.mapIndexed { index, name ->
            NameTag(name, pinyins.getOrElse(index) { "" })
        }
    }

    fun namesOf(tags: List<NameTag>): String = tags.joinToString(",") { it.name.trim() }

    fun pinyinOf(tags: List<NameTag>): String = tags.joinToString("|") { it.pinyin.trim() }

    /** 该名称用于展示的拼音；缺省时按汉字即时推导（不写库）。 */
    fun pinyinFor(tag: NameTag): String {
        val stored = tag.pinyin.trim()
        val units = AliasUnits.units(tag.name)
        if (stored.isNotEmpty()) {
            // 旧数据可能把整串拼音存成一个 token（如「阿莫灵」存成 amoling），
            // token 数与最小单元数不匹配时按当前规则重新推导，保证 aml 可命中。
            val tokens = Polyphone.fromRaw(stored)
            if (units.isNotEmpty() && tokens.size != units.size) {
                val suggested = Pinyin.suggestSyllables(tag.name)
                if (suggested.isNotBlank()) return suggested
            }
            return stored
        }
        return Polyphone.spaceOf(Polyphone.syllables(tag.name)).trim()
    }

    /** 用于 Tag 展示的 "(en bi pu)" 片段；推导失败时返回空串。 */
    fun suffixFor(tag: NameTag): String {
        val py = pinyinFor(tag)
        return if (py.isBlank()) "" else "($py)"
    }
}
