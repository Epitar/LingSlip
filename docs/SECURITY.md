# 安全与仓库卫生

本文记录青苓笺开源前的安全清理：签名口令外置、敏感文件清理、`.gitignore` 规则与验证方式。

## 1. 签名配置外置

`app/build.gradle.kts` 不再包含任何明文口令，改为：

```kotlin
val keystorePropsFile = rootProject.file("keystore.properties")
val keystoreProps = Properties().apply {
    if (keystorePropsFile.exists()) keystorePropsFile.inputStream().use { load(it) }
}
fun signingValue(key: String, envName: String): String? =
    keystoreProps.getProperty(key)?.takeIf { it.isNotBlank() }
        ?: System.getenv(envName)?.takeIf { it.isNotBlank() }
```

读取顺序：`keystore.properties` → 环境变量（`LINGSLIP_STORE_FILE` / `LINGSLIP_STORE_PASSWORD` /
`LINGSLIP_KEY_ALIAS` / `LINGSLIP_KEY_PASSWORD`）→ 缺省路径 `app/keystore/lingslip-release.jks`。

- `keystore.properties` 已在 `.gitignore` 中；
- 仓库只提交 `keystore.properties.example`（占位值 `change-me`）；
- 未配置签名时 `assembleRelease` 产出未签名 APK，`assembleDebug` 不受影响；
- 签名材料说明见 `app/keystore/README.md`。

## 2. 清理清单

| 项目 | 处理 |
| --- | --- |
| `backups/`（旧源码 zip，含 keystore） | 已删除 |
| `.tmp/pkg*`（多份工程副本，含 keystore 与 `local.properties`） | 已删除 |
| 历史发布密钥文件 | 已删除 |
| `docs/RECOVERY-v1.7.5-beta2.md`（引用本地会话日志） | 已删除 |
| `docs/ENVIRONMENT.md` 中的本机绝对路径 | 替换为 `C:\Users\<user>` |
| `tools/*.ps1` 等一次性脚本（含绝对路径） | 已删除，仅保留数据生成与迁移校验脚本 |
| `.gitignore` 注释乱码 | 重写为 UTF-8 |

`.gitignore` 现覆盖：Gradle/构建产物、`dist/`、`releases/`、`.android-sdk/`、`.android-home/`、
`.build-tools/`、`.gradle-home/`、`local.properties`、`*.jks`、`*.keystore`、`*.p12`、`*.pepk`、
`keystore.properties`、`backups/`、`.recover/`、`.tmp/`、IDE 与系统文件。

## 3. 验证证据

- `git ls-files` 共 211 个文件，匹配 `*.jks|*.keystore|*.apk|*.aab|*.db|local.properties|keystore.properties`
  的结果为 **0**；
- 逐文件内容扫描本机用户名、开发者目录与历史签名口令等敏感串，命中 **0**；
- `releases/v1.0.0/LingSlip-src-v1.0.0.zip` 由 `git ls-files` 列表生成，共 212 个条目，
  只含一枚公开口令的标准 Android 调试密钥（见下节），不含发布密钥、构建产物与本地环境目录；
- 发布 APK 由同一签名证书（`CN=LingSlip`，SHA-256 `3264fe6b…3cbaa`）签署。

## 4. 重要提醒

若 `backups/`、`.tmp/pkg*` 或历史 `releases/*.zip` 曾经离开本机（发送、上传、共享），
其中的 `lingslip-release.jks` 与旧口令应视为已泄露：请重新生成发布密钥，并在应用市场完成密钥轮换。
仓库当前只保留新的、口令外置的签名流程。

## 5. 关于提交的调试密钥

`app/keystore/debug.keystore` 是 **Android SDK 标准调试密钥**（PKCS12，alias `androiddebugkey`，
口令 `android`，证书 `CN=Android Debug, O=Android, C=US`）。它由公开的固定口令保护，不含任何
私有身份信息，只用于 `assembleDebug` 的本地安装包签名。

提交原因：Android Gradle Plugin 默认把调试密钥放在 `$HOME/.android/debug.keystore`。在无网络、
`$HOME` 不可写或 CI 容器的干净克隆中，AGP 无法自动生成该文件，构建会以
`Execution failed for task ':app:validateSigningDebug'` 失败。把标准调试密钥放进仓库后，
**陌生人克隆代码即可直接 `./gradlew assembleDebug` 并得到可安装的已签名 APK**。

发布签名不受影响：`assembleRelease` 只读取 `keystore.properties` 或 `LINGSLIP_*` 环境变量，
缺失时产出未签名包；发布密钥永不进入仓库。若在应用市场使用 Play App Signing，此调试密钥不会
参与任何线上分发。
