package com.lingslip.app.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lingslip.app.LingSlipApp
import com.lingslip.app.ui.components.PrescriptionHeader
import com.lingslip.app.data.CatalogLayer
import com.lingslip.app.ui.TextInputDialog
import kotlinx.coroutines.launch
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue

/**
 * 针灸处方：按经络分类浏览、搜索、多选腧穴，插入为「合谷、百会、足三里」中文顿号格式。
 *
 * 底栏「清空 / 插入」随键盘抬起，始终停在键盘正上方。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AcupointSheet(
    app: LingSlipApp,
    initial: List<String>,
    onDismiss: () -> Unit,
    onDraftChange: (List<String>) -> Unit,
    onInsert: (List<String>) -> Unit
) {
    val customPoints by app.repository.custom.observeAcupoints().collectAsStateWithLifecycle(emptyList())
    val overrides by app.repository.observeCatalogOverrides().collectAsStateWithLifecycle(emptyList())
    val catalog = remember { app.catalog }
    val selected = remember { mutableStateListOf<String>().apply { addAll(initial) } }
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var tabIndex by remember { mutableIntStateOf(0) }
    var customDialog by remember { mutableStateOf(false) }

    val allPoints = remember(customPoints, overrides) {
        CatalogLayer.points(catalog, overrides, customPoints).filter { !it.hidden }
    }
    val meridians = remember(allPoints) { allPoints.map { it.meridian }.distinct() }
    val tabs = listOf("全部") + meridians
    val currentMeridian = tabs.getOrElse(tabIndex) { "全部" }
    val visible = remember(query, tabIndex, allPoints, currentMeridian) {
        val base = if (currentMeridian == "全部") allPoints else allPoints.filter { it.meridian == currentMeridian }
        val q = query.trim()
        if (q.isEmpty()) base else base.filter { CatalogLayer.matches(it.name, it.alias, q, it.pinyinFull, it.initials, it.pinyin) || it.meridian.contains(q) }
    }

    LaunchedEffect(selected.toList()) { onDraftChange(selected.toList()) }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .imePadding()
                .padding(horizontal = 16.dp)
        ) {
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                PrescriptionHeader(
                    title = "针灸处方",
                    query = query,
                    onQueryChange = { query = it },
                    placeholder = "搜索经络腧穴",
                    onDismiss = onDismiss,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                ScrollableTabRow(
                    selectedTabIndex = tabIndex,
                    edgePadding = 4.dp,
                    divider = {}
                ) {
                    tabs.forEachIndexed { index, name ->
                        Tab(
                            selected = tabIndex == index,
                            onClick = { tabIndex = index },
                            text = { Text(name, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        )
                    }
                }
                LazyColumn(Modifier.fillMaxWidth().weight(1f)) {
                    items(visible, key = { it.name + "|" + it.meridian }) { point ->
                        val checked = point.name in selected
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 1.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = {
                                    if (checked) selected.remove(point.name) else selected.add(point.name)
                                }
                            )
                            Column(Modifier.weight(1f)) {
                                Text(
                                    if (point.alias.isBlank()) point.name else "${point.name} · ${point.alias}",
                                    style = MaterialTheme.typography.bodyLarge
                                )
                                Text(
                                    point.meridian,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    val trimmed = query.trim()
                    if (trimmed.isNotEmpty() && allPoints.none { it.name == trimmed }) {
                        item {
                            TextButton(onClick = { customDialog = true }) {
                                Text("添加自定义腧穴「$trimmed」")
                            }
                        }
                    }
                }
                if (selected.isNotEmpty()) {
                    Text(
                        "已选 ${selected.size} 穴：${selected.joinToString("、")}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }
            }

            HorizontalDivider()
            // 底部操作栏：外层已 imePadding，键盘弹出时整体抬起，不被遮挡。
            Row(
                Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                InputChip(
                    selected = false,
                    onClick = { if (selected.isNotEmpty()) selected.clear() },
                    label = { Text("清空") },
                    enabled = selected.isNotEmpty()
                )
                Spacer(Modifier.weight(1f))
                Button(onClick = { onInsert(selected.toList()) }, enabled = selected.isNotEmpty()) {
                    Text("插入（${selected.size} 穴）")
                }
            }
        }
    }

    if (customDialog) {
        TextInputDialog(
            title = "添加自定义腧穴",
            label = "腧穴名",
            onDismiss = { customDialog = false },
            onConfirm = { name ->
                scope.launch {
                    app.repository.addCustomAcupoint(name, if (currentMeridian == "全部") "自定义" else currentMeridian)
                    if (name !in selected) selected.add(name)
                    customDialog = false
                }
            }
        )
    }
}
