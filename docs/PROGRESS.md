# 青苓笺 · 进度（PROGRESS）

## v1.0.1（当前）：P0 抢修

- 模板：唯一索引冲突捕获 + 重名自动序号（名称 (1)…）。
- 医生：pendingTeacherId + 屏幕级 LaunchedEffect，校验存在性、launchSingleTop、Toast 兜底。
- 处方：中药别名写入 display 并支持 ⇄；西药/中成药模式顺序 通用名 → 中文别名 → 商品名 → 英文名。
- 标签：选择器改用全量标签库；新标签确认即入库（INSERT OR IGNORE）。
- 验证：154/0 单测、lint 0 Error/2 Warning、debug/release 构建成功。
- dist：debug 18,637,474 B / release 1,923,204 B。

## v1.0.0

完全离线的中医跟诊笔记应用，功能范围冻结，进入开源发布阶段。

- 医生 → 患者 → 病历三层结构；模板、标签、回收站、收件箱。
- Markdown 块编辑器：标题、列表、引用、分割线、表格、图片、视频、待办、行内样式。
- 中药 4 列居中表格；西药/中成药 2 列居中表格；针灸顿号连接；处方草稿持久化。
- 中药 662 味、西药 286 条、中成药 270 条、腧穴 381 个、15 条经络。
- 浏览器式检索：汉字、全拼、首字母、混合前缀；别名与商品名独立条目。
- 四家族共 40 套主题，浅色 / 深色 / 跟随系统；界面与编辑器字体独立导入。
- 外部 SAF 目录 Markdown 同步；ZIP 全量备份（可选 AES-256-GCM）；分享包收件箱隔离。
- 无 `INTERNET` 权限；release 约 1.9 MB。

### 构建与验证

| 检查 | 结果 |
| --- | --- |
| `./gradlew testDebugUnitTest` | 150 / 0 |
| `./gradlew lintDebug` | 0 Error / 2 Warning |
| `./gradlew assembleDebug assembleRelease` | 成功 |
| merged manifest 权限 | 仅 `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` |
| 干净克隆构建 | 通过（`CN=Android Debug` 已签名 debug APK） |

### 发布物

- `dist/LingSlip-v1.0.0-debug.apk`、`dist/LingSlip-v1.0.0-release.apk`
- `releases/v1.0.0/LingSlip-src-v1.0.0.zip`、`SOURCE_MANIFEST.txt`
- `docs/ACCEPTANCE-v1.0.0.md`


## v1.0.2（2026-12-06）

- [x] 模板名称唯一索引降级为普通索引，新增 MIGRATION_13_14（不清库）
- [x] saveTemplate 改为「名称 + 说明」双条件判定：同名不同说明直接并存
- [x] 中药行内显式 SwapHoriz 图标（34dp 热区），循环「通用名 → 命中别名 → 其他别名」
- [x] 西药/中成药行内图标扩大为 34dp 热区 + 18dp 图标
- [x] 新增 PrescriptionNameTest 2 条，单测 156 / 0
- [x] lint 0 errors / 2 warnings；debug 18,653,858 B；release 1,923,208 B
- [x] dist 双包 + -v1.0.2 副本；源码归档 
eleases/v1.0.2/


## v1.0.3（2026-12-06）

- [x] 定位并修复别名数据断层：HerbSheet 改为加载 catalogAliases("herb") 传入 CatalogLayer.herbs
- [x] 行内 SwapHoriz 固定 32dp 槽位、20dp 图标、primary 色，文本 maxLines=1 + 省略
- [x] 西药行同步加固（文本省略 + 固定槽位）
- [x] 新增别名透传与循环切换单测，单测 158 / 0
- [x] lint 0 errors / 2 warnings；debug 18,653,858 B；release 1,923,208 B
- [x] dist 双包 + -v1.0.3 副本；归档 
eleases/v1.0.3/

## v1.0.4（2026-12-06）

- [x] 针灸处方重构：搜索 + `+` 添加 + Tag 移除/别名切换 + 底部双按钮
- [x] 四大表单统一（`AliasTagField` / `CatalogDropdown` / `CatalogEntryFormDialog`）
- [x] 中药功效分类、特殊煎法；西药/中成药常用剂型；腧穴所属经络
- [x] 清理快捷添加文字按钮、收件箱 FAB、详情卡空态不渲染
- [x] DB 14→15 仅新增 `catalog_overrides.category`
- [x] 单测 159/0，Lint 0 Error / 2 Warning，debug + release 构建成功
- [x] APK、源码归档、SHA-256 与验收报告

## v1.0.5（2026-12-07）
- [x] 内置中药分类自愈：空白/“其他”回退 assets，启动写回；自定义药不误伤
- [x] 商品名逻辑废弃：并入别名 + 检索缓存，UI 全面移除
- [x] 表单极简：新增隐藏拼音并自动生成 + Toast；编辑仅 ✏️ 弹窗，assets 优先预填
- [x] 字段定稿（中药/西药/中成药/腧穴）
- [x] 单测 160 / 0；lint 0 Error / 2 Warning；debug 18,686,626 B / release 1,939,796 B
- [x] dist 双包 + `-v1.0.5` 副本；`releases/v1.0.5/` 源码归档 451,210 B

## v1.0.6（2026-12-07）
- [x] 内置中药炮制品分类修正：法半夏/姜半夏/清半夏/炒白术/煅龙骨等 11 处，662 味全部有教材分类、0「其他」
- [x] `CategoryOrder` 教材大纲排序 + `CategoryPickerBottomSheet`（0.5f / 0.92f 动态高度、不自动弹键盘、可新增分类）
- [x] 西药/中成药新增「类别」字段，覆盖层读取与 `sanitizeMedCategories()` 自愈
- [x] 表单容器改全屏 Dialog，四类表单统一；空态文案统一
- [x] 单测 167 / 0；lint 0 Error / 2 Warning；debug 18719946 B / release 1939908 B
- [x] dist 双包 + `-v1.0.6` 副本；`releases/v1.0.6/` 源码归档 463605 B（170 文件）

## v1.0.7（2026-12-07）
- [x] 修复分类选择器跨类目污染：新增 `CatalogLayer.categories(kind, …)`，西药/中成药/中药/腧穴各取各的分类
- [x] 排序单一来源：`CatalogSorting.categorySequence()` 由主界面 Chip 与 Sheet 共用；Sheet 不再套用中药大纲
- [x] 新增 `CategorySourceTest` 5 条（跨类目隔离、序列一致、未知分类靠后）
- [x] 单测 172 / 0；lint 0 Error / 2 Warning；debug 18719946 B / release 1939908 B
- [x] dist 双包 + `-v1.0.7` 副本；源码归档 468721 B（172 文件）

## v1.0.8（2026-12-07）
- [x] 分类候选唯一数据源 `rememberCategoryOptions(app, kind)`，设置页与三处处方共用
- [x] 西药/中成药自定义弹窗补全分类（此前为空）
- [x] 中药分类保留「大类 • 子类」并统一排序
- [x] 腧穴经络改为十二经流注 + 任/督/奇穴，自定义经络排后
- [x] 别名占位符统一「输入别名」；弹窗标题 titleLarge + SemiBold
- [x] `MeridianOrderTest` 3 条；单测 175 / 0；lint 0 Error / 2 Warning
- [x] debug 18719946 B / release 1939908 B；归档 473326 B（175 文件）

## v1.0.9（2026-12-07）
- [x] 删除 `CatalogEntryForm` 的 `meridians` 参数：腧穴分类只走 `categories`，接线错误根因消除
- [x] 删除 `SettingsScreens.meridianOptions`（字典序）与两处传参
- [x] 针灸处方：搜索为空不铺全量列表，显示搜索提示；新增「已选 X 穴」计数
- [x] `MeridianOrderTest` 增「空序列仍按流注」；单测 176 / 0；lint 0 / 2
- [x] debug 18719946 B / release 1939908 B；归档 475713 B（176 文件）

## v1.0.10（2026-12-07）
- [x] 针灸处方：整行可点（`clickable` + 统一 14/10 padding），`+` 图标保留为状态指示
- [x] 删除空查询引导文案，仅保留搜索框与底部栏
- [x] 底部栏复用中药结构：`navigationBarsPadding` + `spacedBy(10)` + `weight(1f)/weight(1.4f)`
- [x] 单测 176 / 0；lint 0 / 2；debug 18719946 B / release 1939912 B；归档 477801 B（177 文件）

## v1.1.0（2026-12-07）
- [x] 版本 1.1.0（versionCode 111），作为稳定里程碑
- [x] 单测 176 / 0；lint 0 Error / 2 Warning；双包构建成功
- [x] debug 18719942 B / release 1939908 B；源码归档 178 条 / 479819 B
- [x] `.gitignore` 注释重写为 UTF-8，恢复 `.gradle/`、`.android-sdk/` 规则
