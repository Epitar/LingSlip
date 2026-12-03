package com.lingslip.app.data

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 收件箱隔离的静态回归护栏。
 *
 * 单测在纯 JVM 运行，无法启动 Room/SQLite；这里直接检查 DAO 源码中的主列表查询，
 * 确保「医生 / 患者 / 病历 / 标签统计 / 搜索 / 回收站」一律带有 isInInbox = 0 过滤，
 * 防止后续改动把收件箱数据泄漏到主列表。
 */
class InboxIsolationTest {

    private val source: String by lazy {
        listOf("app/src/main/java/com/lingslip/app/data/Daos.kt", "../app/src/main/java/com/lingslip/app/data/Daos.kt")
            .map { File(it) }
            .firstOrNull { it.exists() }
            ?.readText()
            ?: error("Daos.kt not found")
    }

    private fun assertFiltered(method: String) {
        val index = source.indexOf("suspend fun $method(").takeIf { it >= 0 }
            ?: source.indexOf("fun $method(")
        assertTrue("缺失 DAO 方法 $method", index >= 0)
        val start = (index - 1500).coerceAtLeast(0)
        val chunk = source.substring(start, index + 200)
        assertTrue("$method 未过滤收件箱数据", chunk.contains("isInInbox = 0"))
    }

    @Test
    fun teacherQueriesExcludeInbox() {
        listOf("observeAll", "observeById", "byId", "all", "search", "searchPatients", "count").forEach { assertFiltered(it) }
    }

    @Test
    fun patientQueriesExcludeInbox() {
        listOf("observeByTeacher", "observeById", "byId", "all", "count", "findByName", "search").forEach { assertFiltered(it) }
    }

    @Test
    fun recordQueriesExcludeInbox() {
        listOf(
            "observeByPatient", "observeById", "byId", "observeDetail", "observeRecent", "all", "count",
            "search", "searchByTeacher", "allDetails", "byAllTags", "expired"
        ).forEach { assertFiltered(it) }
    }

    @Test
    fun tagStatsExcludeInbox() {
        val start = source.indexOf("fun observeAll(): Flow<List<TagWithCount>>")
        val chunk = source.substring(start, minOf(source.length, start + 900))
        assertTrue("标签统计未排除收件箱", chunk.contains("isInInbox = 0"))
    }
}
