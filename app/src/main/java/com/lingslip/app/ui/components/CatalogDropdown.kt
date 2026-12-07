package com.lingslip.app.ui.components

import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Modifier

/**
 * 可输入的下拉框：候选来自「内置 + 自定义 + 覆盖层」去重后的全集，
 * 同时允许用户直接键入一个全新的自定义值。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogDropdown(
    label: String,
    value: String,
    options: List<String>,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    hint: String = "可直接输入自定义值"
) {
    var expanded by remember { mutableStateOf(false) }
    val filtered = remember(value, options) {
        options.filter { it.isNotBlank() }.distinct()
            .filter { value.isBlank() || it.contains(value, ignoreCase = true) }
            .take(60)
    }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = {
                onValueChange(it)
                expanded = true
            },
            label = { Text(label) },
            singleLine = true,
            placeholder = { Text(hint) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryEditable, enabled = true)
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            if (filtered.isEmpty()) {
                DropdownMenuItem(
                    text = { Text(if (value.isBlank()) "暂无候选，可直接输入" else "使用「" + value + "」") },
                    onClick = { expanded = false }
                )
            } else {
                filtered.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option) },
                        onClick = {
                            onValueChange(option)
                            expanded = false
                        }
                    )
                }
                if (value.isNotBlank() && value !in filtered) {
                    DropdownMenuItem(
                        text = { Text("使用自定义值「" + value + "」") },
                        onClick = { expanded = false }
                    )
                }
            }
        }
    }
}
