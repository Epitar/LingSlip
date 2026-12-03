package com.lingslip.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.MoveToInbox
import androidx.compose.material3.Card
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.lingslip.app.LingSlipApp
import com.lingslip.app.data.InboxItemEntity
import com.lingslip.app.data.ShareManager
import com.lingslip.app.ui.ConfirmDialog
import com.lingslip.app.ui.EmptyState
import com.lingslip.app.ui.formatDateTime
import kotlinx.coroutines.launch
import org.json.JSONObject
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InboxScreen(app: LingSlipApp, nav: NavController) {
    val items by app.repository.inboxList.observeItems().collectAsState(emptyList())
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val share = remember { ShareManager(app) }
    var pendingDelete by remember { mutableStateOf<InboxItemEntity?>(null) }
    var busy by remember { mutableStateOf(false) }

    val receive = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                busy = true
                val r = share.receive(uri)
                val msg = if (r.isSuccess) {
                    val preview = r.getOrThrow()
                    val imported = app.inboxStore.importToInbox(preview.inboxId)
                    imported.fold(
                        { "\u5df2\u5bfc\u5165\u6536\u4ef6\u7bb1\uff0c\u786e\u8ba4\u540e\u53ef\u79fb\u5165\u4e3b\u5217\u8868" },
                        { "\u5bfc\u5165\u5931\u8d25\uff1a" + (it.message ?: "\u672a\u77e5\u9519\u8bef") }
                    )
                } else {
                    "\u5bfc\u5165\u5931\u8d25\uff1a" + (r.exceptionOrNull()?.message ?: "\u672a\u77e5\u9519\u8bef")
                }
                busy = false
                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("分享收件箱") },
                navigationIcon = {
                    IconButton(onClick = { nav.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {}
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { receive.launch(arrayOf("application/zip", "application/json", "application/octet-stream", "*/*")) },
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "接收分享")
            }
        }
    ) { padding ->
        if (items.isEmpty()) {
            Column(Modifier.fillMaxSize().padding(padding)) {
                EmptyState(
                    icon = Icons.Outlined.Inbox,
                    title = "收件箱是空的",
                    hint = "",
                    actionLabel = "接收分享包",
                    onAction = { receive.launch(arrayOf("application/zip", "application/json", "application/octet-stream", "*/*")) }
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Text(
                        "分享包不会自动进入主列表，移入后才会出现在医生/患者下。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                items(items, key = { it.id }) { item ->
                    val counts = runCatching { JSONObject(item.counts) }.getOrDefault(JSONObject())
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                        Column(Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(item.displayName, style = MaterialTheme.typography.titleMedium)
                                if (item.status == "imported") {
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        "已导入",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "医生 ${counts.optInt("doctors")} · 患者 ${counts.optInt("patients")} · 病历 ${counts.optInt("records")} · 附件 ${counts.optInt("files")}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                formatDateTime(item.createdAt),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.outline
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(onClick = {
                                    scope.launch {
                                        busy = true
                                        val r = app.inboxStore.releaseToMain(item.id)
                                        busy = false
                                        Toast.makeText(
                                            context,
                                            r.fold({ "已移入主列表（$it 份病历）" }, { "移入失败：" + (it.message ?: "") }),
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                }) {
                                    Icon(Icons.Outlined.MoveToInbox, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("移入主列表")
                                }
                                TextButton(onClick = { pendingDelete = item }) {
                                    Text("彻底删除", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { item ->
        ConfirmDialog(
            title = "彻底删除分享包",
            message = "将删除收件箱中的分享包及其附件，无法恢复。",
            confirmLabel = "彻底删除",
            destructive = true,
            onDismiss = { pendingDelete = null },
            onConfirm = {
                pendingDelete = null
                scope.launch {
                    app.inboxStore.purge(item.id)
                    Toast.makeText(context, "已彻底删除", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }
}
