package com.lingslip.app.data

/**
 * 标签筛选后的搜索锁定：
 * 选中标签即锁定这批病历，输入文字后**只在病历内部**匹配，
 * 绝不反查患者名或医生名。
 *
 * - 拼音/首字母：只匹配标题；
 * - 中文：匹配标题与正文。
 */
object SearchLock {

    fun filter(records: List<RecordDetail>, raw: String): List<RecordDetail> {
        val q = raw.trim()
        if (q.isEmpty()) return records
        return if (Phonetics.isLatin(q)) {
            records.filter { Phonetics.matches(it.record.title, q) }
        } else {
            records.filter {
                it.record.title.contains(q, ignoreCase = true) ||
                    it.record.content.contains(q, ignoreCase = true)
            }
        }
    }
}
