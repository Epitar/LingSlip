package com.lingslip.app.ui.screens

import android.widget.Toast

import com.lingslip.app.ui.components.AddFab
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Article
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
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
import com.lingslip.app.editor.Block
import com.lingslip.app.editor.BlockEditor
import com.lingslip.app.editor.BlockType
import com.lingslip.app.editor.Blocks
import com.lingslip.app.editor.EditorController
import com.lingslip.app.editor.MarkdownCodec
import com.lingslip.app.editor.toggleStyle
import com.lingslip.app.ui.ConfirmDialog
import com.lingslip.app.ui.EmptyState
import com.lingslip.app.ui.MainNavigationBar
import com.lingslip.app.ui.components.EditorToolbar
import com.lingslip.app.ui.formatDateTime
import kotlinx.coroutines.launch
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TemplateListScreen(app: LingSlipApp, nav: NavController) {
    val templates by app.repository.observeTemplates().collectAsStateWithLifecycle(emptyList())
    val scope = rememberCoroutineScope()
    var pendingDelete by remember { mutableStateOf<Long?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("模板", fontWeight = FontWeight.SemiBold)
                    }
                },
                actions = {}
            )
        },
        floatingActionButton = {
            AddFab(onClick = { nav.navigate("template_edit/0") }, contentDescription = "新建模板")
        },
        bottomBar = { MainNavigationBar(nav, "templates") }
    ) { padding ->
        if (templates.isEmpty()) {
            EmptyState(
                icon = Icons.Outlined.Article,
                title = "还没有模板",
                hint = "",
                actionLabel = "新建模板",
                onAction = { nav.navigate("template_edit/0") },
                modifier = Modifier.padding(padding)
            )
        } else {
            LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
                items(templates, key = { it.id }) { template ->
                    Card(
                        onClick = { nav.navigate("template_edit/${template.id}") },
                        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                    ) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(template.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                                if (template.description.isNotBlank()) {
                                    Text(
                                        template.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    "更新于 " + formatDateTime(template.updatedAt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.outline
                                )
                            }
                            IconButton(onClick = { pendingDelete = template.id }) {
                                Icon(Icons.Outlined.Delete, contentDescription = "删除模板", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { id ->
        ConfirmDialog(
            title = "删除模板",
            message = "已插入病历中的内容不会受影响。",
            confirmLabel = "删除",
            destructive = true,
            onDismiss = { pendingDelete = null },
            onConfirm = {
                scope.launch {
                    app.repository.deleteTemplate(id)
                    pendingDelete = null
                }
            }
        )
    }
}

private val TEMPLATE_TOOLS = listOf(
    "paragraph", "h1", "h2", "bullet", "ordered", "quote", "divider",
    "bold", "italic", "underline", "strike", "todo", "table"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TemplateEditScreen(app: LingSlipApp, nav: NavController, templateId: Long) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val controller = remember { EditorController() }
    var loaded by remember { mutableStateOf(templateId == 0L) }
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var blocks by remember { mutableStateOf(listOf(Blocks.paragraph())) }
    var dirty by remember { mutableStateOf(false) }
    var showDiscard by remember { mutableStateOf(false) }
    var nameError by remember { mutableStateOf(false) }

    LaunchedEffect(templateId) {
        if (templateId != 0L) {
            app.repository.getTemplate(templateId)?.let { template ->
                name = template.name
                description = template.description
                blocks = MarkdownCodec.parse(template.content)
            }
            loaded = true
        }
    }

    fun insert(block: Block) {
        val list = blocks.toMutableList()
        val index = list.indexOfFirst { it.id == controller.activeBlockId }
        if (index >= 0) list.add(index + 1, block) else list.add(block)
        blocks = list
        dirty = true
        if (block.isText) controller.requestFocus(block.id)
    }

    fun applyStyle(
        bold: Boolean = false,
        italic: Boolean = false,
        underline: Boolean = false,
        strike: Boolean = false
    ) {
        val index = blocks.indexOfFirst { it.id == controller.activeBlockId }
        if (index >= 0 && blocks[index].isText && !controller.selection.collapsed) {
            val block = blocks[index]
            blocks = blocks.toMutableList().also {
                it[index] = block.copy(
                    spans = toggleStyle(
                        block.text,
                        block.spans,
                        controller.selection.min,
                        controller.selection.max,
                        bold = if (bold) true else null,
                        italic = if (italic) true else null,
                        underline = if (underline) true else null,
                        strike = if (strike) true else null
                    )
                )
            }
            dirty = true
        }
    }

    fun save() {
        if (name.isBlank()) {
            nameError = true
            return
        }
        scope.launch {
            val result = app.repository.saveTemplate(
                id = if (templateId == 0L) null else templateId,
                name = name,
                description = description,
                content = MarkdownCodec.serialize(blocks)
            )
            if (result.id <= 0L) {
                Toast.makeText(context, "保存失败：请稍后重试", Toast.LENGTH_SHORT).show()
            } else {
                if (result.renamed) {
                    Toast.makeText(context, "已保存为 ${result.finalName}", Toast.LENGTH_SHORT).show()
                }
                dirty = false
                nav.popBackStack()
            }
        }
    }

    BackHandler(enabled = true) { if (dirty) showDiscard = true else nav.popBackStack() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (templateId == 0L) "新建模板" else "编辑模板", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = { if (dirty) showDiscard = true else nav.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = { TextButton(onClick = { save() }) { Text("保存", fontWeight = FontWeight.SemiBold) } }
            )
        },
        bottomBar = {
            androidx.compose.material3.Surface(
                modifier = Modifier.imePadding(),
                color = MaterialTheme.colorScheme.surfaceContainer,
                tonalElevation = 3.dp
            ) {
                EditorToolbar(
                    order = TEMPLATE_TOOLS,
                    onReorder = {},
                    enabledIds = TEMPLATE_TOOLS.toSet(),
                    onParagraph = { insert(Blocks.paragraph()) },
                    onHeading = { level -> insert(Blocks.heading(level)) },
                    onBullet = { insert(Block(type = BlockType.BULLET)) },
    onOrdered = { insert(Block(type = BlockType.NUMBER)) },
                    onQuote = { insert(Block(type = BlockType.QUOTE)) },
                    onDivider = { insert(Block(type = BlockType.DIVIDER)) },
                    onTable = { insert(Blocks.table(columns = 3, rows = 2)) },
                    onBold = { applyStyle(bold = true) },
                    onItalic = { applyStyle(italic = true) },
                    onUnderline = { applyStyle(underline = true) },
                    onStrike = { applyStyle(strike = true) },
                    onTodo = { insert(Blocks.todo()) },
                    onImage = {},
                    onVideo = {},
                    onCamera = {},
                    onHerb = {},
                    onAcupoint = {},
                    onWestern = {},
                    onPatent = {}
                )
            }
        }
    ) { padding ->
        if (!loaded) {
            Box(Modifier.fillMaxSize().padding(padding))
        } else {
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp)
            ) {
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; nameError = false; dirty = true },
                    label = { Text("模板名称") },
                    isError = nameError,
                    supportingText = if (nameError) ({ Text("请填写模板名称") }) else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it; dirty = true },
                    label = { Text("说明（可选）") },
                    placeholder = { Text("") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    "模板正文",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                BlockEditor(blocks = blocks, onChange = { blocks = it; dirty = true }, app = app, controller = controller)
                Spacer(Modifier.height(30.dp))
            }
        }
    }

    if (showDiscard) {
        ConfirmDialog(
            title = "放弃修改？",
            message = "当前模板有未保存的修改。",
            confirmLabel = "放弃",
            destructive = true,
            onDismiss = { showDiscard = false },
            onConfirm = { showDiscard = false; nav.popBackStack() }
        )
    }
}
