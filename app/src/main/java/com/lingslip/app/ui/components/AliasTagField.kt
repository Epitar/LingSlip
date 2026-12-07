package com.lingslip.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lingslip.app.data.NameTag
import com.lingslip.app.data.Pinyin

/**
 * 统一的别名字段：横向标签 + 下方输入框。
 *
 * 标签可点击（调用方可编辑拼音），右侧 ✕ 删除；输入框回车或点「添加」追加。
 * 不再使用「逗号/顿号分隔」文本，避免中英混排时把多个名称粘成一个音节串。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AliasTagField(
    label: String,
    tags: List<NameTag>,
    onTagsChange: (List<NameTag>) -> Unit,
    modifier: Modifier = Modifier,
    onTagClick: (Int) -> Unit = {},
    inputHint: String = "输入别名"
) {
    var input by remember { mutableStateOf("") }

    fun append(raw: String) {
        val name = raw.trim()
        if (name.isNotEmpty() && tags.none { it.name == name }) {
            onTagsChange(tags + NameTag(name, Pinyin.suggestSyllables(name)))
        }
        input = ""
    }

    Column(modifier.fillMaxWidth()) {
        if (label.isNotBlank()) {
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
        if (tags.isNotEmpty()) {
            FlowRow(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                tags.forEachIndexed { index, tag ->
                    InputChip(
                        selected = false,
                        onClick = { onTagClick(index) },
                        label = { Text(tag.name) },
                        trailingIcon = {
                            Icon(
                                Icons.Outlined.Close,
                                contentDescription = "删除" + tag.name,
                                modifier = Modifier
                                    .size(14.dp)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) { onTagsChange(tags.filterIndexed { i, _ -> i != index }) }
                            )
                        }
                    )
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(top = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                singleLine = true,
                label = { Text(inputHint) },
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = { append(input) }) { Text("添加") }
        }
    }
}
