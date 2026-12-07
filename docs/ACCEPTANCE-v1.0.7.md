# 青苓笺 v1.0.7 验收报告（分类选择器数据源修复）

日期：2026-12-07　版本：1.0.7（versionCode 107）

## 1. 交付物

| 文件 | 大小 | SHA-256 |
| --- | --- | --- |
| `dist/LingSlip-debug.apk` | 18719946 B | `6F92B9AEB18211D36BBE6885216C57B61F0E3CECF494E8E9924A1B0C58E3BB93` |
| `dist/LingSlip-release.apk` | 1939908 B | `25B0C537CF91D7B826C660E62B0FEC536F4ECDB097298B9A9C0571D474C95A33` |
| `releases/v1.0.7/LingSlip-src-v1.0.7.zip` | 468721 B | `740793F25F1E266999ACDF14C12BC73D8106BAE629690B3E3E59732B016AB036` |

## 2. 根因与修复

| 问题 | 根因 | 修复 |
| --- | --- | --- |
| 西药/中成药 Sheet 内容完全相同 | `SettingsScreens` 的 `medCategories` 把 western+patent+全部自定义+两类覆盖层并集，两个 Tab 共用 | 删除并集，新增 `CatalogLayer.categories(kind, …)`，按当前 Tab 的 kind 取数 |
| Sheet 混入其他类型分类 | 同上（跨类目并集） | 每类目独立候选：`categoriesByKind[kind]` |
| 排序与主界面不一致 | `CategoryPicker` 无条件 `CategoryOrder.sorted()`（中药大纲） | 删除内部排序；`CatalogSorting.categorySequence()` 与 Chip 同源 |
| 新增分类归属不明 | 由调用方 `onSelect` 回填，保存按当前 kind 写入 | 候选收窄后天然隔离；保存前 trim，空值回退 |

## 3. 代码落点

- `data/CatalogLayer.kt`：`categories(kind, catalog, overrides, customMeds, customHerbs, customPoints)`
- `data/CatalogSorting.kt`：`categorySequence()`、`orderedCategories()`
- `ui/screens/SettingsScreens.kt`：`herbCategoryOptions/westernCategoryOptions/patentCategoryOptions/acupointCategoryOptions` + `categoriesByKind`；Chip 改 `categorySequence`
- `ui/components/CategoryPicker.kt`：移除 `CategoryOrder.sorted`
- `app/src/test/.../CategorySourceTest.kt`：5 条断言

## 4. 构建与测试

| 项目 | 结果 |
| --- | --- |
| `:app:testDebugUnitTest` | **172 / 0** |
| `:app:lintDebug` | 0 Error / 2 Warning |
| `assembleDebug` / `assembleRelease` | BUILD SUCCESSFUL |
| badging | `com.lingslip.app` / 107 / 1.0.7 / 青苓笺 |
| merged Manifest | 仅 `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`，**无 INTERNET** |

## 5. 实机回归清单（极简）

1. 设置 → 内置与自定义数据 → **西药** → FAB 新建 → 点「类别」：列表应只有西药分类（抗感染药、解热镇痛药…），顺序与西药主界面 Chip 一致，不应出现「解表类」「补益类」「化痰止咳类」。
2. 同页切 **中成药** → FAB 新建 → 点「类别」：只出现中成药分类（解表类、清热类…），不应出现「抗感染药」。
3. 点「+ 新增自定义分类」输入「试验类」→ 回到表单可见该值 → 保存后该条目出现在「试验类」分组，且西药 Tab 的 Chip 末尾出现「试验类」，中成药 Tab **不出现**。
4. 中药 / 腧穴各新建一次，确认分类仍为教材大类与经络名，未受西药改动影响。
5. 编辑一条内置西药，把类别改为「抗感染药」保存，重开 Sheet 确认顺序与主界面 Chip 仍一致。

## 6. 已知限制

- 设备级回归仍受模拟器 `emu exited early`（WHPX）限制，本轮以 172 条单测 + lint + APK 资产核验为准。
