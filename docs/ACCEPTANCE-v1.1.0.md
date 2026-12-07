# 青苓笺 v1.1.0 发布验收报告

日期：2026-12-07　版本：1.1.0（versionCode 111）　性质：稳定里程碑

## 1. 交付物

| 文件 | 大小 | SHA-256 |
| --- | --- | --- |
| `dist/LingSlip-debug.apk` | 18719942 B | `2B9A4FFBFE36C2A2F4D4DDD3B4AC677FDE70C887C801FAA540EE6605194447A3` |
| `dist/LingSlip-release.apk` | 1939908 B | `7BF74C0C2D574222E47A1405994492411253835EACE961BD4C00DFB2E3E6ACA0` |
| `releases/v1.1.0/LingSlip-src-v1.1.0.zip` | 见 `SOURCE_MANIFEST.txt` | 见 `SOURCE_MANIFEST.txt` |

## 2. 版本与构建

| 项目 | 结果 |
| --- | --- |
| `versionCode` / `versionName` | 111 / 1.1.0 |
| `:app:testDebugUnitTest` | 176 / 0 |
| `:app:lintDebug` | 0 Error / 2 Warning |
| `assembleDebug` / `assembleRelease` | BUILD SUCCESSFUL（3m1s） |
| badging | `com.lingslip.app` / 111 / 1.1.0 / 青苓笺 |
| merged Manifest | 仅 `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`，无 INTERNET |
| 源码条目 | 178（仅 `git ls-files`） |

## 3. `.gitignore` 修复

历史编码问题使 `.gradle/`、`.android-sdk/` 两条规则被乱码注释吞掉。本次重写文件为 UTF-8，恢复两条规则并保留全部白名单（`!gradle/wrapper/gradle-wrapper.jar`、`!app/keystore/README.md`、`!app/keystore/debug.keystore`）。`git check-ignore` 逐项验证通过。

## 4. 实机验收清单

1. 安装 `LingSlip-release.apk`（或 debug），关于页显示 **1.1.0**。
2. 医生 → 患者 → 病历：新建、编辑、保存；标题留空自动命名为就诊日期。
3. 病历编辑器：中药 4 列表格、针灸顿号、西药/中成药 2 列表格各插入一次。
4. 针灸处方：空态无引导文案；整行点击可选中；底部栏与中药一致。
5. 设置：主题四家族切换、字体导入、自定义数据增删改、恢复默认。
6. 备份导出（可选密码）→ 卸载 → 重装 → 导入，数据完整。
7. 回收站：删除 → 恢复 / 彻底删除；30 天文案正确。
8. 分享与收件箱：导出分享包 → 收件箱接收 → 移入主列表。

## 5. 已知限制

设备级回归仍受模拟器 WHPX 故障限制；本轮以 176 条单测、lint 与源码核对为准。
