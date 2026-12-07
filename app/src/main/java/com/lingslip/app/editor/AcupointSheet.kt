package com.lingslip.app.editor

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lingslip.app.LingSlipApp
import com.lingslip.app.data.CatalogLayer
import com.lingslip.app.data.NameTag
import com.lingslip.app.ui.components.CatalogDraft
import com.lingslip.app.ui.components.CatalogEntryFormDialog
import com.lingslip.app.ui.components.rememberCategoryOptions
import com.lingslip.app.ui.components.PrescriptionHeader
import kotlinx.coroutines.launch

/** 已选腧穴：name 用于去重，display 是当前展示/插入名（可能是别名）。 */
private data class SelectedPoint(
    val name: String,
    val display: String,
    val aliases: List<String>
) {
    val canSwitch: Boolean get() = aliases.isNotEmpty()
    fun nextDisplay(): String {
        if (aliases.isEmpty()) return name
        val cycle = listOf(name) + aliases
        val index = cycle.indexOf(display).let { if (it < 0) 0 else it }
        return cycle[(index + 1) % cycle.size]
    }
    fun nextAlias(): String {
        if (aliases.isEmpty()) return name
        val index = aliases.indexOf(display)
        return if (index < 0) aliases.first() else aliases[(index + 1) % aliases.size]
    }
}

/**
 * 针灸处方：搜索 + 点选，已选区以 Tag 呈现，支持别名切换，插入为「合谷、百会」顿号格式。
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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
    val aliasRows by app.repository.observeCatalogAliases().collectAsStateWithLifecycle(emptyList())
    val scope = rememberCoroutineScope()
    val catalog = remember { app.catalog }
    val aliasMap = remember(aliasRows) {
        aliasRows.filter { it.kind == "acupoint" }
            .groupBy { it.name }
            .mapValues { (_, rows) -> rows.map { it.alias } }
    }
    val points = remember(customPoints, overrides, aliasMap) {
        CatalogLayer.points(catalog, overrides, customPoints, aliasMap).filter { !it.hidden }
    }
    val meridians = remember(points) { points.map { it.meridian }.distinct() }

    val selected = remember {
        mutableStateListOf<SelectedPoint>().apply {
            initial.forEach { add(SelectedPoint(it, it, emptyList())) }
        }
    }
    var query by remember { mutableStateOf("") }
    var formOpen by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf(CatalogDraft(category = "")) }

    // 数据加载完成后补齐别名，保留已存在的展示名（可能是用户上次选的别名）。
    LaunchedEffect(points) {
        for (i in selected.indices) {
            val item = selected[i]
            val match = points.firstOrNull { it.name == item.name }
                ?: points.firstOrNull { item.name in it.aliases }
            if (match != null) {
                val display = if (item.display.isBlank() || item.display == item.name) item.display else item.display
                selected[i] = item.copy(
                    name = match.name,
                    display = display.ifBlank { match.name },
                    aliases = match.aliases
                )
            }
        }
    }
    LaunchedEffect(selected.toList()) { onDraftChange(selected.map { it.display }) }

    val visible = remember(query, points) {
        val q = query.trim()
        // 与中药处方一致：不输入关键词时不铺全量腧穴，避免压迫感。
        if (q.isEmpty()) emptyList()
        else points.filter {
            CatalogLayer.matches(it.name, it.alias, q, it.pinyinFull, it.initials, it.pinyin)
        }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.94f)
                .imePadding()
                .padding(horizontal = 16.dp)
        ) {
            Column(Modifier.weight(1f).fillMaxWidth()) {
                PrescriptionHeader(
                    title = "针灸处方",
                    query = query,
                    onQueryChange = { query = it },
                    placeholder = "搜索腧穴名、拼音或首字母",
                    onDismiss = onDismiss,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )

                if (selected.isNotEmpty()) {
                    Text(
                        "已选 " + selected.size + " 穴",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        selected.forEachIndexed { index, item ->
                            InputChip(
                                selected = true,
                                onClick = { selected[index] = item.copy(display = item.nextDisplay()) },
                                label = {
                                    Text(item.display, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                },
                                trailingIcon = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (item.canSwitch) {
                                            Icon(
                                                Icons.Outlined.SwapHoriz,
                                                contentDescription = "切换别名",
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        Icon(
                                            Icons.Outlined.Close,
                                            contentDescription = "移除" + item.display,
                                            modifier = Modifier
                                                .size(16.dp)
                                                .padding(start = 2.dp)
                                                .clickable { selected.removeAt(index) }
                                        )
                                    }
                                }
                            )
                        }
                    }
                }

                HorizontalDivider()
                LazyColumn(Modifier.fillMaxWidth().weight(1f)) {
                    items(visible, key = { it.name + "|" + it.meridian }) { point ->
                        val picked = selected.any { it.name == point.name }
                        val toggle = {
                            if (picked) {
                                val index = selected.indexOfFirst { it.name == point.name }
                                if (index >= 0) selected.removeAt(index)
                            } else {
                                selected.add(
                                    SelectedPoint(
                                        name = point.name,
                                        display = point.name,
                                        aliases = point.aliases
                                    )
                                )
                            }
                        }
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable(onClickLabel = (if (picked) "移除" else "添加") + point.name) { toggle() }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(point.name, style = MaterialTheme.typography.bodyLarge)
                                val subtitle = buildString {
                                    append(point.meridian)
                                    val alias = point.aliases.firstOrNull()
                                    if (!alias.isNullOrBlank()) append(" · ").append(alias)
                                }
                                Text(
                                    subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = { toggle() }) {
                                Icon(
                                    if (picked) Icons.Outlined.Check else Icons.Outlined.Add,
                                    contentDescription = if (picked) "移除" + point.name else "添加" + point.name,
                                    tint = if (picked) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    if (visible.isEmpty() && query.isNotBlank()) {
                        item {
                            Text(
                                "没有匹配的腧穴，可在设置中添加，或点击下方「自定义腧穴」按钮快速新建。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 12.dp)
                            )
                        }
                    }
                }
            }

            HorizontalDivider()
            // 与中药处方底部栏保持一致：同导航栏内边距、同间距、同权重。
            Row(
                Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TextButton(
                    onClick = { draft = CatalogDraft(name = query.trim()); formOpen = true },
                    modifier = Modifier.weight(1f)
                ) { Text("自定义腧穴") }
                Button(
                    onClick = { onInsert(selected.map { it.display }) },
                    enabled = selected.isNotEmpty(),
                    modifier = Modifier.weight(1.4f)
                ) { Text("插入处方（" + selected.size + " 穴）") }
            }
        }
    }

    val acupointCategories = rememberCategoryOptions(app, "acupoint")

    if (formOpen) {
        CatalogEntryFormDialog(
            kind = "acupoint",
            title = "新增自定义腧穴",
            initial = draft,
            draft = draft,
            onDraftChange = { draft = it },
            categories = acupointCategories,
            onDismiss = { formOpen = false },
            onConfirm = { data ->
                val name = data.name.trim()
                if (name.isNotEmpty()) {
                    scope.launch {
                        app.repository.addCustomAcupoint(
                            name,
                            data.category.ifBlank { "自定义" }
                        )
                        selected.add(SelectedPoint(name, name, data.aliases.map { it.name }))
                        if (data.aliases.isNotEmpty()) {
                            app.repository.setAliasTags("acupoint", name, data.aliases)
                        }
                        formOpen = false
                    }
                }
            }
        )
    }
}
