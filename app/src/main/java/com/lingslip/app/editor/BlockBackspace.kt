package com.lingslip.app.editor

/**
 * 空块退格规则（纯逻辑，便于单元测试）：
 * 1. 列表/待办/引用块在文字清空后按退格 → 降级为正文；
 * 2. 已是正文的空块再按退格 → 删除该块（首块除外）。
 */
object BlockBackspace {

    val downgradable = setOf(
        BlockType.BULLET,
        BlockType.NUMBER,
        BlockType.TODO,
        BlockType.QUOTE
    )

    /** 该块类型能否先降级为正文。 */
    fun canDowngrade(type: BlockType): Boolean = type in downgradable

    /** 该块类型在降级之后，是否应直接删除。 */
    fun shouldDelete(type: BlockType): Boolean = type == BlockType.PARAGRAPH

    /** 降级结果：类型改正文、清空勾选状态，文本保持为空。 */
    fun downgrade(block: Block): Block = block.copy(
        type = BlockType.PARAGRAPH,
        checked = false,
        spans = emptyList()
    )
}
