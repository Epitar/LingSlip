package com.lingslip.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.FormatBold
import androidx.compose.material.icons.outlined.FormatItalic
import androidx.compose.material.icons.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.FormatListNumbered
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.FormatUnderlined
import androidx.compose.material.icons.outlined.Healing
import androidx.compose.material.icons.outlined.HorizontalRule
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.LocalFlorist
import androidx.compose.material.icons.outlined.LocalPharmacy
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Notes
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.StrikethroughS
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lingslip.app.data.ToolOrder

/**
 * ?????????????????????????????
 * H1/H2 ????????? Material ?????????? 9sp ????
 */
@Composable
fun ToolGlyph(
    id: String,
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    showLabel: Boolean = true
) {
    if (id == "h1" || id == "h2") {
        Text(
            if (id == "h1") "H1" else "H2",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = tint,
            modifier = modifier
        )
        return
    }
    val icon = when (id) {
        "paragraph" -> Icons.Outlined.Notes
        "bullet" -> Icons.Outlined.FormatListBulleted
        "ordered" -> Icons.Outlined.FormatListNumbered
        "quote" -> Icons.Outlined.FormatQuote
        "divider" -> Icons.Outlined.HorizontalRule
        "bold" -> Icons.Outlined.FormatBold
        "italic" -> Icons.Outlined.FormatItalic
        "underline" -> Icons.Outlined.FormatUnderlined
        "strike" -> Icons.Outlined.StrikethroughS
        "todo" -> Icons.Outlined.CheckBoxOutlineBlank
        "table" -> Icons.Outlined.TableChart
        "image" -> Icons.Outlined.Image
        "video" -> Icons.Outlined.Movie
        "camera" -> Icons.Outlined.PhotoCamera
        "herb" -> Icons.Outlined.LocalFlorist
        "acupoint" -> Icons.Outlined.Healing
        "western" -> Icons.Outlined.Medication
        "patent" -> Icons.Outlined.LocalPharmacy
        else -> Icons.Outlined.Notes
    }
    val label = when (id) {
        "herb" -> "中药"
        "acupoint" -> "针灸"
        "western" -> "西药"
        "patent" -> "成药"
        else -> null
    }
    val iconTint = when (id) {
        "herb" -> MaterialTheme.colorScheme.primary
        "acupoint" -> MaterialTheme.colorScheme.secondary
        "western" -> MaterialTheme.colorScheme.tertiary
        "patent" -> MaterialTheme.colorScheme.primary
        else -> tint
    }
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(
            icon,
            contentDescription = ToolOrder.label(id),
            tint = iconTint,
            modifier = Modifier.size(if (label == null || !showLabel) size else size - 2.dp)
        )
        if (label != null && showLabel) {
            Text(label, fontSize = 9.sp, color = iconTint, lineHeight = 10.sp)
        }
    }
}
