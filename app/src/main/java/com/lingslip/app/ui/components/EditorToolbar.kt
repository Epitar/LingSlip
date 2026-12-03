package com.lingslip.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.lingslip.app.ui.ToolGlyph
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue

/**
 * 病历编辑器与模板编辑器共用的底部工具栏。
 *
 * - 图形、槽位（52dp）、圆角、间距和长按拖拽逻辑只此一份，两处渲染完全一致。
 * - [enabledIds] 为空表示显示 [order] 的全部项；模板编辑器传入自己支持的子集。
 */
@Composable
fun EditorToolbar(
    modifier: Modifier = Modifier,
    order: List<String>,
    onReorder: (String) -> Unit,
    onParagraph: () -> Unit,
    onHeading: (Int) -> Unit,
    onBullet: () -> Unit,
    onOrdered: () -> Unit,
    onQuote: () -> Unit,
    onDivider: () -> Unit,
    onTable: () -> Unit,
    onBold: () -> Unit,
    onItalic: () -> Unit,
    onUnderline: () -> Unit,
    onStrike: () -> Unit,
    onTodo: () -> Unit,
    onImage: () -> Unit,
    onVideo: () -> Unit,
    onCamera: () -> Unit,
    onHerb: () -> Unit,
    onAcupoint: () -> Unit,
    onWestern: () -> Unit,
    onPatent: () -> Unit,
    enabledIds: Set<String> = emptySet()
) {
    val dragEnabled = enabledIds.isEmpty()
    var localOrder by remember(order) { mutableStateOf(order) }
    LaunchedEffect(order) { localOrder = order }
    val ids = if (enabledIds.isEmpty()) localOrder else localOrder.filter { it in enabledIds }
    val density = LocalDensity.current
    val slot = with(density) { 52.dp.toPx() }
    val scroll = rememberScrollState()
    var dragging by remember { mutableStateOf<String?>(null) }
    var pointerX by remember { mutableFloatStateOf(0f) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(scroll, enabled = dragging == null)
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ids.forEach { id ->
            val onClick: () -> Unit = when (id) {
                "paragraph" -> onParagraph
                "h1" -> ({ onHeading(1) })
                "h2" -> ({ onHeading(2) })
                "bullet" -> onBullet
                "ordered" -> onOrdered
                "quote" -> onQuote
                "divider" -> onDivider
                "bold" -> onBold
                "italic" -> onItalic
                "underline" -> onUnderline
                "strike" -> onStrike
                "todo" -> onTodo
                "table" -> onTable
                "image" -> onImage
                "video" -> onVideo
                "camera" -> onCamera
                "herb" -> onHerb
                "acupoint" -> onAcupoint
                "western" -> onWestern
                "patent" -> onPatent
                else -> onParagraph
            }
            Box(
                modifier = Modifier
                    .width(52.dp)
                    .height(52.dp)
                    .graphicsLayer {
                        translationX =
                            if (dragging == id) pointerX - (ids.indexOf(id) * slot + slot / 2f) else 0f
                        shadowElevation = if (dragging == id) 8f else 0f
                    }
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (dragging == id) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent
                    )
                    .pointerInput(id) {
                        if (!dragEnabled) return@pointerInput
                        detectDragGesturesAfterLongPress(
                            onDragStart = { offset ->
                                dragging = id
                                pointerX = localOrder.indexOf(id) * slot + offset.x
                            },
                            onDrag = { change, amount ->
                                change.consume()
                                pointerX += amount.x
                                val target = (pointerX / slot).toInt().coerceIn(0, localOrder.lastIndex)
                                val from = localOrder.indexOf(id)
                                if (from >= 0 && target != from) {
                                    val list = localOrder.toMutableList()
                                    list.removeAt(from)
                                    list.add(target, id)
                                    localOrder = list
                                }
                            },
                            onDragEnd = {
                                dragging = null
                                onReorder(localOrder.joinToString(","))
                            },
                            onDragCancel = { dragging = null }
                        )
                    }
                    .clickable(enabled = dragging == null, onClick = onClick),
                contentAlignment = Alignment.Center
            ) {
                ToolGlyph(id)
            }
        }
    }
}
