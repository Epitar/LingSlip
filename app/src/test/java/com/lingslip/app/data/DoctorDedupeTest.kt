package com.lingslip.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DoctorDedupeTest {

    @Test
    fun `both empty traits count as the same doctor`() {
        assertTrue(DoctorDedupe.isSameDoctor(DoctorTraits(), DoctorTraits()))
    }

    @Test
    fun `identical traits count as the same doctor`() {
        val a = DoctorTraits("内科", "门诊三楼", "周一上午")
        val b = DoctorTraits(" 内科 ", "门诊三楼", "周一上午 ")
        assertTrue(DoctorDedupe.isSameDoctor(a, b))
    }

    @Test
    fun `different department keeps doctors apart`() {
        val a = DoctorTraits("内科", "门诊三楼", "周一上午")
        val b = DoctorTraits("外科", "门诊三楼", "周一上午")
        assertFalse(DoctorDedupe.isSameDoctor(a, b))
    }

    @Test
    fun `one side empty is not the same`() {
        assertFalse(DoctorDedupe.isSameDoctor(DoctorTraits(), DoctorTraits("内科")))
    }

    @Test
    fun `reason distinguishes empty and equal cases`() {
        assertEquals("双方出诊信息均为空", DoctorDedupe.reason(DoctorTraits(), DoctorTraits()))
        assertEquals(
            "出诊科室、地点、时间完全相同",
            DoctorDedupe.reason(DoctorTraits("内科"), DoctorTraits("内科"))
        )
    }

    @Test
    fun `summary joins only non blank fields`() {
        assertEquals("内科 · 门诊三楼", DoctorTraits("内科", "门诊三楼", "").summary())
        assertEquals("未填写出诊信息", DoctorTraits().summary())
    }
}
