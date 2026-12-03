package com.lingslip.app.data

/**
 * 别名的「中英文边界」工具。
 *
 * 历史数据里存在把中文名与英文别名写进同一个别名的情况（如「阿莫仙 Amoxil」），
 * 也有把整串拼音塞进一个音节框的历史拼音。这里统一提供两种切分：
 *
 * - [words]：存储用的别名切分。连续汉字保留为一个词，连续拉丁字母/数字保留为一个词，
 *   空白与中英文标点只作分隔。`阿莫仙 Amoxil` → `[阿莫仙, Amoxil]`。
 * - [units]：编辑/拼音用的最小单元。汉字严格逐字，拉丁词整体保留。
 *   `阿莫仙` → `[阿, 莫, 仙]`，`Amoxil` → `[Amoxil]`。
 *
 * 两个函数都是纯函数、无 Android 依赖，可直接在 JVM 单测中使用。
 */
object AliasUnits {

    fun isHan(ch: Char): Boolean =
        Character.UnicodeScript.of(ch.code) == Character.UnicodeScript.HAN

    private fun isLatin(ch: Char): Boolean =
        ch in 'A'..'Z' || ch in 'a'..'z' || ch in '0'..'9'

    private fun isDelimiter(ch: Char): Boolean =
        ch.isWhitespace() || ch in "、,，/／;；:：()（）[]【】<>《》\"'“”‘’·|+&"

    /** 别名存储切分：汉字按「词」聚合，英文按「词」聚合，混排处断开。 */
    fun words(text: String): List<String> {
        val out = ArrayList<String>(2)
        val buffer = StringBuilder()
        var bufferHan = false

        fun flush() {
            val value = buffer.toString().trim()
            if (value.isNotEmpty()) out.add(value)
            buffer.setLength(0)
        }

        text.forEach { ch ->
            when {
                isDelimiter(ch) -> flush()
                isHan(ch) -> {
                    if (buffer.isNotEmpty() && !bufferHan) flush()
                    bufferHan = true
                    buffer.append(ch)
                }
                isLatin(ch) -> {
                    if (buffer.isNotEmpty() && bufferHan) flush()
                    bufferHan = false
                    buffer.append(ch)
                }
                else -> flush()
            }
        }
        flush()
        return out
    }

    /** 拼音/编辑最小单元：汉字逐字，英文整词。 */
    fun units(text: String): List<String> = words(text).flatMap { word ->
        if (word.all(::isHan)) word.map { it.toString() } else listOf(word)
    }

    /** 把一组历史别名展开成清洗后的独立别名（去重、保持顺序）。 */
    fun flatten(aliases: Iterable<String>, limit: Int = 12): List<String> =
        aliases.asSequence()
            .flatMap { words(it).asSequence() }
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(limit)
            .toList()
}
