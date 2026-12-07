# 青苓笺 v1.0.6 验收报告

日期：2026-12-07　版本：1.0.6（versionCode 106）

## 1. 交付物

| 文件 | 大小 | SHA-256 |
| --- | --- | --- |
| `dist/LingSlip-debug.apk` | 18719946 B | `181B844C5430915F9BF400F2E5B776DC93E685A8B4A9B29BFA868670B1823638` |
| `dist/LingSlip-release.apk` | 1939908 B | `908145B7810675B208456C4DE1E326C558733B24FE428367735B28D973F6F90D` |
| `releases/v1.0.6/LingSlip-src-v1.0.6.zip` | 463605 B | `537493F80DE2F3BBC0D2B5D8D3400C2ACB51037AB62C87CA4363D90BB52BF028` |

`-v1.0.6` 副本与 `dist/SHA256SUMS.txt` 同步。

## 2. 本轮改动

### 2.1 内置中药分类修正
- `assets/catalog/herbs.json`：`化痰药·…` 10 味统一为 `化痰止咳平喘药·…`；姜黄补为 `活血化瘀药·活血止痛药`。
- 662 味全部有分类，**0 个空分类、0 个「其他」**（`CategoryAssetsTest` 断言）。

### 2.2 分类选择器
- 新增 `CategoryPickerField` / `CategoryPickerBottomSheet`：初始 50%% 高度、点击搜索框后 92%%、`imePadding` 跟随键盘。
- 不自动弹键盘（无 `FocusRequester`），底部可「+ 新增自定义分类」。
- 排序按教材大纲：解表→清热→泻下→祛风湿→化湿→利水→温里→理气→消食→驱虫→止血→活血→化痰→安神→平肝→开窍→补虚→收涩……

### 2.3 数据层自愈
- `CatalogLayer.meds()` 读取覆盖层 `category`（空/「其他」视为无效），回退 assets。
- `Repository.sanitizeMedCategories()`：仅清理西药/中成药覆盖层里的「其他」，置空表示回退。
- 启动时 `healHerbCategories()` + `sanitizeMedCategories()` 各执行一次。

### 2.4 表单与文案
- 表单容器由 `AlertDialog` 改为全屏 `Dialog`，四类表单复用 `CatalogEntryFormDialog`。
- 西药/中成药新增「类别」；中药「功效分类 + 特殊煎法」；腧穴「所属经络」。
- 空态统一为「没有匹配的X，可在设置中添加，或点击下方「自定义X」按钮快速新建。」

## 3. 构建与测试

| 项目 | 结果 |
| --- | --- |
| `:app:testDebugUnitTest` | **167 / 0** |
| `:app:lintDebug` | 0 Error / 2 Warning |
| `:app:assembleDebug` / `:app:assembleRelease` | BUILD SUCCESSFUL |
| APK badging | `com.lingslip.app` / 106 / 1.0.6 / 青苓笺 |
| merged Manifest | 仅 `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`，**无 INTERNET** |

## 4. AC 逐条

| 需求 | 结果 | 证据 |
| --- | --- | --- |
| 炮制品分类修正 | 通过 | `herbs.json` 法半夏=化痰止咳平喘药·温化寒痰药；测试断言 |
| 分类下拉重构 | 通过 | `CategoryPickerBottomSheet` 0.5f/0.92f；无自动聚焦 |
| 不自动弹键盘 | 通过 | 组件内无 `FocusRequester`；仅点搜索框触发 IME |
| 西药/中成药「类别」 | 通过 | `CatalogEntryFields` 类别字段 + `meds()` 读取覆盖层 |
| 表单统一 | 通过 | 设置页编辑/新增与处方面板均用 `CatalogEntryFormDialog` |
| 空态文案 | 通过 | 三处字符串统一 |
| 单测 | 通过 | 167 / 0 |
| 双包构建 | 通过 | debug 18719946 B / release 1939908 B |

## 5. 已知限制

- 设备级 UI 回归仍受模拟器 `emu exited early`（WHPX）限制，本轮以单测 + 静态检查 + APK 资产核验为准。
- 「新增自定义分类」写入覆盖层；后续 assets 更新时自定义值优先，符合用户预期。
