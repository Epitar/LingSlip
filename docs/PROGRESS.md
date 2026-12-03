# 青苓笺 · 进度（PROGRESS）

## v1.0.0（当前）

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
