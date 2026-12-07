package com.lingslip.app.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lingslip.app.LingSlipApp
import com.lingslip.app.data.CatalogLayer
import com.lingslip.app.data.CatalogSorting
import com.lingslip.app.data.SortableEntry

/**
 * 分类候选的唯一数据源：内置页与病历编辑器共用。
 *
 * 数据顺序 = CatalogSorting.categorySequence(kind, 当前该类目全部条目)，
 * 与主界面 FilterChip 完全同源；中药保持「大类 • 子类」层级并按教材顺序。
 */
@Composable
fun rememberCategoryOptions(app: LingSlipApp, kind: String): List<String> {
    val overrides by app.repository.observeCatalogOverrides().collectAsStateWithLifecycle(emptyList())
    val customMeds by app.repository.observeCustomMeds().collectAsStateWithLifecycle(emptyList())
    val customHerbs by app.repository.custom.observeHerbs().collectAsStateWithLifecycle(emptyList())
    val customPoints by app.repository.custom.observeAcupoints().collectAsStateWithLifecycle(emptyList())

    val entries = remember(kind, overrides, customMeds, customHerbs, customPoints) {
        when (kind) {
            "herb" -> CatalogLayer.herbs(app.catalog, overrides, customHerbs)
                .map { SortableEntry(it.name, it.pinyin, it.category) }
            "western" -> CatalogLayer.western(app.catalog, overrides, customMeds)
                .map { SortableEntry(it.name, it.pinyin, it.category) }
            "patent" -> CatalogLayer.patents(app.catalog, overrides, customMeds)
                .map { SortableEntry(it.name, it.pinyin, it.category) }
            "acupoint" -> CatalogLayer.points(app.catalog, overrides, customPoints)
                .map { SortableEntry(it.name, it.pinyin, it.meridian) }
            else -> emptyList()
        }
    }
    val raw = remember(kind, overrides, customMeds, customHerbs, customPoints) {
        CatalogLayer.categories(
            kind = kind,
            catalog = app.catalog,
            overrides = overrides,
            customMeds = customMeds,
            customHerbs = customHerbs,
            customPoints = customPoints
        )
    }
    return remember(kind, raw, entries) {
        CatalogSorting.orderedCategories(
            kind = kind,
            categories = raw,
            sequence = CatalogSorting.categorySequence(kind, entries)
        )
    }
}
