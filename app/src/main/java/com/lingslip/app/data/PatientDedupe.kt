package com.lingslip.app.data

/** 判断同名患者是否属于「同一人」的特征快照。 */
data class PatientTraits(
    val gender: String = "",
    val age: String = "",
    val department: String = "",
    val wardBed: String = ""
) {
    fun normalized(): PatientTraits = PatientTraits(
        gender = gender.trim(),
        age = age.trim().removeSuffix("岁"),
        department = department.trim(),
        wardBed = wardBed.trim()
    )

    fun isEmpty(): Boolean =
        gender.isBlank() && age.isBlank() && department.isBlank() && wardBed.isBlank()

    /** 列表副标题：男 · 20岁 · 内科 · 3床 */
    fun summary(): String {
        val parts = mutableListOf<String>()
        if (gender.isNotBlank()) parts += gender.trim()
        if (age.isNotBlank()) parts += age.trim().let { if (it.endsWith("岁")) it else "${it}岁" }
        if (department.isNotBlank()) parts += department.trim()
        if (wardBed.isNotBlank()) parts += wardBed.trim()
        return parts.joinToString(" · ")
    }
}

object PatientDedupe {

    /** 同名患者的两条记录是否应视为同一个人。 */
    fun isSamePerson(a: PatientTraits, b: PatientTraits): Boolean {
        val x = a.normalized()
        val y = b.normalized()
        if (x.isEmpty() && y.isEmpty()) return true
        return x == y
    }

    /** 触发拦截的原因，用于弹窗文案。 */
    fun reason(a: PatientTraits, b: PatientTraits): String {
        val x = a.normalized()
        val y = b.normalized()
        return if (x.isEmpty() && y.isEmpty()) "双方特征均为空" else "性别、年龄、科室、床号完全相同"
    }
}
