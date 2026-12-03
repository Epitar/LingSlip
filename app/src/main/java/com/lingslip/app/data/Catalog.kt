package com.lingslip.app.data

import android.content.Context
import org.json.JSONArray

data class Herb(val name: String, val pinyin: String, val category: String, val initials: String = "")
data class Meridian(val name: String, val points: List<String>)

/** 内置西药：名称、剂型、规格、默认数量、拼音首字母、类别。 */
data class WesternMed(
    val name: String,
    val form: String,
    val spec: String,
    val amount: String,
    val initials: String,
    val category: String,
    /** 构建期生成的全拼（空格分隔），用于分类内的 A-Z 排序与检索兜底。 */
    val pinyin: String = ""
)

data class Catalog(
    val herbs: List<Herb>,
    val meridians: List<Meridian>,
    val decoctions: List<String>,
    val units: List<String>,
    val western: List<WesternMed> = emptyList(),
    val patent: List<WesternMed> = emptyList(),
    /** 内置腧穴的构建期拼音（穴名 → 空格分隔音节），确保低版本系统也能检索。 */
    val pointPinyin: Map<String, String> = emptyMap()
) {
    val allPoints: List<Pair<String, String>> by lazy {
        meridians.flatMap { m -> m.points.map { it to m.name } }
    }
}

/** 读取 assets 内置中药、经络腧穴、煎煮法、单位与西药。完全离线。 */
object AssetCatalog {
    @Volatile
    private var cached: Catalog? = null

    fun load(context: Context): Catalog {
        val current = cached
        if (current != null) return current
        val cat = synchronized(this) {
            cached ?: run {
                // 任一资产缺失或损坏都不应让应用启动崩溃：降级为空目录并继续运行。
                val herbs = runCatching { parseHerbs(readAsset(context, "catalog/herbs.json")) }.getOrDefault(emptyList())
                val meridians = runCatching { parseMeridians(readAsset(context, "catalog/acupoints.json")) }.getOrDefault(emptyList())
                val decoctions = runCatching { parseStrings(readAsset(context, "catalog/decoctions.json")) }.getOrDefault(emptyList())
                val units = runCatching { parseStrings(readAsset(context, "catalog/units.json")) }.getOrDefault(emptyList())
                val western = runCatching { parseWestern(readAsset(context, "catalog/western.json")) }.getOrDefault(emptyList())
                val patent = runCatching { parseWestern(readAsset(context, "catalog/patent.json")) }.getOrDefault(emptyList())
                val pointPinyin = runCatching { parseStringMap(readAsset(context, "catalog/acupoints_pinyin.json")) }.getOrDefault(emptyMap())
                Catalog(herbs, meridians, decoctions, units, western, patent, pointPinyin)
                    .also { cached = it }
            }
        }
        return cat
    }

    private fun readAsset(context: Context, path: String): String =
        context.assets.open(path).bufferedReader(Charsets.UTF_8).use { it.readText() }

    private fun parseHerbs(json: String): List<Herb> {
        val arr = JSONArray(json)
        return List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            val pinyin = o.optString("pinyin", "")
            Herb(
                name = o.getString("name"),
                pinyin = pinyin,
                category = o.optString("category", ""),
                // 拼音数据在构建期已清洗为「空格分隔 + 首字母」，不再用紧凑串推导首字母，
                // 否则 "huashi" 会被算成 "h" 并短路 ICU 回退（v1.7.1 的 hs 搜不到滑石即此因）。
                initials = o.optString("initials", "")
            )
        }
    }

    private fun parseWestern(json: String): List<WesternMed> {
        val arr = JSONArray(json)
        return List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            WesternMed(
                name = o.getString("name"),
                form = o.optString("form", ""),
                spec = o.optString("spec", ""),
                amount = o.optString("amount", ""),
                initials = o.optString("initials", ""),
                category = o.optString("category", ""),
                pinyin = o.optString("pinyin", "")
            )
        }
    }

    private fun parseMeridians(json: String): List<Meridian> {
        val arr = JSONArray(json)
        return List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            val points = o.getJSONArray("points")
            Meridian(o.getString("meridian"), List(points.length()) { points.getString(it) })
        }
    }

    private fun parseStrings(json: String): List<String> {
        val arr = JSONArray(json)
        return List(arr.length()) { arr.getString(it) }
    }

    private fun parseStringMap(json: String): Map<String, String> {
        val o = org.json.JSONObject(json)
        val map = LinkedHashMap<String, String>()
        for (key in o.keys()) {
            val v = o.optString(key, "").trim()
            if (v.isNotEmpty()) map[key] = v
        }
        return map
    }

    /** 由空格分隔的全拼推导首字母：huang qi → hq。 */
    fun initialsOf(pinyin: String): String = pinyin
        .split(' ', '-', '\'')
        .mapNotNull { it.firstOrNull()?.lowercaseChar() }
        .joinToString("")
}
