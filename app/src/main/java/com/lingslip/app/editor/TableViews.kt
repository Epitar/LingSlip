package com.lingslip.app.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lingslip.app.ui.theme.editorTextStyle
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue

private val tableShape = RoundedCornerShape(6.dp)

/**
 * 表格视图。可编辑模式下单元格可直接输入，文字始终居中；
 * 支持增删行列（优先操作当前选中单元格所在行列）。
 */
@Composable
fun TableView(
    rows: List<List<String>>,
    modifier: Modifier = Modifier,
    editable: Boolean = false,
    onRowsChange: ((List<List<String>>) -> Unit)? = null,
    header: Boolean = false
) {
    val safeRows = remember(rows) { if (rows.isEmpty()) listOf(listOf("", "", "", "")) else rows }
    var selected by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    val columnCount = safeRows.maxOfOrNull { it.size }?.coerceAtLeast(1) ?: 1
    val cellStyle = editorTextStyle(MaterialTheme.typography.bodyMedium).copy(textAlign = TextAlign.Center, lineHeight = 20.sp)

    Column(modifier.fillMaxWidth()) {
        safeRows.forEachIndexed { r, row ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max)
            ) {
                repeat(columnCount) { c ->
                    val value = row.getOrNull(c).orEmpty()
                    val isSelected = selected == r to c
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .heightIn(min = 44.dp)
                            .padding(1.dp)
                            .clip(tableShape)
                            .background(
                                when {
                                    header && r == 0 -> MaterialTheme.colorScheme.secondaryContainer
                                    isSelected && editable -> MaterialTheme.colorScheme.primaryContainer
                                    else -> MaterialTheme.colorScheme.surface
                                }
                            )
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, tableShape)
                            .clickable(enabled = editable) { selected = r to c }
                            .padding(horizontal = 4.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (editable) {
                            val padded = if (value.isBlank()) "" else value
                            BasicTextField(
                                value = padded,
                                onValueChange = { text ->
                                    val newRows = safeRows.mapIndexed { ri, rr ->
                                        if (ri != r) rr else {
                                            val mutable = rr.toMutableList()
                                            while (mutable.size <= c) mutable += ""
                                            mutable[c] = text.replace("\n", " ")
                                            mutable
                                        }
                                    }
                                    onRowsChange?.invoke(newRows)
                                },
                                textStyle = cellStyle.copy(color = MaterialTheme.colorScheme.onSurface),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 1,
                                maxLines = 3,
                                decorationBox = { inner ->
                                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                        if (value.isBlank()) {
                                            Text(
                                                "—",
                                                style = cellStyle,
                                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                            )
                                        }
                                        inner()
                                    }
                                }
                            )
                        } else {
                            Text(value, style = cellStyle, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        }
        if (editable && onRowsChange != null) {
            Row(Modifier.fillMaxWidth().padding(top = 2.dp)) {
                TextButton(onClick = { onRowsChange(safeRows + listOf(List(columnCount) { "" })) }) { Text("加行", fontSize = 12.sp) }
                TextButton(
                    onClick = {
                        val index = selected?.first ?: (safeRows.size - 1)
                        if (safeRows.size > 1) onRowsChange(safeRows.filterIndexed { i, _ -> i != index })
                    }
                ) { Text("删行", fontSize = 12.sp) }
                TextButton(
                    onClick = {
                        onRowsChange(safeRows.map { row -> row + "" })
                    }
                ) { Text("加列", fontSize = 12.sp) }
                TextButton(
                    onClick = {
                        if (columnCount > 1) {
                            val index = selected?.second ?: (columnCount - 1)
                            onRowsChange(safeRows.map { row -> row.filterIndexed { i, _ -> i != index } })
                        }
                    }
                ) { Text("删列", fontSize = 12.sp) }
            }
        }
    }
}

/** 只读表格（预览 / 病历详情），文字居中显示。 */
@Composable
fun ReadOnlyTableView(rows: List<List<String>>, modifier: Modifier = Modifier, header: Boolean = false) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
    ) {
        val columnCount = rows.maxOfOrNull { it.size }?.coerceAtLeast(1) ?: 1
        rows.forEachIndexed { r, row ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max)
            ) {
                repeat(columnCount) { c ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(
                                if (header && r == 0) MaterialTheme.colorScheme.secondaryContainer
                                else MaterialTheme.colorScheme.surfaceContainerLowest
                            )
                            .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                            .padding(horizontal = 4.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            row.getOrNull(c).orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Suppress("unused")
private val defaultCellStyle = TextStyle(textAlign = TextAlign.Center)
