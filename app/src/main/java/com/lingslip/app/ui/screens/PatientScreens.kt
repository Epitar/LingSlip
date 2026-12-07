package com.lingslip.app.ui.screens

import com.lingslip.app.ui.components.AddFab
import com.lingslip.app.ui.components.SelectionTopBar
import com.lingslip.app.ui.components.MenuAction
import com.lingslip.app.ui.components.AppDropdownMenu
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DriveFileMove
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.focus.focusRequester
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.lingslip.app.LingSlipApp
import com.lingslip.app.data.PatientEntity
import com.lingslip.app.data.RecordEntity
import com.lingslip.app.ui.ConfirmDialog
import com.lingslip.app.ui.DELETE_TO_TRASH_MESSAGE
import com.lingslip.app.ui.EmptyState
import com.lingslip.app.ui.TagChips
import com.lingslip.app.data.VisitTimes
import com.lingslip.app.ui.plainPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue

@Composable
fun PatientDialog(
    title: String,
    initial: PatientEntity?,
    onDismiss: () -> Unit,
    onConfirm: (name: String, gender: String, age: String, note: String, department: String, wardBed: String) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var gender by remember { mutableStateOf(initial?.gender ?: "") }
    var age by remember { mutableStateOf(initial?.age ?: "") }
    var note by remember { mutableStateOf(initial?.note ?: "") }
    var department by remember { mutableStateOf(initial?.department ?: "") }
    var wardBed by remember { mutableStateOf(initial?.wardBed ?: "") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("患者姓名") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Text("性别", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(Modifier.padding(top = 4.dp)) {
                    listOf("男", "女", "其他").forEach { option ->
                        FilterChip(
                            selected = gender == option,
                            onClick = { gender = if (gender == option) "" else option },
                            label = { Text(option) },
                            modifier = Modifier.padding(end = 6.dp)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = age,
                    onValueChange = { age = it.filter { c -> c.isDigit() || c == '岁' } },
                    label = { Text("年龄（可选）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = department,
                    onValueChange = { department = it },
                    label = { Text("就诊科室（可选）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = wardBed,
                    onValueChange = { wardBed = it },
                    label = { Text("病房 / 床号（可选）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("备注（可选）") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank(), onClick = { onConfirm(name.trim(), gender, age.trim(), note.trim(), department.trim(), wardBed.trim()) }) {
                Text("保存")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PatientDetailScreen(app: LingSlipApp, nav: NavController, patientId: Long) {
    val patient by app.repository.observePatient(patientId).collectAsStateWithLifecycle(null)
    val records by app.repository.observeRecords(patientId).collectAsStateWithLifecycle(emptyList())
    val teacher by (patient?.teacherId?.let { app.repository.observeTeacher(it) }
        ?: kotlinx.coroutines.flow.flowOf(null)).collectAsStateWithLifecycle(null)
    var query by remember { mutableStateOf("") }
    var searchOpen by remember { mutableStateOf(false) }
    val searchFocus = remember { androidx.compose.ui.focus.FocusRequester() }
    val patientKeyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    androidx.compose.runtime.LaunchedEffect(searchOpen) {
        if (searchOpen) {
            runCatching { searchFocus.requestFocus() }
            patientKeyboard?.show()
        }
    }
    val visibleRecords = if (query.isBlank()) {
        records
    } else if (com.lingslip.app.data.Phonetics.isLatin(query)) {
        // 拼音轨：患者页只匹配该患者的病历标题。
        records.filter { com.lingslip.app.data.Phonetics.matches(it.title, query) }
    } else {
        records.filter {
            it.title.contains(query.trim(), true) || it.content.contains(query.trim(), true)
        }
    }
    var showEdit by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }
    var sel by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var moveFor by remember { mutableStateOf<RecordEntity?>(null) }
    var copyFor by remember { mutableStateOf<RecordEntity?>(null) }
    var pendingMove by remember { mutableStateOf<List<RecordEntity>>(emptyList()) }
    var pendingCopy by remember { mutableStateOf<List<RecordEntity>>(emptyList()) }
    var pendingDelete by remember { mutableStateOf<List<Long>>(emptyList()) }
    var ascending by remember { mutableStateOf(false) }
    var showNote by remember { mutableStateOf(false) }
    var showCalendar by remember { mutableStateOf(false) }
    var scrollToRecordId by remember { mutableStateOf<Long?>(null) }
    var flashTargetId by remember { mutableStateOf<Long?>(null) }
    val flashValue = androidx.compose.runtime.remember { androidx.compose.animation.core.Animatable(0f) }
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    val displayRecords = remember(visibleRecords, ascending) {
        if (ascending) {
            visibleRecords.sortedWith(compareBy({ it.visitTime }, { it.createdAt }))
        } else {
            visibleRecords.sortedWith(
                compareByDescending<RecordEntity> { it.visitTime }.thenByDescending { it.createdAt }
            )
        }
    }
    androidx.compose.runtime.LaunchedEffect(flashTargetId) {
        val id = flashTargetId ?: return@LaunchedEffect
        delay(80)
        repeat(2) {
            flashValue.animateTo(1f, androidx.compose.animation.core.tween(320))
            flashValue.animateTo(0f, androidx.compose.animation.core.tween(320))
        }
        if (flashTargetId == id) flashTargetId = null
    }

    androidx.compose.runtime.LaunchedEffect(scrollToRecordId) {
        val id = scrollToRecordId ?: return@LaunchedEffect
        val index = displayRecords.indexOfFirst { it.id == id }
        if (index >= 0) {
            listState.animateScrollToItem(index + 2)
            scrollToRecordId = null
        }
    }
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current
    val shareManager = remember { com.lingslip.app.data.ShareManager(app) }

    suspend fun shareRecords(ids: List<Long>) {
        if (ids.isEmpty()) return
        val file = shareManager.exportToCache(ids).getOrNull() ?: return
        context.startActivity(shareManager.shareIntent(shareManager.uriFor(file), "青苓笺分享"))
    }

    Scaffold(
        topBar = {
          Column {
            if (sel.isNotEmpty()) {
                SelectionTopBar(
                    count = sel.size,
                    total = records.size,
                    onSelectAll = {
                        sel = if (sel.size >= records.size) emptySet() else records.map { it.id }.toSet()
                    },
                    onMove = { pendingMove = records.filter { it.id in sel } },
                    onCopy = { pendingCopy = records.filter { it.id in sel } },
                    onShare = { scope.launch { shareRecords(sel.toList()) } },
                    onDelete = { pendingDelete = sel.toList() },
                    onClose = { sel = emptySet() }
                )
            } else {
                TopAppBar(
                    title = {
                        Column {
                            Text(patient?.name ?: "患者", fontWeight = FontWeight.SemiBold)
                            Text(
                                "${records.size} 次就诊记录",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = { nav.popBackStack() }) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回")
                        }
                    },
                    actions = {
                        IconButton(onClick = {
                            searchOpen = !searchOpen
                            if (!searchOpen) query = ""
                        }) {
                            Icon(
                                if (searchOpen) Icons.Outlined.Close else Icons.Outlined.Search,
                                contentDescription = if (searchOpen) "收起搜索" else "搜索该患者病历"
                            )
                        }
                    }
                )
            }
            androidx.compose.animation.AnimatedVisibility(visible = searchOpen && sel.isEmpty()) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("搜索该患者的病历标题或正文") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Outlined.Close, contentDescription = "清空")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .focusRequester(searchFocus)
                )
            }
          }
        },
        floatingActionButton = {
            AddFab(onClick = { nav.navigate("record_edit/0/$patientId") }, contentDescription = "新建病历", visible = sel.isEmpty())
        }
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                val patientInfoRows = listOf(
                "性别" to patient?.gender.orEmpty(),
                "年龄" to patient?.age.orEmpty(),
                "就诊科室" to patient?.department.orEmpty(),
                "病房/床号" to patient?.wardBed.orEmpty()
            )
            val hasPatientInfo = patientInfoRows.any { it.second.isNotBlank() } ||
                !patient?.note.isNullOrBlank()
            if (hasPatientInfo) {
            androidx.compose.animation.AnimatedVisibility(
        visible = !searchOpen,
        enter = androidx.compose.animation.expandVertically() + androidx.compose.animation.fadeIn(),
        exit = androidx.compose.animation.shrinkVertically() + androidx.compose.animation.fadeOut()
    ) {
        com.lingslip.app.ui.components.DetailInfoCard(
                        collapsed = searchOpen,
                            rows = patientInfoRows,
                            note = patient?.note.orEmpty(),
                            noteMaxLines = 1,
                            onNoteClick = { showNote = true }
                        )
    }
            }
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 4.dp, top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "就诊时间线",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { ascending = !ascending }) {
                        Icon(
                            if (ascending) Icons.Outlined.ArrowUpward else Icons.Outlined.ArrowDownward,
                            contentDescription = if (ascending) "改为倒序" else "改为正序"
                        )
                    }
                    IconButton(onClick = { showCalendar = true }) {
                        Icon(Icons.Outlined.CalendarMonth, contentDescription = "就诊日历")
                    }
                }
            }
            if (visibleRecords.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Outlined.EventNote,
                        title = "还没有病历",
                        hint = "",
                        actionLabel = "新建病历",
                        onAction = { nav.navigate("record_edit/0/$patientId") }
                    )
                }
            } else {
                items(displayRecords, key = { it.id }) { record ->
                    val selected = record.id in sel
                    RecordCard(
                        app = app,
                        selectionMode = sel.isNotEmpty(),
                    flashFraction = if (record.id == flashTargetId) flashValue.value else 0f,
                        record = record,
                        patientName = patient?.name.orEmpty(),
                        selected = selected,
                        onClick = {
                            if (sel.isNotEmpty()) sel = if (selected) sel - record.id else sel + record.id
                            else nav.navigate("record/${record.id}")
                        },
                        onLongClick = { sel = sel + record.id },
                        onEdit = { nav.navigate("record_edit/${record.id}/${record.patientId}") },
                        onMove = { moveFor = record },
                        onCopy = { copyFor = record },
                        onShare = { scope.launch { shareRecords(listOf(record.id)) } },
                        onDelete = { pendingDelete = listOf(record.id) }
                    )
                }
            }
        }
    }

    if (showNote) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showNote = false },
            title = { Text("备注") },
            text = { Text(patient?.note.orEmpty()) },
            confirmButton = {
                TextButton(onClick = { showNote = false }) { Text("关闭") }
            }
        )
    }
    if (showCalendar) {
        com.lingslip.app.ui.components.VisitCalendarSheet(
            records = records,
            onDismiss = { showCalendar = false },
            onPickRecord = { id ->
                showCalendar = false
                scrollToRecordId = id
                flashTargetId = id
            }
        )
    }

    if (pendingMove.isNotEmpty()) {
        com.lingslip.app.ui.components.PatientTargetSheet(
            app = app,
            onDismiss = { pendingMove = emptyList() },
            onPick = { target ->
                val rows = pendingMove
                pendingMove = emptyList()
                scope.launch {
                    rows.forEach { app.repository.moveRecord(it.id, target, app.repository.patients.byId(target)?.teacherId ?: 0L) }
                    sel = emptySet()
                }
            }
        )
    }

    if (pendingCopy.isNotEmpty()) {
        com.lingslip.app.ui.components.PatientTargetSheet(
            app = app,
            onDismiss = { pendingCopy = emptyList() },
            onPick = { target ->
                val rows = pendingCopy
                pendingCopy = emptyList()
                scope.launch {
                    rows.forEach { app.repository.copyRecord(it.id, target, app.repository.patients.byId(target)?.teacherId ?: 0L) }
                    sel = emptySet()
                }
            }
        )
    }

    moveFor?.let { record ->
        com.lingslip.app.ui.components.PatientTargetSheet(
            app = app,
            onDismiss = { moveFor = null },
            onPick = { target ->
                moveFor = null
                scope.launch {
                    app.repository.moveRecord(record.id, target, app.repository.patients.byId(target)?.teacherId ?: 0L)
                }
            }
        )
    }

    copyFor?.let { record ->
        com.lingslip.app.ui.components.PatientTargetSheet(
            app = app,
            onDismiss = { copyFor = null },
            onPick = { target ->
                copyFor = null
                scope.launch {
                    app.repository.copyRecord(record.id, target, app.repository.patients.byId(target)?.teacherId ?: 0L)
                }
            }
        )
    }

    if (pendingDelete.isNotEmpty()) {
        ConfirmDialog(
            title = "删除病历",
            message = DELETE_TO_TRASH_MESSAGE,
            confirmLabel = "删除",
            destructive = true,
            onDismiss = { pendingDelete = emptyList() },
            onConfirm = {
                val ids = pendingDelete
                pendingDelete = emptyList()
                scope.launch {
                    app.repository.deleteRecords(ids)
                    sel = emptySet()
                }
            }
        )
    }

    if (showEdit && patient != null) {
        PatientDialog(
            title = "编辑患者",
            initial = patient,
            onDismiss = { showEdit = false },
            onConfirm = { name, gender, age, note, department, wardBed ->
                scope.launch {
                    app.repository.updatePatient(
                        patient!!.copy(
                            name = name, gender = gender, age = age, note = note,
                            department = department, wardBed = wardBed
                        )
                    )
                    showEdit = false
                }
            }
        )
    }

    if (showDelete) {
        ConfirmDialog(
            title = "删除患者",
            message = DELETE_TO_TRASH_MESSAGE,
            confirmLabel = "删除",
            destructive = true,
            onDismiss = { showDelete = false },
            onConfirm = {
                scope.launch {
                    app.repository.deletePatient(patientId)
                    showDelete = false
                    nav.popBackStack()
                }
            }
        )
    }
}

@android.annotation.SuppressLint("ProduceStateDoesNotAssignValue")
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun RecordCard(
    app: LingSlipApp,
    record: RecordEntity,
    patientName: String,
    selected: Boolean = false,
    selectionMode: Boolean = false,
    flashFraction: Float = 0f,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onEdit: (() -> Unit)? = null,
    onMove: () -> Unit = {},
    onCopy: () -> Unit = {},
    onShare: () -> Unit = {},
    onDelete: () -> Unit = {}
) {
    val tags by produceState(initialValue = emptyList<String>(), record.id) {
        value = app.repository.recordTags(record.id).map { it.name }
    }
    var menu by remember { mutableStateOf(false) }
    Card(
        modifier = Modifier.fillMaxWidth()
            .then(
                if (selected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp))
                else Modifier
            )
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = androidx.compose.ui.graphics.lerp(
                MaterialTheme.colorScheme.surfaceContainerLow,
                MaterialTheme.colorScheme.primaryContainer,
                flashFraction.coerceIn(0f, 1f)
            )
        )
    ) {
        Row(Modifier.padding(start = 14.dp, top = 14.dp, bottom = 14.dp, end = 2.dp)) {
            Column(
                modifier = Modifier
                    .width(52.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    VisitTimes.cardMonthDay(record.visitTime),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    VisitTimes.cardYear(record.visitTime),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    record.title.ifBlank { "未命名病历" },
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val preview = plainPreview(record.content)
                if (preview.isNotBlank()) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        preview,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TagChips(tags)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        VisitTimes.format(record.visitTime),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            }
            Box {
                androidx.compose.animation.AnimatedContent(targetState = selectionMode) { mode ->
                    if (mode) {
                        Checkbox(checked = selected, onCheckedChange = { onClick() })
                    } else {
                        IconButton(onClick = { menu = true }) {
                            Icon(Icons.Outlined.MoreVert, contentDescription = "更多")
                        }
                    }
                }
                AppDropdownMenu(
                    expanded = menu,
                    onDismiss = { menu = false },
                    actions = listOf(
                        MenuAction("编辑", Icons.Outlined.Edit) { menu = false; onEdit?.invoke() },
                        MenuAction("移动", Icons.Outlined.DriveFileMove) { menu = false; onMove() },
                        MenuAction("复制到", Icons.Outlined.ContentCopy) { menu = false; onCopy() },
                        MenuAction("分享", Icons.Outlined.Share) { menu = false; onShare() },
                        MenuAction("删除", Icons.Outlined.Delete, destructive = true) { menu = false; onDelete() }
                    )
                )
            }
        }
    }
}
