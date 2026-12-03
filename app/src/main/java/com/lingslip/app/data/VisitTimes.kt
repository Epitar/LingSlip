package com.lingslip.app.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 就诊时间的展示格式。
 *
 * 数据库统一保存毫秒时间戳，展示层按用户选择格式化；选择“仅年月日”时，
 * 编辑器的新选择会把时间归零到 00:00，历史数据的时间部分保留但不展示，
 * 因此切换格式不会改变或丢失已存时间。
 */
object VisitTimes {
    data class Pattern(val id: String, val label: String)

    val patterns = listOf(
        Pattern("yyyy-MM-dd", "仅年月日（2026-11-07）"),
        Pattern("yyyy-MM-dd HH:mm", "年月日 + 时:分（2026-11-07 09:30）"),
        Pattern("yyyy年MM月dd日", "中文年月日（2026年11月07日）"),
        Pattern("yyyy/MM/dd HH:mm", "斜杠日期（2026/11/07 09:30）")
    )

    var format: String by mutableStateOf("yyyy-MM-dd HH:mm")

    fun apply(pattern: String) {
        if (pattern != format) format = pattern
    }

    fun isDateOnly(pattern: String = format): Boolean =
        !pattern.contains("H") && !pattern.contains("m") && !pattern.contains("s")

    fun label(pattern: String = format): String =
        patterns.firstOrNull { it.id == pattern }?.label ?: pattern

    fun format(millis: Long, pattern: String = format): String =
        SimpleDateFormat(pattern, Locale.CHINA).format(Date(millis))

    /** 病历卡左侧日期块用：MM-dd。 */
    fun cardMonthDay(millis: Long): String = format(millis, "MM-dd")

    fun cardYear(millis: Long): String = format(millis, "yyyy")

    /** 时间线副标题用：日期 + （可选）时分。 */
    fun timeline(millis: Long): String = format(millis)

    /** 把用户选择的时间对齐到当前格式：仅日期时归零到当天 00:00。 */
    fun normalize(picked: Long, pattern: String = format): Long {
        if (!isDateOnly(pattern)) return picked
        val day = SimpleDateFormat("yyyy-MM-dd", Locale.CHINA).format(Date(picked))
        return SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA)
            .parse("$day 00:00")?.time ?: picked
    }
}
