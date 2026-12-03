package com.lingslip.app.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lingslip.app.LingSlipApp
import java.io.File
import com.lingslip.app.ui.theme.editorTextStyle
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue

/** 只读渲染病历内容（病历详情页）。 */
@Composable
fun BlockRenderer(
    blocks: List<Block>,
    app: LingSlipApp,
    modifier: Modifier = Modifier
) {
    var preview by remember { mutableStateOf<Pair<File, Boolean>?>(null) }
    var numberIndex = 0
    Column(modifier.fillMaxWidth()) {
        blocks.forEach { block ->
            if (block.type == BlockType.NUMBER) numberIndex++ else numberIndex = 0
            when (block.type) {
                BlockType.DIVIDER -> HorizontalDivider(
                    Modifier.padding(vertical = 12.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )
                BlockType.TABLE -> {
                    Spacer(Modifier.height(8.dp))
                    ReadOnlyTableView(block.rows)
                    Spacer(Modifier.height(8.dp))
                }
                BlockType.IMAGE -> {
                    val file = app.files.attachmentFile(block.media)
                    MediaBlockView(file, false, block.caption) { file?.let { preview = it to false } }
                }
                BlockType.VIDEO -> {
                    val file = app.files.attachmentFile(block.media)
                    MediaBlockView(file, true, block.caption) { file?.let { preview = it to true } }
                }
                else -> TextBlock(block, numberIndex)
            }
        }
        if (blocks.isEmpty()) {
            Text(
                "这份病历还没有内容。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.outline
            )
        }
    }
    preview?.let { (file, video) ->
        MediaPreviewDialog(file, video) { preview = null }
    }
}

@Composable
private fun TextBlock(block: Block, number: Int) {
    val base = editorTextStyle(textStyleFor(block.type))
    val annotated = remember(block.text, block.spans) { annotated(block.text, block.spans) }
    val color = if (block.type == BlockType.QUOTE) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
    when (block.type) {
        BlockType.H1, BlockType.H2, BlockType.H3 -> Text(
            annotated,
            style = base.copy(color = MaterialTheme.colorScheme.onSurface),
            modifier = Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 2.dp)
        )
        BlockType.QUOTE -> Row(Modifier.padding(vertical = 4.dp)) {
            Box(
                Modifier
                    .padding(end = 10.dp)
                    .width(3.dp)
                    .height(26.dp)
                    .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(2.dp))
            )
            Text(annotated, style = base.copy(color = color))
        }
        BlockType.BULLET -> Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
            Text("•", style = editorTextStyle(TextStyle(fontSize = 16.sp)), color = MaterialTheme.colorScheme.primary, modifier = Modifier.width(16.dp))
            Text(annotated, style = base.copy(color = MaterialTheme.colorScheme.onSurface))
        }
        BlockType.TODO -> Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
            Text(
                if (block.checked) "☑" else "☐",
                style = editorTextStyle(TextStyle(fontSize = 16.sp)),
                color = if (block.checked) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.primary,
                modifier = Modifier.width(24.dp)
            )
            if (block.checked) {
                Text(
                    annotated,
                    style = base.copy(
                        color = MaterialTheme.colorScheme.outline,
                        textDecoration = TextDecoration.LineThrough
                    )
                )
            } else {
                Text(annotated, style = base.copy(color = MaterialTheme.colorScheme.onSurface))
            }
        }
        BlockType.NUMBER -> Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
            Text(
                "$number.",
                style = editorTextStyle(TextStyle(fontSize = 16.sp)),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.width(22.dp)
            )
            Text(annotated, style = base.copy(color = MaterialTheme.colorScheme.onSurface))
        }
        else -> Text(
            annotated,
            style = editorTextStyle(TextStyle(fontSize = 16.sp, lineHeight = 26.sp)),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
        )
    }
}

@Suppress("unused")
private val quoteStyle = TextStyle(fontSize = 16.sp, fontStyle = FontStyle.Italic)
