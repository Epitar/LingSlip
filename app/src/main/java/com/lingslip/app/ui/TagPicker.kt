package com.lingslip.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue

/**
 * 病历标签选择：已有标签一键多选，同时允许输入新标签（逗号/顿号分隔）。
 * 新标签在保存病历时由 TagDao 自动入库，从而出现在标签库与搜索页。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TagPickerDialog(
    all: List<String>,
    selected: List<String>,
    onDismiss: () -> Unit,
    onConfirm: (List<String>) -> Unit
) {
    var picked by remember { mutableStateOf(selected.distinct()) }
    var input by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("选择或新建标签") },
        text = {
            Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                if (all.isEmpty()) {
                    Text(
                        "还没有标签，可直接在下方输入创建。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        all.distinct().sorted().forEach { name ->
                            FilterChip(
                                selected = picked.contains(name),
                                onClick = {
                                    picked = if (picked.contains(name)) picked - name else picked + name
                                },
                                label = { Text(name) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    label = { Text("新建标签") },
                    supportingText = { Text("多个标签可用逗号、顿号或空格分隔") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val created = input.split(',', '，', '、', ' ').map { it.trim() }.filter { it.isNotEmpty() }
                onConfirm((picked + created).distinct())
            }) { Text("确定") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}
