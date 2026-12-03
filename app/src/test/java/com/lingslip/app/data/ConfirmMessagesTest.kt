package com.lingslip.app.data

import org.junit.Assert.assertEquals
import org.junit.Test

class ConfirmMessagesTest {
    @Test fun bulkDeleteHasCountAndTrash() = assertEquals("确定要删除选中的 3 项吗？此操作将移动至回收站。", ConfirmMessages.bulkDelete(3))
    @Test fun purgeWarnsIrreversible() = assertEquals("彻底删除选中的 2 项后将无法恢复，确定吗？", ConfirmMessages.purge(2))
    @Test fun restoreHasCount() = assertEquals("确定要将选中的 5 项及其所关联的项恢复到主列表吗？", ConfirmMessages.bulkRestore(5))
}
