package com.lingslip.app.editor

import java.util.UUID

/**
 * 块拆分的纯逻辑：编辑器里的“回车”和“粘贴多行”都走这里。
 *
 * 设计约定：
 * - 单个 [Block] 的 [Block.text] 永远不包含换行符，这样“一块一行”，
 *   保存为 Markdown 再解析时不会发生块裂变。
 * - 列表/待办/引用在回车时续接同类块；列表项为空时回车退出为正文。
 * - 样式区间随文本一起切割/平移，拆分后两端样式不串位。
 */
object BlockSplitter {

    /** 把任意换行规范化为 `\n`（仅用于粘贴拆分入口，不写回块）。 */
    fun sanitize(text: String): String = text.replace("\r\n", "\n").replace('\r', '\n')

    /**
     * 在 [offset] 处拆分块。
     *
     * @return `current to next`；当处于“空列表项回车应退出列表”的场景时返回 `null`，
     *         调用方应把当前块转换为正文。
     */
    fun split(block: Block, offset: Int, nextId: String = UUID.randomUUID().toString()): Pair<Block, Block>? {
        val safe = offset.coerceIn(0, block.text.length)
        if (shouldExit(block) && safe == 0) return null
        val left = block.text.substring(0, safe)
        val right = block.text.substring(safe)
        val current = block.copy(
            text = left,
            spans = clipSpans(block.spans, 0, safe)
        )
        val next = Block(
            id = nextId,
            type = continuationType(block.type),
            text = right,
            spans = shiftSpans(clipSpans(block.spans, safe, block.text.length), -safe),
            checked = false
        )
        return current to next
    }

    /** 粘贴多行时的拆分：首段沿用原块，其余段按续接类型生成新块。 */
    fun splitLines(block: Block, raw: String): List<Block> {
        val lines = sanitize(raw).split('\n')
        if (lines.size <= 1) return listOf(block.copy(text = lines.firstOrNull().orEmpty()))
        val out = mutableListOf<Block>()
        out += block.copy(text = lines.first(), spans = clipSpans(block.spans, 0, lines.first().length))
        lines.drop(1).forEach { line ->
            out += Block(type = continuationType(block.type), text = line)
        }
        return out
    }

    /** 空的无序/有序/待办/引用项在回车时退出为正文（即“连按两次回车退出列表”）。 */
    fun shouldExit(block: Block): Boolean =
        block.isText && block.type in EXITABLE_TYPES && block.text.isEmpty()

    /** 续接块的类型：标题拆分后回到正文，列表/引用/待办保持同类。 */
    fun continuationType(type: BlockType): BlockType = when (type) {
        BlockType.BULLET, BlockType.NUMBER, BlockType.TODO, BlockType.QUOTE -> type
        else -> BlockType.PARAGRAPH
    }

    /** 多行文本中是否包含需要拆分的换行。 */
    fun hasNewline(text: String): Boolean = text.indexOf('\n') >= 0 || text.indexOf('\r') >= 0

    fun clipSpans(spans: List<Span>, from: Int, to: Int): List<Span> {
        if (from >= to) return emptyList()
        val out = mutableListOf<Span>()
        spans.forEach { s ->
            val start = maxOf(s.start, from)
            val end = minOf(s.end, to)
            if (start < end) out += s.copy(start = start - from, end = end - from)
        }
        return out
    }

    fun shiftSpans(spans: List<Span>, delta: Int): List<Span> =
        spans.map { it.copy(start = it.start + delta, end = it.end + delta) }

    private val EXITABLE_TYPES = setOf(BlockType.BULLET, BlockType.NUMBER, BlockType.TODO, BlockType.QUOTE)
}
