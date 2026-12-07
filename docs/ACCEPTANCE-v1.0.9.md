# 青苓笺 v1.0.9 验收报告（经络顺序 + 针灸交互）

日期：2026-12-07　版本：1.0.9（versionCode 109）

## 1. 交付物

| 文件 | 大小 | SHA-256 |
| --- | --- | --- |
| `dist/LingSlip-debug.apk` | 18719946 B | `3E8B2D564078871362CD7655269F32633F4C66EC8CE4921AA13845E2EEEAC57B` |
| `dist/LingSlip-release.apk` | 1939908 B | `BA0A6A71DC86E1E92B0DD45C67BF880E26AB17D801D878374585A308EBC3F643` |
| `releases/v1.0.9/LingSlip-src-v1.0.9.zip` | 475713 B | `78E24B145D9B5C67A8B1CB4FF5748FB93C4186676CE973BD0797353DD0E538F0` |

## 2. 根因与修复

| 问题 | 根因 | 修复 |
| --- | --- | --- |
| 经络顺序未生效 | `CatalogEntryForm` 腧穴分支用 `options = meridians`，设置页传入字典序 `meridianOptions.sorted()`，绕过了 v1.0.8 的 `categories` 管线 | 删除 `meridians` 参数与 `meridianOptions`，腧穴统一 `categories` |
| 针灸一打开铺满 381 穴 | `visible` 在 query 为空时返回 `points` 全量 | 空查询返回 `emptyList()`，显示搜索提示 |
| 已选缺乏计数 | 只有 Chip | 新增「已选 X 穴」`labelSmall` |

## 3. 构建与测试

| 项目 | 结果 |
| --- | --- |
| `:app:testDebugUnitTest` | **176 / 0** |
| `:app:lintDebug` | 0 Error / 2 Warning |
| `assembleDebug` / `assembleRelease` | BUILD SUCCESSFUL |
| badging | `com.lingslip.app` / 109 / 1.0.9 / 青苓笺 |
| merged Manifest | 仅 `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`，无 INTERNET |

## 4. 实机回归清单

1. 设置 → 内置与自定义数据 → 腧穴 → 新增/编辑 →「所属经络」：肺经→大肠经→胃经→…→肝经→任脉→督脉→经外奇穴。
2. 病历编辑器 → 针灸处方：**打开时不显示腧穴列表**，只显示搜索框与提示。
3. 输入「合谷」「hegu」「hg」：均能命中，点 `+` 后进入上方已选区，显示「已选 1 穴」与 `[合谷 ✕]`。
4. 连续添加 3 个腧穴：Tag 流式排列、可 `⇄` 切别名、`✕` 移除；底部「插入处方（3 穴）」可用。
5. 插入后编辑器得到「合谷、百会、足三里」顿号格式，草稿保留仍生效。

## 5. 已知限制

设备级回归仍受模拟器 WHPX 故障限制，本轮以 176 条单测 + lint 为准。
