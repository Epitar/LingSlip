package com.lingslip.app.data

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** 跟诊老师：数据层级第一级。 */
@Entity(tableName = "teachers", indices = [Index("name"), Index("isInInbox")])
data class TeacherEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val note: String = "",
    /** 出诊地点 */
    @ColumnInfo(defaultValue = "''")
    val clinic: String = "",
    /** 出诊时间，如「周三上午」 */
    @ColumnInfo(defaultValue = "''")
    val schedule: String = "",
    /** 出诊科室 */
    @ColumnInfo(defaultValue = "''")
    val department: String = "",
    /** 职称 / 职务 */
    @ColumnInfo(defaultValue = "''")
    val title: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val deletedAt: Long? = null,
    /** 同一次级联删除的批次号，用于整体恢复 */
    val deletedBatch: String? = null,
    /** true 表示该医生属于分享收件箱，不进入主列表 */
    @ColumnInfo(defaultValue = "0") val isInInbox: Boolean = false,
    /** 收件箱导入批次，对应 inbox_items.id */
    val inboxBatch: String? = null
)

/** 患者：隶属于某位老师。 */
@Entity(
    tableName = "patients",
    indices = [Index("teacherId"), Index("name"), Index("teacherId", "name"), Index("isInInbox")],
    foreignKeys = [
        ForeignKey(
            entity = TeacherEntity::class,
            parentColumns = ["id"],
            childColumns = ["teacherId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class PatientEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val teacherId: Long,
    val name: String,
    val gender: String = "",
    val age: String = "",
    val note: String = "",
    /** 就诊科室（可选）。 */
    @ColumnInfo(defaultValue = "''") val department: String = "",
    /** 病房 / 床号（可选）。 */
    @ColumnInfo(defaultValue = "''") val wardBed: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val deletedAt: Long? = null,
    val deletedBatch: String? = null,
    @ColumnInfo(defaultValue = "0") val isInInbox: Boolean = false,
    val inboxBatch: String? = null
)

/** 每次就诊病历：隶属于某位老师与某位患者，正文为 Markdown。 */
@Entity(
    tableName = "records",
    indices = [
        Index("patientId"),
        Index("teacherId"),
        Index("visitTime"),
        Index("isInInbox"),
        Index(value = ["teacherId", "deletedAt"])
    ],
    foreignKeys = [
        ForeignKey(
            entity = TeacherEntity::class,
            parentColumns = ["id"],
            childColumns = ["teacherId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = PatientEntity::class,
            parentColumns = ["id"],
            childColumns = ["patientId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class RecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val teacherId: Long,
    val patientId: Long,
    val visitTime: Long,
    val title: String,
    val content: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    /** 最近一次同步到外部 .md 文件的相对路径（老师/患者/文件.md）；为空表示未同步。 */
    val mdPath: String = "",
    val deletedAt: Long? = null,
    val deletedBatch: String? = null,
    @ColumnInfo(defaultValue = "0") val isInInbox: Boolean = false,
    val inboxBatch: String? = null
)

@Entity(tableName = "tags", indices = [Index(value = ["name"], unique = true)])
data class TagEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String
)

@Entity(
    tableName = "record_tags",
    primaryKeys = ["recordId", "tagId"],
    indices = [Index("tagId")],
    foreignKeys = [
        ForeignKey(
            entity = RecordEntity::class,
            parentColumns = ["id"],
            childColumns = ["recordId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = TagEntity::class,
            parentColumns = ["id"],
            childColumns = ["tagId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class RecordTagCrossRef(
    val recordId: Long,
    val tagId: Long
)

/** 自定义模板：保存病历正文结构。 */
@Entity(tableName = "templates", indices = [Index(value = ["name"])])
data class TemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String = "",
    val content: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val deletedAt: Long? = null,
    val deletedBatch: String? = null
)

/** 自定义中药（内置中药之外）。 */
@Entity(tableName = "custom_herbs", indices = [Index(value = ["name"], unique = true)])
data class CustomHerbEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: String = ""
)

/** 自定义剂量单位。 */
@Entity(tableName = "custom_units", indices = [Index(value = ["name"], unique = true)])
data class CustomUnitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String
)

/** 自定义腧穴。 */
@Entity(tableName = "custom_acupoints", indices = [Index(value = ["name"], unique = true)])
data class CustomAcupointEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val meridian: String = "自定义",
    @ColumnInfo(defaultValue = "''")
    val pinyin: String = "",
    @ColumnInfo(defaultValue = "''")
    val pinyinFull: String = "",
    @ColumnInfo(defaultValue = "''")
    val pinyinInitial: String = ""
)

/** 自定义特殊煎煮法。 */
@Entity(tableName = "custom_decoctions", indices = [Index(value = ["name"], unique = true)])
data class CustomDecoctionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String
)

/**
 * 内置目录（中药 / 腧穴 / 单位 / 煎法）的用户覆盖层。
 *
 * 内置数据本身仍来自 assets，不复制、不修改；用户对内置项的改名、默认剂量、
 * 默认煎法、隐藏等操作只写在这张表里，查询时叠加覆盖。这样 assets 升级不会
 * 覆盖用户设置，删除内置项也不会影响历史病历里的既有文本。
 */
@Entity(tableName = "catalog_overrides", primaryKeys = ["kind", "name"])
data class CatalogOverrideEntity(
    /** herb | acupoint | unit | decoction */
    val kind: String,
    val name: String,
    val alias: String = "",
    val defaultDose: String = "",
    val decoction: String = "",
    /** 西药剂型（kind = western 时使用） */
    @ColumnInfo(defaultValue = "''")
    val form: String = "",
    /** 西药规格 */
    @ColumnInfo(defaultValue = "''")
    val spec: String = "",
    /** 西药默认数量 / 总量 */
    @ColumnInfo(defaultValue = "''")
    val amount: String = "",
    /** 中药功效分类 / 腧穴所属经络（覆盖内置展示） */
    @ColumnInfo(defaultValue = "''")
    val category: String = "",
    /** 用户手动维护的拼音（全拼/首字母），为空时用系统/内置拼音 */
    @ColumnInfo(defaultValue = "''")
    val pinyin: String = "",
    /** 归一化全拼（baizhu），用于全拼前缀匹配 */
    @ColumnInfo(defaultValue = "''")
    val pinyinFull: String = "",
    /** 首字母串（bz），用于严格首字母匹配 */
    @ColumnInfo(defaultValue = "''")
    val pinyinInitial: String = "",
    val hidden: Boolean = false,
    /** 内置条目的“删除”标记：列表与选择器不再出现，可通过“恢复默认”找回 */
    @ColumnInfo(defaultValue = "0")
    val deleted: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

// ---------- 查询用投影 ----------

/** 自定义西药。内置西药来自 assets，自定义项单独存这张表。 */
@Entity(tableName = "custom_meds", indices = [Index(value = ["name"], unique = true)])
data class CustomMedEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    @ColumnInfo(defaultValue = "''")
    val form: String = "",
    @ColumnInfo(defaultValue = "''")
    val spec: String = "",
    @ColumnInfo(defaultValue = "''")
    val amount: String = "",
    @ColumnInfo(defaultValue = "'自定义'")
    val category: String = "自定义",
    @ColumnInfo(defaultValue = "''")
    val pinyin: String = "",
    @ColumnInfo(defaultValue = "''")
    val pinyinFull: String = "",
    @ColumnInfo(defaultValue = "''")
    val pinyinInitial: String = "",
    /** western = 西药，patent = 中成药 */
    @ColumnInfo(defaultValue = "'western'")
    val kind: String = "western"
)

/**
 * 处方草稿：同一病历内未插入的已选中药 / 腧穴 / 西药。
 * 主键 (recordId, kind)，kind = herb / acupoint / western。
 */
@Entity(tableName = "prescription_drafts", primaryKeys = ["recordId", "kind"])
data class PrescriptionDraftEntity(
    val recordId: Long,
    val kind: String,
    val payload: String,
    @ColumnInfo(defaultValue = "0")
    val updatedAt: Long = System.currentTimeMillis()
)

/** 回收站条目：type = teacher / patient / record / template。 */
data class TrashItem(
    val type: String,
    val id: Long,
    val title: String,
    val subtitle: String,
    val deletedAt: Long,
    val batch: String
)

/**
 * 多别名：一个内置/自定义条目可以拥有任意数量的别名（含英文名）。
 * 与 `catalog_overrides.alias`（v7 的单别名字段）并存，后者仅作为旧备份的兼容回退。
 */
@Entity(
    tableName = "catalog_aliases",
    primaryKeys = ["kind", "name", "alias"],
    indices = [Index(value = ["kind", "name"])]
)
data class CatalogAliasEntity(
    val kind: String,
    val name: String,
    val alias: String,
    /** 空格的音节拼音，例如 "en bi pu"；为空时由运行时按汉字推导。 */
    @ColumnInfo(defaultValue = "''") val pinyin: String = ""
)

/** 分享收件箱：外部分享包先落这里，不直接污染主列表。 */
@Entity(tableName = "inbox_items", indices = [Index(value = ["createdAt"])])
data class InboxItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fileName: String,
    val displayName: String,
    val packagePath: String,
    /** JSON: doctors / patients / records / tags */
    val counts: String = "{}",
    val createdAt: Long = System.currentTimeMillis(),
    /** pending = 待处理，moved = 已移入主列表 */
    val status: String = "pending"
)

data class NameRow(val id: Long, val name: String)

data class PatientNameRow(val id: Long, val name: String, val teacherId: Long)

data class RecordTitleRow(val id: Long, val title: String, val teacherId: Long, val patientId: Long)

data class TeacherWithCount(
    @Embedded val teacher: TeacherEntity,
    val patientCount: Int
)

data class PatientWithCount(
    @Embedded val patient: PatientEntity,
    val recordCount: Int,
    val lastVisit: Long?
)

data class RecordDetail(
    @Embedded val record: RecordEntity,
    val patientName: String,
    val teacherName: String
)

data class PatientDetail(
    @Embedded val patient: PatientEntity,
    val teacherName: String
)

data class Stats(
    val teachers: Int,
    val patients: Int,
    val records: Int,
    val templates: Int,
    val tags: Int
)

data class TagWithCount(
    @Embedded val tag: TagEntity,
    val recordCount: Int
)

data class SearchHit(
    val kind: String,
    val id: Long,
    val title: String,
    val subtitle: String,
    val teacherId: Long,
    val patientId: Long,
    val recordId: Long,
    val snippet: String
)

/**
 * ?? / ??????
 *
 * ????assets + custom_meds + ?????????????????????????
 * ?????????????????????assets ???????????
 */
@Entity(
    tableName = "medications",
    indices = [
        Index(value = ["genericName"]),
        Index(value = ["pinyinInitial"]),
        Index(value = ["pinyinCompact"]),
        Index(value = ["kind", "deleted", "hidden"])
    ]
)
data class MedicationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** western = ???patent = ??? */
    val kind: String = "western",
    val genericName: String,
    val englishName: String = "",
    /** ???????????????,???? */
    val brandNames: String = "",
    /** ???????????ma huang? */
    val pinyinSpace: String = "",
    /** ??????????mh? */
    val pinyinInitial: String = "",
    /** ?????????mahuang? */
    val pinyinCompact: String = "",
    /** ?????????????|??? */
    val brandPinyin: String = "",
    val category: String = "",
    val form: String = "",
    val spec: String = "",
    val amount: String = "",
    val builtin: Boolean = false,
    val hidden: Boolean = false,
    val deleted: Boolean = false,
    /** 用户是否手动改过本行：为 true 时增量播种只补空白字段，不覆盖用户输入。 */
    @ColumnInfo(defaultValue = "0") val userEdited: Boolean = false,
    val usageCount: Int = 0,
    val updatedAt: Long = 0
)

