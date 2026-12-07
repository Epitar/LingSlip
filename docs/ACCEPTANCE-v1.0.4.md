# 青苓笺 v1.0.4 验收报告

- 版本：versionName **1.0.4** / versionCode **104**
- 包名：`com.lingslip.app`
- 构建：`:app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease` → **BUILD SUCCESSFUL**
- 单测：**159 / 0 失败**；Lint：**0 Error / 2 Warning**（均为 adaptive icon 的 monochrome 提示）
- 数据库：13 → **15**（`MIGRATION_14_15` 仅 `ALTER TABLE catalog_overrides ADD COLUMN category TEXT NOT NULL DEFAULT ''`，不清库）

## 1. 针灸处方重构
- 顶部搜索框（拼音/首字母/混合前缀，沿用 `CatalogLayer.matches`）。
- 结果行「腧穴名 + 所属经络/别名」右侧 `+`（已选为 ✓）。
- 已选区 `FlowRow` InputChip：`✕` 移除；行内 `⇄` 在通用名/别名间循环（会话态，不写入草稿）。
- 底部左侧「自定义腧穴」、右侧「插入处方（N 穴）」，与中药面板一致；空结果提示语统一。

## 2. 四大表单统一
- 新增 `ui/components/AliasTagField.kt`、`CatalogDropdown.kt`、`CatalogEntryForm.kt`。
- 设置页「新增/编辑」与处方面板「快捷新建」均使用 `CatalogEntryFormDialog`。
- 别名全部为 `FlowRow` Tag + 输入框，不再逗号分隔。

## 3. 字段规范
- 中药：移除默认剂量；新增「功效分类」「特殊煎法」下拉（可键盘输入新值）。
- 西药/中成药：新增「常用剂型」下拉；规格、数量为纯文本。
- 腧穴：新增「所属经络」下拉。
- 下拉候选 = 内置 + 自定义 + 覆盖层分类，去重合并。
- `Repository.setCatalogOverride` 新增 `category` 参数，`CatalogLayer` 对中药分类与腧穴经络生效。

## 4. 清理
- 四个处方面板移除「添加自定义XX「xxx」」文字按钮，改为统一提示语 + 底部「自定义XX」按钮。
- 收件箱：右上无「接收分享」文字按钮；空态保留「接收分享包」；右下常驻圆形 `+` FAB。
- 医生/患者详情：搜索展开时资料卡折叠（`AnimatedVisibility`），资料全空时不渲染卡片。

## 5. 交付物
| 文件 | 大小 | SHA-256 |
| --- | --- | --- |
| `dist/LingSlip-debug.apk` | 18,686,626 B | `9074F2C4251C95677E7D8F2FAB8944FC8B5687446FD8955E0182D5979D211D98` |
| `dist/LingSlip-release.apk` | 1,939,800 B | `E2CA2873E6380EF7883A601C85CE2D37F66F4CCDCB751657193C780FBEDA4E93` |
| `releases/v1.0.4/LingSlip-src-v1.0.4.zip` | 462,196 B | `34E97FDF1AE4F4643B0EE744C3F4941C7FB7FCAA9BA04CDF18A3BD6FB74897FB` |

安装：`adb install -r dist/LingSlip-debug.apk`

## 6. 已知限制
- 本轮宿主模拟器仍无法启动（WHPX 后 `emu exited early`），设备级点击回归未执行；已通过编译、单测、Lint、资源与清单检查验证。
- 针灸别名为会话态：重新打开面板后回到通用名（按批准范围实现）。
