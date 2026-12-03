package com.lingslip.app.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.lingslip.app.LingSlipApp
import com.lingslip.app.data.AppSettings
import com.lingslip.app.data.BackupManager
import com.lingslip.app.data.BackupPreview
import com.lingslip.app.ui.InfoCard
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupScreen(app: LingSlipApp, nav: NavController) {
    val settings by app.settings.settings.collectAsStateWithLifecycle(initialValue = AppSettings())
    val manager = remember { BackupManager(app) }
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current

    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var pendingPassword by remember { mutableStateOf<String?>(null) }
    var showExportDialog by remember { mutableStateOf(false) }
    var showImportPassword by remember { mutableStateOf(false) }
    var pendingImportUri by remember { mutableStateOf<android.net.Uri?>(null) }
    var preview by remember { mutableStateOf<BackupPreview?>(null) }

    val createBackup = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) {
            scope.launch {
                busy = true
                message = null
                val result = manager.export(uri, pendingPassword, app, settings)
                busy = false
                message = result.fold(
                    onSuccess = { bytes -> "备份已导出：" + formatSize(bytes) },
                    onFailure = { "导出失败：" + (it.message ?: "未知错误") }
                )
            }
        }
    }

    val openBackup = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pendingImportUri = uri
            showImportPassword = true
        }
    }

    fun stage(password: String?) {
        val uri = pendingImportUri ?: return
        scope.launch {
            busy = true
            message = null
            val result = manager.stageImport(uri, password)
            busy = false
            result.fold(
                onSuccess = { preview = it },
                onFailure = { message = "读取备份失败：" + (it.message ?: "文件损坏或密码错误") }
            )
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("备份与恢复", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = { nav.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(8.dp))
            InfoCard {
                Text("备份包内容", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(4.dp))
                Text(
                    "备份包含所有医疗数据、图片视频、字体与外观设置。导出为 ZIP 文件，支持密码加密。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = { showExportDialog = true },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Outlined.FileDownload, contentDescription = null)
                Spacer(Modifier.height(0.dp))
                Text("  导出备份")
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = {
                    runCatching {
                        openBackup.launch(arrayOf("application/zip", "application/octet-stream", "*/*"))
                    }.onFailure { message = "无法打开文件选择器" }
                },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Outlined.FileUpload, contentDescription = null)
                Text("  导入备份")
            }

            if (busy) {
                Spacer(Modifier.height(16.dp))
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator()
                    Spacer(Modifier.height(6.dp))
                    Text("正在处理，请勿退出…", style = MaterialTheme.typography.labelSmall)
                }
            }

            message?.let {
                Spacer(Modifier.height(14.dp))
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        it,
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            Spacer(Modifier.height(18.dp))
            Text(
                "说明：导入将覆盖当前数据。加密密码一旦丢失，将无法恢复备份。",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.outline
            )
            Spacer(Modifier.height(30.dp))
        }
    }

    if (showExportDialog) {
        PasswordDialog(
            title = "导出备份",
            description = "可设置密码加密备份；留空则导出未加密 ZIP。",
            confirmLabel = "选择保存位置",
            onDismiss = { showExportDialog = false },
            onConfirm = { password ->
                showExportDialog = false
                pendingPassword = password.ifBlank { null }
                val name = "lingslip-backup-" + SimpleDateFormat("yyyyMMdd-HHmm", Locale.CHINA).format(Date()) + ".zip"
                runCatching { createBackup.launch(name) }.onFailure { message = "无法打开保存对话框" }
            }
        )
    }

    if (showImportPassword) {
        PasswordDialog(
            title = "导入备份",
            description = "若备份已加密，请输入导出时设置的密码；未加密备份请留空。导入将覆盖当前全部数据。",
            confirmLabel = "读取备份",
            onDismiss = { showImportPassword = false; pendingImportUri = null },
            onConfirm = { password ->
                showImportPassword = false
                stage(password.ifBlank { null })
            }
        )
    }

    preview?.let { info ->
        AlertDialog(
            onDismissRequest = { manager.discard(info); preview = null },
            title = { Text("确认覆盖导入") },
            text = {
                Column {
                    Text("备份时间：${info.createdAt}")
                    Text("应用版本：${info.appVersion}")
                    Text("文件数量：${info.fileCount}")
                    if (info.counts.isNotEmpty()) {
                        Text(
                            "数据量：医生 ${info.counts["teachers"] ?: 0} · 患者 ${info.counts["patients"] ?: 0} · 病历 ${info.counts["records"] ?: 0} · 模板 ${info.counts["templates"] ?: 0}"
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "导入后当前所有数据（含附件与字体）将被备份内容替换，且无法撤销。建议先导出当前数据。",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        busy = true
                        val result = manager.applyImport(app, info)
                        busy = false
                        preview = null
                        result.fold(
                            onSuccess = {
                                Toast.makeText(context, "导入完成，数据已恢复", Toast.LENGTH_LONG).show()
                            },
                            onFailure = {
                                message = "导入失败：" + (it.message ?: "未知错误")
                            }
                        )
                    }
                }) { Text("覆盖导入", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { manager.discard(info); preview = null }) { Text("取消") }
            }
        )
    }
}

@Composable
private fun PasswordDialog(
    title: String,
    description: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var password by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                Text(description, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("密码（可选）") },
                    singleLine = true,
                    visualTransformation = if (visible) androidx.compose.ui.text.input.VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = { visible = !visible }) {
                            Icon(
                                if (visible) Icons.Outlined.LockOpen else Icons.Outlined.Lock,
                                contentDescription = if (visible) "隐藏密码" else "显示密码"
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(password) }) { Text(confirmLabel) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}

private fun formatSize(bytes: Long): String = when {
    bytes > 1024 * 1024 -> String.format(Locale.CHINA, "%.1f MB", bytes / 1024.0 / 1024.0)
    bytes > 1024 -> String.format(Locale.CHINA, "%.0f KB", bytes / 1024.0)
    else -> "$bytes B"
}
