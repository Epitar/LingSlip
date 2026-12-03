package com.lingslip.app.ui.screens

import com.lingslip.app.ui.components.AddFab
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.lingslip.app.LingSlipApp
import com.lingslip.app.data.TagWithCount
import com.lingslip.app.ui.ConfirmDialog
import com.lingslip.app.ui.EmptyState
import com.lingslip.app.ui.TextInputDialog
import kotlinx.coroutines.launch
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue

/**
 * 标签库：可新增、重命名、删除标签。
 *
 * 删除标签只解除与病历的关联，不会改动病历正文；标签库包含当前没有被引用的标签，
 * 便于提前整理。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TagLibraryScreen(app: LingSlipApp, nav: NavController) {
    val tags by app.repository.tags.observeLibrary().collectAsStateWithLifecycle(emptyList())
    val scope = rememberCoroutineScope()
    var showAdd by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf<TagWithCount?>(null) }
    var deleting by remember { mutableStateOf<TagWithCount?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("标签管理", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = { nav.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回")
                    }
                }
            )
        },
        floatingActionButton = {
            AddFab(onClick = { showAdd = true }, contentDescription = "新建标签")
        }
    ) { padding ->
        if (tags.isEmpty()) {
            Column(Modifier.fillMaxSize().padding(padding)) {
                EmptyState(
                    icon = Icons.Outlined.Sell,
                    title = "还没有标签",
                    hint = "",
                    actionLabel = "新建标签",
                    onAction = { showAdd = true }
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(tags, key = { it.tag.id }) { row ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Outlined.Sell,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(row.tag.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    if (row.recordCount > 0) "${row.recordCount} 份病历使用" else "暂未使用",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { renaming = row }) {
                                Icon(Icons.Outlined.Edit, contentDescription = "重命名")
                            }
                            IconButton(onClick = { deleting = row }) {
                                Icon(
                                    Icons.Outlined.Delete,
                                    contentDescription = "删除标签",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        TextInputDialog(
            title = "新建标签",
            label = "标签名",
            helper = "创建后可在病历编辑页一键选择",
            onDismiss = { showAdd = false },
            onConfirm = { input ->
                val name = input.trim()
                if (name.isNotEmpty()) {
                    scope.launch { runCatching { app.repository.addTag(name) } }
                }
                showAdd = false
            }
        )
    }

    renaming?.let { row ->
        TextInputDialog(
            title = "重命名标签",
            label = "标签名",
            initial = row.tag.name,
            onDismiss = { renaming = null },
            onConfirm = { input ->
                val name = input.trim()
                if (name.isNotEmpty() && name != row.tag.name) {
                    scope.launch { runCatching { app.repository.renameTag(row.tag.id, name) } }
                }
                renaming = null
            }
        )
    }

    deleting?.let { row ->
        ConfirmDialog(
            title = "删除标签",
            message = "将从 ${row.recordCount} 份病历上移除「${row.tag.name}」，病历正文不会被修改。",
            confirmLabel = "删除",
            destructive = true,
            onDismiss = { deleting = null },
            onConfirm = {
                scope.launch { app.repository.deleteTag(row.tag.id) }
                deleting = null
            }
        )
    }
}
