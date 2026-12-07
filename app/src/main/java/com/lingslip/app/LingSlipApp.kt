package com.lingslip.app

import android.app.Application
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import com.lingslip.app.data.AppDatabase
import com.lingslip.app.data.AssetCatalog
import com.lingslip.app.data.Catalog
import com.lingslip.app.data.FileStore
import com.lingslip.app.data.InboxStore
import com.lingslip.app.data.MarkdownStore
import com.lingslip.app.data.MedStore
import com.lingslip.app.data.Pinyin
import com.lingslip.app.data.Repository
import com.lingslip.app.data.SettingsStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue

class LingSlipApp : Application() {

    lateinit var database: AppDatabase
        private set
    lateinit var repository: Repository
        private set
    lateinit var meds: MedStore
        private set
    lateinit var inboxStore: InboxStore
        private set

    val settings: SettingsStore by lazy { SettingsStore(this) }
    val files: FileStore by lazy { FileStore(this) }
    val catalog: Catalog by lazy { AssetCatalog.load(this) }

    /** 数据恢复后自增，用于重建导航图与所有 Flow 订阅。 */
    var dataVersion by mutableIntStateOf(0)
        private set

    /** 首帧渲染完成标记：系统闪屏据此放行，避免白屏过渡。 */
    var uiReady by mutableStateOf(false)

    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        instance = this
        // 加载离线单字拼音表：API 26–28 没有稳定的 Han-Latin 转换器时仍能给出建议。
        Pinyin.init(this)
        database = AppDatabase.build(this)
        repository = Repository(database, MarkdownStore(this), files)
        meds = MedStore(database)
        inboxStore = InboxStore(this)
        // 首次启动播种内置西药（约 280 条）；索引在首次搜索时于后台构建。
        ioScope.launch {
            runCatching { repository.normalizeAliases() }
            // 历史别名里可能有「阿莫仙 Amoxil」这类中英混排：启动时幂等拆分并补拼音。
            runCatching { MedStore.seedIfEmpty(this@LingSlipApp, database) }
            // 自愈 v1.0.4 写入的「其他」分类；仅命中内置药。
            runCatching { repository.healHerbCategories(catalog.herbs) }
            runCatching { repository.sanitizeMedCategories() }
            // 商品名并入别名（逻辑废弃），保留列作为检索缓存。
            runCatching { meds.mergeBrandsIntoAliases() }
            meds.invalidate()
        }
    }

    /**
     * 覆盖导入数据库后重新打开数据库。旧的 Flow 会随导航图重建而释放，
     * 避免继续读取已关闭的 Room 实例。
     */
    fun reloadData() {
        runCatching { database.close() }
        database = AppDatabase.build(this)
        repository = Repository(database, MarkdownStore(this), files)
        meds = MedStore(database)
        inboxStore = InboxStore(this)
        ioScope.launch {
            // 先清洗历史别名，再播种/刷新内置数据，保证入库拼音就是归一后的结果。
            runCatching { repository.normalizeAliases() }
            runCatching { MedStore.seedIfEmpty(this@LingSlipApp, database) }
            // 自愈 v1.0.4 写入的「其他」分类；仅命中内置药。
            runCatching { repository.healHerbCategories(catalog.herbs) }
            runCatching { repository.sanitizeMedCategories() }
            // 商品名并入别名（逻辑废弃），保留列作为检索缓存。
            runCatching { meds.mergeBrandsIntoAliases() }
            meds.invalidate()
        }
        dataVersion += 1
    }

    companion object {
        lateinit var instance: LingSlipApp
            private set
    }
}
