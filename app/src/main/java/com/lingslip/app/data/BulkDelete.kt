package com.lingslip.app.data

/** 批量删除的纯逻辑：去重、过滤非法 id，保证一次事务只产生一个批次。 */
object BulkDelete {
    fun plan(ids: List<Long>): List<Long> = ids.filter { it > 0 }.distinct()
}
