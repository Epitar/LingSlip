package com.lingslip.app.data

import android.icu.text.Transliterator
import android.os.Build
import java.text.Normalizer
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * 本地拼音首字母工具。
 *
 * Android 10（API 29）起系统 ICU 提供稳定的「Han-Latin」转换器；Android 8/9 上
 * 部分机型的 ICU 版本不含该转换器，此时返回空串，搜索仍可按名称、别名和内置
 * pinyin 字段匹配。全程离线，不增加安装包体积。
 */
object Pinyin {

    private val cache = ConcurrentHashMap<String, String>()
    private val fullCache = ConcurrentHashMap<String, String>()
    private val charCache = ConcurrentHashMap<Char, Char>()
    private val charFullCache = ConcurrentHashMap<Char, String>()

    @Volatile
    private var transliterator: Transliterator? = null

    @Volatile
    private var unavailable = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q

    @Volatile
    private var appContext: android.content.Context? = null

    @Volatile
    private var charTable: Map<Char, String>? = null

    /** 记录 Context，用于在 ICU 不可用或低版本系统上读取离线单字表。 */
    fun init(context: android.content.Context) {
        appContext = context.applicationContext
        ensure()
        runCatching { charTable }
    }

    fun ready(): Boolean = ensure() != null

    /** 汉字取拼音首字母，已输入的拉丁字母/数字原样保留并转小写。 */
    fun initials(text: String): String {
        if (text.isBlank()) return ""
        cache[text]?.let { return it }
        val computed = buildString {
            text.forEach { ch ->
                when {
                    isHan(ch) -> charInitial(ch)?.let { append(it) }
                    ch in 'A'..'Z' -> append(ch.lowercaseChar())
                    ch in 'a'..'z' || ch in '0'..'9' -> append(ch)
                }
            }
        }
        cache[text] = computed
        return computed
    }

    /** 汉字的无声调全拼，拉丁字母/数字原样保留，例如「黄芪」→「huangqi」。 */
    fun full(text: String): String {
        if (text.isBlank()) return ""
        fullCache[text]?.let { return it }
        val computed = buildString {
            text.forEach { ch ->
                when {
                    isHan(ch) -> {
                        val p = charPinyin(ch)
                        if (p.isEmpty()) append(ch) else append(p)
                    }
                    ch in 'A'..'Z' -> append(ch.lowercaseChar())
                    ch in 'a'..'z' || ch in '0'..'9' -> append(ch)
                }
            }
        }
        fullCache[text] = computed
        return computed
    }

    /** 把用户输入的「bai zhu」拆成音节；只保留字母，忽略空格/撇号/连字符。 */
    fun syllables(raw: String): List<String> = raw.trim().lowercase(Locale.ROOT)
        .split(Regex("[\\s'’·\\-]+"))
        .filter { it.isNotEmpty() && it.all { c -> c in 'a'..'z' } }

    /** 音节串 → 全拼（bai zhu → baizhu）。 */
    fun fullFrom(raw: String): String = syllables(raw).joinToString("")

    /** 音节串 → 首字母（bai zhu → bz）。 */
    fun initialsFrom(raw: String): String = syllables(raw).mapNotNull { it.firstOrNull() }.joinToString("")

    /**
     * 按「最小单元」给出建议音节，供编辑框预填：
     * 汉字严格逐字，连续的英文/数字整体保留，绝不把整串塞进一个框。
     * 阿莫西林（阿莫仙 Amoxil）：a mo xi lin amoxilin，别名 a mo xian / amoxil。
     */
    fun suggestSyllables(text: String): String = AliasUnits.units(text)
        .mapNotNull { unit ->
            if (unit.all { isHan(it) }) {
                Polyphone.syllables(unit).firstOrNull()?.takeIf { it.isNotBlank() }
            } else {
                unit.lowercase(Locale.ROOT)
            }
        }
        .joinToString(" ")

    private fun isHan(ch: Char): Boolean = Character.UnicodeScript.of(ch.code) == Character.UnicodeScript.HAN

    private fun charPinyin(ch: Char): String {
        charFullCache[ch]?.let { return it }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            val plain = offlineChar(ch)
            if (plain.isNotEmpty()) charFullCache[ch] = plain
            return plain
        }
        val fromIcu = ensure()?.let { han ->
            runCatching { han.transliterate(ch.toString()) }.getOrNull()
                ?.let { raw ->
                    Normalizer.normalize(raw, Normalizer.Form.NFD)
                        .replace(Regex("\\p{M}+"), "")
                        .lowercase(Locale.ROOT)
                        .filter { it in 'a'..'z' }
                }
        }.orEmpty()
        // ICU 缺失（API 26–28 部分机型）时回退到随包分发的离线单字表。
        val plain = fromIcu.ifBlank { offlineChar(ch) }
        if (plain.isNotEmpty()) charFullCache[ch] = plain
        return plain
    }

    /** 单测用：直接注入单字表，避免依赖 Android assets。 */
    internal fun installCharTableForTest(table: Map<Char, String>) {
        charTable = table
    }

    /** 资产里的离线单字拼音表：每行「字<TAB>音节」。 */
    private fun offlineChar(ch: Char): String {
        val table = charTable ?: loadCharTable().also { charTable = it }
        return table[ch].orEmpty()
    }

    private fun loadCharTable(): Map<Char, String> {
        val ctx = appContext ?: return emptyMap()
        return runCatching {
            ctx.assets.open("catalog/char_pinyin.tsv").bufferedReader(Charsets.UTF_8).useLines { lines ->
                val map = HashMap<Char, String>(4096)
                lines.forEach { line ->
                    val tab = line.indexOf('\t')
                    if (tab > 0 && line.length > tab + 1) {
                        map[line[0]] = line.substring(tab + 1).trim().lowercase(Locale.ROOT)
                    }
                }
                map
            }
        }.getOrDefault(emptyMap())
    }

    private fun charInitial(ch: Char): Char? {
        charCache[ch]?.let { return it }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        val han = ensure() ?: return null
        val pinyin = runCatching { han.transliterate(ch.toString()) }.getOrNull() ?: return null
        val plain = Normalizer.normalize(pinyin, Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
            .lowercase(Locale.ROOT)
        val letter = plain.firstOrNull { it in 'a'..'z' } ?: return null
        charCache[ch] = letter
        return letter
    }

    @android.annotation.TargetApi(Build.VERSION_CODES.Q)
    private fun ensure(): Transliterator? {
        if (unavailable) return null
        transliterator?.let { return it }
        synchronized(this) {
            transliterator?.let { return it }
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                unavailable = true
                return null
            }
            val created = runCatching { Transliterator.getInstance("Han-Latin") }.getOrNull()
            if (created == null) unavailable = true else transliterator = created
            return created
        }
    }
}
