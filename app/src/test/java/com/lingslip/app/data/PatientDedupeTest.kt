package com.lingslip.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PatientDedupeTest {

    @Test
    fun bothEmptyTraitsCountAsSamePerson() {
        assertTrue(PatientDedupe.isSamePerson(PatientTraits(), PatientTraits()))
        assertTrue(PatientDedupe.reason(PatientTraits(), PatientTraits()).contains("空"))
    }

    @Test
    fun identicalTraitsAreSamePerson() {
        val a = PatientTraits("男", "32", "内科", "3床")
        val b = PatientTraits("男", "32岁", "内科", "3床")
        assertTrue(PatientDedupe.isSamePerson(a, b))
        assertTrue(PatientDedupe.reason(a, b).contains("完全相同"))
    }

    @Test
    fun differentGenderOrAgeIsNotSamePerson() {
        val a = PatientTraits("男", "32", "内科", "")
        assertFalse(PatientDedupe.isSamePerson(a, PatientTraits("女", "32", "内科", "")))
        assertFalse(PatientDedupe.isSamePerson(a, PatientTraits("男", "28", "内科", "")))
    }

    @Test
    fun departmentAndWardDistinguishSameNamePatients() {
        val a = PatientTraits("女", "28", "妇科", "12床")
        assertFalse(PatientDedupe.isSamePerson(a, PatientTraits("女", "28", "内科", "12床")))
        assertEquals("女 · 28岁 · 妇科 · 12床", a.summary())
    }

    @Test
    fun oneEmptyOneFilledIsNotSamePerson() {
        assertFalse(PatientDedupe.isSamePerson(PatientTraits(), PatientTraits("男", "20")))
    }
}
