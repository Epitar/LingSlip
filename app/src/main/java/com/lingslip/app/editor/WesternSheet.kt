package com.lingslip.app.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.lingslip.app.LingSlipApp
import com.lingslip.app.data.MedHit
import com.lingslip.app.data.MedIndex
import com.lingslip.app.ui.components.CatalogDraft
import com.lingslip.app.ui.components.CatalogEntryFormDialog
import com.lingslip.app.ui.components.rememberCategoryOptions
import com.lingslip.app.ui.components.PrescriptionHeader
import com.lingslip.app.ui.TextInputDialog
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue

/**
 * 西药 / 中成药处方录入面板。
 *
 * - 默认只显示搜索框与已选列表，输入后才展示结果；
 * - 支持通用名、英文名、别名、全拼、首字母与混合前缀（由 [MedIndex] 负责）；
 * - 点选结果后自动聚焦首个字段、滚动到可见处，并用数字/文本键盘直接编辑；
 * - 名称可点击切换「通用名 → 别名 → 英文名」，插入时保留当前显示名。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WesternPrescriptionSheet(
    app: LingSlipApp,
    initial: List<WesternItem>,
    patent: Boolean = false,
    onDismiss: () -> Unit,
    onDraftChange: (List<WesternItem>) -> Unit,
    onInsert: (List<WesternItem>) -> Unit
) {
    val kind = if (patent) "patent" else "western"
    // 不可变列表状态：删除/编辑都生成新列表，避免 SnapshotStateList 在 LazyColumn
    // 仍持有旧下标时被原地修改（删除行时最容易触发越界崩溃）。
    var selected by remember { mutableStateOf(initial.toList()) }
    var lastAdded by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    var input by remember { mutableStateOf("") }
    var query by remember { mutableStateOf("") }
    var customDialog by remember { mutableStateOf(false) }
    var customDraft by remember { mutableStateOf(CatalogDraft()) }
    var autoFocusName by remember { mutableStateOf<String?>(null) }
    var refresh by remember { mutableIntStateOf(0) }
    val listState = rememberLazyListState()

    LaunchedEffect(selected) { onDraftChange(selected) }

    // ?? 300ms ?????????????????????
    LaunchedEffect(input, refresh, kind) {
        delay(300)
        query = input.trim()
    }

    var hits by remember { mutableStateOf<List<MedHit>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }

    LaunchedEffect(query, refresh, kind) {
        if (query.isBlank()) {
            hits = emptyList()
            searching = false
            return@LaunchedEffect
        }
        searching = true
        hits = runCatching { app.meds.search(kind, query) }.getOrDefault(emptyList())
        searching = false
    }

    fun add(hit: MedHit) {
        val med = hit.med
        if (selected.any { it.name == med.genericName }) {
            input = ""
            query = ""
            return
        }
        val mode = when (hit.matchedField) {
            MedIndex.FIELD_BRAND -> 1
            MedIndex.FIELD_ENGLISH -> 2
            MedIndex.FIELD_ALIAS -> 3
            else -> 0
        }
        selected = selected + WesternItem(
            name = med.genericName,
            form = med.form,
            spec = med.spec,
            amount = med.amount,
            english = med.englishName,
            brands = med.brandNames,
            mode = mode,
            selectedBrand = if (hit.matchedField == MedIndex.FIELD_BRAND) hit.matchedBrand else "",
            selectedAlias = if (hit.matchedField == MedIndex.FIELD_ALIAS) hit.matchedAlias else ""
        )
        input = ""
        query = ""
        autoFocusName = med.genericName
        lastAdded = med.genericName
    }

    fun replace(name: String, updated: WesternItem) {
        if (selected.none { it.name == name }) return
        selected = selected.map { if (it.name == name) updated else it }
    }

    fun remove(name: String) {
        selected = selected.filterNot { it.name == name }
        if (autoFocusName == name) autoFocusName = null
        if (lastAdded == name) lastAdded = null
    }

    // 只有新增才滚动；删除不滚动，避免动画仍指向已移除的槽位。
    LaunchedEffect(lastAdded) {
        val name = lastAdded ?: return@LaunchedEffect
        val index = selected.indexOfFirst { it.name == name }
        if (index >= 0) runCatching { listState.animateScrollToItem(index) }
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
                .fillMaxHeight(0.92f)
                .imePadding()
                .padding(horizontal = 16.dp)
        ) {
            Column(Modifier.weight(1f).fillMaxWidth()) {
                PrescriptionHeader(
                    title = if (patent) "中成药处方" else "西药处方",
                    query = input,
                    onQueryChange = { input = it },
                    placeholder = if (patent) "搜索中成药名" else "搜索西药名、英文或别名",
                    onDismiss = onDismiss
                )

                if (query.isNotBlank()) {
                    if (searching) {
                        Text(
                            "正在搜索…",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                    LazyColumn(Modifier.fillMaxWidth().heightIn(min = 64.dp, max = 220.dp)) {
                        items(hits, key = { it.med.id }) { hit -> SearchRow(hit) { add(hit) } }
                        if (!searching && hits.isEmpty()) {
                            item {
                                Text(
                                    "没有匹配的${if (patent) "中成药" else "西药"}，可在设置中添加，或点击下方「${if (patent) "自定义中成药" else "自定义西药"}」按钮快速新建",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(8.dp)
                                )
                            }
                        }
                    }
                }

                Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "已选 ${selected.size} 种",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    if (selected.isNotEmpty()) {
                        TextButton(onClick = { selected = emptyList() }) { Text("清空") }
                    }
                }
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxWidth().weight(1f)
                ) {
                    items(selected, key = { it.name }) { item ->
                        WesternItemRow(
                            item = item,
                            autoFocus = autoFocusName == item.name,
                            onAutoFocusConsumed = {
                                if (autoFocusName == item.name) autoFocusName = null
                            },
                            onToggleName = {
                                replace(item.name, item.copy(mode = item.nextMode()))
                            },
                            onChange = { updated -> replace(item.name, updated) },
                            onDelete = { remove(item.name) }
                        )
                    }
                }
            }

            HorizontalDivider()
            // 外层 imePadding：键盘弹出时整块上移，底部按钮始终位于键盘正上方。
            Row(
                Modifier.fillMaxWidth().padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TextButton(onClick = { customDialog = true }, modifier = Modifier.weight(1f)) {
                    Text(if (patent) "自定义中成药" else "自定义西药")
                }
                Button(
                    onClick = { onInsert(selected) },
                    enabled = selected.isNotEmpty(),
                    modifier = Modifier.weight(1.4f)
                ) {
                    Text("插入处方（${selected.size} 种）")
                }
            }
        }
    }

    val medCategories = rememberCategoryOptions(app, kind)

    if (customDialog) {
        CatalogEntryFormDialog(
            kind = kind,
            title = if (patent) "自定义中成药" else "自定义西药",
            initial = customDraft,
            draft = customDraft,
            onDraftChange = { customDraft = it },
            categories = medCategories,
            forms = (app.catalog.western.map { it.form } + app.catalog.patent.map { it.form })
                .filter { it.isNotBlank() }.distinct(),
            onDismiss = { customDialog = false },
            onConfirm = { data ->
                val name = data.name.trim()
                if (name.isNotEmpty()) {
                    scope.launch {
                        app.meds.add(
                            name,
                            kind = kind,
                            form = data.form,
                            spec = data.spec,
                            amount = data.amount,
                            category = "自定义"
                        )
                        if (data.aliases.isNotEmpty()) {
                            app.repository.setAliasTags(kind, name, data.aliases)
                        }
                        refresh += 1
                        query = name
                        customDialog = false
                    }
                }
            }
        )
    }
}

@Composable
private fun SearchRow(hit: MedHit, onClick: () -> Unit) {
    val med = hit.med
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            val matched = when (hit.matchedField) {
                MedIndex.FIELD_BRAND -> hit.matchedBrand
                MedIndex.FIELD_ALIAS -> hit.matchedAlias
                MedIndex.FIELD_ENGLISH -> med.englishName
                else -> ""
            }.trim()
            val title = if (matched.isNotBlank() && matched != med.genericName) {
                "$matched (${med.genericName})"
            } else {
                med.genericName
            }
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            val subtitle = listOf(med.form, med.spec)
                .filter { it.isNotBlank() }
                .joinToString(" · ")
            if (subtitle.isNotBlank()) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Icon(
            Icons.Outlined.Add,
            contentDescription = "添加",
            modifier = Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.primary
        )
    }
}

/** 初始值有内容时全选，便于一键覆盖或退格清空；空值时光标在 0 位等待输入。 */
private fun fieldValue(text: String): TextFieldValue =
    if (text.isEmpty()) TextFieldValue("")
    else TextFieldValue(text, selection = TextRange(0, text.length))

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun WesternItemRow(
    item: WesternItem,
    autoFocus: Boolean,
    onAutoFocusConsumed: () -> Unit,
    onToggleName: () -> Unit,
    onChange: (WesternItem) -> Unit,
    onDelete: () -> Unit
) {
    val rowBringIntoView = remember { BringIntoViewRequester() }
    val formFocus = remember { FocusRequester() }
    val rowScope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current

    var formField by remember(item.name) { mutableStateOf(fieldValue(item.form)) }
    var specField by remember(item.name) { mutableStateOf(fieldValue(item.spec)) }
    var amountField by remember(item.name) { mutableStateOf(fieldValue(item.amount)) }

    LaunchedEffect(autoFocus) {
        if (autoFocus) {
            delay(60)
            runCatching { formFocus.requestFocus() }
            keyboard?.show()
            delay(140)
            runCatching { rowBringIntoView.bringIntoView() }
            onAutoFocusConsumed()
        }
    }

    Column(
        Modifier
            .fillMaxWidth()
            .bringIntoViewRequester(rowBringIntoView)
            .padding(vertical = 4.dp)
            .background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(
                Modifier
                    .weight(1f)
                    .clickable(
                        enabled = item.canSwitch
                    ) {
                        onToggleName()
                    }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        item.displayName,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (item.canSwitch) {
                        Spacer(Modifier.width(2.dp))
                        Box(
                            Modifier
                                .widthIn(min = 32.dp, max = 32.dp)
                                .height(32.dp)
                                .clickable { onToggleName() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Outlined.SwapHoriz,
                                contentDescription = "切换名称",
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
                if (item.mode != 0 && item.name != item.displayName) {
                    Text(
                        item.name,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Outlined.Delete,
                    contentDescription = "删除",
                    tint = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedTextField(
                value = formField,
                onValueChange = {
                    formField = it
                    onChange(item.copy(form = it.text))
                },
                label = { Text("剂型") },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodySmall,
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(formFocus)
                    .onFocusChanged { state ->
                        if (state.isFocused) {
                            rowScope.launch {
                                delay(120)
                                runCatching { rowBringIntoView.bringIntoView() }
                            }
                        }
                    }
            )
            OutlinedTextField(
                value = specField,
                onValueChange = {
                    specField = it
                    onChange(item.copy(spec = it.text))
                },
                label = { Text("规格") },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodySmall,
                modifier = Modifier
                    .weight(1f)
                    .onFocusChanged { state ->
                        if (state.isFocused) {
                            rowScope.launch {
                                delay(120)
                                runCatching { rowBringIntoView.bringIntoView() }
                            }
                        }
                    }
            )
            OutlinedTextField(
                value = amountField,
                onValueChange = {
                    amountField = it
                    onChange(item.copy(amount = it.text))
                },
                label = { Text("数量") },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodySmall,
                modifier = Modifier
                    .weight(1f)
                    .onFocusChanged { state ->
                        if (state.isFocused) {
                            rowScope.launch {
                                delay(120)
                                runCatching { rowBringIntoView.bringIntoView() }
                            }
                        }
                    }
            )
        }
    }
}
