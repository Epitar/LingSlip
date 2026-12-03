package com.lingslip.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lingslip.app.data.TeacherEntity
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue

/** 医生的完整资料：姓名、出诊地点/时间/科室、职称与备注。 */
@Composable
fun TeacherFormDialog(
    initial: TeacherEntity?,
    onDismiss: () -> Unit,
    onConfirm: (TeacherEntity) -> Unit
) {
    val base = initial ?: TeacherEntity(name = "")
    var name by remember { mutableStateOf(base.name) }
    var clinic by remember { mutableStateOf(base.clinic) }
    var schedule by remember { mutableStateOf(base.schedule) }
    var department by remember { mutableStateOf(base.department) }
    var title by remember { mutableStateOf(base.title) }
    var note by remember { mutableStateOf(base.note) }
    var nameError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "添加医生" else "编辑医生资料", fontWeight = FontWeight.SemiBold) },
        text = {
            Column(
                Modifier
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; nameError = false },
                    label = { Text("姓名 *") },
                    singleLine = true,
                    isError = nameError,
                    supportingText = if (nameError) ({ Text("请填写医生姓名") }) else null,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = clinic,
                    onValueChange = { clinic = it },
                    label = { Text("出诊地点") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = schedule,
                    onValueChange = { schedule = it },
                    label = { Text("出诊时间") },
                    placeholder = { Text("例如：周一、三上午 8:00–12:00") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = department,
                    onValueChange = { department = it },
                    label = { Text("出诊科室") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("职称 / 职务") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("备注") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (name.isBlank()) {
                    nameError = true
                } else {
                    onConfirm(
                        base.copy(
                            name = name.trim(),
                            clinic = clinic.trim(),
                            schedule = schedule.trim(),
                            department = department.trim(),
                            title = title.trim(),
                            note = note.trim()
                        )
                    )
                }
            }) { Text("保存") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}
