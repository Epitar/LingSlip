package com.lingslip.app.editor

/**
 * Markdown 与结构化块之间的双向转换。
 *
 * - 普通文本块保存为 Markdown 段落，加粗/斜体使用 `**` 与 `*`。
 * - 表格使用 GFM 表格语法，表头分隔行使用 `:---:` 居中，保证在任意 Markdown 阅读器中单元格居中。
 * - 图片/视频使用 `![说明](attachments/文件名)`，按扩展名区分视频。
 */
object MarkdownCodec {

    /**
     * 空白正文块在 Markdown 中没有可见内容。为了让空块在保存 / 重新打开后仍然存在，
     * 序列化为一条 HTML 注释；解析时还原为空段落。
     */
    const val EMPTY_PARAGRAPH = "<!-- empty-paragraph -->"

    fun serialize(blocks: List<Block>): String {
        val parts = mutableListOf<String>()
        var number = 0
        blocks.forEach { block ->
            if (block.type == BlockType.NUMBER) number++ else number = 0
            val text = serializeBlock(block, number) ?: return@forEach
            if (text.isNotBlank()) parts += text
        }
        val body = parts.joinToString("\n\n")
        return if (body.isBlank()) "" else body.trimEnd() + "\n"
    }

    /**
     * 序列化单个块。列表/待办/引用按行加前缀，保证「多行列表每一行都有 `- ` / `1. `」。
     * 即使旧数据里混入了换行（历史上的块裂变），也不会产出错误格式。
     */
    private fun serializeBlock(block: Block, number: Int): String? {
        val lines = inlineLines(block)
        return when (block.type) {
            BlockType.PARAGRAPH ->
                if (block.text.isBlank() && block.spans.isEmpty()) EMPTY_PARAGRAPH
                else lines.joinToString("\n\n")
            BlockType.H1 -> headingText("# ", lines)
            BlockType.H2 -> headingText("## ", lines)
            BlockType.H3 -> headingText("### ", lines)
            BlockType.BULLET -> lines.joinToString("\n") { "- $it" }
            BlockType.NUMBER -> lines.mapIndexed { i, line -> "${number + i}. $line" }.joinToString("\n")
            BlockType.QUOTE -> lines.joinToString("\n") { "> $it" }
            BlockType.DIVIDER -> "---"
            BlockType.TABLE -> serializeTable(block.rows)
            BlockType.IMAGE -> "![" + block.caption.replace("]", "\\]") + "](" + mediaPath(block.media) + ")"
            BlockType.VIDEO -> "![" + block.caption.replace("]", "\\]") + "](" + mediaPath(block.media) + ")"
            BlockType.TODO -> lines.joinToString("\n") {
                (if (block.checked) "- [x] " else "- [ ] ") + it
            }
        }
    }

    /** 标题只给首行加前缀；若历史数据含多行，其余行按段落分隔，避免变成“假标题”。 */
    private fun headingText(prefix: String, lines: List<String>): String {
        if (lines.isEmpty()) return prefix.trimEnd()
        val first = prefix + lines.first()
        return if (lines.size == 1) first else first + "\n\n" + lines.drop(1).joinToString("\n\n")
    }

    /** 按行裁切样式区间，逐行调用 [serializeInline]。 */
    private fun inlineLines(block: Block): List<String> {
        val lines = block.text.split('\n')
        var offset = 0
        return lines.map { line ->
            val spans = BlockSplitter.clipSpans(block.spans, offset, offset + line.length)
            offset += line.length + 1
            serializeInline(line, spans)
        }
    }

    private fun mediaPath(name: String): String =
        if (name.startsWith("attachments/")) name else "attachments/$name"

    private fun serializeTable(rawRows: List<List<String>>): String {
        val rows = Blocks.normalizeTable(rawRows)
        val sb = StringBuilder()
        val header = rows.first()
        sb.append(rowLine(header)).append('\n')
        sb.append("| ").append(header.indices.joinToString(" | ") { ":---:" }).append(" |\n")
        rows.drop(1).forEach { sb.append(rowLine(it)).append('\n') }
        return sb.toString().trimEnd()
    }

    private fun rowLine(row: List<String>): String =
        "| " + row.joinToString(" | ") { cell ->
            serializeInline(cell.replace("\n", " "), emptyList()).replace("|", "\\|")
        } + " |"

    /** 将文本与样式序列化为 Markdown 行内文本（下划线用 <u>，删除线用 ~~）。 */
    fun serializeInline(text: String, spans: List<Span>): String {
        if (text.isEmpty()) return ""
        if (spans.isEmpty()) return text
        val sb = StringBuilder()
        var bold = false
        var italic = false
        var underline = false
        var strike = false
        for (i in text.indices) {
            val style = spans.firstOrNull { i >= it.start && i < it.end }
            val wb = style?.bold == true
            val wi = style?.italic == true
            val wu = style?.underline == true
            val ws = style?.strike == true
            if (wb != bold || wi != italic || wu != underline || ws != strike) {
                if (strike) sb.append("~~")
                if (italic) sb.append('*')
                if (bold) sb.append("**")
                if (underline) sb.append("</u>")
                if (wu) sb.append("<u>")
                if (wb) sb.append("**")
                if (wi) sb.append('*')
                if (ws) sb.append("~~")
                bold = wb; italic = wi; underline = wu; strike = ws
            }
            sb.append(text[i])
        }
        if (strike) sb.append("~~")
        if (italic) sb.append('*')
        if (bold) sb.append("**")
        if (underline) sb.append("</u>")
        return sb.toString()
    }

    fun parse(markdown: String): List<Block> {
        val text = markdown.replace("\r\n", "\n").replace('\r', '\n')
        if (text.isBlank()) return mutableListOf(Blocks.paragraph())
        val lines = text.split("\n")
        val out = mutableListOf<Block>()
        var i = 0
        while (i < lines.size) {
            val line = lines[i]
            when {
                line.isBlank() -> i++
                line.trim() == EMPTY_PARAGRAPH -> {
                    out += Blocks.paragraph()
                    i++
                }
                isImage(line) -> {
                    val m = IMAGE_REGEX.find(line)!!
                    val caption = m.groupValues[1].replace("\\]", "]")
                    val path = m.groupValues[2].substringAfterLast('/')
                    out += if (isVideoName(path)) Blocks.video(path, caption) else Blocks.image(path, caption)
                    i++
                }
                isDivider(line) -> {
                    out += Block(type = BlockType.DIVIDER)
                    i++
                }
                line.startsWith("### ") -> {
                    out += headingBlock(3, line.removePrefix("### "))
                    i++
                }
                line.startsWith("## ") -> {
                    out += headingBlock(2, line.removePrefix("## "))
                    i++
                }
                line.startsWith("# ") -> {
                    out += headingBlock(1, line.removePrefix("# "))
                    i++
                }
                line.startsWith("> ") || line == ">" -> {
                    out += textBlock(BlockType.QUOTE, line.removePrefix(">").removePrefix(" "))
                    i++
                }
                BULLET_REGEX.matches(line) && !TODO_REGEX.matches(line) -> {
                    out += textBlock(BlockType.BULLET, BULLET_REGEX.find(line)!!.groupValues[1])
                    i++
                }
                NUMBER_REGEX.matches(line) -> {
                    out += textBlock(BlockType.NUMBER, NUMBER_REGEX.find(line)!!.groupValues[1])
                    i++
                }
                TODO_REGEX.matches(line) -> {
                    val m = TODO_REGEX.find(line)!!
                    val checked = m.groupValues[1].equals("x", ignoreCase = true)
                    val (text, spans) = parseInline(m.groupValues[2])
                    out += Block(type = BlockType.TODO, text = text, spans = spans, checked = checked)
                    i++
                }
                line.trimStart().startsWith("|") && i + 1 < lines.size && isTableSeparator(lines[i + 1]) -> {
                    val rows = mutableListOf<List<String>>()
                    rows += splitTableRow(line)
                    i += 2
                    while (i < lines.size && lines[i].trimStart().startsWith("|")) {
                        rows += splitTableRow(lines[i])
                        i++
                    }
                    out += Block(type = BlockType.TABLE, rows = Blocks.normalizeTable(rows))
                }
                else -> {
                    out += textBlock(BlockType.PARAGRAPH, line)
                    i++
                }
            }
        }
        if (out.isEmpty()) out += Blocks.paragraph()
        return out
    }

    private fun headingBlock(level: Int, raw: String): Block {
        val (text, spans) = parseInline(raw)
        return Block(type = when (level) {
            1 -> BlockType.H1
            2 -> BlockType.H2
            else -> BlockType.H3
        }, text = text, spans = spans)
    }

    private fun textBlock(type: BlockType, raw: String): Block {
        val (text, spans) = parseInline(raw)
        return Block(type = type, text = text, spans = spans)
    }

    /** 解析 `**加粗**`、`*斜体*`、`<u>下划线</u>`、`~~删除线~~`。 */
    fun parseInline(raw: String): Pair<String, List<Span>> {
        if (raw.isEmpty()) return "" to emptyList()
        val sb = StringBuilder()
        data class Flags(val bold: Boolean, val italic: Boolean, val underline: Boolean, val strike: Boolean)
        val flags = ArrayList<Flags>(raw.length)
        var bold = false
        var italic = false
        var underline = false
        var strike = false
        var i = 0
        while (i < raw.length) {
            when {
                raw.startsWith("<u>", i) -> { underline = true; i += 3 }
                raw.startsWith("</u>", i) -> { underline = false; i += 4 }
                raw.startsWith("~~", i) -> { strike = !strike; i += 2 }
                raw.startsWith("**", i) -> { bold = !bold; i += 2 }
                raw[i] == '\\' && i + 1 < raw.length -> {
                    sb.append(raw[i + 1]); flags += Flags(bold, italic, underline, strike); i += 2
                }
                raw[i] == '*' -> { italic = !italic; i++ }
                else -> { sb.append(raw[i]); flags += Flags(bold, italic, underline, strike); i++ }
            }
        }
        val spans = mutableListOf<Span>()
        var start = 0
        while (start < flags.size) {
            val f = flags[start]
            var end = start + 1
            while (end < flags.size && flags[end] == f) end++
            if (f.bold || f.italic || f.underline || f.strike) {
                spans += Span(start, end, f.bold, f.italic, f.underline, f.strike)
            }
            start = end
        }
        return sb.toString() to spans
    }

    private fun splitTableRow(line: String): List<String> {
        var s = line.trim()
        if (s.startsWith("|")) s = s.substring(1)
        if (s.endsWith("|") && !s.endsWith("\\|")) s = s.substring(0, s.length - 1)
        val cells = mutableListOf<String>()
        val sb = StringBuilder()
        var i = 0
        while (i < s.length) {
            val c = s[i]
            when {
                c == '\\' && i + 1 < s.length && s[i + 1] == '|' -> {
                    sb.append('|')
                    i += 2
                }
                c == '|' -> {
                    cells += sb.toString().trim()
                    sb.clear()
                    i++
                }
                else -> {
                    sb.append(c)
                    i++
                }
            }
        }
        cells += sb.toString().trim()
        return cells.map { cell -> parseInline(cell).first }
    }

    private fun isTableSeparator(line: String): Boolean {
        val t = line.trim()
        if (!t.startsWith("|")) return false
        val cells = splitTableRowRaw(t)
        return cells.isNotEmpty() && cells.all { it.matches(SEPARATOR_CELL) }
    }

    private fun splitTableRowRaw(line: String): List<String> {
        var s = line.trim().removePrefix("|")
        if (s.endsWith("|")) s = s.dropLast(1)
        return s.split("|").map { it.trim() }
    }

    private fun isDivider(line: String): Boolean {
        val t = line.trim()
        return t == "---" || t == "***" || t == "___" ||
            (t.length >= 3 && t.all { it == '-' })
    }

    private fun isImage(line: String): Boolean = IMAGE_REGEX.matches(line.trim())

    fun isVideoName(name: String): Boolean {
        val ext = name.substringAfterLast('.', "").lowercase()
        return ext in setOf("mp4", "mov", "m4v", "webm", "3gp", "mkv")
    }

    fun isImageName(name: String): Boolean {
        val ext = name.substringAfterLast('.', "").lowercase()
        return ext in setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "heic")
    }

    private val TODO_REGEX = Regex("^\\s*[-*+]\\s+\\[([ xX])]\\s?(.*)$")
    private val IMAGE_REGEX = Regex("""^!\[(.*?)]\((.*?)\)$""")
    private val BULLET_REGEX = Regex("""^\s*[-*+]\s+(.*)$""")
    private val NUMBER_REGEX = Regex("""^\s*\d+[.)]\s+(.*)$""")
    private val SEPARATOR_CELL = Regex(""":?-{3,}:?""")
}
