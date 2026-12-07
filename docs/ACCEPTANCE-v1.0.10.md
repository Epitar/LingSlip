# 青苓笺 v1.0.10 验收报告（针灸面板对齐）

日期：2026-12-07　版本：1.0.10（versionCode 110）

## 1. 交付物

| 文件 | 大小 | SHA-256 |
| --- | --- | --- |
| `dist/LingSlip-debug.apk` | 18719946 B | `2CDA7D3BBF379AED1C81284401F32AC48B9995C356F9A9F1369CC9D3177225D0` |
| `dist/LingSlip-release.apk` | 1939912 B | `7C25806D1BC30A80E3B0395B1411C9B53934707B536FF8AC6722594F6E191F4C` |
| `releases/v1.0.10/LingSlip-src-v1.0.10.zip` | 477801 B | `D686A57A12089BA968D1B316860E030AF0BCBC81EEEFEED25167CDDEAD391AC7` |

## 2. 改动

| 项 | 修改前 | 修改后 |
| --- | --- | --- |
| 列表热区 | 仅右侧 `+` 可点 | `Row.clickable`，整行可点；`+` 保留为状态指示 |
| 行内边距 | `vertical = 2.dp` | `horizontal = 14.dp, vertical = 10.dp` |
| 空态 | 两行引导文案 | 删除，仅搜索框与底部栏 |
| 底部栏 | 无 `navigationBarsPadding`、`spacedBy(8)`、Spacer 占位 | 与中药一致：`navigationBarsPadding`、`spacedBy(10)`、`weight(1f)/1.4f` |

## 3. 构建与测试

| 项目 | 结果 |
| --- | --- |
| `:app:testDebugUnitTest` | **176 / 0** |
| `:app:lintDebug` | 0 Error / 2 Warning |
| `assembleDebug` / `assembleRelease` | BUILD SUCCESSFUL（3m15s） |
| badging | `com.lingslip.app` / **110** / **1.0.10** / 青苓笺 |
| merged Manifest | 仅 `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`，无 INTERNET |

## 4. 实机测试清单

1. 病历编辑器 → 针灸处方：空白页**无引导文案**，只有搜索框和底部「自定义腧穴 / 插入处方（0 穴）」。
2. 输入 `hg`：出现合谷/横骨/华盖；**点击任一处**（名称、经络、`+`）都能加入已选区。
3. 再次点击同一行：取消选中，`+` 恢复、Chip 消失。
4. 与中药处方并排对比底部栏：按钮高度、左右边距、间距、文字大小应完全一致。
5. 连续选 3 穴 →「插入处方（3 穴）」→ 正文「合谷、横骨、华盖」。

## 5. 已知限制

设备级回归仍受模拟器 WHPX 故障限制，本轮以 176 条单测 + lint + 代码核对为准。
