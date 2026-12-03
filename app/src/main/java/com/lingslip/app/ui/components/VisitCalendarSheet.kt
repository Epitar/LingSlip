package com.lingslip.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lingslip.app.data.RecordEntity
import java.util.Calendar
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue

/** 某月日历的纯数据：42 个格子（含前后月补位），标记有就诊的日期。 */
internal object CalendarMonth {
    private const val WEEK = 7
    private const val CELLS = 42

    data class Day(val dayOfMonth: Int, val inMonth: Boolean, val key: String)

    fun key(year: Int, month: Int, day: Int): String =
        "%04d-%02d-%02d".format(year, month + 1, day)

    fun build(year: Int, month: Int, visitKeys: Set<String>): List<Day> {
        val first = Calendar.getInstance().apply {
            clear()
            set(year, month, 1)
        }
        // Calendar 的 DAY_OF_WEEK：周日=1 … 周六=7；网格按「周一」为第一列。
        val leading = (first.get(Calendar.DAY_OF_WEEK) + 5) % WEEK
        val daysInMonth = first.getActualMaximum(Calendar.DAY_OF_MONTH)
        val cells = ArrayList<Day>(CELLS)
        repeat(CELLS) { index ->
            val offset = index - leading
            val cal = Calendar.getInstance().apply {
                clear()
                set(year, month, 1)
                add(Calendar.DAY_OF_MONTH, offset)
            }
            val y = cal.get(Calendar.YEAR)
            val m = cal.get(Calendar.MONTH)
            val d = cal.get(Calendar.DAY_OF_MONTH)
            cells += Day(
                dayOfMonth = d,
                inMonth = m == month && y == year,
                key = key(y, m, d)
            )
        }
        return cells
    }

    fun visitKeys(records: List<RecordEntity>): Set<String> = records.mapTo(HashSet()) {
        val cal = Calendar.getInstance().apply { timeInMillis = it.visitTime }
        key(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH))
    }

    fun latestMonth(records: List<RecordEntity>): Pair<Int, Int> {
        if (records.isEmpty()) {
            val now = Calendar.getInstance()
            return now.get(Calendar.YEAR) to now.get(Calendar.MONTH)
        }
        val cal = Calendar.getInstance().apply { timeInMillis = records.maxOf { it.visitTime } }
        return cal.get(Calendar.YEAR) to cal.get(Calendar.MONTH)
    }
}

/**
 * 就诊日历：有就诊的日期高亮，点击后回调该日最后一条病历 id。
 * 默认定位到最后一次就诊所在月；不查数据库，只接收列表。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VisitCalendarSheet(
    records: List<RecordEntity>,
    onDismiss: () -> Unit,
    onPickRecord: (Long) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val visitKeys = remember(records) { CalendarMonth.visitKeys(records) }
    val initial = remember(records) { CalendarMonth.latestMonth(records) }
    var year by remember { mutableIntStateOf(initial.first) }
    var month by remember { mutableIntStateOf(initial.second) }
    var selectedKey by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Text("就诊日历", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                IconButton(onClick = {
                    if (month == 0) { year -= 1; month = 11 } else month -= 1
                    selectedKey = ""
                }) { Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = "上个月") }
                Text(
                    "${year}年${month + 1}月",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center
                )
                IconButton(onClick = {
                    if (month == 11) { year += 1; month = 0 } else month += 1
                    selectedKey = ""
                }) { Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = "下个月") }
            }
            Row(Modifier.fillMaxWidth()) {
                listOf("一", "二", "三", "四", "五", "六", "日").forEach { label ->
                    Text(
                        label,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            val cells = remember(year, month, visitKeys) { CalendarMonth.build(year, month, visitKeys) }
            cells.chunked(7).forEach { week ->
                Row(Modifier.fillMaxWidth()) {
                    week.forEach { day ->
                        val hasVisit = day.key in visitKeys
                        val selected = day.key == selectedKey
                        Box(
                            Modifier
                                .weight(1f)
                                .padding(2.dp)
                                .height(44.dp)
                                .then(
                                    if (hasVisit || selected) {
                                        Modifier
                                            .clip(CircleShape)
                                            .background(
                                                if (selected) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.primaryContainer
                                            )
                                            .then(
                                                if (selected) Modifier.border(
                                                    2.dp,
                                                    MaterialTheme.colorScheme.primary,
                                                    CircleShape
                                                ) else Modifier
                                            )
                                    } else Modifier
                                )
                                .clickable(enabled = hasVisit) {
                                    selectedKey = day.key
                                    val ids = records.filter {
                                        val cal = Calendar.getInstance().apply { timeInMillis = it.visitTime }
                                        CalendarMonth.key(
                                            cal.get(Calendar.YEAR),
                                            cal.get(Calendar.MONTH),
                                            cal.get(Calendar.DAY_OF_MONTH)
                                        ) == day.key
                                    }
                                    ids.maxByOrNull { it.visitTime }?.let { onPickRecord(it.id) }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                day.dayOfMonth.toString(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = when {
                                    selected -> MaterialTheme.colorScheme.onPrimary
                                    hasVisit -> MaterialTheme.colorScheme.onPrimaryContainer
                                    day.inMonth -> MaterialTheme.colorScheme.onSurface
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                },
                                fontWeight = if (hasVisit) FontWeight.SemiBold else FontWeight.Normal
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                if (visitKeys.isEmpty()) "该患者还没有就诊记录。" else "高亮日期为就诊日，点击可定位到当天最后一份病历。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))
        }
    }
}
