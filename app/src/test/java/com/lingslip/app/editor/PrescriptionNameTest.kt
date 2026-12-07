package com.lingslip.app.editor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** v1.0.1 回归：处方双名制与名称循环顺序。 */
class PrescriptionNameTest {

    @Test
    fun herbItem_usesDisplayNameInCell() {
        val item = PrescriptionItem(
            name = "肉桂",
            dose = "10",
            unit = "g",
            display = "企边桂",
            alternates = "企边桂|桂皮"
        )
        assertEquals("企边桂 10g", item.cellText())
        assertTrue(item.canSwitch)
        assertEquals(2, item.alternateNames.size)
    }

    @Test
    fun herbItem_cyclesGenericAliasGeneric() {
        val item = PrescriptionItem(
            name = "肉桂",
            dose = "10",
            unit = "g",
            display = "企边桂",
            alternates = "企边桂|桂皮"
        )
        val second = item.copy(display = item.nextDisplay())
        assertEquals("桂皮", second.display.ifBlank { second.name })
        val third = second.copy(display = second.nextDisplay())
        assertEquals("肉桂", third.display.ifBlank { third.name })
        // 回到通用名时 display 存空串，便于后续序列化回退。
        assertEquals("", third.display)
        assertFalse(PrescriptionItem("黄芪", "10", "g").canSwitch)
    }

    @Test
    fun westernItem_modeOrder_aliasBrandEnglish() {
        val item = WesternItem(
            name = "阿莫西林",
            english = "Amoxicillin",
            brands = "阿莫仙 Amoxil",
            selectedAlias = "阿莫灵"
        )
        assertEquals("阿莫西林", item.displayName)
        val alias = item.copy(mode = item.nextMode())
        assertEquals(3, alias.mode)
        assertEquals("阿莫灵", alias.displayName)
        val brand = alias.copy(mode = alias.nextMode())
        assertEquals(1, brand.mode)
        assertEquals("阿莫仙", brand.displayName)
        val english = brand.copy(mode = brand.nextMode())
        assertEquals(2, english.mode)
        assertEquals("Amoxicillin", english.displayName)
        assertEquals(0, english.nextMode())
    }

    @Test
    fun westernItem_withoutAlternates_cannotSwitch() {
        val item = WesternItem(name = "维生素C")
        assertFalse(item.canSwitch)
        assertEquals(0, item.nextMode())
    }

    @Test
    fun herbAlternates_exposeSwitchableNames() {
        val item = PrescriptionItem(
            name = "肉桂",
            display = "企边桂",
            alternates = "企边桂|桂皮|肉桂",
            dose = "10",
            unit = "g"
        )
        assertTrue(item.canSwitch)
        assertEquals(listOf("企边桂", "桂皮"), item.alternateNames)
        assertEquals("企边桂 10g", item.cellText())
    }

    @Test
    fun herbWithoutAlternates_cannotSwitch() {
        val item = PrescriptionItem(name = "黄芪", dose = "15", unit = "g")
        assertFalse(item.canSwitch)
        assertTrue(item.alternateNames.isEmpty())
    }

    @Test
    fun nextDisplay_cyclesThroughAliases() {
        val item = PrescriptionItem(
            name = "肉桂",
            display = "企边桂",
            alternates = "企边桂|桂皮",
            dose = "10",
            unit = "g"
        )
        assertEquals("桂皮", item.nextDisplay())
        assertEquals("", item.copy(display = "桂皮").nextDisplay())
    }
}
