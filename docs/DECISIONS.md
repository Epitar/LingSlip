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
