package com.lingslip.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        TeacherEntity::class,
        PatientEntity::class,
        RecordEntity::class,
        TagEntity::class,
        RecordTagCrossRef::class,
        TemplateEntity::class,
        CustomHerbEntity::class,
        CustomUnitEntity::class,
        CustomAcupointEntity::class,
        CustomDecoctionEntity::class,
        CatalogOverrideEntity::class,
        CustomMedEntity::class,
        PrescriptionDraftEntity::class,
        MedicationEntity::class,
        CatalogAliasEntity::class,
        InboxItemEntity::class
    ],
    version = 15,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun teacherDao(): TeacherDao
    abstract fun patientDao(): PatientDao
    abstract fun recordDao(): RecordDao
    abstract fun tagDao(): TagDao
    abstract fun templateDao(): TemplateDao
    abstract fun customDataDao(): CustomDataDao
    abstract fun catalogOverrideDao(): CatalogOverrideDao
    abstract fun customMedDao(): CustomMedDao
    abstract fun draftDao(): DraftDao
    abstract fun trashDao(): TrashDao
    abstract fun medicationDao(): MedicationDao
    abstract fun catalogAliasDao(): CatalogAliasDao
    abstract fun inboxDao(): InboxDao
    abstract fun inboxListDao(): InboxListDao
    abstract fun trashCascadeDao(): TrashCascadeDao

    companion object {
        const val NAME = "lingslip.db"

        /**
         * v1 → v2：病历增加外部 .md 同步路径；新增内置目录覆盖层表。
         * 只增列、只增表，不清空任何既有数据。
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE records ADD COLUMN mdPath TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS catalog_overrides (
                        kind TEXT NOT NULL,
                        name TEXT NOT NULL,
                        alias TEXT NOT NULL DEFAULT '',
                        defaultDose TEXT NOT NULL DEFAULT '',
                        decoction TEXT NOT NULL DEFAULT '',
                        hidden INTEGER NOT NULL DEFAULT 0,
                        updatedAt INTEGER NOT NULL DEFAULT 0,
                        PRIMARY KEY(kind, name)
                    )"""
                )
            }
        }

        /**
         * v2 → v3：回收站软删除、老师出诊资料、西药覆盖字段、自定义西药与处方草稿表。
         * 全部为增列 / 增表，旧数据保留。
         */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                listOf("teachers", "patients", "records", "templates").forEach { table ->
                    db.execSQL("ALTER TABLE $table ADD COLUMN deletedAt INTEGER")
                    db.execSQL("ALTER TABLE $table ADD COLUMN deletedBatch TEXT")
                }
                db.execSQL("ALTER TABLE teachers ADD COLUMN clinic TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE teachers ADD COLUMN schedule TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE teachers ADD COLUMN department TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE teachers ADD COLUMN title TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE teachers ADD COLUMN extraFields TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE catalog_overrides ADD COLUMN form TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE catalog_overrides ADD COLUMN spec TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE catalog_overrides ADD COLUMN amount TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS custom_meds (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        form TEXT NOT NULL DEFAULT '',
                        spec TEXT NOT NULL DEFAULT '',
                        amount TEXT NOT NULL DEFAULT '',
                        category TEXT NOT NULL DEFAULT '自定义',
                        pinyin TEXT NOT NULL DEFAULT ''
                    )"""
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_custom_meds_name ON custom_meds(name)")
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS prescription_drafts (
                        recordId INTEGER NOT NULL,
                        kind TEXT NOT NULL,
                        payload TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL DEFAULT 0,
                        PRIMARY KEY(recordId, kind)
                    )"""
                )
            }
        }

        /**
         * v3 → v4：为医生详情页的「本页搜索」增加 (teacherId, deletedAt) 复合索引。
         *
         * 说明：v1.5.0 以 v1.2.0 为基线重建。西药处方依赖的 custom_meds 与
         * prescription_drafts 在 v1.2.0 的 v3 架构中已经存在，因此不需要新建表；
         * 这里只做一次纯索引升级，1→2→3→4 的迁移链保证更早的安装也能平滑升级，
         * 不删除、不重建任何用户数据。
         */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_records_teacherId_deletedAt " +
                        "ON records(teacherId, deletedAt)"
                )
            }
        }

        /**
         * v4 → v5：拼音检索与中成药。
         *
         * - catalog_overrides.pinyin：用户手动维护的拼音；deleted：内置条目“删除”标记。
         * - custom_meds.kind：区分西药（western）与中成药（patent）。
         *
         * 只增列，不重建、不清库；旧数据的拼音为空时由运行时按名称即时生成。
         */
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE catalog_overrides ADD COLUMN pinyin TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE catalog_overrides ADD COLUMN deleted INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE custom_meds ADD COLUMN kind TEXT NOT NULL DEFAULT 'western'")
            }
        }

        /**
         * v5 ? v6??????????
         *
         * pinyinFull ???????baizhu??pinyinInitial ?????bz??
         * ???????????????????????hs????????chishao???
         * ??????????????/? pinyin ?????
         */
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE catalog_overrides ADD COLUMN pinyinFull TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE catalog_overrides ADD COLUMN pinyinInitial TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE custom_meds ADD COLUMN pinyinFull TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE custom_meds ADD COLUMN pinyinInitial TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE custom_acupoints ADD COLUMN pinyin TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE custom_acupoints ADD COLUMN pinyinFull TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE custom_acupoints ADD COLUMN pinyinInitial TEXT NOT NULL DEFAULT ''")
            }
        }


        /**
         * v6 ? v7??? / ???????? medications ????????????
         *
         * ????????????????????????? custom_meds ?????
         */
        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS medications (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        kind TEXT NOT NULL DEFAULT 'western',
                        genericName TEXT NOT NULL,
                        englishName TEXT NOT NULL DEFAULT '',
                        brandNames TEXT NOT NULL DEFAULT '',
                        pinyinSpace TEXT NOT NULL DEFAULT '',
                        pinyinInitial TEXT NOT NULL DEFAULT '',
                        pinyinCompact TEXT NOT NULL DEFAULT '',
                        brandPinyin TEXT NOT NULL DEFAULT '',
                        category TEXT NOT NULL DEFAULT '',
                        form TEXT NOT NULL DEFAULT '',
                        spec TEXT NOT NULL DEFAULT '',
                        amount TEXT NOT NULL DEFAULT '',
                        builtin INTEGER NOT NULL DEFAULT 0,
                        hidden INTEGER NOT NULL DEFAULT 0,
                        deleted INTEGER NOT NULL DEFAULT 0,
                        usageCount INTEGER NOT NULL DEFAULT 0,
                        updatedAt INTEGER NOT NULL DEFAULT 0
                    )"""
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_medications_genericName ON medications(genericName)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_medications_pinyinInitial ON medications(pinyinInitial)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_medications_pinyinCompact ON medications(pinyinCompact)")
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_medications_kind_deleted_hidden " +
                        "ON medications(kind, deleted, hidden)"
                )
                db.execSQL(
                    """INSERT INTO medications(kind, genericName, englishName, brandNames,
                        pinyinSpace, pinyinInitial, pinyinCompact, brandPinyin, category,
                        form, spec, amount, builtin, hidden, deleted, usageCount, updatedAt)
                       SELECT CASE WHEN kind = 'patent' THEN 'patent' ELSE 'western' END,
                              name, '', '', '', '', '', '', category, form, spec, amount,
                              0, 0, 0, 0, 0
                       FROM custom_meds"""
                )
            }
        }

        /**
         * v7 → v8：多别名表、分享收件箱、以及 v1.7.3 列表/去重所需的索引。
         * 旧 `catalog_overrides.alias` 单列保留并拆分为多别名行，旧备份导入后再补偿一次。
         */
        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS catalog_aliases (
                        kind TEXT NOT NULL,
                        name TEXT NOT NULL,
                        alias TEXT NOT NULL,
                        PRIMARY KEY(kind, name, alias)
                    )"""
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_catalog_aliases_kind_name " +
                        "ON catalog_aliases(kind, name)"
                )
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS inbox_items (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        fileName TEXT NOT NULL,
                        displayName TEXT NOT NULL,
                        packagePath TEXT NOT NULL,
                        counts TEXT NOT NULL DEFAULT '{}',
                        createdAt INTEGER NOT NULL DEFAULT 0,
                        status TEXT NOT NULL DEFAULT 'pending'
                    )"""
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_inbox_items_createdAt ON inbox_items(createdAt)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_patients_teacherId_name ON patients(teacherId, name)"
                )
                // 仅加索引，不改表结构；teachers(name) / record_tags(tagId) 在 v1 起即存在。
                db.query("SELECT kind, name, alias FROM catalog_overrides WHERE alias != ''").use { c ->
                    while (c.moveToNext()) {
                        val kind = c.getString(0)
                        val name = c.getString(1)
                        val raw = c.getString(2).orEmpty()
                        raw.split(',', '，', '、', ';', '；')
                            .map { it.trim() }
                            .filter { it.isNotEmpty() }
                            .distinct()
                            .forEach { alias ->
                                db.execSQL(
                                    "INSERT OR REPLACE INTO catalog_aliases(kind, name, alias) VALUES (?, ?, ?)",
                                    arrayOf(kind, name, alias)
                                )
                            }
                    }
                }
            }
        }

        /**
         * v8 → v9：别名支持逐条拼音（Tag 显示与搜索索引使用）。
         * 仅新增一列，旧别名行拼音为空时由运行时按汉字推导。
         */
        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE catalog_aliases ADD COLUMN pinyin TEXT NOT NULL DEFAULT ''")
            }
        }

        /** v10：记录内置药是否被用户手动改过，增量播种时据此保护用户输入。 */
        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE medications ADD COLUMN userEdited INTEGER NOT NULL DEFAULT 0")
            }
        }

        /**
         * v11：分享收件箱隔离。
         *
         * 医生 / 患者 / 病历各加一列 isInInbox（0 主数据，1 收件箱）与导入批次号；
         * 主列表、全局搜索、标签统计、回收站全部只读取 isInInbox = 0 的行。
         * 只增列 + 建索引，旧数据默认 0，不删除、不重建任何用户数据。
         */
        val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                listOf("teachers", "patients", "records").forEach { table ->
                    db.execSQL("ALTER TABLE $table ADD COLUMN isInInbox INTEGER NOT NULL DEFAULT 0")
                    db.execSQL("ALTER TABLE $table ADD COLUMN inboxBatch TEXT")
                    db.execSQL(
                        "CREATE INDEX IF NOT EXISTS index_${table}_isInInbox ON $table(isInInbox)"
                    )
                }
            }
        }

        /**
         * v12：移除医生的「自定义信息」字段。
         *
         * SQLite 在 minSdk 26 上不支持 DROP COLUMN，因此重建 teachers 表：
         * 新表列与实体完全一致（不含 extraFields），复制全部数据后替换旧表。
         */
        /** 12→13：患者新增可选的就诊科室与病房/床号，只加列不清库。 */
        val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE patients ADD COLUMN department TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE patients ADD COLUMN wardBed TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS teachers_new (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        note TEXT NOT NULL,
                        clinic TEXT NOT NULL DEFAULT '',
                        schedule TEXT NOT NULL DEFAULT '',
                        department TEXT NOT NULL DEFAULT '',
                        title TEXT NOT NULL DEFAULT '',
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        deletedAt INTEGER,
                        deletedBatch TEXT,
                        isInInbox INTEGER NOT NULL DEFAULT 0,
                        inboxBatch TEXT
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO teachers_new
                        (id, name, note, clinic, schedule, department, title,
                         createdAt, updatedAt, deletedAt, deletedBatch, isInInbox, inboxBatch)
                    SELECT id, name, note, clinic, schedule, department, title,
                           createdAt, updatedAt, deletedAt, deletedBatch, isInInbox, inboxBatch
                    FROM teachers
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE teachers")
                db.execSQL("ALTER TABLE teachers_new RENAME TO teachers")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_teachers_isInInbox ON teachers(isInInbox)")
            }
        }

    /** 14 → 15：中药功效分类 / 腧穴经络的覆盖字段，仅加列，不重建表。 */
    val MIGRATION_14_15 = object : Migration(14, 15) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE catalog_overrides ADD COLUMN category TEXT NOT NULL DEFAULT ''")
        }
    }

    /** 13 → 14：模板名称允许重复（同名不同说明可并存），唯一索引降级为普通索引。 */
    val MIGRATION_13_14 = object : Migration(13, 14) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("DROP INDEX IF EXISTS index_templates_name")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_templates_name ON templates(name)")
        }
    }

        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, NAME)
                .addMigrations(
                    MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6,
                    MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11,
                    MIGRATION_11_12, MIGRATION_12_13, MIGRATION_13_14, MIGRATION_14_15
                )
                .fallbackToDestructiveMigrationOnDowngrade()
                .build()
    }

}
