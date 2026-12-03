package com.lingslip.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.lingslip.app.LingSlipApp
import com.lingslip.app.data.RecordDetail
import com.lingslip.app.data.SearchHit
import com.lingslip.app.ui.EmptyState
import com.lingslip.app.ui.MainNavigationBar
import com.lingslip.app.ui.SectionTitle
import com.lingslip.app.ui.formatDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(app: LingSlipApp, nav: NavController) {
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("all") }
    var results by remember { mutableStateOf<List<SearchHit>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var selectedTagIds by remember { mutableStateOf<List<Long>>(emptyList()) }
    var tagRecords by remember { mutableStateOf<List<RecordDetail>>(emptyList()) }

    val tags by app.repository.observeTags().collectAsStateWithLifecycle(emptyList())
    val recent by app.repository.records.observeRecent(12).collectAsStateWithLifecycle(emptyList())

    LaunchedEffect(query) {
        if (query.isBlank()) {
            results = emptyList()
            loading = false
            return@LaunchedEffect
        }
        loading = true
        delay(180)
        results = withContext(Dispatchers.IO) {
            runCatching { app.repository.search(query) }.getOrDefault(emptyList())
        }
        loading = false
    }

    LaunchedEffect(selectedTagIds) {
        if (selectedTagIds.isEmpty()) {
            tagRecords = emptyList()
            return@LaunchedEffect
        }
        loading = true
        tagRecords = withContext(Dispatchers.IO) {
            runCatching { app.repository.recordsForTags(selectedTagIds) }.getOrDefault(emptyList())
        }
        loading = false
    }

    val filtered = results.filter { filter == "all" || it.kind == filter }
    // 文字 + 标签：在标签交集结果上再按关键词过滤，保持严格 AND。
    val tagFiltered = com.lingslip.app.data.SearchLock.filter(tagRecords, query)
    // 搜索框中命中的标签可直接加入筛选（满足「搜索到的标签可加入筛选」）。
    val matchedTags = if (query.isBlank()) emptyList() else tags.filter { it.tag.name.contains(query.trim(), true) }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("搜索", fontWeight = FontWeight.SemiBold) })
        },
        bottomBar = { MainNavigationBar(nav, "search") }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                placeholder = { Text("搜索医生、患者、病历内容或标签") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) { Icon(Icons.Outlined.Close, contentDescription = "清除") }
                    }
                },
                singleLine = true
            )

            if (tags.isNotEmpty()) {
                LazyRow(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item {
                        Text(
                            "标签",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 4.dp, end = 2.dp)
                        )
                    }
                    items(tags, key = { it.tag.id }) { row ->
                        val on = selectedTagIds.contains(row.tag.id)
                        FilterChip(
                            selected = on,
                            onClick = {
                                selectedTagIds = if (on) selectedTagIds - row.tag.id else selectedTagIds + row.tag.id
                            },
                            label = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(row.tag.name)
                                    if (row.recordCount > 0) {
                                        Box(
                                            Modifier
                                                .clip(RoundedCornerShape(50))
                                                .background(MaterialTheme.colorScheme.secondaryContainer)
                                                .padding(horizontal = 6.dp, vertical = 1.dp)
                                        ) {
                                            Text(
                                                row.recordCount.toString(),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                        }
                                    }
                                }
                            }
                        )
                    }
                    if (selectedTagIds.isNotEmpty()) {
                        item {
                            TextButton(onClick = { selectedTagIds = emptyList() }) { Text("清除") }
                        }
                    }
                }
            }

            if (selectedTagIds.isEmpty()) Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(selected = filter == "all", onClick = { filter = "all" }, label = { Text("全部") })
                FilterChip(selected = filter == "teacher", onClick = { filter = "teacher" }, label = { Text("医生") })
                FilterChip(selected = filter == "patient", onClick = { filter = "patient" }, label = { Text("患者") })
                FilterChip(selected = filter == "record", onClick = { filter = "record" }, label = { Text("病历") })
            }

            if (matchedTags.isNotEmpty()) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Outlined.Sell, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                    Text("加入筛选：", style = MaterialTheme.typography.labelSmall)
                    LazyRow(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(matchedTags, key = { it.tag.id }) { row ->
                            FilterChip(
                                selected = selectedTagIds.contains(row.tag.id),
                                onClick = {
                                    if (!selectedTagIds.contains(row.tag.id)) selectedTagIds = selectedTagIds + row.tag.id
                                },
                                label = { Text(row.tag.name) }
                            )
                        }
                    }
                }
            }

            when {
                loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                selectedTagIds.isNotEmpty() -> {
                    if (tagFiltered.isEmpty()) {
                        EmptyState(
                            icon = Icons.Outlined.Sell,
                            title = if (query.isBlank()) "没有同时带有这些标签的病历" else "没有同时满足标签与关键词的病历",
                            hint = "标签筛选取交集：只显示包含全部已选标签的病历。"
                        )
                    } else {
                        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                            Spacer(Modifier.height(6.dp))
                            SectionTitle("标签筛选 · ${tagFiltered.size} 份" + if (query.isBlank()) "" else " · 含「${query.trim()}」")
                            LazyColumn(Modifier.fillMaxWidth()) {
                                items(tagFiltered, key = { it.record.id }) { detail ->
                                    RecordBrief(detail) { nav.navigate("record/${detail.record.id}") }
                                }
                            }
                        }
                    }
                }
                query.isBlank() -> Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                    if (recent.isNotEmpty()) {
                        Spacer(Modifier.height(14.dp))
                        SectionTitle("最近病历")
                        LazyColumn(Modifier.fillMaxWidth()) {
                            items(recent, key = { it.record.id }) { detail ->
                                RecordBrief(detail) { nav.navigate("record/${detail.record.id}") }
                            }
                        }
                    }
                }
                filtered.isEmpty() -> EmptyState(
                    icon = Icons.Outlined.Search,
                    title = "没有找到相关记录",
                    hint = "试试患者姓名、医生姓名、症状或标签关键词"
                )
                else -> LazyColumn(Modifier.fillMaxSize()) {
                    items(filtered, key = { it.kind + it.id }) { hit ->
                        SearchHitCard(hit) {
                            when (hit.kind) {
                                "teacher" -> nav.navigate("teacher/${hit.teacherId}")
                                "patient" -> nav.navigate("patient/${hit.patientId}")
                                else -> nav.navigate("record/${hit.recordId}")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecordBrief(detail: RecordDetail, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(
                detail.record.title.ifBlank { "未命名病历" },
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                "${detail.teacherName} · ${detail.patientName} · ${formatDate(detail.record.visitTime)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SearchHitCard(hit: SearchHit, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 3.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
            Icon(
                imageVector = when (hit.kind) {
                    "teacher" -> Icons.Outlined.Person
                    "patient" -> Icons.Outlined.Person
                    else -> Icons.Outlined.Description
                },
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.size(10.dp))
            Column(Modifier.weight(1f)) {
                Text(hit.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
                Text(
                    hit.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (hit.snippet.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        hit.snippet,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
