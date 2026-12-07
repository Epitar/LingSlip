# 青苓笺 · 技术决策（DECISIONS）

本文档记录 v1.0.0 的最终技术选型与关键取舍，不保留早期版本的演进过程。

## 1. 平台与语言

| 项目 | 决策 | 理由 |
| --- | --- | --- |
| 语言 | Kotlin 2.0 | 官方主推，协程/Flow 与 Compose 契合 |
| UI | Jetpack Compose + Material 3 | 声明式、体积可控、主题系统完整 |
| 最低版本 | minSdk 26 | 覆盖绝大多数在用设备；26 起支持自适应图标与通知渠道等 |
| 目标版本 | targetSdk 35 / compileSdk 35 | 满足当前商店要求 |
| 包名 | `com.lingslip.app` | 唯一命名空间，代码路径全部位于 `com.lingslip.app.*` |
| 构建 | Gradle Kotlin DSL + AGP 8.7 + JDK 17 | 稳定组合，R8 默认开启 |

## 2. 完全离线

- `AndroidManifest.xml` 不声明 `android.permission.INTERNET`，merged manifest 中同样不存在。
- 不引入 Firebase、广告、统计、崩溃上报、账号、云同步等任何运行时联网 SDK。
- 无网络图片加载库；图片/视频仅从系统相机、Photo Picker 或 SAF 获取并复制到私有目录。
- 无动态字体下载；字体从本地文件导入。

## 3. 数据层

| 项目 | 决策 |
| --- | --- |
| 本地数据库 | Room（SQLite），当前 schema v13，全部迁移脚本随源码提供 |
| 偏好设置 | DataStore Preferences |
| 附件 | `filesDir/attachments/`、`filesDir/fonts/`、`filesDir/records/` 私有目录 |
| 外部 Markdown | 用户选定 SAF 目录后，按「医生/患者/yyyyMMdd_HHmm_标题.md」同步，带 YAML 头 |
| 全文检索 | `LIKE` 查询 + 内存 `MedIndex` 分层匹配（精确 / 前缀 / 首字母 / 混合 / 包含） |
| 拼音 | 内置 `char_pinyin.tsv` + 多音字词典，运行期用 ICU 补全；完全不联网 |

数据库不加密，但备份支持可选的 AES-256-GCM 加密，见第 7 节。

## 4. 层级与编辑

- 固定三层：医生 → 患者 → 病历；模板、标签、回收站、收件箱为横向能力。
- 病历底层保存为 Markdown，编辑器为块级所见即所得：段落、H1/H2、列表、引用、分割线、表格、图片、视频、待办、加粗/斜体/下划线/删除线。
- 表格支持可视化增删行列与单元格编辑，序列化为 GFM 表格（`:---:` 居中）。
- 处方：中药 4 列居中表格；西药/中成药 2 列居中表格；针灸以中文顿号连接。处方草稿按「病历 + 类型」持久化，插入后清空。

## 5. 搜索

- 统一 `MedIndex` 处理中药、西药、中成药、腧穴与别名：支持 `黄芪`、`huangqi`、`huang qi`、`hq`、`hqi` 等输入。
- 首字母严格匹配；全拼支持从任意音节边界开始的前缀；混排前缀用动态规划匹配，拒绝从半个音节开始。
- 别名与商品名独立成条，各自维护拼音，可逐字修正。
- 全局搜索按「全部 / 医生 / 患者 / 病历」分类；标签筛选时锁定病历范围。

## 6. 主题与字体

- 四个家族：青苓（10 套）、莫奈（10 套）、马卡龙（10 套）、莫兰迪（10 套），共 40 套。
- 青苓为品牌默认；莫奈在 Android 12+ 可跟随系统动态取色，低版本使用内置莫奈调色板。
- 浅色 / 深色 / 跟随系统三态，持久化到 DataStore。
- 界面字体与编辑器字体独立导入（TTF/OTF）与独立字号；字体文件复制到私有目录并纳入备份。

## 7. 备份与分享

- 备份为 ZIP：`manifest.json`、`database/lingslip.db`、`attachments/`、`fonts/`、`records/`、`settings.json`。
- 可选密码加密：PBKDF2-HMAC-SHA256 派生密钥 + AES-256-GCM，文件头 `GZLB1`；密码错误给出明确提示。
- 导入前展示预览（时间、版本、文件数、各表条数），支持覆盖或合并。
- 分享包为轻量 ZIP（`lingslip-share`），接收后先进入收件箱隔离，确认后才移入主列表。
- 备份与分享均通过 SAF / 系统分享面板完成，不申请存储权限。

## 8. 签名与发布

- Debug：仓库内标准 Android 调试密钥（公开口令），保证干净克隆即可构建可安装包。
- Release：`keystore.properties` 或 `LINGSLIP_*` 环境变量提供，密钥永不入库；缺失时产出未签名包。
- 开启 `minifyEnabled` 与 `shrinkResources`；release 约 1.9 MB。

## 9. 体积与验证

- 依赖仅保留 Compose、Room、DataStore、Navigation、Paging 等必要项；无大型 UI/图片/动画库。
- 图标为自绘 PNG/VectorDrawable，无第三方素材。
- 验证方式：`testDebugUnitTest`（150 条）、`lintDebug`（0 Error）、Room schema 与迁移脚本交叉校验、APK badging 与权限检查。

## 45. v1.0.1 P0 抢修策略

- **模板重名**：保留 	emplates.name 唯一索引；同名一律加 (n) 后缀，说明相同或不同都不例外——列表可读性优先于“允许同名并存”。保存异常在仓库层吞掉并返回结果对象，UI 只负责提示。
- **医生跳转**：跳转意图提升为屏幕级状态，由 LaunchedEffect 在 Dialog 卸载后执行；执行前重新查库校验 deletedAt，并使用 launchSingleTop 防止连点堆栈。
unCatching 覆盖整个跳转而非仅 
avigate 调用。
- **处方双名**：展示名属于“用户当前选择”，必须随行持久化（草稿 JSON 一并保存 display/alternates/selectedAlias），插入 Markdown 时只读展示名；切换顺序固定为 通用名 → 中文别名 → 商品名 → 英文名，无候选不显示切换入口。
- **标签库**：标签是全局实体，不依赖病历引用存活；选择器读取全量库，新建即入库（INSERT OR IGNORE），删除病历只解绑关系。


## 46. 模板同名判定与 DB 13 → 14（v1.0.2）

**背景**：v1.0.1 保留 	emplates.name 唯一索引，saveTemplate 只比较名称，导致“同名不同说明”被误加序号。

**决策**：
- 名称不再全局唯一，改为普通索引；MIGRATION_13_14 只 DROP INDEX + CREATE INDEX，不重建表。
- 判重条件为 
ame == name && description.trim() == description.trim()；仅双条件命中才生成 (n)。
- 这是业务语义变化：允许同名模板并存，说明成为区分维度；备份恢复仍按 id/名称写入，不受影响。

**代价**：模板列表可能出现同名项，依靠说明与更新时间区分；yName 返回列表，插入前需在仓库层判重（已实现）。


## 47. 别名数据必须由 UI 显式注入（v1.0.3）

**背景**：CatalogLayer.herbs() 的 liases 参数默认 emptyMap()，HerbSheet 调用时未传，导致 HerbEntry.aliases 恒空，⇄ 不渲染；搜索命中的是覆盖层 lias 单字段，造成“能搜到但带不出别名”的假象。

**决策**：
- 别名来源统一为 catalog_aliases，在面板打开时用 catalogAliases(kind) 读取并作为 
emember key 传入；
- 搜索与展示共用同一份 liases，禁止再依赖 lias 单字段做展示；
- 图标槽位固定 32dp、文本单行省略，避免 Row 挤压导致控件不可见；
- 图标的 clickable 独立于外层，防止嵌套点击被吞。

**代价**：面板打开时多一次数据库查询（毫秒级）；别名标签在设置页修改后，需重新打开面板生效（当前无实时 Flow）。

## 47. v1.0.4 表单与针灸面板（2026-12-06）

- **统一组件而非复制代码**：`CatalogEntryFields` 只负责字段渲染与草稿状态，写库/`setAliasTags`/`invalidate` 全部留在调用方，避免表单反向依赖数据层。
- **分类列只做 ALTER**：`catalog_overrides.category` 以 `NOT NULL DEFAULT ''` 追加，旧行自然回退到内置分类；不重建表，保证升级不清库。
- **分类归一**：中药 `category` 空值落「其他」，腧穴落「自定义」，西药分类沿用「自定义」；覆盖层非空时优先于内置值。
- **针灸别名会话态**：`SelectedPoint` 持有 `display/aliases`，插入文本取当前显示名；不写入 `prescription_drafts`，避免草稿结构再扩字段。
- **详情卡空态**：医生/患者资料全为空时完全不渲染卡片，避免只有标题的空壳；搜索展开仍折叠卡片以让出列表空间。

## 48. 商品名逻辑废弃与分类自愈（2026-12-07）

- **不物理删列**：`medications.brandNames/brandPinyin` 仍被 `MedIndex` 用作品牌检索缓存，删除列会破坏既有检索与备份兼容。改为「并入别名 + 保留缓存」。
- **分类自愈只在启动做一次**：`healHerbCategories` 仅针对 assets 命中的内置中药，条件为空白或“其他”；自定义药、其他 kind 一律不动，避免误伤。
- **拼音单一来源**：内置条目以 assets 为最高优先级，其次 `Medications.pinyinSpace`，最后 `Polyphone` 兜底；新增条目静默生成，编辑保留 ✏️ 入口。

## 49. v1.0.6 分类体系与选择器
1. **分类只读展示顺序，不改数据**：`CategoryOrder` 维护 21 个大类、12 组子类，展示为「大类 • 子类」，排序稳定。
2. **炮制品归属教材大类**：法半夏/姜半夏/清半夏归「化痰止咳平喘药·温化寒痰药」，炒白术归「补虚药·补气药」，煅龙骨归「安神药·重镇安神药」，姜黄归「活血化瘀药·活血止痛药」；教材不细分小类者保留大类。
3. **分类选择器不用下拉菜单**：`CategoryPickerBottomSheet` 半屏起步、仅用户点搜索框才升到 92%，避免输入框一聚焦就弹键盘；分类多（60+）时列表比下拉更易扫读。
4. **自愈只改错的**：`healHerbCategories` 仅填空白分类；`sanitizeMedCategories` 仅把西药/中成药覆盖层里的「其他」置空，自定义药与用户显式选择不受影响。
5. **表单容器改全屏 Dialog**：`ModalBottomSheet` 嵌套在 `AlertDialog` 中存在层级崩溃风险，改为 `Dialog(usePlatformDefaultWidth=false)` 承载。

## 50. v1.0.7 分类数据源收敛
1. **按类型取数**：`CatalogLayer.categories(kind, …)` 只读取该 kind 的最终条目（内置 + 自定义 + 覆盖层），杜绝把 western 与 patent 合并导致两个 Tab 候选完全相同。
2. **单一顺序来源**：`CatalogSorting.categorySequence()` 直接返回 `grouped()` 的 key 顺序，主界面 Chip 与 `CategoryPickerBottomSheet` 共用；`CategoryPicker` 内部不再做任何排序。
3. **未知分类靠后**：`orderedCategories()` 用 `normalizeCategory()` 映射到序列位置，未命中者排末尾并在同类内按名称排序，避免自定义分类插队。
4. **无 DB 变更**：仅读取既有表，不新增列/迁移，Room schema 仍为 15。

## 51. v1.0.8 分类组件统一与经络排序
1. **唯一数据源**：`rememberCategoryOptions(app, kind)` 内部订阅 overrides/custom，组装 `SortableEntry` 后调用 `CatalogLayer.categories` + `CatalogSorting.orderedCategories`，设置页与病历编辑器不再各自拼分类。
2. **经络顺序**：`CatalogSorting.MERIDIANS` 固定为十二经流注 + 任脉 → 督脉 → 经外奇穴；`orderedCategories("acupoint", …)` 直接按该常量下标排序，自定义经络排末尾并按名称排序。
3. **占位与标题**：`AliasTagField` 默认提示改「输入别名」；`CatalogEntryFormDialog` 标题使用 `titleLarge` + `SemiBold`，影响全部新增/编辑弹窗。
4. **无 DB 变更**：全部为读取与展示层调整，schema 仍 15。

## 52. v1.0.9 经络单通道与针灸空态
1. 删除 `CatalogEntryFormDialog`/`CatalogEntryFields` 的 `meridians` 参数：腧穴与中药/西药共用 `categories`，从结构上消除“第二数据源”，经络顺序只由 `rememberCategoryOptions` 决定。
2. 针灸处方遵循“按需搜索”：`visible` 在 query 为空时返回空列表，界面只留搜索框与提示；已选区用 `FlowRow` + `InputChip`，并显示「已选 X 穴」。
3. 仍复用 `CatalogLayer.matches`，拼音/首字母/混排检索能力不变。
4. 无 DB 变更、无写入逻辑改动。

## 53. v1.0.10 针灸面板与中药面板对齐
1. 行级热区：toggle 抽为闭包，`Row.clickable` 与 `IconButton` 共用；内层可点击组件消费事件，不会双触发。
2. 行内边距统一为 `horizontal = 14.dp, vertical = 10.dp`，点击热区覆盖名称、经络、拼音与 `+`。
3. 底部栏复刻中药：`navigationBarsPadding()` + `spacedBy(10.dp)` + `TextButton(weight 1f)` + `Button(weight 1.4f)`。
4. 删除空查询引导块；无匹配时仍显示可操作的提示文案。
5. 无 DB、无写入、无检索逻辑变更。

## 54. v1.1.0 发布基线
1. 版本号 111 / 1.1.0，debug 后缀仍由 `versionNameSuffix` 追加。
2. `.gitignore` 重写为 UTF-8：修复历史编码导致 `.gradle/`、`.android-sdk/` 被注释吞掉的隐患；规则顺序与白名单不变。
3. 源码归档只取 `git ls-files`，天然排除构建缓存、SDK、密钥与 dist。
4. 不执行 commit / push，交由用户手动完成。
