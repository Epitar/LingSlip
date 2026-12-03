package com.lingslip.app.data

/**
 * 回收站恢复计划的纯逻辑实现，便于单元测试。
 *
 * 规则（用户需求）：
 * 1. 恢复任意条目时，若其上级仍在回收站，必须先恢复上级；
 * 2. 上级已被彻底删除时，返回失败并提示；
 * 3. 恢复医生会连带其名下仍处于删除状态的患者与病历；恢复患者连带其病历；
 * 4. 恢复病历只恢复自身，但必须先把上级链补回来。
 */
enum class TrashKind { TEACHER, PATIENT, RECORD, TEMPLATE }

data class TrashNode(
    val kind: TrashKind,
    val id: Long,
    val parentId: Long?,
    val deleted: Boolean
)

data class RestorePlan(
    val teacherIds: List<Long> = emptyList(),
    val patientIds: List<Long> = emptyList(),
    val recordIds: List<Long> = emptyList(),
    val templateIds: List<Long> = emptyList(),
    val failures: List<String> = emptyList()
) {
    val restoreCount: Int get() = teacherIds.size + patientIds.size + recordIds.size + templateIds.size
}

object TrashPlanner {

    const val MISSING_PARENT_MESSAGE = "上级已被彻底删除，无法恢复"

    fun plan(selected: List<Pair<TrashKind, Long>>, nodes: List<TrashNode>): RestorePlan {
        val byKind = nodes.groupBy { it.kind }
        val teacherMap = byKind[TrashKind.TEACHER].orEmpty().associateBy { it.id }
        val patientMap = byKind[TrashKind.PATIENT].orEmpty().associateBy { it.id }
        val recordMap = byKind[TrashKind.RECORD].orEmpty().associateBy { it.id }
        val templateMap = byKind[TrashKind.TEMPLATE].orEmpty().associateBy { it.id }

        val teachers = LinkedHashSet<Long>()
        val patients = LinkedHashSet<Long>()
        val records = LinkedHashSet<Long>()
        val templates = LinkedHashSet<Long>()
        val failures = mutableListOf<String>()

        fun chainOfRecord(record: TrashNode): Boolean {
            val patient = patientMap[record.parentId] ?: run {
                failures += MISSING_PARENT_MESSAGE
                return false
            }
            val teacher = teacherMap[patient.parentId] ?: run {
                failures += MISSING_PARENT_MESSAGE
                return false
            }
            if (patient.deleted) {
                patients += patient.id
                if (teacher.deleted) teachers += teacher.id
            } else if (teacher.deleted) {
                teachers += teacher.id
            }
            records += record.id
            return true
        }

        fun chainOfPatient(patient: TrashNode): Boolean {
            val teacher = teacherMap[patient.parentId] ?: run {
                failures += MISSING_PARENT_MESSAGE
                return false
            }
            if (teacher.deleted) teachers += teacher.id
            patients += patient.id
            return true
        }

        selected.forEach { (kind, id) ->
            when (kind) {
                TrashKind.TEACHER -> {
                    val node = teacherMap[id] ?: return@forEach
                    teachers += node.id
                }
                TrashKind.PATIENT -> {
                    val node = patientMap[id] ?: return@forEach
                    if (!chainOfPatient(node)) return@forEach
                }
                TrashKind.RECORD -> {
                    val node = recordMap[id] ?: return@forEach
                    if (!chainOfRecord(node)) return@forEach
                }
                TrashKind.TEMPLATE -> {
                    val node = templateMap[id] ?: return@forEach
                    templates += node.id
                }
            }
        }

        // 级联：恢复医生/患者时，把其下仍处于删除状态的子节点一并恢复，保证树完整。
        if (teachers.isNotEmpty()) {
            nodes.filter { it.kind == TrashKind.PATIENT && it.deleted && it.parentId in teachers }
                .forEach { patients += it.id }
        }
        if (patients.isNotEmpty()) {
            nodes.filter { it.kind == TrashKind.RECORD && it.deleted && it.parentId in patients }
                .forEach { records += it.id }
        }

        return RestorePlan(
            teacherIds = teachers.toList(),
            patientIds = patients.toList(),
            recordIds = records.toList(),
            templateIds = templates.toList(),
            failures = failures.distinct()
        )
    }
}
