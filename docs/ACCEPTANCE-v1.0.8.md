# 青苓笺 v1.0.8 验收报告（分类组件统一）

日期：2026-12-07　版本：1.0.8（versionCode 108）

## 1. 交付物

| 文件 | 大小 | SHA-256 |
| --- | --- | --- |
| `dist/LingSlip-debug.apk` | 18719946 B | `9A04DD20A4E7D7439333B739762F1836E0B555F579B69AA01CAA2F439259964C` |
| `dist/LingSlip-release.apk` | 1939908 B | `6602F89218A334E22EF6A649206B1F35A5C30BE48A74D037D60BEA94A0F36671` |
| `releases/v1.0.8/LingSlip-src-v1.0.8.zip` | 473326 B | `C7D2AC2D587C44B75F4F3C863E82A6FC6A3C3DBF02C2D64A676AAD6A7CFBB7A6` |

## 2. 改动

1. 新增 `ui/components/CategoryOptions.kt`：`rememberCategoryOptions(app, kind)` 为唯一分类来源。
2. `SettingsScreens` 四个候选改为调用该函数；Chip 仍用 `categorySequence`。
3. `HerbSheet`/`WesternSheet`/`AcupointSheet` 的 `CatalogEntryFormDialog` 统一传 `categories`，修复西药/中成药分类为空、中药缺层级。
4. `MERIDIANS` 改为十二经流注 + 任脉 → 督脉 → 经外奇穴；`orderedCategories("acupoint")` 专用分支。
5. `AliasTagField` 占位「输入别名」；`CatalogEntryFormDialog` 标题 `titleLarge` + `SemiBold`。

## 3. 构建与测试

| 项目 | 结果 |
| --- | --- |
| `:app:testDebugUnitTest` | **175 / 0** |
| `:app:lintDebug` | 0 Error / 2 Warning |
| `assembleDebug` / `assembleRelease` | BUILD SUCCESSFUL |
| badging | `com.lingslip.app` / 108 / 1.0.8 / 青苓笺 |
| merged Manifest | 仅 `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`，无 INTERNET |
| DB | schema 仍 15，无迁移 |

## 4. 实机回归清单

1. 病历编辑器 → 中药 → 自定义药材 → 点「功效分类」：应显示「大类 • 子类」，顺序与内置页中药 Tab 一致。
2. 编辑器 → 西药（及中成药）→ 自定义 → 点「类别」：应显示对应分类，不再空白；两者内容不同。
3. 编辑器 → 针灸 → 自定义腧穴 → 点「所属经络」：顺序为肺经 → 大肠经 → … → 肝经 → 任脉 → 督脉 → 经外奇穴。
4. 任一表单别名输入框占位显示「输入别名」。
5. 任一新增/编辑弹窗标题明显大于表单标签，且加粗。

## 5. 已知限制

设备级回归仍受模拟器 WHPX 故障限制，本轮以 175 条单测 + lint 为准。
