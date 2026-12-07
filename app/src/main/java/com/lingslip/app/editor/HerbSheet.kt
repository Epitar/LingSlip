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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lingslip.app.LingSlipApp
import com.lingslip.app.ui.components.CatalogDraft
import com.lingslip.app.ui.components.CatalogEntryFormDialog
import com.lingslip.app.ui.components.rememberCategoryOptions
import com.lingslip.app.ui.components.PrescriptionHeader
import com.lingslip.app.data.CatalogLayer
import com.lingslip.app.data.HerbEntry
import com.lingslip.app.data.Pinyin
import com.lingslip.app.ui.TextInputDialog
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue

/**
 * 中药处方录入面板。
 *
 * 交互要点：
 * - 默认只显示搜索框与已选列表，不铺开全量药集；输入后才出现匹配结果；
 * - 搜索支持药名、别名、全拼与拼音首字母（如 hq → 黄芪）；
 * - 草稿由调用方按「病历 + herb」持久化，关闭面板不丢失；
 * - 底部「自定义药材 / 插入处方」随键盘抬起，始终停在键盘正上方；
 * - 选择一味药后自动聚焦该行剂量输入框，并把整行滚动到可见区域。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HerbPrescriptionSheet(
    app: LingSlipApp,
    initial: List<PrescriptionItem>,
    onDismiss: () -> Unit,
    onDraftChange: (List<PrescriptionItem>) -> Unit,
    onInsert: (List<PrescriptionItem>) -> Unit
) {
    val customHerbs by app.repository.custom.observeHerbs().collectAsStateWithLifecycle(emptyList())
    val customUnits by app.repository.custom.observeUnits().collectAsStateWithLifecycle(emptyList())
    val customDecoctions by app.repository.custom.observeDecoctions().collectAsStateWithLifecycle(emptyList())
    val overrides by app.repository.observeCatalogOverrides().collectAsStateWithLifecycle(emptyList())
    val catalog = remember { app.catalog }
    // 别名标签来自 catalog_aliases，必须在打开面板时加载；否则 HerbEntry.aliases 恒为空，
    // 搜索能命中别名、添加后却拿不到别名列表，⇄ 按钮也就永远不会出现。
    var aliasMap by remember { mutableStateOf<Map<String, List<String>>>(emptyMap()) }
    LaunchedEffect(Unit) {
        aliasMap = runCatching { app.repository.catalogAliases("herb") }.getOrDefault(emptyMap())
    }
    val herbs = remember(customHerbs, overrides, aliasMap) {
        CatalogLayer.herbs(catalog, overrides, customHerbs, aliasMap).filter { !it.hidden }
    }
    val units = remember(customUnits, overrides) {
        CatalogLayer.units(catalog, overrides, customUnits).filter { !it.hidden }.map { it.name }.distinct()
    }
    val decoctions = remember(customDecoctions, overrides) {
        CatalogLayer.decoctions(catalog, overrides, customDecoctions).filter { !it.hidden }.map { it.name }.distinct()
    }
    // 不可变列表状态：删除/编辑都生成新列表，避免 SnapshotStateList 在 LazyColumn
    // 仍持有旧下标时被原地修改（删除行时最容易触发越界崩溃）。
    var selected by remember { mutableStateOf(initial.toList()) }
    var lastAdded by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var customDialog by remember { mutableStateOf(false) }
    var customDraft by remember { mutableStateOf(CatalogDraft()) }
    var autoFocusName by remember { mutableStateOf<String?>(null) }
    val herbAlternates = remember { mutableStateMapOf<String, List<String>>() }
    val listState = rememberLazyListState()

    LaunchedEffect(selected) {
        onDraftChange(selected)
    }

    val results = remember(query, herbs) {
        val q = query.trim()
        if (q.isEmpty()) emptyList()
        else herbs.filter {
            val aliasText = (it.alias + " " + it.aliases.joinToString(" ")).trim()
            CatalogLayer.matches(it.name, aliasText, q, it.pinyinFull, it.initials, it.pinyinSpace, it.aliases)
        }.take(60)
    }

    /** 若本次搜索命中的是别名，则新增行默认展示该别名。 */
    fun matchedAlias(herb: HerbEntry): String? {
        val q = query.trim()
        if (q.isEmpty()) return null
        val compact = q.replace(" ", "").lowercase()
        return herb.aliases.firstOrNull { alias ->
            alias.isNotBlank() && alias != herb.name && (
                alias.contains(q, ignoreCase = true) ||
                    Pinyin.full(alias).replace(" ", "").lowercase().startsWith(compact) ||
                    Pinyin.initials(alias).lowercase().startsWith(compact)
                )
        }
    }

    fun add(herb: HerbEntry) {
        herbAlternates[herb.name] = herb.aliases
        if (selected.any { it.name == herb.name }) return
        val alias = matchedAlias(herb)
        selected = selected + PrescriptionItem(
            name = herb.name,
            display = alias.orEmpty(),
            alternates = herb.aliases.filter { it.isNotBlank() && it != herb.name }.joinToString("|"),
            // 默认剂量为空；只有用户在「内置与自定义数据 → 中药管理」中配置过才带入。
            dose = herb.defaultDose.trim(),
            unit = "g",
            decoction = herb.defaultDecoction
        )
        query = ""
        // 新增行渲染后由 HerbItemRow 自己请求焦点并滚动到可见。
        autoFocusName = herb.name
        lastAdded = herb.name
    }

    fun replace(name: String, updated: PrescriptionItem) {
        if (selected.none { it.name == name }) return
        selected = selected.map { if (it.name == name) updated else it }
    }

    fun remove(name: String) {
        selected = selected.filterNot { it.name == name }
        if (autoFocusName == name) autoFocusName = null
        if (lastAdded == name) lastAdded = null
    }

    // 新增后先把列表滚到底部，随后的 bringIntoView 会再做一次精确修正；
    // 删除不触发滚动，避免动画仍指向已移除的槽位。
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
            // 内容区随键盘收缩；底部按钮在 imePadding 容器内，因而停在键盘正上方。
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                PrescriptionHeader(
                    title = "中药处方",
                    query = query,
                    onQueryChange = { query = it },
                    placeholder = "搜索中药名",
                    onDismiss = onDismiss
                )

                if (query.isNotBlank()) {
                    LazyColumn(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 64.dp, max = 200.dp)
                    ) {
                        items(results, key = { it.name }) { herb ->
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clickable { add(herb) }
                                    .padding(horizontal = 4.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        if (herb.alias.isBlank()) herb.name else "${herb.name} · ${herb.alias}",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    if (herb.category.isNotBlank()) {
                                        Text(
                                            herb.category,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (herb.initials.isNotBlank()) {
                                    Text(
                                        herb.initials,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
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
                        val trimmed = query.trim()
                        if (trimmed.isNotEmpty() && herbs.none { it.name == trimmed }) {
                            item {
                                Text(
                                    "没有匹配的药材，可在设置中添加，或点击下方「自定义药材」按钮快速新建。",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 10.dp)
                                )
                            }
                        }
                    }
                }

                Row(
                    Modifier.padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "已选 ${selected.size} 味",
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    items(selected, key = { it.name }) { item ->
                        HerbItemRow(
                            item = item,
                            units = units,
                            decoctions = decoctions,
                            alternates = (item.alternateNames + herbAlternates[item.name].orEmpty()).distinct(),
                            autoFocus = autoFocusName == item.name,
                            onAutoFocusConsumed = {
                                if (autoFocusName == item.name) autoFocusName = null
                            },
                            onChange = { updated -> replace(item.name, updated) },
                            onDelete = { remove(item.name) },
                            onAddUnit = { scope.launch { app.repository.addCustomUnit(it) } },
                            onAddDecoction = { scope.launch { app.repository.addCustomDecoction(it) } }
                        )
                    }
                }
            }

            HorizontalDivider()
            // 底部操作栏：外层已 imePadding，键盘弹出时整体抬起，不被遮挡。
            Row(
                Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TextButton(onClick = { customDialog = true }, modifier = Modifier.weight(1f)) {
                    Text("自定义药材")
                }
                Button(
                    onClick = { onInsert(selected) },
                    enabled = selected.isNotEmpty(),
                    modifier = Modifier.weight(1.4f)
                ) {
                    Text("插入处方（${selected.size} 味）")
                }
            }
        }
    }

    val herbCategories = rememberCategoryOptions(app, "herb")

    if (customDialog) {
        CatalogEntryFormDialog(
            kind = "herb",
            title = "自定义药材",
            initial = customDraft,
            draft = customDraft,
            onDraftChange = { customDraft = it },
            categories = herbCategories,
            decoctions = app.catalog.decoctions,
            onDismiss = { customDialog = false },
            onConfirm = { data ->
                val name = data.name.trim()
                if (name.isNotEmpty()) {
                    scope.launch {
                        app.repository.addCustomHerb(name, data.category.ifBlank { "自定义" })
                        if (data.aliases.isNotEmpty()) {
                            app.repository.setAliasTags("herb", name, data.aliases)
                        }
                        add(
                            HerbEntry(
                                name = name,
                                category = data.category.ifBlank { "自定义" },
                                aliases = data.aliases.map { it.name },
                                defaultDecoction = data.decoction
                            )
                        )
                        customDialog = false
                    }
                }
            }
        )
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun HerbItemRow(
    item: PrescriptionItem,
    units: List<String>,
    decoctions: List<String>,
    autoFocus: Boolean,
    alternates: List<String> = emptyList(),
    onAutoFocusConsumed: () -> Unit,
    onChange: (PrescriptionItem) -> Unit,
    onDelete: () -> Unit,
    onAddUnit: (String) -> Unit,
    onAddDecoction: (String) -> Unit
) {
    var unitMenu by remember { mutableStateOf(false) }
    var decoctionMenu by remember { mutableStateOf(false) }
    var unitDialog by remember { mutableStateOf(false) }
    var decoctionDialog by remember { mutableStateOf(false) }
    val rowBringIntoView = remember { BringIntoViewRequester() }
    val doseFocus = remember { FocusRequester() }
    val rowScope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current

    // 用 TextFieldValue 控制光标：带入默认剂量时全选，用户可一键覆盖或退格清空；
    // 未配置默认剂量时为空串、光标在 0 位，直接等待输入。
    var doseField by remember(item.name) {
        mutableStateOf(
            if (item.dose.isEmpty()) TextFieldValue("")
            else TextFieldValue(item.dose, selection = TextRange(0, item.dose.length))
        )
    }

    LaunchedEffect(autoFocus) {
        if (autoFocus) {
            // 等新行完成一次布局，再请求焦点并滚动，确保整行（含煎法按钮）可见。
            delay(60)
            runCatching { doseFocus.requestFocus() }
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
            val displayNames = listOf(item.name) + alternates.filter { it != item.name }
            val canSwitch = displayNames.size > 1
            fun cycleName() {
                val current = item.display.ifBlank { item.name }
                val next = displayNames[(displayNames.indexOf(current).coerceAtLeast(0) + 1) % displayNames.size]
                onChange(item.copy(display = if (next == item.name) "" else next))
            }
            Text(
                item.display.ifBlank { item.name },
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f, fill = true)
                    .clickable(enabled = canSwitch) { cycleName() }
            )
            if (canSwitch) {
                // 固定 32dp 槽位：即使药名很长也只会压缩文本，不会把按钮挤出屏幕。
                Box(
                    Modifier
                        .widthIn(min = 32.dp, max = 32.dp)
                        .height(32.dp)
                        .clickable(onClick = { cycleName() }),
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
            OutlinedTextField(
                value = doseField,
                onValueChange = { value ->
                    val filtered = value.text.filter { c -> c.isDigit() || c == '.' || c == '/' }
                    val cursor = value.selection.end.coerceIn(0, filtered.length)
                    doseField = TextFieldValue(filtered, selection = TextRange(cursor))
                    onChange(item.copy(dose = filtered))
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                textStyle = MaterialTheme.typography.bodyMedium,
                modifier = Modifier
                    .width(76.dp)
                    .focusRequester(doseFocus)
                    .onFocusChanged { state ->
                        if (state.isFocused) {
                            // 键盘弹起后把当前输入框所在整行滚到可见区域
                            rowScope.launch {
                                delay(120)
                                runCatching { rowBringIntoView.bringIntoView() }
                            }
                        }
                    }
            )
            Spacer(Modifier.width(4.dp))
            Box {
                TextButton(
                    onClick = { unitMenu = true },
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp)
                ) {
                    Text(item.unit.ifBlank { "g" }, style = MaterialTheme.typography.bodyMedium)
                }
                DropdownMenu(expanded = unitMenu, onDismissRequest = { unitMenu = false }) {
                    units.forEach { unit ->
                        DropdownMenuItem(text = { Text(unit) }, onClick = {
                            unitMenu = false
                            onChange(item.copy(unit = unit))
                        })
                    }
                    DropdownMenuItem(text = { Text("自定义单位…") }, onClick = {
                        unitMenu = false
                        unitDialog = true
                    })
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
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box {
                TextButton(
                    onClick = { decoctionMenu = true },
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp)
                ) {
                    Text(
                        if (item.decoction.isBlank()) "特殊煎煮法（可选）" else "煎法：${item.decoction}",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (item.decoction.isBlank()) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.primary
                        }
                    )
                }
                DropdownMenu(expanded = decoctionMenu, onDismissRequest = { decoctionMenu = false }) {
                    DropdownMenuItem(text = { Text("无") }, onClick = {
                        decoctionMenu = false
                        onChange(item.copy(decoction = ""))
                    })
                    decoctions.forEach { decoction ->
                        DropdownMenuItem(text = { Text(decoction) }, onClick = {
                            decoctionMenu = false
                            onChange(item.copy(decoction = decoction))
                        })
                    }
                    DropdownMenuItem(text = { Text("自定义煎法…") }, onClick = {
                        decoctionMenu = false
                        decoctionDialog = true
                    })
                }
            }
        }
    }

    if (unitDialog) {
        TextInputDialog(
            title = "自定义剂量单位",
            label = "单位",
            onDismiss = { unitDialog = false },
            onConfirm = { unit ->
                onAddUnit(unit)
                onChange(item.copy(unit = unit))
                unitDialog = false
            }
        )
    }
    if (decoctionDialog) {
        TextInputDialog(
            title = "自定义特殊煎煮法",
            label = "煎法",
            onDismiss = { decoctionDialog = false },
            onConfirm = { method ->
                onAddDecoction(method)
                onChange(item.copy(decoction = method))
                decoctionDialog = false
            }
        )
    }
}
