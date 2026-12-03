package com.lingslip.app.data

/**
 * 编辑器底部快捷工具按钮的稳定顺序与中文标签。
 *
 * 持久化只保存 id 列表（逗号分隔），因此升级后新增按钮会自动补在末尾，
 * 旧版本保存的顺序也不会失效。界面统一使用 [labels] 中的中文名称，
 * 设置页与底部工具栏共用同一份数据，避免出现英文 key。
 */
object ToolOrder {

    val ids = listOf(
        "paragraph", "h1", "h2", "bullet", "ordered", "quote", "divider",
        "bold", "italic", "underline", "strike", "todo",
        "table", "image", "video", "camera", "herb", "acupoint", "western", "patent"
    )

    /** 设置页排序列表与底部工具栏共用的中文名称。 */
    val labels: Map<String, String> = mapOf(
        "paragraph" to "正文",
        "h1" to "标题 1",
        "h2" to "标题 2",
        "bullet" to "无序列表",
        "ordered" to "有序列表",
        "quote" to "引用",
        "divider" to "分割线",
        "bold" to "加粗",
        "italic" to "斜体",
        "underline" to "下划线",
        "strike" to "删除线",
        "todo" to "待办",
        "table" to "表格",
        "image" to "图片",
        "video" to "视频",
        "camera" to "拍照",
        "herb" to "中药处方",
        "acupoint" to "针灸处方",
        "western" to "西药处方",
        "patent" to "中成药处方"
    )

    /**
     * 解析用户保存的顺序：保留合法且不重复的 id，其余按默认顺序补齐。
     * 非法/空字符串会安全回退到完整默认顺序。
     */
    fun parse(raw: String): List<String> {
        val saved = raw.split(',')
            .map { it.trim() }
            .filter { it in ids }
            .distinct()
        val merged = (saved + ids.filterNot { it in saved }).toMutableList()
        // 升级用户：旧顺序里没有 ordered，把它插到「无序列表」正下方。
        if ("ordered" !in saved) {
            val at = merged.indexOf("bullet")
            if (at >= 0) {
                merged.remove("ordered")
                merged.add(at + 1, "ordered")
            }
        }
        return merged
    }

    fun label(id: String): String = labels[id] ?: id

    /** 解析被禁用的工具 id（逗号分隔）。 */
    fun parseDisabled(raw: String): Set<String> =
        raw.split(',').map { it.trim() }.filter { it in ids }.toSet()

    /** 过滤掉被禁用的工具，返回实际渲染顺序。 */
    fun enabled(raw: String, disabledRaw: String): List<String> {
        val disabled = parseDisabled(disabledRaw)
        return parse(raw).filterNot { it in disabled }
    }
}
