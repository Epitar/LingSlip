package com.lingslip.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** 右侧悬浮字母索引条：点击字母极速定位；无数据的字母置灰。 */
@Composable
fun LetterIndexBar(
    letters: List<Char>,
    enabled: Set<Char>,
    selected: Char?,
    onLetter: (Char) -> Unit,
    modifier: Modifier = Modifier
) {
    val lastLetter = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<Char?>(null) }
    Column(
        modifier = modifier
            .fillMaxHeight()
            .width(26.dp)
            .padding(end = 2.dp)
            .pointerInput(letters, enabled) {
                fun hit(y: Float) {
                    if (letters.isEmpty()) return
                    val idx = ((y / size.height) * letters.size).toInt().coerceIn(0, letters.lastIndex)
                    val letter = letters[idx]
                    if (letter != lastLetter.value && letter in enabled) { lastLetter.value = letter; onLetter(letter) }
                }
                detectDragGestures(
                    onDragStart = { offset -> lastLetter.value = null; hit(offset.y) },
                    onDragEnd = { lastLetter.value = null },
                    onDragCancel = { lastLetter.value = null },
                    onDrag = { change, _ -> hit(change.position.y); change.consume() }
                )
            },
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        letters.forEach { letter ->
            val active = letter in enabled
            Box(
                modifier = Modifier
                    .size(18.dp, 14.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        if (letter == selected) MaterialTheme.colorScheme.primaryContainer else androidx.compose.ui.graphics.Color.Transparent
                    )
                    .clickable(enabled = active) { onLetter(letter) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = letter.toString(),
                    fontSize = 8.5.sp,
                    lineHeight = 11.sp,
                    fontWeight = if (letter == selected) FontWeight.Bold else FontWeight.Normal,
                    color = when {
                        !active -> MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                        letter == selected -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

/** 分类模式的横向 Chip 栏。 */
@Composable
fun CategoryChipRow(
    categories: List<String>,
    selected: String?,
    onPick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 4.dp)
    ) {
        items(categories, key = { it }) { category ->
            val active = category == selected
            Text(
                text = category,
                fontSize = 12.sp,
                color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh
                    )
                    .clickable { onPick(category) }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
    }
}

/** 吸顶分组标题。 */
@Composable
fun CategoryHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 16.dp, vertical = 6.dp)
    )
}


/** 字母表（A–Z + #）。 */
val ALPHABET: List<Char> = ('A'..'Z').toList() + '#'
