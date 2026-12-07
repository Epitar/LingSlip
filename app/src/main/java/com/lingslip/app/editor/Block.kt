package com.lingslip.app.editor

import java.util.UUID

enum class BlockType(val label: String) {
    PARAGRAPH("正文"),
    H1("标题一"),
    H2("标题二"),
    H3("标题三"),
    BULLET("无序列表"),
    NUMBER("有序列表"),
    QUOTE("引用"),
    DIVIDER("分割线"),
    TABLE("表格"),
    IMAGE("图片"),
    VIDEO("视频"),
    TODO("待办")
}

/** 字符级样式区间（加粗/斜体），区间左闭右开。 */
data class Span(
    val start: Int,
    val end: Int,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false,
    val strike: Boolean = false
)

/**
 * 病历正文的结构化块。编辑器以块为单位所见即所得编辑，
 * 保存时序列化为 Markdown，读取时从 Markdown 解析回块。
 */
data class Block(
    val id: String = UUID.randomUUID().toString(),
    val type: BlockType = BlockType.PARAGRAPH,
    val text: String = "",
    val spans: List<Span> = emptyList(),
    val rows: List<List<String>> = emptyList(),
    val media: String = "",
    val caption: String = "",
    val checked: Boolean = false
) {
    val isText: Boolean
        get() = type in setOf(
            BlockType.PARAGRAPH, BlockType.H1, BlockType.H2, BlockType.H3,
            BlockType.BULLET, BlockType.NUMBER, BlockType.QUOTE, BlockType.TODO
        )
}

object Blocks {
    fun paragraph(text: String = ""): Block = Block(type = BlockType.PARAGRAPH, text = text)

    fun todo(text: String = "", checked: Boolean = false): Block =
        Block(type = BlockType.TODO, text = text, checked = checked)

    fun heading(level: Int, text: String = ""): Block = Block(
        type = when (level) {
            1 -> BlockType.H1
            2 -> BlockType.H2
            else -> BlockType.H3
        },
        text = text
    )

    fun table(rows: List<List<String>>): Block = Block(type = BlockType.TABLE, rows = normalizeTable(rows))

    fun table(columns: Int, rows: Int): Block =
        table(List(rows) { List(columns) { "" } })

    fun image(name: String, caption: String = ""): Block = Block(type = BlockType.IMAGE, media = name, caption = caption)

    fun video(name: String, caption: String = ""): Block = Block(type = BlockType.VIDEO, media = name, caption = caption)

    fun normalizeTable(rows: List<List<String>>): List<List<String>> {
        if (rows.isEmpty()) return listOf(listOf(""))
        val cols = rows.maxOf { it.size }.coerceAtLeast(1)
        return rows.map { row -> List(cols) { i -> row.getOrElse(i) { "" } } }
    }

    /**
     * 中药处方表格：4 列多行，按药味顺序每行最多 4 味，不足补空单元格。
     * 单元格格式：
     *   有特殊煎煮法 `中药名 剂量 （特殊煎煮法）`，如 `附子 10g （先煎）`
     *   无特殊煎煮法 `中药名 剂量`，如 `黄芪 15g`
     */
    fun herbTable(items: List<PrescriptionItem>): Block {
        val cells = items.map { it.cellText() }
        val rows = mutableListOf<List<String>>()
        var index = 0
        while (index < cells.size) {
            val row = MutableList(4) { "" }
            var col = 0
            while (col < 4 && index < cells.size) {
                row[col] = cells[index]
                col++
                index++
            }
            rows += row
        }
        if (rows.isEmpty()) rows += List(4) { "" }
        return table(rows)
    }

    /** 针灸处方文本：`合谷、百会、足三里`（中文顿号分隔）。 */
    fun acupointText(points: List<String>): String = points.joinToString("、")

    /**
     * 西药处方表格：2 列多行。左列药名，右列「剂型 规格 数量」按空格连接，
     * 缺失项自动省略；单元格居中显示。
     */
    fun westernTable(items: List<WesternItem>): Block {
        val rows = items.map { listOf(it.displayName, it.cellText()) }
        return table(rows.ifEmpty { listOf(listOf("", "")) })
    }
}

data class WesternItem(
    /** ?????????????????? */
    val name: String,
    val form: String = "",
    val spec: String = "",
    val amount: String = "",
    val english: String = "",
    val brands: String = "",
    /** 0 = ????1 = ????2 = ????3 = ?? */
    val mode: Int = 0,
    /** ??????????????????????? */
    val selectedBrand: String = "",
    /** ????????????????? */
    val selectedAlias: String = ""
) {
    val brandList: List<String>
        get() = brands.split(',', '，').map { it.trim() }.filter { it.isNotEmpty() }

    /** ????????? English???????????????? */
    private fun brandText(raw: String): String = raw.substringBefore(' ').trim().ifEmpty { raw }

    val displayName: String
        get() = when (mode % 4) {
            1 -> brandText(selectedBrand.ifBlank { brandList.firstOrNull().orEmpty() }).ifBlank { name }
            2 -> english.ifBlank { name }
            3 -> selectedAlias.ifBlank { name }
            else -> name
        }

    /** 是否存在可切换的第二个名称（别名 / 商品名 / 英文名）。 */
    val canSwitch: Boolean
        get() = brandList.isNotEmpty() || english.isNotBlank() || selectedAlias.isNotBlank()

    private fun modeAvailable(m: Int): Boolean = when (m % 4) {
        1 -> brandList.isNotEmpty()
        2 -> english.isNotBlank()
        3 -> selectedAlias.isNotBlank()
        else -> true
    }

    /** 通用名 → 中文别名 → 商品名 → 英文名 循环。 */
    fun nextMode(): Int {
        val order = intArrayOf(0, 3, 1, 2)
        val start = order.indexOf(mode % 4).let { if (it < 0) 0 else it }
        for (step in 1..order.size) {
            val candidate = order[(start + step) % order.size]
            if (modeAvailable(candidate)) return candidate
        }
        return 0
    }

    fun cellText(): String = listOf(form, spec, amount)
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .joinToString(" ")
}

data class PrescriptionItem(
    val name: String,
    val dose: String,
    val unit: String,
    val decoction: String = "",
    /** 当前展示名；为空时回退到 [name]。 */
    val display: String = "",
    /** 可切换名称，用 `|` 分隔（通用名之外的别名）。 */
    val alternates: String = ""
) {
    val alternateNames: List<String>
        get() = alternates.split('|').map { it.trim() }.filter { it.isNotEmpty() && it != name }

    val canSwitch: Boolean
        get() = alternateNames.isNotEmpty()

    fun nextDisplay(): String {
        val names = listOf(name) + alternateNames
        val current = display.ifBlank { name }
        val next = names[(names.indexOf(current).coerceAtLeast(0) + 1) % names.size]
        return if (next == name) "" else next
    }

    fun cellText(): String {
        val shown = display.ifBlank { name }
        val base = "$shown $dose$unit"
        return if (decoction.isBlank()) base else "$base （$decoction）"
    }
}
