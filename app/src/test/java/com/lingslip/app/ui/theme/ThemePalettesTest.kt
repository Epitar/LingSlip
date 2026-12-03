package com.lingslip.app.ui.theme

import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 校验四套主题配色（含青苓笺默认主题）的完整性与可切换基础数据。 */
class ThemePalettesTest {

    @Test
    fun threeThemeFamiliesAreAvailable() {
        assertEquals(4, ThemeFamily.entries.size)
        assertEquals("青苓", ThemeFamily.QINGLING.label)
        assertEquals("莫奈", ThemeFamily.MONET.label)
        assertEquals("马卡龙", ThemeFamily.MACARON.label)
        assertEquals("莫兰迪", ThemeFamily.MORANDI.label)
    }

    @Test
    fun everyFamilyHasPresets() {
        ThemeFamily.entries.forEach { family ->
            val presets = Palettes.all.filter { it.family == family }
            assertTrue("${family.label} 至少应有 1 套配色", presets.isNotEmpty())
            assertTrue("${family.label} 的配色 id 不应重复", presets.map { it.id }.distinct().size == presets.size)
        }
        assertEquals(10, Palettes.qinglingSeries.size)
        assertEquals(10, Palettes.all.count { it.family == ThemeFamily.QINGLING })
        assertEquals(10, Palettes.monet.size)
        assertEquals(10, Palettes.macaron.size)
        assertEquals(10, Palettes.morandi.size)
    }

    @Test
    fun allPresetsProducesDistinctLightAndDarkSchemes() {
        Palettes.all.forEach { preset ->
            val light = ThemeColors.lightScheme(preset)
            val dark = ThemeColors.darkScheme(preset)
            assertNotEquals("${preset.id} 的浅色与深色主色应不同", light.primary, dark.primary)
            assertTrue("${preset.id} 的浅色背景应较亮", light.surface.luminance() > dark.surface.luminance())
        }
    }

    @Test
    fun qinglingSeriesStaysInBlueGreenPurpleRange() {
        Palettes.qinglingSeries.forEach { preset ->
            assertEquals(ThemeFamily.QINGLING, preset.family)
            assertTrue("${preset.id} 色相应在蓝绿紫区间", preset.primaryHue in 140f..300f)
            assertEquals("青苓·初笺", Palettes.qinglingSeries.first().label)
        }
        assertEquals(10, Palettes.qinglingSeries.map { it.id }.distinct().size)
        assertEquals(10, Palettes.qinglingSeries.map { it.label }.distinct().size)
    }

    @Test
    fun qinglingSeriesMeetsContrastBaseline() {
        fun contrast(a: androidx.compose.ui.graphics.Color, b: androidx.compose.ui.graphics.Color): Double {
            val la = a.luminance().toDouble()
            val lb = b.luminance().toDouble()
            val hi = maxOf(la, lb)
            val lo = minOf(la, lb)
            return (hi + 0.05) / (lo + 0.05)
        }
        Palettes.qinglingSeries.forEach { preset ->
            val light = ThemeColors.lightScheme(preset)
            val dark = ThemeColors.darkScheme(preset)
            assertTrue("${preset.id} 主色白字对比度不足", contrast(light.primary, light.onPrimary) >= 4.5)
            assertTrue("${preset.id} 容器文字对比度不足", contrast(light.primaryContainer, light.onPrimaryContainer) >= 7.0)
            assertTrue("${preset.id} 深色主色对比度不足", contrast(dark.primary, dark.onPrimary) >= 7.0)
            assertTrue("${preset.id} 深色容器对比度不足", contrast(dark.primaryContainer, dark.onPrimaryContainer) >= 4.5)
        }
    }

    @Test
    fun byIdFallsBackToDefaultPreset() {
        assertEquals(Palettes.qingling, Palettes.byId("不存在的配色"))
        Palettes.all.forEach { assertEquals(it, Palettes.byId(it.id)) }
    }

    @Test
    fun onlyMonetDynamicUsesSystemDynamicColor() {
        val dynamicPresets = Palettes.allWithDynamic.filter { it.dynamic }
        assertEquals(1, dynamicPresets.size)
        assertEquals("monet_dynamic", dynamicPresets.first().id)
        assertTrue(Palettes.all.none { it.dynamic })
    }
}
