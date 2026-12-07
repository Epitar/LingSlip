package com.lingslip.app.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.ui.platform.LocalContext
import com.lingslip.app.data.ShareManager
import com.lingslip.app.ui.components.DetailInfoCard
import com.lingslip.app.ui.components.SelectionTopBar
import androidx.compose.material.icons.outlined.DriveFileMove
import androidx.compose.material.icons.outlined.ContentCopy
import com.lingslip.app.ui.components.MenuAction
import com.lingslip.app.ui.components.AppDropdownMenu
import com.lingslip.app.ui.components.DoctorTargetSheet
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import android.widget.Toast
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.lingslip.app.LingSlipApp
import com.lingslip.app.data.PatientDedupe
import com.lingslip.app.data.DoctorDedupe
import com.lingslip.app.data.DoctorTraits
import com.lingslip.app.data.PatientEntity
import com.lingslip.app.data.PatientTraits
import com.lingslip.app.data.TeacherEntity
import com.lingslip.app.data.TeacherSearchResult
import com.lingslip.app.ui.ConfirmDialog
import com.lingslip.app.ui.DELETE_TO_TRASH_MESSAGE
import com.lingslip.app.ui.EmptyState
import com.lingslip.app.ui.InitialAvatar
import com.lingslip.app.ui.MainNavigationBar
import com.lingslip.app.ui.formatDate
import com.lingslip.app.ui.plainPreview
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun TeacherListScreen(app: LingSlipApp, nav: NavController) {
    val teachers by app.repository.observeTeachers().collectAsStateWithLifecycle(emptyList())
    var showAdd by remember { mutableStateOf(false) }
    var dupDraft by remember { mutableStateOf<com.lingslip.app.data.TeacherEntity?>(null) }
    var pendingTeacherId by remember { mutableStateOf<Long?>(null) }
    var dupExisting by remember { mutableStateOf<com.lingslip.app.data.TeacherEntity?>(null) }
    var dupReason by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<TeacherEntity?>(null) }
    var deleting by remember { mutableStateOf<TeacherEntity?>(null) }
    var menuFor by remember { mutableStateOf<Long?>(null) }
    var sel by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var pendingBulkDelete by remember { mutableStateOf<List<Long>>(emptyList()) }
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current
    val shareManager = remember { com.lingslip.app.data.ShareManager(app) }
    suspend fun shareDoctors(ids: List<Long>) {
        val recs = ids.flatMap { app.repository.recordIdsOfTeacher(it) }
        if (recs.isEmpty()) return
        val file = shareManager.exportToCache(recs).getOrNull() ?: return
        context.startActivity(shareManager.shareIntent(shareManager.uriFor(file), "青苓笺分享"))
    }

    if (pendingBulkDelete.isNotEmpty()) {
        ConfirmDialog(
            title = "删除医生",
            message = "确定要删除选中的 ${pendingBulkDelete.size} 项吗？此操作将移入回收站。",
            confirmLabel = "删除",
            destructive = true,
            onDismiss = { pendingBulkDelete = emptyList() },
            onConfirm = {
                val ids = pendingBulkDelete
                pendingBulkDelete = emptyList()
                scope.launch {
                    ids.forEach { app.repository.deleteTeacher(it) }
                    sel = emptySet()
                }
            }
        )
    }

    Scaffold(
        topBar = {
            if (sel.isNotEmpty()) {
                SelectionTopBar(
                    count = sel.size,
                    total = teachers.size,
                    onSelectAll = {
                        sel = if (sel.size >= teachers.size) emptySet() else teachers.map { it.teacher.id }.toSet()
                    },
                    onShare = { scope.launch { shareDoctors(sel.toList()) } },
                    onDelete = { pendingBulkDelete = sel.toList() },
                    onClose = { sel = emptySet() }
                )
            } else {
                TopAppBar(
                    title = {
                        Column {
                            Text("青苓笺", fontWeight = FontWeight.SemiBold)
                        }
                    },
                    actions = {
                        IconButton(onClick = { nav.navigate("inbox") }) {
                            Icon(Icons.Outlined.Inbox, contentDescription = "分享收件箱")
                        }
                        IconButton(onClick = { nav.navigate("tags") }) {
                            Icon(Icons.Outlined.Sell, contentDescription = "标签")
                        }
                        IconButton(onClick = { nav.navigate("search") }) {
                            Icon(Icons.Outlined.Search, contentDescription = "搜索")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
                )
            }
        },
        bottomBar = { MainNavigationBar(nav, "teachers") },
        floatingActionButton = {
            com.lingslip.app.ui.components.AddFab(
                visible = sel.isEmpty(),
                onClick = { showAdd = true },
                contentDescription = "添加医生"
            )
        }
    ) { padding ->
        if (teachers.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding)) {
                EmptyState(
                    icon = Icons.Outlined.Groups,
                    title = "还没有医生",
                    hint = "",
                    actionLabel = "添加医生",
                    onAction = { showAdd = true }
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(teachers, key = { it.teacher.id }) { item ->
                    TeacherCard(
                        item = item,
                        onClick = {
                            if (sel.isNotEmpty()) {
                                sel = if (item.teacher.id in sel) sel - item.teacher.id else sel + item.teacher.id
                            } else {
                                nav.navigate("teacher/${item.teacher.id}")
                            }
                        },
                        onMenu = { menuFor = item.teacher.id },
                        menuExpanded = menuFor == item.teacher.id,
                        onDismissMenu = { menuFor = null },
                        onEdit = { menuFor = null; editing = item.teacher },
                        onDelete = { menuFor = null; deleting = item.teacher },
                        onShare = { menuFor = null; scope.launch { shareDoctors(listOf(item.teacher.id)) } },
                        selected = item.teacher.id in sel,
                        selectionMode = sel.isNotEmpty(),
                        onLongClick = { sel = sel + item.teacher.id }
                    )
                }
            }
        }
    }

    if (showAdd) {
        TeacherFormDialog(
            initial = null,
            onDismiss = { showAdd = false },
            onConfirm = { teacher ->
                scope.launch {
                    val existing = app.repository.findTeacherByName(teacher.name.trim())
                    val same = existing != null && DoctorDedupe.isSameDoctor(
                        app.repository.traitsOf(existing), app.repository.traitsOf(teacher)
                    )
                    if (same) {
                        dupDraft = teacher
                        dupExisting = existing
                        dupReason = DoctorDedupe.reason(
                            app.repository.traitsOf(existing!!), app.repository.traitsOf(teacher)
                        )
                        showAdd = false
                    } else {
                        app.repository.addTeacher(
                            name = teacher.name,
                            note = teacher.note,
                            clinic = teacher.clinic,
                            schedule = teacher.schedule,
                            department = teacher.department,
                            title = teacher.title
                        )
                        showAdd = false
                    }
                }
            }
        )
    }

    editing?.let { teacher ->
        TeacherFormDialog(
            initial = teacher,
            onDismiss = { editing = null },
            onConfirm = { updated ->
                scope.launch {
                    app.repository.updateTeacher(updated)
                    editing = null
                }
            }
        )
    }

    dupDraft?.let { draft ->
        val existing = dupExisting
        val traitsOfDraft = DoctorTraits(
            draft.department.trim(), draft.clinic.trim(), draft.schedule.trim()
        )
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { dupDraft = null; dupExisting = null },
            title = { Text("存在同名医生") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(dupReason, style = MaterialTheme.typography.bodyMedium)
                    Text("已有：" + (existing?.name ?: "") + " · " + DoctorDedupe.traitsOfDisplay(traitsOfDraft), style = MaterialTheme.typography.bodySmall)
                    Text("本次：" + draft.name + " · " + DoctorDedupe.traitsOfDisplay(traitsOfDraft), style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val id = existing?.id ?: 0L
                    dupDraft = null; dupExisting = null
                    if (id <= 0L) {
                        Toast.makeText(context, "未找到该医生信息", Toast.LENGTH_SHORT).show()
                    } else {
                        pendingTeacherId = id
                    }
                }) { Text("进入已有医生") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { dupDraft = null; dupExisting = null }) { Text("取消") }
                    TextButton(onClick = {
                        scope.launch {
                            val name = app.repository.uniqueDoctorName(
                                draft.name, draft.department, draft.clinic, draft.schedule, 0L
                            )
                            app.repository.addTeacher(
                                name = name, note = draft.note, clinic = draft.clinic,
                                schedule = draft.schedule, department = draft.department, title = draft.title
                            )
                            dupDraft = null; dupExisting = null
                        }
                    }) { Text("作为新医生(1)") }
                }
            }
        )
    }


    LaunchedEffect(pendingTeacherId) {
        val id = pendingTeacherId ?: return@LaunchedEffect
        try {
            delay(80)
            val teacher = app.repository.getTeacher(id)
            if (teacher == null || teacher.deletedAt != null) {
                Toast.makeText(context, "未找到该医生信息", Toast.LENGTH_SHORT).show()
            } else {
                nav.navigate("teacher/$id") { launchSingleTop = true }
            }
        } catch (t: Throwable) {
            Toast.makeText(context, "无法打开该医生", Toast.LENGTH_SHORT).show()
        } finally {
            pendingTeacherId = null
        }
    }


    deleting?.let { teacher ->
        ConfirmDialog(
            title = "删除医生",
            message = DELETE_TO_TRASH_MESSAGE,
            confirmLabel = "删除",
            destructive = true,
            onDismiss = { deleting = null },
            onConfirm = {
                scope.launch {
                    app.repository.deleteTeacher(teacher.id)
                    deleting = null
                }
            }
        )
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun TeacherCard(
    item: com.lingslip.app.data.TeacherWithCount,
    onClick: () -> Unit,
    onMenu: () -> Unit,
    menuExpanded: Boolean,
    onDismissMenu: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onShare: () -> Unit = {},
    selected: Boolean = false,
    selectionMode: Boolean = false,
    onLongClick: (() -> Unit)? = null
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .then(if (selected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp)) else Modifier)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            InitialAvatar(item.teacher.name, size = 46)
            Spacer(Modifier.size(12.dp))
            Column(Modifier.weight(1f)) {
                Text(item.teacher.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(2.dp))
                Text(
                    run {
                    val patients = if (item.patientCount == 0) "暂无患者" else "${item.patientCount} 位患者"
                    val dept = item.teacher.department.trim()
                    if (dept.isBlank()) patients else "$dept · $patients"
                },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Box {
                androidx.compose.animation.AnimatedContent(targetState = selectionMode) { mode ->
                    if (mode) {
                        Checkbox(checked = selected, onCheckedChange = { onClick() })
                    } else {
                        IconButton(onClick = onMenu) {
                            Icon(Icons.Outlined.MoreVert, contentDescription = "更多")
                        }
                    }
                }
                AppDropdownMenu(
                    expanded = menuExpanded,
                    onDismiss = onDismissMenu,
                    actions = listOf(
                        MenuAction("编辑", Icons.Outlined.Edit) { onDismissMenu(); onEdit() },
                        MenuAction("分享", Icons.Outlined.Share) { onDismissMenu(); onShare() },
                        MenuAction("删除", Icons.Outlined.Delete, destructive = true) { onDismissMenu(); onDelete() }
                    )
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun TeacherDetailScreen(app: LingSlipApp, nav: NavController, teacherId: Long) {
    val teacher by app.repository.observeTeacher(teacherId).collectAsStateWithLifecycle(null)
    val patients by app.repository.observePatients(teacherId).collectAsStateWithLifecycle(emptyList())
    var showAdd by remember { mutableStateOf(false) }
    var duplicateDraft by remember { mutableStateOf<NewPatientDraft?>(null) }
    var duplicateExisting by remember { mutableStateOf<PatientEntity?>(null) }
    var editDuplicate by remember { mutableStateOf<Pair<PatientEntity, NewPatientDraft>?>(null) }
    var editingPatient by remember { mutableStateOf<PatientEntity?>(null) }
    var deletingPatient by remember { mutableStateOf<PatientEntity?>(null) }
    var showEditTeacher by remember { mutableStateOf(false) }
    var showDeleteTeacher by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var searching by remember { mutableStateOf(false) }
    var searchResult by remember { mutableStateOf<TeacherSearchResult?>(null) }
    var searchOpen by remember { mutableStateOf(false) }
    val searchFocus = remember { androidx.compose.ui.focus.FocusRequester() }
    val keyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    androidx.compose.runtime.LaunchedEffect(searchOpen) {
        if (searchOpen) {
            runCatching { searchFocus.requestFocus() }
            keyboard?.show()
        }
    }
    var sel by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var menuPatient by remember { mutableStateOf<PatientEntity?>(null) }
    var moveFor by remember { mutableStateOf<PatientEntity?>(null) }
    var moveConflict by remember { mutableStateOf<Pair<PatientEntity, PatientEntity>?>(null) }
    var copyFor by remember { mutableStateOf<PatientEntity?>(null) }
    var pendingMove by remember { mutableStateOf<List<Long>>(emptyList()) }
    var pendingCopy by remember { mutableStateOf<List<Long>>(emptyList()) }
    var pendingBulkDelete by remember { mutableStateOf<List<Long>>(emptyList()) }
    var conflict by remember { mutableStateOf<Pair<PatientEntity, PatientEntity>?>(null) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val shareManager = remember { ShareManager(app) }
    val allDoctors by app.repository.observeTeachers().collectAsStateWithLifecycle(emptyList())

    suspend fun sharePatients(ids: List<Long>) {
        val recordIds = ids.flatMap { app.repository.recordIdsOfPatient(it) }
        if (recordIds.isEmpty()) return
        val file = shareManager.exportToCache(recordIds).getOrNull() ?: return
        context.startActivity(shareManager.shareIntent(shareManager.uriFor(file), "青苓笺分享"))
    }

    // 医生详情页的局部搜索：只查这位医生名下的患者与病历。
    LaunchedEffect(query, teacherId) {
        val q = query.trim()
        if (q.isEmpty()) {
            searchResult = null
            searching = false
            return@LaunchedEffect
        }
        searching = true
        delay(200)
        searchResult = withContext(Dispatchers.IO) {
            runCatching { app.repository.searchInTeacher(teacherId, q) }
                .getOrDefault(TeacherSearchResult(emptyList(), emptyList()))
        }
        searching = false
    }

    if (pendingBulkDelete.isNotEmpty()) {
        ConfirmDialog(
            title = "删除患者",
            message = "确定要删除选中的 ${pendingBulkDelete.size} 项吗？此操作将移入回收站。",
            confirmLabel = "删除",
            destructive = true,
            onDismiss = { pendingBulkDelete = emptyList() },
            onConfirm = {
                val ids = pendingBulkDelete
                pendingBulkDelete = emptyList()
                scope.launch {
                    ids.forEach { app.repository.deletePatient(it) }
                    sel = emptySet()
                }
            }
        )
    }

    Scaffold(
        topBar = {
            if (sel.isNotEmpty()) {
                SelectionTopBar(
                    count = sel.size,
                    total = patients.size,
                    onSelectAll = {
                        sel = if (sel.size >= patients.size) emptySet() else patients.map { it.patient.id }.toSet()
                    },
                    onMove = { pendingMove = sel.toList() },
                    onCopy = { pendingCopy = sel.toList() },
                    onShare = { scope.launch { sharePatients(sel.toList()) } },
                    onDelete = { pendingBulkDelete = sel.toList() },
                    onClose = { sel = emptySet() }
                )
            } else {
                Column {
                    TopAppBar(
                        title = {
                            Column {
                                Text(teacher?.name ?: "医生", fontWeight = FontWeight.SemiBold)
                                Text(
                                    "${patients.size} 位患者",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        },
                        navigationIcon = {
                            IconButton(onClick = { nav.popBackStack() }) {
                                Icon(androidx.compose.material.icons.Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回")
                            }
                        },
                        actions = {
                            IconButton(onClick = { searchOpen = !searchOpen; if (!searchOpen) query = "" }) {
                                Icon(
                                    if (searchOpen) Icons.Outlined.Close else Icons.Outlined.Search,
                                    contentDescription = if (searchOpen) "收起搜索" else "搜索本页"
                                )
                            }
                        }
                    )
                    androidx.compose.animation.AnimatedVisibility(visible = searchOpen) {
                        androidx.compose.material3.OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            placeholder = { Text("搜索患者姓名、病历标题或内容") },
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
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                                .focusRequester(searchFocus)
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            com.lingslip.app.ui.components.AddFab(
                onClick = { showAdd = true },
                contentDescription = "添加患者"
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val info = teacher
            val infoRows = if (info == null) emptyList() else listOf(
                "出诊地点" to info.clinic,
                "出诊时间" to info.schedule,
                "所属科室" to info.department,
                "职称职务" to info.title
            )
            if (info != null && (infoRows.any { it.second.isNotBlank() } || info.note.isNotBlank())) {
                item {
                    androidx.compose.animation.AnimatedVisibility(
        visible = !searchOpen,
        enter = androidx.compose.animation.expandVertically() + androidx.compose.animation.fadeIn(),
        exit = androidx.compose.animation.shrinkVertically() + androidx.compose.animation.fadeOut()
    ) {
        DetailInfoCard(
                    collapsed = searchOpen,
                                rows = listOf(
                                    "出诊地点" to info.clinic,
                                    "出诊时间" to info.schedule,
                                    "出诊科室" to info.department,
                                    "职称职务" to info.title
                                ),
                                note = info.note,
                                noteMaxLines = null
                            )
    }
                }
            }
            if (query.isNotBlank()) {
                val sr = searchResult
                if (searching && sr == null) {
                    item {
                        Text(
                            "搜索中…",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else if (sr == null || (sr.patients.isEmpty() && sr.records.isEmpty())) {
                    item {
                        EmptyState(
                            icon = Icons.Outlined.Search,
                            title = "没有匹配结果",
                            hint = "换个关键词试试：患者姓名、病历标题或正文内容。"
                        )
                    }
                } else {
                    if (sr.patients.isNotEmpty()) {
                        item {
                            Text(
                                "患者 · ${sr.patients.size}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        items(sr.patients, key = { "p-${it.id}" }) { patient ->
                            Card(
                                modifier = Modifier.fillMaxWidth().clickable { nav.navigate("patient/${patient.id}") },
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                            ) {
                                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    InitialAvatar(patient.name, size = 42)
                                    Spacer(Modifier.size(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(patient.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                                        val meta = listOf(patient.gender, patient.age, patient.department).filter { it.isNotBlank() }
                                        if (meta.isNotEmpty()) {
                                            Text(
                                                meta.joinToString(" · "),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Icon(Icons.Outlined.Person, contentDescription = null, tint = MaterialTheme.colorScheme.outline)
                                }
                            }
                        }
                    }
                    if (sr.records.isNotEmpty()) {
                        item {
                            Text(
                                "病历 · ${sr.records.size}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        items(sr.records, key = { "r-${it.record.id}" }) { detail ->
                            Card(
                                modifier = Modifier.fillMaxWidth().clickable { nav.navigate("record/${detail.record.id}") },
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                            ) {
                                Column(Modifier.padding(14.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            detail.record.title.ifBlank { "未命名病历" },
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            formatDate(detail.record.visitTime),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        "${detail.patientName} · ${plainPreview(detail.record.content, 60)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            } else if (patients.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Outlined.Person,
                        title = "还没有患者",
                        hint = "",
                        actionLabel = "添加患者",
                        onAction = { showAdd = true }
                    )
                }
            } else {
                items(patients, key = { it.patient.id }) { item ->
                    val selected = item.patient.id in sel
                    Card(
                        modifier = Modifier.fillMaxWidth()
                            .then(
                                if (selected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp))
                                else Modifier
                            )
                            .combinedClickable(
                                onClick = {
                                    if (sel.isNotEmpty()) {
                                        sel = if (selected) sel - item.patient.id else sel + item.patient.id
                                    } else {
                                        nav.navigate("patient/${item.patient.id}")
                                    }
                                },
                                onLongClick = { sel = sel + item.patient.id }
                            ),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                    ) {
                        Row(Modifier.padding(start = 14.dp, top = 14.dp, bottom = 14.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            InitialAvatar(item.patient.name, size = 42)
                            Spacer(Modifier.size(12.dp))
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(item.patient.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                                    val meta = listOf(item.patient.gender, item.patient.age, item.patient.department).filter { it.isNotBlank() }
                                    if (meta.isNotEmpty()) {
                                        Spacer(Modifier.size(8.dp))
                                        Text(
                                            meta.joinToString(" · "),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    buildString {
                                        append("${item.recordCount} 次就诊")
                                        item.lastVisit?.let { append(" · 最近 ${formatDate(it)}") }
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (sel.isNotEmpty()) {
                                Checkbox(
                                    checked = item.patient.id in sel,
                                    onCheckedChange = {
                                        sel = if (item.patient.id in sel)
                                            sel - item.patient.id else sel + item.patient.id
                                    }
                                )
                            } else Box {
                                IconButton(onClick = { menuPatient = item.patient }) {
                                    Icon(Icons.Outlined.MoreVert, contentDescription = "更多")
                                }
                                AppDropdownMenu(
                            expanded = menuPatient?.id == item.patient.id,
                            onDismiss = { menuPatient = null },
                            actions = listOf(
                                MenuAction("编辑", Icons.Outlined.Edit) { menuPatient = null; editingPatient = item.patient },
                                MenuAction("移动", Icons.Outlined.DriveFileMove) { menuPatient = null; moveFor = item.patient },
                                MenuAction("复制到", Icons.Outlined.ContentCopy) { menuPatient = null; copyFor = item.patient },
                                MenuAction("分享", Icons.Outlined.Share) {
                                    menuPatient = null
                                    scope.launch { sharePatients(listOf(item.patient.id)) }
                                },
                                MenuAction("删除", Icons.Outlined.Delete, destructive = true) {
                                    menuPatient = null; deletingPatient = item.patient
                                }
                            )
                        )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        PatientDialog(
            title = "添加患者",
            initial = null,
            onDismiss = { showAdd = false },
            onConfirm = { name, gender, age, note, department, wardBed ->
                scope.launch {
                    val existing = app.repository.findPatientByName(teacherId, name)
                    val incoming = PatientTraits(gender, age, department, wardBed)
                    if (existing != null && PatientDedupe.isSamePerson(app.repository.traitsOf(existing), incoming)) {
                        duplicateDraft = NewPatientDraft(name, gender, age, note, department, wardBed)
                        duplicateExisting = existing
                    } else {
                        app.repository.addPatient(teacherId, name, gender, age, note, department, wardBed)
                        showAdd = false
                    }
                }
            }
        )
    }

    editingPatient?.let { patient ->
        PatientDialog(
            title = "编辑患者",
            initial = patient,
            onDismiss = { editingPatient = null },
            onConfirm = { name, gender, age, note, department, wardBed ->
                scope.launch {
                    val draft = NewPatientDraft(name, gender, age, note, department, wardBed)
                    val existing = app.repository.findPatientByName(teacherId, name)
                    val incoming = PatientTraits(gender, age, department, wardBed)
                    if (existing != null && existing.id != patient.id &&
                        PatientDedupe.isSamePerson(app.repository.traitsOf(existing), incoming)
                    ) {
                        editDuplicate = patient to draft
                    } else {
                        app.repository.updatePatient(patient.copy(name = name, gender = gender, age = age, note = note, department = department, wardBed = wardBed))
                        editingPatient = null
                    }
                }
            }
        )
    }

    duplicateDraft?.let { draft ->
        val existing = duplicateExisting
        AlertDialog(
            onDismissRequest = { duplicateDraft = null },
            title = { Text("存在同名患者") },
            text = {
                Column {
                    Text(
                        "触发原因：" + PatientDedupe.reason(
                            if (existing != null) app.repository.traitsOf(existing) else PatientTraits(),
                            PatientTraits(draft.gender, draft.age, draft.department, draft.wardBed)
                        ),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(8.dp))
                    if (existing != null) {
                        Text("已有：${existing.name} ${app.repository.traitsOf(existing).summary()}")
                    }
                    Text("新建：${draft.name} ${PatientTraits(draft.gender, draft.age, draft.department, draft.wardBed).summary()}")
                    Spacer(Modifier.height(6.dp))
                    Text("请选择进入已有患者，或作为新患者建档（自动加序号）。", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Row {
                    TextButton(onClick = {
                        val id = existing?.id
                        duplicateDraft = null
                        showAdd = false
                        if (id != null) nav.navigate("patient/$id")
                    }) { Text("进入已有患者") }
                    TextButton(onClick = {
                        scope.launch {
                            app.repository.addPatient(
                                teacherId, draft.name, draft.gender, draft.age, draft.note,
                                draft.department, draft.wardBed, dedupeSuffix = true
                            )
                            duplicateDraft = null
                            showAdd = false
                        }
                    }) { Text("作为新患者建档") }
                }
            },
            dismissButton = { TextButton(onClick = { duplicateDraft = null }) { Text("取消") } }
        )
    }

    editDuplicate?.let { (patient, draft) ->
        AlertDialog(
            onDismissRequest = { editDuplicate = null },
            title = { Text("同名患者") },
            text = { Text("已有另一位同名且特征相同的患者，保存后将自动加序号以区分。") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        val renamed = app.repository.uniquePatientName(teacherId, draft.name, draft.gender, draft.age)
                        app.repository.updatePatient(
                            patient.copy(
                                name = renamed, gender = draft.gender, age = draft.age, note = draft.note,
                                department = draft.department, wardBed = draft.wardBed
                            )
                        )
                        editDuplicate = null
                        editingPatient = null
                    }
                }) { Text("改名保存") }
            },
            dismissButton = { TextButton(onClick = { editDuplicate = null }) { Text("取消") } }
        )
    }

    deletingPatient?.let { patient ->
        ConfirmDialog(
            title = "删除患者",
            message = DELETE_TO_TRASH_MESSAGE,
            confirmLabel = "删除",
            destructive = true,
            onDismiss = { deletingPatient = null },
            onConfirm = {
                scope.launch {
                    app.repository.deletePatient(patient.id)
                    deletingPatient = null
                }
            }
        )
    }

    if (showEditTeacher && teacher != null) {
        TeacherFormDialog(
            initial = teacher,
            onDismiss = { showEditTeacher = false },
            onConfirm = { updated ->
                scope.launch {
                    app.repository.updateTeacher(updated)
                    showEditTeacher = false
                }
            }
        )
    }

    if (pendingMove.isNotEmpty()) {
        DoctorTargetSheet(
            doctors = allDoctors.filter { it.teacher.id != teacherId },
            onDismiss = { pendingMove = emptyList() },
            onPick = { target ->
                val ids = pendingMove
                pendingMove = emptyList()
                scope.launch {
                    ids.forEach { app.repository.movePatient(it, target) }
                    sel = emptySet()
                }
            }
        )
    }

    if (pendingCopy.isNotEmpty()) {
        DoctorTargetSheet(
            doctors = allDoctors.filter { it.teacher.id != teacherId },
            onDismiss = { pendingCopy = emptyList() },
            onPick = { target ->
                val ids = pendingCopy
                pendingCopy = emptyList()
                scope.launch {
                    ids.forEach { app.repository.copyPatient(it, target) }
                    sel = emptySet()
                }
            }
        )
    }

    moveFor?.let { patient ->
        DoctorTargetSheet(
            doctors = allDoctors.filter { it.teacher.id != patient.teacherId },
            onDismiss = { moveFor = null },
            onPick = { target ->
                moveFor = null
                scope.launch {
                    val existing = app.repository.findPatientByName(target, patient.name)
                    if (existing != null && existing.id != patient.id &&
                        existing.gender == patient.gender && existing.age == patient.age
                    ) {
                        moveConflict = patient to existing
                    } else {
                        app.repository.movePatient(patient.id, target)
                    }
                }
            }
        )
    }

    copyFor?.let { patient ->
        DoctorTargetSheet(
            doctors = allDoctors.filter { it.teacher.id != patient.teacherId },
            onDismiss = { copyFor = null },
            onPick = { target ->
                copyFor = null
                scope.launch {
                    val existing = app.repository.findPatientByName(target, patient.name)
                    app.repository.copyPatient(patient.id, target)
                    if (existing != null) {
                        Toast.makeText(
                            context,
                            "\u76ee\u6807\u533b\u751f\u4e0b\u5df2\u6709\u540c\u540d\u60a3\u8005\uff0c\u5df2\u81ea\u52a8\u91cd\u547d\u540d\u4e3a\uff081\uff09",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
        )
    }

    moveConflict?.let { (moving, existing) ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { moveConflict = null },
            title = { Text("\u540c\u540d\u60a3\u8005") },
            text = {
                Text(
                    "\u76ee\u6807\u533b\u751f\u4e0b\u5df2\u6709\u540c\u540d\u540c\u7279\u5f81\u60a3\u8005\u3002\n\n" +
                        "${moving.name} ${moving.gender} ${moving.age} \u5c81\n" +
                        "${existing.name} ${existing.gender} ${existing.age} \u5c81\n\n" +
                        "A \u5408\u5e76\u5230\u73b0\u6709\u60a3\u8005\uff1a\u75c5\u5386\u5f52\u5165\u5df2\u6709\u60a3\u8005\uff1b\n" +
                        "B \u4f5c\u4e3a\u65b0\u60a3\u8005\uff081\uff09\u79fb\u5165\uff1b\n" +
                        "C \u53d6\u6d88"
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    moveConflict = null
                    scope.launch { app.repository.mergePatient(moving.id, existing.id) }
                }) { Text("A \u5408\u5e76") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        moveConflict = null
                        scope.launch {
                            app.repository.movePatient(moving.id, app.repository.patients.byId(existing.id)?.teacherId ?: 0L)
                        }
                    }) { Text("B \u65b0\u60a3\u8005") }
                    TextButton(onClick = { moveConflict = null }) { Text("C \u53d6\u6d88") }
                }
            }
        )
    }

    if (showDeleteTeacher) {
        ConfirmDialog(
            title = "删除医生",
            message = DELETE_TO_TRASH_MESSAGE,
            confirmLabel = "删除",
            destructive = true,
            onDismiss = { showDeleteTeacher = false },
            onConfirm = {
                scope.launch {
                    app.repository.deleteTeacher(teacherId)
                    showDeleteTeacher = false
                    nav.popBackStack()
                }
            }
        )
    }
}

/** 新建患者表单的暂存快照，用于同名拦截弹窗展示与后续建档。 */
private data class NewPatientDraft(
    val name: String,
    val gender: String,
    val age: String,
    val note: String,
    val department: String,
    val wardBed: String
)
