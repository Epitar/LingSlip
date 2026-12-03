package com.lingslip.app.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.lingslip.app.LingSlipApp
import com.lingslip.app.editor.BlockRenderer
import com.lingslip.app.editor.MarkdownCodec

/**
 * 只读使用指南。
 *
 * 内容来自 `assets/guide.md`，直接交给病历编辑器同一套 Markdown 解析（[MarkdownCodec]）与
 * 渲染（[BlockRenderer]）组件，因此标题层级、加粗、斜体、列表、引用、分割线与 GFM 表格
 * 的表现与病历详情页完全一致，不额外维护第二套排版代码。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GuideScreen(app: LingSlipApp, nav: NavHostController) {
    val context = LocalContext.current
    val blocks = remember {
        runCatching {
            val text = context.assets.open("guide.md").bufferedReader().use { it.readText() }
            MarkdownCodec.parse(text)
        }.getOrElse { emptyList() }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("使用指南", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = { nav.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 4.dp)
        ) {
            if (blocks.isEmpty()) {
                Text(
                    "使用指南加载失败，请重新安装应用。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp)
                )
            } else {
                BlockRenderer(blocks = blocks, app = app, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}
