package com.lingslip.app.data

/** 全局批量操作确认文案，统一测试与复用。 */
object ConfirmMessages {
    fun bulkDelete(count: Int): String = "确定要删除选中的 $count 项吗？此操作将移动至回收站。"
    fun purge(count: Int): String = "彻底删除选中的 $count 项后将无法恢复，确定吗？"
    fun bulkRestore(count: Int): String = "确定要将选中的 $count 项及其所关联的项恢复到主列表吗？"
}
