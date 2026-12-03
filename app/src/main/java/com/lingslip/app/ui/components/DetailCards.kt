package com.lingslip.app.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lingslip.app.LingSlipApp
import com.lingslip.app.ui.InitialAvatar
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue

/**
 * 满宽资料卡：左侧灰色标签、右侧深色值，空值整行隐藏。
 *
 * [noteMaxLines] 为 null 时备注完整展示；为 1 且提供 [onNoteClick] 时单行省略、点击弹窗；
 * 其余情况按行数截断并提供展开/收起。
 */
@Composable
fun DetailInfoCard(
    rows: List<Pair<String, String>>,
    note: String = "",
    title: String? = null,
    subtitle: String? = null,
    noteMaxLines: Int? = 2,
    onNoteClick: (() -> Unit)? = null,
    collapsed: Boolean = false
) {
    var noteExpanded by remember { mutableStateOf(false) }
    if (rows.all { it.second.isBlank() } && note.isBlank()) return
    if (collapsed) return
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp)) {
            if (title != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    InitialAvatar(title, size = 48)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                subtitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            }
            rows.filter { it.second.isNotBlank() }.forEach { (label, value) ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 5.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        label,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(88.dp)
                    )
                    Text(
                        value,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            if (note.isNotBlank()) {
                HorizontalDivider(
                    Modifier.padding(vertical = 8.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
                Text(
                    "备注",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val collapseToSingleLine = noteMaxLines == 1 && onNoteClick != null
                Text(
                    note,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = when {
                        noteMaxLines == null -> Int.MAX_VALUE
                        collapseToSingleLine -> 1
                        noteExpanded -> Int.MAX_VALUE
                        else -> noteMaxLines
                    },
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .animateContentSize()
                        .then(
                            when {
                                collapseToSingleLine -> Modifier.clickable { onNoteClick?.invoke() }
                                noteMaxLines == null -> Modifier
                                else -> Modifier.clickable { noteExpanded = !noteExpanded }
                            }
                        )
                )
                if (noteMaxLines != null && !collapseToSingleLine) {
                    TextButton(onClick = { noteExpanded = !noteExpanded }) {
                        Text(if (noteExpanded) "收起" else "展开")
                    }
                }
            }
        }
    }
}

/**
 * 两级树状选择器（医生 → 患者），用于病历移动/复制与分享导入目标选择。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PatientTargetSheet(app: LingSlipApp, onDismiss: () -> Unit, onPick: (patientId: Long) -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val teachers by app.repository.observeTeachers().collectAsStateWithLifecycle(emptyList())
    var doctorId by remember { mutableLongStateOf(0L) }
    var doctorName by remember { mutableStateOf("") }
    val patients by (if (doctorId == 0L) kotlinx.coroutines.flow.flowOf(emptyList())
    else app.repository.observePatients(doctorId)).collectAsStateWithLifecycle(emptyList())

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (doctorId == 0L) "选择医生" else "选择「$doctorName」的患者",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                if (doctorId != 0L) {
                    TextButton(onClick = { doctorId = 0L; doctorName = "" }) { Text("上一步") }
                }
            }
            HorizontalDivider()
            if (doctorId == 0L) {
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
                    items(teachers, key = { it.teacher.id }) { row ->
                        Text(
                            row.teacher.name,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.fillMaxWidth()
                                .clickable { doctorId = row.teacher.id; doctorName = row.teacher.name }
                                .padding(horizontal = 20.dp, vertical = 14.dp)
                        )
                    }
                }
            } else {
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
                    items(patients, key = { it.patient.id }) { row ->
                        Column(
                            Modifier.fillMaxWidth()
                                .clickable { onPick(row.patient.id) }
                                .padding(horizontal = 20.dp, vertical = 12.dp)
                        ) {
                            Text(row.patient.name, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                listOfNotNull(row.patient.gender, row.patient.age)
                                    .filter { it.isNotBlank() }.joinToString(" · "),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
