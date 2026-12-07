package com.lingslip.app.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.lingslip.app.LingSlipApp
import com.lingslip.app.data.AppSettings
import com.lingslip.app.data.ToolOrder
import com.lingslip.app.data.TemplateEntity
import com.lingslip.app.data.VisitTimes
import com.lingslip.app.editor.AcupointSheet
import com.lingslip.app.editor.Block
import com.lingslip.app.editor.BlockEditor
import com.lingslip.app.editor.BlockRenderer
import com.lingslip.app.editor.BlockType
import com.lingslip.app.editor.Blocks
import com.lingslip.app.editor.EditorController
import com.lingslip.app.editor.Drafts
import com.lingslip.app.editor.HerbPrescriptionSheet
import com.lingslip.app.editor.WesternItem
import com.lingslip.app.editor.WesternPrescriptionSheet
import com.lingslip.app.editor.MarkdownCodec
import com.lingslip.app.editor.PrescriptionItem
import com.lingslip.app.editor.cameraOutputUri
import com.lingslip.app.editor.toggleStyle
import com.lingslip.app.ui.ConfirmDialog
import com.lingslip.app.ui.DELETE_TO_TRASH_MESSAGE
import com.lingslip.app.ui.components.PatientTargetSheet
import com.lingslip.app.data.ShareManager
import androidx.compose.material.icons.outlined.Article
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.DriveFileMove
import androidx.compose.material.icons.outlined.ContentCopy
import com.lingslip.app.ui.components.MenuAction
import com.lingslip.app.ui.components.AppDropdownMenu
import com.lingslip.app.ui.InfoCard
import com.lingslip.app.ui.MetaRow
import com.lingslip.app.ui.TagChips
import com.lingslip.app.ui.TagPickerDialog
import com.lingslip.app.ui.formatDateTime
import com.lingslip.app.ui.todayMillis
import com.lingslip.app.ui.theme.EditorFontScope
import com.lingslip.app.ui.components.EditorToolbar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Calendar
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordDetailScreen(app: LingSlipApp, nav: NavController, recordId: Long) {
    val detail by app.repository.observeRecordDetail(recordId).collectAsStateWithLifecycle(null)
    val tags by app.repository.observeTagsForRecord(recordId).collectAsStateWithLifecycle(emptyList())
    val scope = rememberCoroutineScope()
    var showDelete by remember { mutableStateOf(false) }
    var showMove by remember { mutableStateOf(false) }
    var showCopy by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    val shareManager = remember { ShareManager(app) }
    val context = androidx.compose.ui.platform.LocalContext.current

    val record = detail?.record
    val blocks = remember(record?.content) { record?.content?.let { MarkdownCodec.parse(it) } ?: emptyList() }

    fun shareNow() {
        scope.launch {
            val result = withContext(Dispatchers.IO) { shareManager.exportToCache(listOf(recordId)) }
            result.onSuccess { file ->
                runCatching {
                    val uri = shareManager.uriFor(file)
                    shareManager.shareIntent(uri, record?.title?.ifBlank { "病历分享" } ?: "病历分享")
                }.onSuccess { intent -> runCatching { context.startActivity(intent) } }
                    .onFailure { Toast.makeText(app, "分享功能开发中", Toast.LENGTH_SHORT).show() }
            }.onFailure { Toast.makeText(app, "分享功能开发中", Toast.LENGTH_SHORT).show() }
        }

    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(record?.title?.ifBlank { "病历详情" } ?: "病历详情", fontWeight = FontWeight.SemiBold, maxLines = 1)
                        Text(
                            record?.let { VisitTimes.format(it.visitTime) } ?: "",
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
                    IconButton(onClick = { if (record != null) nav.navigate("record_edit/${record.id}/${record.patientId}") }) {
                        Icon(Icons.Outlined.Edit, contentDescription = "编辑")
                    }
                    Box {
                        IconButton(onClick = { menuOpen = true }) { Icon(Icons.Outlined.MoreVert, contentDescription = "更多") }
                        AppDropdownMenu(
                            expanded = menuOpen,
                            onDismiss = { menuOpen = false },
                            actions = listOf(
                                MenuAction("移动", Icons.Outlined.DriveFileMove) { menuOpen = false; showMove = true },
                                MenuAction("复制到", Icons.Outlined.ContentCopy) { menuOpen = false; showCopy = true },
                                MenuAction("分享", Icons.Outlined.Share) { menuOpen = false; shareNow() },
                                MenuAction("删除", Icons.Outlined.Delete, destructive = true) { menuOpen = false; showDelete = true }
                            )
                        )
                    }
                }
            )
        }
    ) { padding ->
        if (record == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp)
            ) {
                Spacer(Modifier.height(8.dp))
                InfoCard {
                    MetaRow("医生", detail?.teacherName.orEmpty())
                    MetaRow("患者", detail?.patientName.orEmpty())
                    MetaRow("就诊时间", VisitTimes.format(record.visitTime))
                    MetaRow("更新时间", formatDateTime(record.updatedAt))
                }
                if (tags.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    TagChips(tags.map { it.name }, Modifier.padding(horizontal = 4.dp))
                }
                HorizontalDivider(Modifier.padding(vertical = 14.dp), color = MaterialTheme.colorScheme.outlineVariant)
                EditorFontScope(app) { BlockRenderer(blocks, app) }
                Spacer(Modifier.height(40.dp))
            }
        }
    }

    if (showDelete) {
        ConfirmDialog(
            title = "删除病历",
            message = DELETE_TO_TRASH_MESSAGE,
            confirmLabel = "删除",
            destructive = true,
            onDismiss = { showDelete = false },
            onConfirm = {
                scope.launch {
                    app.repository.deleteRecord(recordId)
                    showDelete = false
                    nav.popBackStack()
                }
            }
        )
    }


    if (showMove) {
        PatientTargetSheet(
            app = app,
            onDismiss = { showMove = false },
            onPick = { patientId ->
                showMove = false
                scope.launch {
                    val patient = withContext(Dispatchers.IO) { app.repository.patients.byId(patientId) }
                    if (patient != null) {
                        app.repository.moveRecord(recordId, patientId, patient.teacherId)
                        Toast.makeText(app, "已移动到「${patient.name}」", Toast.LENGTH_SHORT).show()
                        nav.popBackStack()
                    }
                }
            }
        )
    }
    if (showCopy) {
        PatientTargetSheet(
            app = app,
            onDismiss = { showCopy = false },
            onPick = { patientId ->
                showCopy = false
                scope.launch {
                    val patient = withContext(Dispatchers.IO) { app.repository.patients.byId(patientId) }
                    if (patient != null) {
                        app.repository.copyRecord(recordId, patientId, patient.teacherId)
                        Toast.makeText(app, "已复制到「${patient.name}」", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordEditScreen(app: LingSlipApp, nav: NavController, recordId: Long, patientId: Long) {
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val controller = remember { EditorController() }
    val templates by app.repository.observeTemplates().collectAsStateWithLifecycle(emptyList())
    val settings by app.settings.settings.collectAsStateWithLifecycle(AppSettings())

    var loaded by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var visitTime by remember { mutableLongStateOf(todayMillis()) }
    var blocks by remember { mutableStateOf(listOf<Block>()) }
    var tagNames by remember { mutableStateOf(listOf<String>()) }
    var tagInput by remember { mutableStateOf("") }
    var teacherId by remember { mutableLongStateOf(0L) }
    var patientName by remember { mutableStateOf("") }
    var dirty by remember { mutableStateOf(false) }
    var showDiscard by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var showHerb by remember { mutableStateOf(false) }
    var showAcupoint by remember { mutableStateOf(false) }
    var showWestern by remember { mutableStateOf(false) }
    var showPatent by remember { mutableStateOf(false) }
    // 未插入的处方草稿：按「病历 + 类型」恢复；未保存的新病历在当前会话内保留
    var herbDraft by remember { mutableStateOf(listOf<PrescriptionItem>()) }
    var acupointDraft by remember { mutableStateOf(listOf<String>()) }
    var westernDraft by remember { mutableStateOf(listOf<WesternItem>()) }
    var patentDraft by remember { mutableStateOf(listOf<WesternItem>()) }
    var showTemplates by remember { mutableStateOf(false) }
    var showTagDialog by remember { mutableStateOf(false) }

    LaunchedEffect(recordId, patientId) {
        val patient = app.repository.getPatient(patientId)
        teacherId = patient?.teacherId ?: 0L
        patientName = patient?.name.orEmpty()
        if (recordId != 0L) {
            val record = app.repository.getRecord(recordId)
            if (record != null) {
                title = record.title
                visitTime = record.visitTime
                blocks = MarkdownCodec.parse(record.content)
                tagNames = app.repository.recordTags(record.id).map { it.name }
            }
        } else {
            blocks = listOf(Blocks.paragraph())
        }
        if (recordId != 0L) {
            herbDraft = Drafts.decodeHerbs(app.repository.getDraft(recordId, Drafts.HERB))
            acupointDraft = Drafts.decodePoints(app.repository.getDraft(recordId, Drafts.ACUPOINT))
            westernDraft = Drafts.decodeWestern(app.repository.getDraft(recordId, Drafts.WESTERN))
            patentDraft = Drafts.decodeWestern(app.repository.getDraft(recordId, Drafts.PATENT))
        }
        loaded = true
    }

    fun storeDraft(kind: String, payload: String) {
        if (recordId == 0L) return
        scope.launch { app.repository.saveDraft(recordId, kind, payload) }
    }

    fun insertAfterActive(block: Block) {
        val activeId = controller.activeBlockId
        val list = blocks.toMutableList()
        val index = list.indexOfFirst { it.id == activeId }
        if (index >= 0) list.add(index + 1, block) else list.add(block)
        blocks = list
        dirty = true
        if (block.isText) controller.requestFocus(block.id)
    }

    var saving by remember { mutableStateOf(false) }

    fun save() {
        if (saving) return
        if (teacherId == 0L) {
            scope.launch { snackbar.showSnackbar("缺少医生信息，无法保存") }
            return
        }
        if (blocks.none { it.type != BlockType.DIVIDER && (it.text.isNotBlank() || it.rows.isNotEmpty() || it.media.isNotBlank()) }) {
            scope.launch { snackbar.showSnackbar("病历内容为空，请先记录一些内容") }
            return
        }
        saving = true
        scope.launch {
          try {
            val content = MarkdownCodec.serialize(blocks)
            app.repository.saveRecord(
                id = if (recordId == 0L) null else recordId,
                teacherId = teacherId,
                patientId = patientId,
                visitTime = visitTime,
                title = title.ifBlank { "就诊记录 " + VisitTimes.format(visitTime, settings.timeFormat).substringBefore(' ') },
                content = content,
                tagNames = tagNames,
                storageTreeUri = settings.storageTreeUri
            )
            dirty = false
            snackbar.showSnackbar("已保存")
            nav.popBackStack()
          } catch (t: Throwable) {
            snackbar.showSnackbar("保存失败：" + (t.message ?: "未知错误"))
          } finally {
            saving = false
          }
        }
    }

    fun applyStyle(bold: Boolean? = null, italic: Boolean? = null, underline: Boolean? = null, strike: Boolean? = null) {
        val id = controller.activeBlockId
        val index = blocks.indexOfFirst { it.id == id }
        if (index < 0) {
            scope.launch { snackbar.showSnackbar("请先在正文中选中文字") }
            return
        }
        val block = blocks[index]
        if (!block.isText) return
        val selection = controller.selection
        if (selection.collapsed) {
            scope.launch { snackbar.showSnackbar("请先选中要设置样式的文字") }
            return
        }
        val spans = toggleStyle(block.text, block.spans, selection.min, selection.max, bold, italic, underline = underline, strike = strike)
        blocks = blocks.toMutableList().also { it[index] = block.copy(spans = spans) }
        dirty = true
    }

    val mediaPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val name = app.files.importAttachment(uri)
                if (name != null) {
                    val video = name.substringAfterLast('.', "").lowercase() in setOf("mp4", "mov", "m4v", "webm", "3gp", "mkv")
                    insertAfterActive(if (video) Blocks.video(name) else Blocks.image(name))
                } else {
                    snackbar.showSnackbar("导入附件失败")
                }
            }
        }
    }
    var captureFile by remember { mutableStateOf<File?>(null) }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        val file = captureFile
        if (success && file != null && file.length() > 0) {
            insertAfterActive(Blocks.image(file.name))
        } else {
            file?.delete()
        }
        captureFile = null
    }

    BackHandler(enabled = true) {
        if (dirty) showDiscard = true else nav.popBackStack()
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(if (recordId == 0L) "新建病历" else "编辑病历", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = { if (dirty) showDiscard = true else nav.popBackStack() }) {
                        Icon(Icons.Outlined.Close, contentDescription = "关闭")
                    }
                },
                actions = {
                    TextButton(onClick = { save() }) { Text("保存", fontWeight = FontWeight.SemiBold) }
                    Box {
                        IconButton(onClick = { menuOpen = true }) { Icon(Icons.Outlined.MoreVert, contentDescription = "更多") }
                        AppDropdownMenu(
                            expanded = menuOpen,
                            onDismiss = { menuOpen = false },
                            actions = listOf(
                                MenuAction("从模板插入", Icons.Outlined.Article) { menuOpen = false; showTemplates = true },
                                MenuAction("删除病历", Icons.Outlined.Delete, destructive = true) { menuOpen = false; showDelete = true }
                            )
                        )
                        }
                    }
            )
        },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.surfaceContainer, tonalElevation = 3.dp) {
                EditorToolbar(
                    modifier = Modifier.navigationBarsPadding().imePadding(),
                    order = ToolOrder.enabled(settings.toolOrder, settings.disabledTools),
                    onReorder = { order -> scope.launch { app.settings.setToolOrder(order) } },
                    onParagraph = { insertAfterActive(Blocks.paragraph()) },
                    onHeading = { level -> insertAfterActive(Blocks.heading(level)) },
                    onBullet = { insertAfterActive(Block(type = BlockType.BULLET)) },
    onOrdered = { insertAfterActive(Block(type = BlockType.NUMBER)) },
                    onQuote = { insertAfterActive(Block(type = BlockType.QUOTE)) },
                    onDivider = { insertAfterActive(Block(type = BlockType.DIVIDER)) },
                    onTable = { insertAfterActive(Blocks.table(columns = 4, rows = 3)) },
                    onBold = { applyStyle(bold = true) },
                    onUnderline = { applyStyle(underline = true) },
                    onStrike = { applyStyle(strike = true) },
                    onTodo = { insertAfterActive(Blocks.todo()) },
                    onItalic = { applyStyle(italic = true) },
                    onImage = {
                        mediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    onVideo = {
                        mediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                    },
                    onCamera = {
                        val dir = app.files.attachmentsDir
                        val file = File(dir, "att_cam_${System.currentTimeMillis()}.jpg")
                        captureFile = file
                        runCatching { cameraLauncher.launch(cameraOutputUri(context, file)) }
                            .onFailure {
                                captureFile = null
                                Toast.makeText(context, "未找到可用的相机应用", Toast.LENGTH_SHORT).show()
                            }
                    },
                    onHerb = { showHerb = true },
                    onAcupoint = { showAcupoint = true },
                    onWestern = { showWestern = true },
                    onPatent = { showPatent = true }
                )
            }
        }
    ) { padding ->
        if (!loaded) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else {
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp)
            ) {
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; dirty = true },
                    label = { Text("标题（可选）") },
                    placeholder = { Text("放空则自动保存为就诊日期") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
                    Text(
                        "就诊时间 " + VisitTimes.format(visitTime, settings.timeFormat),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = {
                        pickDateTime(
                            context = context,
                            initial = visitTime,
                            dateOnly = VisitTimes.isDateOnly(settings.timeFormat)
                        ) {
                            visitTime = VisitTimes.normalize(it, settings.timeFormat); dirty = true
                        }
                    }) { Text("修改") }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("标签", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(8.dp))
                    Row(
                        Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        tagNames.forEach { tag ->
                            AssistChip(
                                onClick = { tagNames = tagNames - tag; dirty = true },
                                label = { Text("#$tag") }
                            )
                        }
                    }
                    TextButton(onClick = { showTagDialog = true }) { Text("+ 标签") }
                }
                HorizontalDivider(Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        patientName.ifBlank { "患者" },
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        "${blocks.count { it.isText }} 段 · ${VisitTimes.format(visitTime, settings.timeFormat)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
                EditorFontScope(app) {
                    BlockEditor(
                        blocks = blocks,
                        onChange = { blocks = it; dirty = true },
                        app = app,
                        controller = controller
                    )
                }
            }
        }
    }

    if (showHerb) {
        HerbPrescriptionSheet(
            app = app,
            initial = herbDraft,
            onDismiss = { showHerb = false },
            onDraftChange = { items ->
                herbDraft = items
                storeDraft(Drafts.HERB, Drafts.encodeHerbs(items))
            },
            onInsert = { items: List<PrescriptionItem> ->
                showHerb = false
                insertAfterActive(Blocks.herbTable(items))
                herbDraft = emptyList()
                if (recordId != 0L) scope.launch { app.repository.clearDraft(recordId, Drafts.HERB) }
            }
        )
    }

    if (showAcupoint) {
        AcupointSheet(
            app = app,
            initial = acupointDraft,
            onDismiss = { showAcupoint = false },
            onDraftChange = { points ->
                acupointDraft = points
                storeDraft(Drafts.ACUPOINT, Drafts.encodePoints(points))
            },
            onInsert = { points ->
                showAcupoint = false
                insertAfterActive(Blocks.paragraph(Blocks.acupointText(points)))
                acupointDraft = emptyList()
                if (recordId != 0L) scope.launch { app.repository.clearDraft(recordId, Drafts.ACUPOINT) }
            }
        )
    }

    if (showWestern) {
        WesternPrescriptionSheet(
            app = app,
            initial = westernDraft,
            onDismiss = { showWestern = false },
            onDraftChange = { items ->
                westernDraft = items
                storeDraft(Drafts.WESTERN, Drafts.encodeWestern(items))
            },
            onInsert = { items: List<WesternItem> ->
                showWestern = false
                insertAfterActive(Blocks.westernTable(items))
                westernDraft = emptyList()
                if (recordId != 0L) scope.launch { app.repository.clearDraft(recordId, Drafts.WESTERN) }
            }
        )
    }

    if (showPatent) {
        WesternPrescriptionSheet(
            app = app,
            initial = patentDraft,
            patent = true,
            onDismiss = { showPatent = false },
            onDraftChange = { items ->
                patentDraft = items
                storeDraft(Drafts.PATENT, Drafts.encodeWestern(items))
            },
            onInsert = { items: List<WesternItem> ->
                showPatent = false
                insertAfterActive(Blocks.westernTable(items))
                patentDraft = emptyList()
                if (recordId != 0L) scope.launch { app.repository.clearDraft(recordId, Drafts.PATENT) }
            }
        )
    }

    if (showTemplates) {
        TemplatePickerSheet(
            templates = templates,
            onDismiss = { showTemplates = false },
            onPick = { template ->
                showTemplates = false
                val parsed = MarkdownCodec.parse(template.content)
                val list = blocks.toMutableList()
                val activeIndex = list.indexOfFirst { it.id == controller.activeBlockId }
                val insertAt = if (activeIndex >= 0) activeIndex + 1 else list.size
                list.addAll(insertAt, parsed)
                blocks = list
                dirty = true
            }
        )
    }

    if (showTagDialog) {
        val allTags by app.repository.observeTagLibrary().collectAsStateWithLifecycle(emptyList())
        TagPickerDialog(
            all = allTags.map { it.tag.name },
            selected = tagNames,
            onDismiss = { showTagDialog = false },
            onConfirm = { picked ->
                val names = picked.distinct()
                tagNames = names
                dirty = true
                showTagDialog = false
                // 新标签立即写入全局标签库，未保存病历也能在其他病历中复用。
                scope.launch { names.forEach { app.repository.addTag(it) } }
            }
        )
    }

    if (showDiscard) {
        ConfirmDialog(
            title = "放弃修改？",
            message = "当前病历有未保存的修改，离开后将丢失。",
            confirmLabel = "放弃修改",
            destructive = true,
            onDismiss = { showDiscard = false },
            onConfirm = {
                showDiscard = false
                nav.popBackStack()
            }
        )
    }

    if (showDelete) {
        ConfirmDialog(
            title = "删除病历",
            message = "该病历将被永久删除。",
            confirmLabel = "删除",
            destructive = true,
            onDismiss = { showDelete = false },
            onConfirm = {
                scope.launch {
                    app.repository.deleteRecord(recordId)
                    showDelete = false
                    dirty = false
                    nav.popBackStack()
                }
            }
        )
    }
}

private fun parseToolOrder(raw: String): List<String> = ToolOrder.parse(raw)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TemplatePickerSheet(
    templates: List<TemplateEntity>,
    onDismiss: () -> Unit,
    onPick: (TemplateEntity) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 24.dp)) {
            Text("从模板插入", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Text(
                "模板正文会插入到当前光标所在段落之后",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            if (templates.isEmpty()) {
                Text(
                    "还没有模板，请先在「模板」页新建模板。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 20.dp)
                )
            } else {
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
                    items(templates, key = { it.id }) { template ->
                        Card(
                            onClick = { onPick(template) },
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                        ) {
                            Column(Modifier.padding(12.dp)) {
                                Text(template.name, style = MaterialTheme.typography.titleSmall)
                                if (template.description.isNotBlank()) {
                                    Text(
                                        template.description,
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
            }
        }
    }
}

private fun pickDateTime(
    context: Context,
    initial: Long,
    dateOnly: Boolean = false,
    onPicked: (Long) -> Unit
) {
    val calendar = Calendar.getInstance().apply { timeInMillis = initial }
    DatePickerDialog(
        context,
        { _, year, month, day ->
            calendar.set(Calendar.YEAR, year)
            calendar.set(Calendar.MONTH, month)
            calendar.set(Calendar.DAY_OF_MONTH, day)
            if (dateOnly) {
                calendar.set(Calendar.HOUR_OF_DAY, 0)
                calendar.set(Calendar.MINUTE, 0)
                calendar.set(Calendar.SECOND, 0)
                onPicked(calendar.timeInMillis)
            } else {
                TimePickerDialog(
                    context,
                    { _, hour, minute ->
                        calendar.set(Calendar.HOUR_OF_DAY, hour)
                        calendar.set(Calendar.MINUTE, minute)
                        onPicked(calendar.timeInMillis)
                    },
                    calendar.get(Calendar.HOUR_OF_DAY),
                    calendar.get(Calendar.MINUTE),
                    true
                ).show()
            }
        },
        calendar.get(Calendar.YEAR),
        calendar.get(Calendar.MONTH),
        calendar.get(Calendar.DAY_OF_MONTH)
    ).show()
}
