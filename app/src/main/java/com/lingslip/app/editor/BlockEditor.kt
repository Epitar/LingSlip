package com.lingslip.app.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DragHandle
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lingslip.app.LingSlipApp
import com.lingslip.app.ui.theme.editorTextStyle
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue

/** 编辑器与工具栏共享的状态：当前聚焦的块、选区、以及待聚焦的块。 */
class EditorController {
    var activeBlockId by mutableStateOf<String?>(null)
    var selection by mutableStateOf(TextRange.Zero)
    var focusRequest by mutableStateOf<String?>(null)
    /** 聚焦某块后需要放置的光标位置（用于删除块后回到上一块末尾）。 */
    var pendingCaret by mutableStateOf<Int?>(null)
    private val focusers = mutableMapOf<String, FocusRequester>()

    fun focusRequester(id: String): FocusRequester = focusers.getOrPut(id) { FocusRequester() }

    fun requestFocus(id: String) {
        focusRequest = id
    }
}

@Composable
fun BlockEditor(
    blocks: List<Block>,
    onChange: (List<Block>) -> Unit,
    app: LingSlipApp,
    controller: EditorController,
    modifier: Modifier = Modifier
) {
    var previewFile by remember { mutableStateOf<java.io.File?>(null) }
    var previewVideo by remember { mutableStateOf(false) }
    var numberIndex = 0

    fun handleEnter(index: Int, caret: Int) {
        val block = blocks.getOrNull(index) ?: return
        val split = BlockSplitter.split(block, caret)
        if (split == null) {
            // 空列表项回车：退出列表，转回正文，光标留在原块。
            onChange(blocks.mapIndexed { i, b -> if (i == index) b.copy(type = BlockType.PARAGRAPH) else b })
            controller.requestFocus(block.id)
            return
        }
        val (current, next) = split
        val list = blocks.toMutableList()
        list[index] = current
        list.add(index + 1, next)
        onChange(list)
        controller.requestFocus(next.id)
    }

    fun handlePaste(index: Int, raw: String) {
        val block = blocks.getOrNull(index) ?: return
        val parts = BlockSplitter.splitLines(block, raw)
        val list = blocks.toMutableList()
        list.removeAt(index)
        list.addAll(index, parts)
        onChange(list)
        parts.lastOrNull()?.let { controller.requestFocus(it.id) }
    }

    fun handleBackspace(index: Int) {
        val block = blocks.getOrNull(index) ?: return
        if (BlockBackspace.canDowngrade(block.type)) {
            onChange(blocks.mapIndexed { i, b -> if (i == index) BlockBackspace.downgrade(b) else b })
            controller.requestFocus(block.id)
            return
        }
        if (index == 0) return
        val previous = blocks[index - 1]
        onChange(blocks.filterIndexed { i, _ -> i != index })
        controller.pendingCaret = previous.text.length
        controller.requestFocus(previous.id)
    }

    Column(modifier.fillMaxWidth()) {
        blocks.forEachIndexed { index, block ->
            if (block.type == BlockType.NUMBER) numberIndex++ else numberIndex = 0
            BlockItem(
                index = index,
                block = block,
                number = numberIndex,
                blocks = blocks,
                onChange = onChange,
                app = app,
                controller = controller,
                onMove = { delta ->
                    val target = index + delta
                    if (target in blocks.indices) {
                        val mutable = blocks.toMutableList()
                        val item = mutable.removeAt(index)
                        mutable.add(target, item)
                        onChange(mutable)
                    }
                },
                onDelete = { onChange(blocks.filterIndexed { i, _ -> i != index }) },
                onConvert = { type -> onChange(blocks.mapIndexed { i, b -> if (i == index) b.copy(type = type) else b }) },
                onEnter = { caret -> handleEnter(index, caret) },
                onBackspace = { handleBackspace(index) },
                onPasteLines = { raw -> handlePaste(index, raw) },
                onPreview = { file, video ->
                    previewFile = file
                    previewVideo = video
                }
            )
        }
        if (blocks.isEmpty()) {
            Text(
                "点击上方工具栏开始记录，或从模板创建。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.outline,
                modifier = Modifier.padding(vertical = 24.dp, horizontal = 8.dp)
            )
        }
        Spacer(Modifier.height(80.dp))
    }

    previewFile?.let { file ->
        MediaPreviewDialog(file = file, video = previewVideo) { previewFile = null }
    }
}

@Composable
private fun BlockItem(
    index: Int,
    block: Block,
    number: Int,
    blocks: List<Block>,
    onChange: (List<Block>) -> Unit,
    app: LingSlipApp,
    controller: EditorController,
    onMove: (Int) -> Unit,
    onDelete: () -> Unit,
    onConvert: (BlockType) -> Unit,
    onEnter: (Int) -> Unit,
    onBackspace: () -> Unit,
    onPasteLines: (String) -> Unit,
    onPreview: (java.io.File, Boolean) -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 1.dp)
    ) {
        Box {
            IconButton(
                onClick = { menuOpen = true },
                modifier = Modifier.size(26.dp)
            ) {
                Icon(
                    Icons.Outlined.DragHandle,
                    contentDescription = "块菜单",
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                )
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(text = { Text("上移") }, leadingIcon = { Icon(Icons.Outlined.KeyboardArrowUp, null) }, onClick = { menuOpen = false; onMove(-1) })
                DropdownMenuItem(text = { Text("下移") }, leadingIcon = { Icon(Icons.Outlined.KeyboardArrowDown, null) }, onClick = { menuOpen = false; onMove(1) })
                DropdownMenuItem(text = { Text("转为正文") }, onClick = { menuOpen = false; onConvert(BlockType.PARAGRAPH) })
                DropdownMenuItem(text = { Text("转为标题 1") }, onClick = { menuOpen = false; onConvert(BlockType.H1) })
                DropdownMenuItem(text = { Text("转为标题 2") }, onClick = { menuOpen = false; onConvert(BlockType.H2) })
                DropdownMenuItem(text = { Text("转为引用") }, onClick = { menuOpen = false; onConvert(BlockType.QUOTE) })
                DropdownMenuItem(text = { Text("转为无序列表") }, onClick = { menuOpen = false; onConvert(BlockType.BULLET) })
                DropdownMenuItem(text = { Text("转为编号列表") }, onClick = { menuOpen = false; onConvert(BlockType.NUMBER) })
                DropdownMenuItem(
                    text = { Text("删除本块", color = MaterialTheme.colorScheme.error) },
                    leadingIcon = { Icon(Icons.Outlined.Delete, null, tint = MaterialTheme.colorScheme.error) },
                    onClick = { menuOpen = false; onDelete() }
                )
            }
        }
        Box(Modifier.weight(1f).padding(top = 2.dp)) {
            when (block.type) {
                BlockType.DIVIDER -> HorizontalDivider(
                    Modifier.padding(vertical = 12.dp),
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                )
                BlockType.TABLE -> TableView(
                    rows = block.rows,
                    editable = true,
                    onRowsChange = { newRows ->
                        onChange(blocks.mapIndexed { i, b -> if (i == index) b.copy(rows = newRows) else b })
                    }
                )
                BlockType.IMAGE -> {
                    val file = app.files.attachmentFile(block.media)
                    MediaBlockView(file = file, video = false, caption = block.caption) {
                        file?.let { onPreview(it, false) }
                    }
                }
                BlockType.VIDEO -> {
                    val file = app.files.attachmentFile(block.media)
                    MediaBlockView(file = file, video = true, caption = block.caption) {
                        file?.let { onPreview(it, true) }
                    }
                }
                else -> EditableTextBlock(
                    block = block,
                    number = number,
                    controller = controller,
                    onToggleTodo = { checked ->
                        onChange(blocks.mapIndexed { i, b -> if (i == index) b.copy(checked = checked) else b })
                    },
                    onEnter = onEnter,
                    onBackspace = onBackspace,
                    onPasteLines = onPasteLines,
                    onChange = { newText, newSpans ->
                        onChange(blocks.mapIndexed { i, b ->
                            if (i == index) b.copy(text = newText, spans = newSpans) else b
                        })
                    }
                )
            }
        }
    }
}

@Composable
private fun EditableTextBlock(
    block: Block,
    number: Int,
    controller: EditorController,
    onToggleTodo: (Boolean) -> Unit,
    onEnter: (Int) -> Unit,
    onBackspace: () -> Unit,
    onPasteLines: (String) -> Unit,
    onChange: (String, List<Span>) -> Unit
) {
    var value by remember(block.id) {
        mutableStateOf(TextFieldValue(block.text, TextRange(block.text.length)))
    }
    LaunchedEffect(block.text) {
        if (value.text != block.text) {
            value = TextFieldValue(block.text, TextRange(block.text.length))
        }
    }
    val transformation = remember(block.spans) { SpanVisualTransformation(block.spans) }
    val baseStyle = editorTextStyle(textStyleFor(block.type))
    val style = if (block.checked) {
        baseStyle.copy(color = MaterialTheme.colorScheme.outline, textDecoration = TextDecoration.LineThrough)
    } else {
        baseStyle
    }
    val fr = controller.focusRequester(block.id)
    LaunchedEffect(controller.focusRequest) {
        if (controller.focusRequest == block.id) {
            val caret = controller.pendingCaret
            if (caret != null) {
                value = value.copy(selection = TextRange(caret.coerceIn(0, value.text.length)))
                controller.pendingCaret = null
            }
            fr.requestFocus()
            controller.focusRequest = null
        }
    }

    Row(verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth()) {
        if (block.type == BlockType.BULLET) {
            Text(
                "•",
                style = baseStyle,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.width(18.dp)
            )
        } else if (block.type == BlockType.TODO) {
            Text(
                if (block.checked) "☑" else "☐",
                style = baseStyle,
                color = if (block.checked) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .width(24.dp)
                    .clickable { onToggleTodo(!block.checked) }
            )
        } else if (block.type == BlockType.NUMBER) {
            Text(
                "$number.",
                style = baseStyle.copy(color = MaterialTheme.colorScheme.primary),
                modifier = Modifier.width(24.dp)
            )
        }
        if (block.type == BlockType.QUOTE) {
            Box(
                Modifier
                    .padding(end = 10.dp)
                    .width(3.dp)
                    .height(28.dp)
                    .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(2.dp))
            )
        }
        BasicTextField(
            value = value,
            onValueChange = { newValue ->
                // 粘贴多行时一次性拆成多个块，绝不把换行写进同一个块。
                if (BlockSplitter.hasNewline(newValue.text)) {
                    onPasteLines(newValue.text)
                    return@BasicTextField
                }
                val text = newValue.text.replace("\r", "")
                val selection = TextRange(
                    newValue.selection.start.coerceIn(0, text.length),
                    newValue.selection.end.coerceIn(0, text.length)
                )
                value = TextFieldValue(text = text, selection = selection)
                controller.activeBlockId = block.id
                controller.selection = selection
                val newSpans = remapSpans(block.spans, block.text, text)
                onChange(text, newSpans)
            },
            textStyle = style.copy(
                color = when {
                    block.checked -> MaterialTheme.colorScheme.outline
                    block.type == BlockType.QUOTE -> MaterialTheme.colorScheme.onSurfaceVariant
                    else -> MaterialTheme.colorScheme.onSurface
                }
            ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            visualTransformation = transformation,
            modifier = Modifier
                .weight(1f)
                .focusRequester(fr)
                .onPreviewKeyEvent { event ->
                    when {
                        event.key == Key.Enter && event.type == KeyEventType.KeyDown -> {
                            onEnter(value.selection.start.coerceIn(0, value.text.length))
                            true
                        }
                        event.key == Key.Backspace && event.type == KeyEventType.KeyDown && value.text.isEmpty() -> {
                            onBackspace()
                            true
                        }
                        else -> false
                    }
                }
                .onFocusChanged {
                    if (it.isFocused) {
                        controller.activeBlockId = block.id
                        controller.selection = value.selection
                    }
                }
                .padding(vertical = 4.dp),
            decorationBox = { inner ->
                Box {
                    if (block.text.isEmpty()) {
                        Text(
                            placeholderFor(block.type),
                            style = baseStyle.copy(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                        )
                    }
                    inner()
                }
            }
        )
    }
}

fun textStyleFor(type: BlockType): TextStyle = when (type) {
    BlockType.H1 -> TextStyle(fontSize = 26.sp, fontWeight = FontWeight.Bold)
    BlockType.H2 -> TextStyle(fontSize = 21.sp, fontWeight = FontWeight.SemiBold)
    BlockType.H3 -> TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Medium)
    BlockType.QUOTE -> TextStyle(fontSize = 16.sp, fontStyle = FontStyle.Italic)
    else -> TextStyle(fontSize = 16.sp, lineHeight = 24.sp)
}

fun placeholderFor(type: BlockType): String = when (type) {
    BlockType.H1 -> "一级标题"
    BlockType.H2 -> "二级标题"
    BlockType.H3 -> "三级标题"
    BlockType.QUOTE -> "引用"
    BlockType.BULLET -> "列表项"
    BlockType.NUMBER -> "编号项"
    BlockType.TABLE -> "表格"
    BlockType.TODO -> "待办"
    else -> "正文"
}
