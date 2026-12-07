package com.lingslip.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.lingslip.app.data.NameTag

/**
 * 设置页与处方面板共用的目录条目表单数据。
 *
 * 这里只承载「用户输入」，不触发任何写库/索引副作用；
 * 保存动作由调用方执行，以便设置页保留 updatePinyin / setAliasTags / invalidate 等原逻辑。
 */
data class CatalogDraft(
    val name: String = "",
    val aliases: List<NameTag> = emptyList(),
    val brands: List<NameTag> = emptyList(),
    val pinyin: String = "",
    val category: String = "",
    val decoction: String = "",
    val form: String = "",
    val spec: String = "",
    val amount: String = ""
)

/**
 * 四大数据集（中药/西药/中成药/腧穴）的统一字段区。
 *
 * - 中药：功效分类、特殊煎法（均可自定义）；
 * - 西药/中成药：类别、常用剂型（均可自定义）、规格、数量；
 * - 腧穴：所属经络（可自定义）。
 */
@Composable
fun CatalogEntryFields(
    kind: String,
    draft: CatalogDraft,
    onDraftChange: (CatalogDraft) -> Unit,
    categories: List<String> = emptyList(),
    decoctions: List<String> = emptyList(),
    forms: List<String> = emptyList(),
    showName: Boolean = true,
    onEditPinyin: () -> Unit = {},
    onEditTag: (Boolean, Int) -> Unit = { _, _ -> }
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (showName) {
            OutlinedTextField(
                value = draft.name,
                onValueChange = { onDraftChange(draft.copy(name = it)) },
                singleLine = true,
                label = { Text("名称") },
                modifier = Modifier.fillMaxWidth()
            )
        }

        AliasTagField(
            label = "别名",
            tags = draft.aliases,
            onTagsChange = { onDraftChange(draft.copy(aliases = it)) },
            onTagClick = { index -> onEditTag(false, index) }
        )

        when (kind) {
            "herb" -> {
                CategoryPickerField(
                    label = "功效分类",
                    value = draft.category,
                    options = categories,
                    onValueChange = { onDraftChange(draft.copy(category = it)) },
                    placeholder = "留空保存为「其他」"
                )
                CategoryPickerField(
                    label = "特殊煎法（可选）",
                    value = draft.decoction,
                    options = decoctions,
                    onValueChange = { onDraftChange(draft.copy(decoction = it)) },
                    placeholder = "留空表示不限制"
                )
            }

            "western", "patent" -> {
                CategoryPickerField(
                    label = "类别",
                    value = draft.category,
                    options = categories,
                    onValueChange = { onDraftChange(draft.copy(category = it)) },
                    placeholder = if (kind == "patent") "例如：解表类" else "例如：抗感染药"
                )
                CategoryPickerField(
                    label = "常用剂型",
                    value = draft.form,
                    options = forms,
                    onValueChange = { onDraftChange(draft.copy(form = it)) },
                    placeholder = "例如：片剂 / 胶囊 / 口服液"
                )
                OutlinedTextField(
                    value = draft.spec,
                    onValueChange = { onDraftChange(draft.copy(spec = it)) },
                    singleLine = true,
                    label = { Text("规格") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = draft.amount,
                    onValueChange = { onDraftChange(draft.copy(amount = it)) },
                    singleLine = true,
                    label = { Text("数量 / 总量") },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            "acupoint" -> {
                CategoryPickerField(
                    label = "所属经络",
                    value = draft.category,
                    options = categories,
                    onValueChange = { onDraftChange(draft.copy(category = it)) },
                    placeholder = "留空保存为「自定义」"
                )
            }
        }
    }
}

/**
 * 带标题与保存/取消的完整表单。
 *
 * 使用全屏 Dialog 而非 AlertDialog，以便内部可以安全地叠加
 * [CategoryPickerBottomSheet]（独立的 BottomSheet 窗口需要足够的宿主空间）。
 */
@Composable
fun CatalogEntryFormDialog(
    kind: String,
    title: String,
    initial: CatalogDraft,
    onDismiss: () -> Unit,
    onConfirm: (CatalogDraft) -> Unit,
    categories: List<String> = emptyList(),
    decoctions: List<String> = emptyList(),
    forms: List<String> = emptyList(),
    onEditPinyin: () -> Unit = {},
    onEditTag: (Boolean, Int) -> Unit = { _, _ -> },
    draft: CatalogDraft = initial,
    onDraftChange: (CatalogDraft) -> Unit = {},
    confirmLabel: String = "保存",
    nameEditable: Boolean = true,
    titleAction: (@Composable () -> Unit)? = null
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.32f))
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .heightIn(max = 620.dp)
            ) {
                Column(Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        titleAction?.invoke()
                    }
                    Spacer(Modifier.height(8.dp))
                    Column(
                        Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CatalogEntryFields(
                            kind = kind,
                            draft = draft,
                            onDraftChange = onDraftChange,
                            categories = categories,
                            decoctions = decoctions,
                            forms = forms,
                            showName = nameEditable,
                            onEditPinyin = onEditPinyin,
                            onEditTag = onEditTag
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = onDismiss) { Text("取消") }
                        TextButton(
                            onClick = { onConfirm(draft) },
                            enabled = !nameEditable || draft.name.isNotBlank()
                        ) { Text(confirmLabel) }
                    }
                }
            }
        }
    }
}

/** 名称行的说明文字（给处方面板的快捷新建用）。 */
@Composable
fun CatalogFormHint(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        modifier = Modifier.padding(top = 2.dp)
    )
}
