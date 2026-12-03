package com.lingslip.app.data

/** 医生防呆比对用的三项特征：出诊科室、地点、时间。 */
data class DoctorTraits(
    val department: String = "",
    val clinic: String = "",
    val schedule: String = ""
) {
    fun normalized(): DoctorTraits = DoctorTraits(
        department.trim(),
        clinic.trim(),
        schedule.trim()
    )

    fun isEmpty(): Boolean = normalized().let { it.department.isEmpty() && it.clinic.isEmpty() && it.schedule.isEmpty() }

    fun summary(): String = listOf(department, clinic, schedule)
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .joinToString(" · ")
        .ifBlank { "未填写出诊信息" }
}

object DoctorDedupe {

    /** 双方特征全空，或三项完全一致，视为同一位医生。 */
    fun isSameDoctor(a: DoctorTraits, b: DoctorTraits): Boolean {
        val left = a.normalized()
        val right = b.normalized()
        if (left.isEmpty() && right.isEmpty()) return true
        return left == right
    }

    /** 供弹窗展示的触发原因。 */
    fun reason(a: DoctorTraits, b: DoctorTraits): String =
        if (a.normalized().isEmpty() && b.normalized().isEmpty()) {
            "双方出诊信息均为空"
        } else {
            "出诊科室、地点、时间完全相同"
        }

    fun traitsOfDisplay(t: DoctorTraits): String =
        listOf(t.department, t.clinic, t.schedule).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { "（未填写特征）" }
}
