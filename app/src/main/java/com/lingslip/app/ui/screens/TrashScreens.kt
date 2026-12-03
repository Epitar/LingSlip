package com.lingslip.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.lingslip.app.LingSlipApp
import com.lingslip.app.data.TrashItem
import com.lingslip.app.data.TrashKind
import com.lingslip.app.data.TrashSelection
import com.lingslip.app.ui.ConfirmDialog
import com.lingslip.app.ui.EmptyState
import com.lingslip.app.ui.components.SelectionTopBar
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue

/**
 * 回收站：支持单选/多选恢复与彻底删除。
 * 恢复会由 Repository 自动补齐仍在回收站的上级；彻底删除按条目级联，不误删同批数据。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrashScreen(app: LingSlipApp, nav: NavController) {
    val settings by app.settings.settings.collectAsStateWithLifecycle(com.lingslip.app.data.AppSettings())
    val items by app.repository.observeTrash().collectAsStateWithLifecycle(emptyList())
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var sel by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showDays by remember { mutableStateOf(false) }
    var daysInput by remember { mutableStateOf(settings.trashDays.toString()) }
    var confirmPurge by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var confirmOne by remember { mutableStateOf<com.lingslip.app.data.TrashItem?>(null) }
    var confirmRestoreOne by remember { mutableStateOf<com.lingslip.app.data.TrashItem?>(null) }
    fun restoreOne(row: com.lingslip.app.data.TrashItem) {
        val kind = when (row.type) {
            "teacher" -> TrashKind.TEACHER
            "patient" -> TrashKind.PATIENT
            "record" -> TrashKind.RECORD
            else -> TrashKind.TEMPLATE
        }
        scope.launch {
            val result = app.repository.restoreItems(listOf(TrashSelection(kind, row.id)))
            message = if (result.failures.isEmpty()) "已恢复 ${result.restored} 项"
            else "已恢复 ${result.restored} 项；${result.failures.first()}"
            if (result.failures.isNotEmpty()) {
                Toast.makeText(context, result.failures.first(), Toast.LENGTH_LONG).show()
            }
        }
    }


    fun key(type: String, id: Long) = "$type:$id"

    fun selections(): List<TrashSelection> = items
        .filter { key(it.type, it.id) in sel }
        .mapNotNull { row ->
            val kind = when (row.type) {
                "teacher" -> TrashKind.TEACHER
                "patient" -> TrashKind.PATIENT
                "record" -> TrashKind.RECORD
                "template" -> TrashKind.TEMPLATE
                else -> null
            }
            kind?.let { TrashSelection(it, row.id) }
        }

    Scaffold(
        topBar = {
            if (sel.isNotEmpty()) {
                SelectionTopBar(
                    count = sel.size,
                    total = items.size,
                    onSelectAll = {
                        sel = if (sel.size >= items.size) emptySet()
                        else items.map { key(it.type, it.id) }.toSet()
                    },
                    onRestore = {
                        val picked = selections()
                        scope.launch {
                            val result = app.repository.restoreItems(picked)
                            message = if (result.failures.isEmpty()) {
                                "已恢复 ${result.restored} 项"
                            } else {
                                "已恢复 ${result.restored} 项；${result.failures.first()}"
                            }
                            if (result.failures.isNotEmpty()) {
                                Toast.makeText(context, result.failures.first(), Toast.LENGTH_LONG).show()
                            }
                            sel = emptySet()
                        }
                    },
                    deleteIsPermanent = true,
                    onDelete = { confirmPurge = true },
                    onClose = { sel = emptySet() }
                )
            } else {
                TopAppBar(
                    title = { Text("回收站", fontWeight = FontWeight.SemiBold) },
                    navigationIcon = {
                        IconButton(onClick = { nav.popBackStack() }) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回")
                        }
                    },
                    actions = {
                        if (items.isNotEmpty()) {
                            TextButton(onClick = { confirmClear = true }) {
                                Text("清空", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                )
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
            Card(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(Modifier.padding(14.dp)) {
                    Text(
                        "回收站保留 ${settings.trashDays} 天。恢复或彻底删除时，会连带处理其上下级关联数据。",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(Modifier.height(6.dp))
                    TextButton(onClick = { daysInput = settings.trashDays.toString(); showDays = true }) {
                        Text("修改保留天数")
                    }
                }
            }

            if (message != null) {
                Text(
                    message!!,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(vertical = 6.dp)
                )
            }

            if (items.isEmpty()) {
                EmptyState(
                    icon = Icons.Outlined.DeleteForever,
                    title = "回收站是空的",
                    hint = ""
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 6.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(items, key = { key(it.type, it.id) }) { row ->
                        val rowKey = key(row.type, row.id)
                        val checked = rowKey in sel
                        TrashRow(
                            row = row,
                            keepDays = settings.trashDays,
                            checked = checked,
                            selectionMode = sel.isNotEmpty(),
                            onClick = { sel = if (checked) sel - rowKey else sel + rowKey },
                            onLongPress = { sel = sel + rowKey },
                            onRestore = { confirmRestoreOne = row },
                            onDelete = { confirmOne = row }
                        )
                    }
                }
            }
        }
    }

    confirmRestoreOne?.let { row ->
        ConfirmDialog(
            title = "恢复",
            message = com.lingslip.app.data.ConfirmMessages.bulkRestore(1),
            confirmLabel = "恢复",
            onDismiss = { confirmRestoreOne = null },
            onConfirm = { confirmRestoreOne = null; restoreOne(row) }
        )
    }

    confirmOne?.let { row ->
        ConfirmDialog(
            title = "彻底删除该条目？",
            message = "删除后将无法恢复。",
            confirmLabel = "彻底删除",
            destructive = true,
            onDismiss = { confirmOne = null },
            onConfirm = {
                val kind = when (row.type) {
                    "teacher" -> TrashKind.TEACHER
                    "patient" -> TrashKind.PATIENT
                    "record" -> TrashKind.RECORD
                    else -> TrashKind.TEMPLATE
                }
                confirmOne = null
                scope.launch {
                    val n = app.repository.purgeItems(listOf(TrashSelection(kind, row.id)), settings.storageTreeUri)
                    message = "已彻底删除 $n 项"
                }
            }
        )
    }

    if (showDays) {
        AlertDialog(
            onDismissRequest = { showDays = false },
            title = { Text("回收站保留天数") },
            text = {
                OutlinedTextField(
                    value = daysInput,
                    onValueChange = { v -> daysInput = v.filter { it.isDigit() }.take(4) },
                    label = { Text("保留天数（1–3650）") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val days = daysInput.toIntOrNull()?.coerceIn(1, 3650) ?: settings.trashDays
                    scope.launch { app.settings.setTrashDays(days) }
                    showDays = false
                }) { Text("保存") }
            },
            dismissButton = { TextButton(onClick = { showDays = false }) { Text("取消") } }
        )
    }

    if (confirmPurge) {
        ConfirmDialog(
            title = "彻底删除",
            message = "将永久删除选中的 ${sel.size} 项及其级联内容，无法恢复。",
            confirmLabel = "彻底删除",
            destructive = true,
            onDismiss = { confirmPurge = false },
            onConfirm = {
                confirmPurge = false
                val picked = selections()
                scope.launch {
                    val removed = app.repository.purgeItems(picked)
                    message = "已彻底删除 $removed 项"
                    sel = emptySet()
                }
            }
        )
    }

    if (confirmClear) {
        ConfirmDialog(
            title = "清空回收站",
            message = "将永久删除回收站内全部数据，无法恢复。",
            confirmLabel = "清空",
            destructive = true,
            onDismiss = { confirmClear = false },
            onConfirm = {
                confirmClear = false
                scope.launch {
                    val picked = items.mapNotNull { row ->
                        val kind = when (row.type) {
                            "teacher" -> TrashKind.TEACHER
                            "patient" -> TrashKind.PATIENT
                            "record" -> TrashKind.RECORD
                            "template" -> TrashKind.TEMPLATE
                            else -> null
                        }
                        kind?.let { TrashSelection(it, row.id) }
                    }
                    val removed = app.repository.purgeItems(picked)
                    message = "已彻底删除 $removed 项"
                    sel = emptySet()
                }
            }
        )
    }
}

@Composable
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
private fun TrashRow(
    row: com.lingslip.app.data.TrashItem,
    keepDays: Int,
    checked: Boolean,
    selectionMode: Boolean,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
    onRestore: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().combinedClickable(onClick = { if (selectionMode) onClick() }, onLongClick = onLongPress),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Row(
            Modifier.padding(start = 6.dp, top = 6.dp, bottom = 6.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        typeLabel(row.type),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.padding(horizontal = 4.dp))
                    Text(row.title.ifBlank { "未命名" }, style = MaterialTheme.typography.bodyMedium)
                }
                if (row.subtitle.isNotBlank()) {
                    Text(
                        row.subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    remainingDays(row.deletedAt, keepDays).let { if (it <= 0) "已到期" else "剩余 $it 天" },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline
                )
            }
            if (selectionMode) {
                Checkbox(checked = checked, onCheckedChange = { onClick() })
            } else {
                IconButton(onClick = onRestore) {
                    Icon(Icons.Outlined.Restore, contentDescription = "恢复", tint = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Outlined.Delete, contentDescription = "删除", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

private fun typeLabel(type: String): String = when (type) {
    "teacher" -> "医生"
    "patient" -> "患者"
    "record" -> "病历"
    "template" -> "模板"
    else -> type
}

private fun remainingDays(deletedAt: Long, days: Int): Int {
    val keepMillis = TimeUnit.DAYS.toMillis(days.toLong())
    val passed = System.currentTimeMillis() - deletedAt
    val remain = keepMillis - passed
    return if (remain <= 0) 0 else (TimeUnit.MILLISECONDS.toDays(remain)).toInt() + 1
}
