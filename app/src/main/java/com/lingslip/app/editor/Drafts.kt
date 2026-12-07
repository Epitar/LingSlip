package com.lingslip.app.editor

import org.json.JSONArray
import org.json.JSONObject

/**
 * 处方草稿的序列化。
 *
 * 草稿按「病历 + 处方类型」保存在 Room 的 prescription_drafts 表，
 * 关闭处方面板或进程被杀后再次进入可继续编辑；插入处方后由调用方清空。
 */
object Drafts {
    const val HERB = "herb"
    const val ACUPOINT = "acupoint"
    const val WESTERN = "western"
    const val PATENT = "patent"

    fun encodeHerbs(items: List<PrescriptionItem>): String {
        val array = JSONArray()
        items.forEach { item ->
            array.put(
                JSONObject().apply {
                    put("name", item.name)
                    put("dose", item.dose)
                    put("unit", item.unit)
                    put("decoction", item.decoction)
                    put("display", item.display)
                    put("alternates", item.alternates)
                }
            )
        }
        return array.toString()
    }

    fun decodeHerbs(payload: String?): List<PrescriptionItem> {
        if (payload.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(payload)
            List(array.length()) { index ->
                val obj = array.getJSONObject(index)
                PrescriptionItem(
                    name = obj.optString("name"),
                    dose = obj.optString("dose", "10"),
                    unit = obj.optString("unit", "g"),
                    decoction = obj.optString("decoction"),
                    display = obj.optString("display"),
                    alternates = obj.optString("alternates")
                )
            }.filter { it.name.isNotBlank() }
        }.getOrDefault(emptyList())
    }

    fun encodePoints(points: List<String>): String {
        val array = JSONArray()
        points.forEach { array.put(it) }
        return array.toString()
    }

    fun decodePoints(payload: String?): List<String> {
        if (payload.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(payload)
            List(array.length()) { array.getString(it) }.filter { it.isNotBlank() }
        }.getOrDefault(emptyList())
    }

    fun encodeWestern(items: List<WesternItem>): String {
        val array = JSONArray()
        items.forEach { item ->
            array.put(
                JSONObject().apply {
                    put("name", item.name)
                    put("form", item.form)
                    put("spec", item.spec)
                    put("amount", item.amount)
                    put("english", item.english)
                    put("brands", item.brands)
                    put("mode", item.mode)
            put("selectedBrand", item.selectedBrand)
                    put("selectedAlias", item.selectedAlias)
                }
            )
        }
        return array.toString()
    }

    fun decodeWestern(payload: String?): List<WesternItem> {
        if (payload.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(payload)
            List(array.length()) { index ->
                val obj = array.getJSONObject(index)
                WesternItem(
                    name = obj.optString("name"),
                    form = obj.optString("form"),
                    spec = obj.optString("spec"),
                    amount = obj.optString("amount"),
                    english = obj.optString("english"),
                    brands = obj.optString("brands"),
                    mode = obj.optInt("mode"),
            selectedBrand = obj.optString("selectedBrand")
                )
            }.filter { it.name.isNotBlank() }
        }.getOrDefault(emptyList())
    }
}
