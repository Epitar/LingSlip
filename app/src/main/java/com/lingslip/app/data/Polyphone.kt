package com.lingslip.app.data

import java.util.Locale

/**
 * 中药/西药名称的拼音音节生成。
 *
 * 规则：词级多音字词典最长匹配优先，其次逐字使用系统 ICU（见 [Pinyin]）。
 * 这样「白术」得到 `bai zhu` 而不是 `bai shu`，「阿胶」得到 `e jiao`。
 * 完全离线，词典只有几十条，体积可忽略。
 */
object Polyphone {

    private val PHRASES: Map<String, List<String>> = mapOf(
        "熟地黄" to listOf("shu", "di", "huang"),
        "生地黄" to listOf("sheng", "di", "huang"),
        "海螵蛸" to listOf("hai", "piao", "xiao"),
        "瓦楞子" to listOf("wa", "leng", "zi"),
        "白术" to listOf("bai", "zhu"),
        "苍术" to listOf("cang", "zhu"),
        "川芎" to listOf("chuan", "xiong"),
        "阿胶" to listOf("e", "jiao"),
        "厚朴" to listOf("hou", "po"),
        "桔梗" to listOf("jie", "geng"),
        "薄荷" to listOf("bo", "he"),
        "地黄" to listOf("di", "huang"),
        "柴胡" to listOf("chai", "hu"),
        "大枣" to listOf("da", "zao"),
        "生姜" to listOf("sheng", "jiang"),
        "干姜" to listOf("gan", "jiang"),
        "甘草" to listOf("gan", "cao"),
        "当归" to listOf("dang", "gui"),
        "鹿茸" to listOf("lu", "rong"),
        "龟甲" to listOf("gui", "jia"),
        "鳖甲" to listOf("bie", "jia"),
        "重楼" to listOf("chong", "lou"),
        "诃子" to listOf("he", "zi"),
        "秦艽" to listOf("qin", "jiao"),
        "栀子" to listOf("zhi", "zi"),
        "枸杞" to listOf("gou", "qi"),
        "蛤壳" to listOf("ge", "qiao"),
        "荨麻" to listOf("qian", "ma"),
        "茜草" to listOf("qian", "cao"),
        "没药" to listOf("mo", "yao"),
        "藏红花" to listOf("zang", "hong", "hua"),
        "滑石" to listOf("hua", "shi"),
        "赤芍" to listOf("chi", "shao"),
        "白芍" to listOf("bai", "shao"),
        "法半夏" to listOf("fa", "ban", "xia"),
        "姜半夏" to listOf("jiang", "ban", "xia"),
        "清半夏" to listOf("qing", "ban", "xia"),
        "麻黄" to listOf("ma", "huang"),
        "麻黄根" to listOf("ma", "huang", "gen"),
        "黄芪" to listOf("huang", "qi"),
        "黄芩" to listOf("huang", "qin"),
        "黄连" to listOf("huang", "lian"),
        "大黄" to listOf("dai", "huang"),
        "茯苓" to listOf("fu", "ling"),
        "桂枝" to listOf("gui", "zhi"),
        "陈皮" to listOf("chen", "pi"),
        "半夏" to listOf("ban", "xia"),
        "附子" to listOf("fu", "zi"),
        "金银花" to listOf("jin", "yin", "hua"),
        "参苏丸" to listOf("shen", "su", "wan"),
        "党参" to listOf("dang", "shen"),
        "丹参" to listOf("dan", "shen"),
        "人参" to listOf("ren", "shen"),
        "玄参" to listOf("xuan", "shen"),
        "苦参" to listOf("ku", "shen"),
        "沙参" to listOf("sha", "shen"),
        "西洋参" to listOf("xi", "yang", "shen"),
        "肺力咳合剂" to listOf("fei", "li", "ke", "he", "ji"),
        "黄柏" to listOf("huang", "bo"),
        "柏子仁" to listOf("bai", "zi", "ren"),
        "骨碎补" to listOf("gu", "sui", "bu"),
        "何首乌" to listOf("he", "shou", "wu"),
        "女贞子" to listOf("nv", "zhen", "zi"),
        "菟丝子" to listOf("tu", "si", "zi"),
        "牛膝" to listOf("niu", "xi"),
        "泽泻" to listOf("ze", "xie"),
        "萹蓄" to listOf("bian", "xu"),
        "瞿麦" to listOf("qu", "mai"),
        "萆薢" to listOf("bi", "xie"),
        "淫羊藿" to listOf("yin", "yang", "huo"),
        "补骨脂" to listOf("bu", "gu", "zhi"),
        "益智仁" to listOf("yi", "zhi", "ren"),
        "蛤蚧" to listOf("ge", "jie"),
        "紫河车" to listOf("zi", "he", "che")
    )

    /**
     * 单字强制读音：词表未覆盖时优先于系统 ICU。
     *
     * 都是中药/西药名里高频、而 ICU 默认读音会出错的字：
     * 参 → shen（党参、参苏丸），咳 → ke（肺力咳），术 → zhu（白术），
     * 朴 → po（厚朴），芎 → xiong（川芎），蛸 → xiao（海螵蛸），
     * 蛤 → ge（蛤壳），荨/茜 → qian，藏 → zang（藏红花），没 → mo（没药）。
     */
    private val CHAR_OVERRIDES: Map<Char, String> = mapOf(
        '参' to "shen",
        '咳' to "ke",
        '术' to "zhu",
        '朴' to "po",
        '芎' to "xiong",
        '蛸' to "xiao",
        '蛤' to "ge",
        '荨' to "qian",
        '茜' to "qian",
        '藏' to "zang",
        '没' to "mo"
    )

    /** 把名称拆成音节数组；非汉字（字母/数字）连续段作为一个音节。 */
    fun syllables(text: String): List<String> {
        val out = ArrayList<String>(text.length)
        var i = 0
        while (i < text.length) {
            var matched = false
            val maxLen = minOf(4, text.length - i)
            for (len in maxLen downTo 2) {
                val phrase = PHRASES[text.substring(i, i + len)]
                if (phrase != null) {
                    out.addAll(phrase)
                    i += len
                    matched = true
                    break
                }
            }
            if (matched) continue
            val ch = text[i]
            when {
                isHan(ch) -> {
                    val overridden = CHAR_OVERRIDES[ch]
                    val p = overridden ?: Pinyin.full(ch.toString())
                    if (p.isNotBlank()) out.add(p)
                    i++
                }
                ch.isLetterOrDigit() && ch.code < 128 -> {
                    val sb = StringBuilder()
                    while (i < text.length && text[i].isLetterOrDigit() && text[i].code < 128) {
                        sb.append(text[i].lowercaseChar())
                        i++
                    }
                    if (sb.isNotEmpty()) out.add(sb.toString())
                }
                else -> i++
            }
        }
        return out
    }

    fun spaceOf(syllables: List<String>): String = syllables.joinToString(" ")

    fun initialsOf(syllables: List<String>): String =
        syllables.mapNotNull { it.firstOrNull() }.joinToString("")

    fun compactOf(syllables: List<String>): String = syllables.joinToString("")

    /** 用户手填的「bai zhu」→ 音节数组；空串返回空。 */
    fun fromRaw(raw: String): List<String> = raw.trim().lowercase(Locale.ROOT)
        .split(Regex("[\\s'’·\\-]+"))
        .filter { part -> part.isNotEmpty() && part.all { it in 'a'..'z' || it in '0'..'9' } }

    private fun isHan(ch: Char): Boolean =
        Character.UnicodeScript.of(ch.code) == Character.UnicodeScript.HAN
}
