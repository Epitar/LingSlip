package com.lingslip.app.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.util.Locale
/**
 * 西药数据的读写入口：数据库 + 内存索引 + 首次播种。
 *
 * 索引只在数据变化时重建，查询与构建都在 [Dispatchers.Default] 执行，
 * 主线程不与字符串匹配打交道。
 */
class MedStore(private val database: AppDatabase) {

    private val dao get() = database.medicationDao()

    private val cache = HashMap<String, MedIndex>()

    private val mutex = Mutex()

    fun observeAll(): Flow<List<MedicationEntity>> = dao.observeAll()

    /**
     * 把历史「商品名」并入别名，并把 medications 的 brand 列降级为别名检索缓存。
     * 幂等：别名已存在时不会重复插入。
     */
    suspend fun mergeBrandsIntoAliases() {
        val aliasDao = database.catalogAliasDao()
        for (med in dao.withBrands()) {
            val kind = med.kind
            val existing = aliasDao.forEntry(kind, med.genericName).map { it.alias }.toSet()
            val rows = ArrayList<CatalogAliasEntity>()
            for (brand in med.brandNames.split(',', '，')) {
                val name = brand.trim()
                if (name.isEmpty() || name in existing) continue
                rows += CatalogAliasEntity(
                    kind = kind,
                    name = med.genericName,
                    alias = name,
                    pinyin = Polyphone.spaceOf(Polyphone.syllables(name))
                )
            }
            if (rows.isNotEmpty()) aliasDao.insert(rows)
            val merged = (existing + rows.map { it.alias }).toList()
            val pinyin = merged.map { name ->
                rows.firstOrNull { it.alias == name }?.pinyin
                    ?: Polyphone.spaceOf(Polyphone.syllables(name))
            }
            dao.updateBrands(med.id, merged.joinToString(","), pinyin.joinToString("|"))
        }
    }

    /** 用户编辑别名后，把同一份列表写入检索缓存，搜索无需再区分「商品名」。 */
    suspend fun setAliasCache(kind: String, generic: String, names: List<String>) {
        val med = dao.findByName(generic) ?: return
        if (med.kind != kind) return
        val pinyin = names.map { Polyphone.spaceOf(Polyphone.syllables(it)) }
        dao.updateBrands(med.id, names.joinToString(","), pinyin.joinToString("|"))
    }

    fun invalidate() {
        synchronized(cache) { cache.clear() }
    }

    suspend fun search(kind: String, raw: String): List<MedHit> {
        val index = synchronized(cache) { cache[kind] } ?: mutex.withLock {
            synchronized(cache) { cache[kind] } ?: buildIndex(kind).also {
                synchronized(cache) { cache[kind] = it }
            }
        }
        return withContext(Dispatchers.Default) { index.search(raw) }
    }

    private suspend fun buildIndex(kind: String): MedIndex = withContext(Dispatchers.Default) {
        val aliases = database.catalogAliasDao().forKind(kind)
            .groupBy { it.name }
            .mapValues { row -> row.value.map { NameTag(it.alias, it.pinyin) } }
        MedIndex(dao.allActive(kind), aliases)
    }

    suspend fun add(
        generic: String,
        kind: String = "western",
        english: String = "",
        brands: String = "",
        form: String = "",
        spec: String = "",
        amount: String = "",
        category: String = "自定义"
    ): Long {
        val name = generic.trim()
        if (name.isEmpty()) return 0
        val syllables = Polyphone.syllables(name)
        val brandList = splitBrands(brands)
        val entity = MedicationEntity(
            kind = kind,
            genericName = name,
            englishName = english.trim(),
            brandNames = brandList.joinToString(","),
            pinyinSpace = Polyphone.spaceOf(syllables),
            pinyinInitial = Polyphone.initialsOf(syllables),
            pinyinCompact = Polyphone.compactOf(syllables),
            brandPinyin = brandList.joinToString("|") { b ->
                Polyphone.spaceOf(Polyphone.syllables(b))
            },
            category = category.trim(),
            form = form.trim(),
            spec = spec.trim(),
            amount = amount.trim(),
            builtin = false,
            userEdited = true,
            updatedAt = System.currentTimeMillis()
        )
        val id = dao.insert(entity)
        invalidate()
        return id
    }

    suspend fun update(
        med: MedicationEntity,
        generic: String,
        english: String,
        brands: String,
        form: String,
        spec: String,
        amount: String,
        category: String,
        brandPinyin: String = ""
    ) {
        val name = generic.trim()
        if (name.isEmpty()) return
        val syllables = Polyphone.syllables(name)
        val brandList = splitBrands(brands)
        val pinyinRow = brandPinyin.trim().ifBlank {
            brandList.joinToString("|") { b -> Polyphone.spaceOf(Polyphone.syllables(b)) }
        }
        dao.update(
            med.copy(
                genericName = name,
                englishName = english.trim(),
                brandNames = brandList.joinToString(","),
                pinyinSpace = Polyphone.spaceOf(syllables),
                pinyinInitial = Polyphone.initialsOf(syllables),
                pinyinCompact = Polyphone.compactOf(syllables),
                brandPinyin = pinyinRow,
                form = form.trim(),
                spec = spec.trim(),
                amount = amount.trim(),
                category = category.trim(),
                userEdited = true,
                updatedAt = System.currentTimeMillis()
            )
        )
        invalidate()
    }

    /** 手动改写某个药品的拼音（空格音节），立即重建索引。 */
    suspend fun updatePinyin(id: Long, raw: String) {
        val med = dao.byId(id) ?: return
        val syllables = Polyphone.fromRaw(raw)
        if (syllables.isEmpty()) return
        dao.update(
            med.copy(
                pinyinSpace = syllables.joinToString(" "),
                pinyinInitial = syllables.mapNotNull { it.firstOrNull() }.joinToString(""),
                pinyinCompact = syllables.joinToString(""),
                userEdited = true,
                updatedAt = System.currentTimeMillis()
            )
        )
        invalidate()
    }

    suspend fun setHidden(id: Long, hidden: Boolean) {
        dao.setHidden(id, hidden, System.currentTimeMillis())
        invalidate()
    }

    /** 内置条目软删除（可由「恢复默认」找回）；自定义条目直接物理删除。 */
    suspend fun delete(med: MedicationEntity) {
        if (med.builtin) {
            dao.softDelete(med.id, System.currentTimeMillis())
        } else {
            dao.deleteCustom(med.id)
        }
        invalidate()
    }

    suspend fun restore(med: MedicationEntity) {
        dao.restore(med.id, hidden = false, now = System.currentTimeMillis())
        invalidate()
    }

    /** ???????????????????????????? */
    suspend fun resetKind(kind: String) {
        dao.resetKind(kind, System.currentTimeMillis())
        invalidate()
    }

    /** ???????????????? bai zhu????????? */
    suspend fun refreshPinyin(generic: String, raw: String) {
        val med = dao.findByName(generic) ?: return
        val syllables = Polyphone.syllables(raw)
        if (syllables.isEmpty()) return
        dao.update(
            med.copy(
                pinyinSpace = Polyphone.spaceOf(syllables),
                pinyinInitial = Polyphone.initialsOf(syllables),
                pinyinCompact = Polyphone.compactOf(syllables),
                userEdited = true,
                updatedAt = System.currentTimeMillis()
            )
        )
        invalidate()
    }

    suspend fun touchUsage(id: Long) {
        dao.touchUsage(id)
    }

    private fun splitBrands(raw: String): List<String> =
        raw.split(',', '，', '、', '\n', ' ', '\t')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()

    companion object {
        /** 品牌别名数据结构版本：升级后强制重写内置药品的 brandNames / brandPinyin。 */
        private const val SEED_VERSION = 2

        /**
         * 增量播种：每次启动校正内置药品（修复旧库缺别名 / 缺拼音的问题）。
         *
         * 规则（用户数据优先）：
         * 1. 库中不存在 -> 插入内置行；
         * 2. 存在且 builtin：
         *    - 未标记 userEdited -> 用资产刷新名称相关字段；
         *    - 已标记 userEdited -> 仅补空白字段，不覆盖用户输入；
         *    - 无论哪种，hidden / deleted / usageCount 原样保留。
         */
        suspend fun seedIfEmpty(context: Context, database: AppDatabase) {
            withContext(Dispatchers.IO) {
                val dao = database.medicationDao()
                val overrides = database.catalogOverrideDao().all()
                    .filter { it.pinyin.trim().isNotEmpty() }
                    .associateBy { it.kind + "\u0000" + it.name }
                // 品牌别名数据升级一次：v0.1.3 起强制把「中文 空格 英文」拆成独立别名，
                // 并覆盖旧库里粘连的 brandNames / brandPinyin。
                val prefs = context.getSharedPreferences("lingslip_seed", Context.MODE_PRIVATE)
                val forceBrands = prefs.getInt("med_seed_version", 0) < SEED_VERSION
                seedKind(context, dao, "western", "catalog/western.json", overrides, forceBrands)
                seedKind(context, dao, "patent", "catalog/patent.json", overrides, forceBrands)
                if (forceBrands) {
                    prefs.edit().putInt("med_seed_version", SEED_VERSION).apply()
                }
            }
        }

        private suspend fun seedKind(
            context: Context,
            dao: MedicationDao,
            kind: String,
            asset: String,
            overrides: Map<String, CatalogOverrideEntity>,
            forceBrands: Boolean = false
        ) {
            val json = runCatching {
                context.assets.open(asset).bufferedReader(Charsets.UTF_8).use { it.readText() }
            }.getOrNull() ?: return
            val array = runCatching { JSONArray(json) }.getOrNull() ?: return
            val now = System.currentTimeMillis()
            val batch = ArrayList<MedicationEntity>(array.length())
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val name = obj.optString("name").trim()
                if (name.isEmpty()) continue

                val assetSpace = obj.optString("pinyin").trim()
                val syllables = if (assetSpace.isNotBlank()) {
                    assetSpace.split(' ').filter { it.isNotBlank() }
                } else {
                    Polyphone.syllables(name)
                }
                val space = syllables.joinToString(" ")
                val initial = obj.optString("initials").trim().ifBlank {
                    syllables.mapNotNull { it.firstOrNull() }.joinToString("")
                }
                val compact = syllables.joinToString("")
                val brands = obj.optString("brands")
                    .split(',', '，', '、', '\n', ' ', '\t')
                    .map { it.trim() }.filter { it.isNotEmpty() }.distinct()
                val assetPy = obj.optString("brandPinyin").trim().split('|')
                    .map { it.trim() }.filter { it.isNotEmpty() }
                // 资产里的 brandPinyin 必须与拆分后的品牌一一对应；对不上就按品牌重新生成，
                // 避免「阿莫仙 Amoxil」被算成一条拼音。
                val brandPy = if (assetPy.size == brands.size) assetPy
                    else brands.map { Polyphone.spaceOf(Polyphone.syllables(it)) }
                val english = obj.optString("english").trim()
                val category = obj.optString("category").trim()
                val form = obj.optString("form").trim()
                val spec = obj.optString("spec").trim()
                val amount = obj.optString("amount", "1盒").trim()

                val existing = dao.findByKindAndName(name, kind)
                if (existing == null) {
                    batch.add(
                        MedicationEntity(
                            kind = kind,
                            genericName = name,
                            englishName = english,
                            brandNames = brands.joinToString(","),
                            pinyinSpace = space,
                            pinyinInitial = initial,
                            pinyinCompact = compact,
                            brandPinyin = brandPy.joinToString("|"),
                            category = category,
                            form = form,
                            spec = spec,
                            amount = amount,
                            builtin = true,
                            updatedAt = now
                        )
                    )
                } else if (existing.builtin) {
                    // 拼音属于“索引数据”而不是“用户内容”：只要用户没有在「逐字修改拼音」
                    // 里为这一味药写过自定义音节，就用内置资产里的最新拼音覆盖，
                    // 让多音字修复（参 shen、咳 ke…）对老用户立即生效。
                    val customPinyin = overrides[kind + "\u0000" + name]?.pinyin?.trim().orEmpty()
                    val refreshPinyin = !existing.userEdited || customPinyin.isBlank()
                    val merged = existing.copy(
                        englishName = pick(existing.englishName, english, existing.userEdited),
                        brandNames = if (forceBrands) brands.joinToString(",")
                        else pick(existing.brandNames, brands.joinToString(","), existing.userEdited),
                        brandPinyin = if (forceBrands) brandPy.joinToString("|")
                        else pick(existing.brandPinyin, brandPy.joinToString("|"), existing.userEdited),
                        pinyinSpace = if (refreshPinyin) space else existing.pinyinSpace,
                        pinyinInitial = if (refreshPinyin) initial else existing.pinyinInitial,
                        pinyinCompact = if (refreshPinyin) compact else existing.pinyinCompact,
                        category = pick(existing.category, category, existing.userEdited),
                        form = pick(existing.form, form, existing.userEdited),
                        spec = pick(existing.spec, spec, existing.userEdited),
                        amount = pick(existing.amount, amount, existing.userEdited),
                        updatedAt = now
                    )
                    if (merged != existing) dao.update(merged)
                }
            }
            batch.chunked(100).forEach { dao.insertAll(it) }
        }

        private fun pick(current: String, fresh: String, userEdited: Boolean): String {
            if (!userEdited) return fresh
            return if (current.isBlank()) fresh else current
        }

        fun normalizePinyin(name: String): Triple<String, String, String> {
            val syllables = Polyphone.syllables(name)
            return Triple(
                Polyphone.spaceOf(syllables),
                Polyphone.initialsOf(syllables),
                Polyphone.compactOf(syllables)
            )
        }

        fun compactBrands(brands: String): String = brands.lowercase(Locale.ROOT)
    }
}
