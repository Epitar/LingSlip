package com.lingslip.app.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.outlined.MoreVert

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DriveFileMove
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lingslip.app.data.PatientWithCount
import com.lingslip.app.data.TeacherWithCount
import com.lingslip.app.ui.InitialAvatar
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue

/**
 * 批量选择时的顶部操作栏：已选计数 + 全选 / 移动 / 复制 / 分享 / 删除 / 退出。
 * 移动与复制在顶级列表（医生）没有目标容器，传 null 即可隐藏。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelectionTopBar(
    count: Int,
    total: Int,
    onSelectAll: () -> Unit,
    onMove: (() -> Unit)? = null,
    onCopy: (() -> Unit)? = null,
    onShare: (() -> Unit)? = null,
    onDelete: () -> Unit,
    onClose: () -> Unit,
    onRestore: (() -> Unit)? = null,
    deleteIsPermanent: Boolean = false
) {
    var overflow by remember { mutableStateOf(false) }
    TopAppBar(
        navigationIcon = {
            IconButton(onClick = onClose) {
                Icon(Icons.Outlined.Close, contentDescription = "退出多选", tint = MaterialTheme.colorScheme.primary)
            }
        },
        title = { Text("已选 $count 项", fontWeight = androidx.compose.ui.text.font.FontWeight.Bold) },
        actions = {
            IconButton(onClick = onSelectAll) {
                Icon(Icons.Outlined.SelectAll, contentDescription = if (count >= total) "取消全选" else "全选", tint = MaterialTheme.colorScheme.primary)
            }
            if (onShare != null) IconButton(onClick = onShare) {
                Icon(Icons.Outlined.Share, contentDescription = "分享", tint = MaterialTheme.colorScheme.primary)
            }
            if (onRestore != null) IconButton(onClick = onRestore) {
                Icon(Icons.Outlined.Restore, contentDescription = "恢复", tint = MaterialTheme.colorScheme.primary)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Outlined.Delete, contentDescription = "删除", tint = MaterialTheme.colorScheme.error)
            }
            if (onMove != null || onCopy != null) Box {
                IconButton(onClick = { overflow = true }) {
                    Icon(Icons.Outlined.MoreVert, contentDescription = "更多操作", tint = MaterialTheme.colorScheme.primary)
                }
                AppDropdownMenu(
                    expanded = overflow,
                    onDismiss = { overflow = false },
                    actions = buildList {
                        if (onMove != null) add(MenuAction("移动", Icons.Outlined.DriveFileMove) { overflow = false; onMove.invoke() })
                        if (onCopy != null) add(MenuAction("复制到", Icons.Outlined.ContentCopy) { overflow = false; onCopy.invoke() })
                    }
                )
            }
        }
    )
}

/** 移动/复制患者时选择目标医生。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DoctorTargetSheet(
    doctors: List<TeacherWithCount>,
    onDismiss: () -> Unit,
    onPick: (Long) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding()) {
            Text(
                "选择目标医生",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
            )
            LazyColumn(Modifier.heightIn(max = 420.dp)) {
                items(doctors, key = { it.teacher.id }) { row ->
                    Row(
                        Modifier.fillMaxWidth()
                            .clickable { onPick(row.teacher.id) }
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        InitialAvatar(row.teacher.name, size = 36)
                        Column(Modifier.fillMaxWidth()) {
                            Text(row.teacher.name, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "${row.patientCount} 位患者",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

/** 供多选逻辑复用的辅助：返回选中项名称列表。 */
fun selectedLabels(items: List<PatientWithCount>, selected: Set<Long>): List<String> =
    items.filter { it.patient.id in selected }.map { it.patient.name }
