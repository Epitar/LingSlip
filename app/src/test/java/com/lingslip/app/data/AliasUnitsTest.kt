package com.lingslip.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AliasUnitsTest {

    @Test fun mixedAliasSplitsIntoSeparateWords() {
        assertEquals(listOf("阿莫仙", "Amoxil"), AliasUnits.words("阿莫仙 Amoxil"))
    }

    @Test fun gluedMixedAliasAlsoSplits() {
        assertEquals(listOf("阿莫仙", "Amoxil"), AliasUnits.words("阿莫仙Amoxil"))
    }

    @Test fun chineseWordStaysOneAliasButPhoneticUnitsArePerChar() {
        assertEquals(listOf("阿莫仙"), AliasUnits.words("阿莫仙"))
        assertEquals(listOf("阿", "莫", "仙"), AliasUnits.units("阿莫仙"))
    }

    @Test fun englishWordStaysWholeUnit() {
        assertEquals(listOf("Amoxil"), AliasUnits.units("Amoxil"))
        assertEquals(listOf("阿", "莫", "仙", "Amoxil"), AliasUnits.units("阿莫仙 Amoxil"))
    }

    @Test fun flattenDeduplicatesAndKeepsOrder() {
        val out = AliasUnits.flatten(listOf("阿莫仙 Amoxil", "阿莫仙", "Amoxil", "泰诺林"))
        assertEquals(listOf("阿莫仙", "Amoxil", "泰诺林"), out)
    }

    @Test fun delimitersDoNotProduceEmptyUnits() {
        assertTrue(AliasUnits.words("  、，/  ").isEmpty())
        assertTrue(AliasUnits.units("").isEmpty())
    }
}
