# 青苓笺 v1.0.0 交付报告

- 发布日期：2026-12-02
- 基线：v0.1.6（versionCode 16）
- 版本：**1.0.0**（versionCode **100**）
- 包名：`com.lingslip.app`
- 变更范围：仅版本号 + 重新构建 + 归档；未改任何业务代码与 UI

---

## 1. 版本号变更

`app/build.gradle.kts`

```diff
- versionCode = 16
- versionName = "0.1.6"
+ versionCode = 100
+ versionName = "1.0.0"
```

`versionNameSuffix = "-debug"` 保留：debug 包显示 `1.0.0-debug`，release 包显示 `1.0.0`。

### 1.1 版本号来源排查

| 位置 | 读取方式 | 结果 |
| --- | --- | --- |
| 设置 → 关于（行副标题） | `BuildConfig.VERSION_NAME`（`SettingsScreens.kt:234`） | 自动显示 1.0.0 |
| 关于页标题下版本行 | `BuildConfig.VERSION_NAME`（`SettingsScreens.kt:1686`） | 自动显示 1.0.0 |
| 备份 `settings.json` 的 `appVersion` | `packageManager.getPackageInfo(...).versionName`（`BackupManager.kt:66`） | 运行时读取，debug 为 `1.0.0-debug`、release 为 `1.0.0` |
| 源码/资源中硬编码 `0.1.6` | 全库 grep | **0 处** |

结论：无硬编码版本号，关于页与备份元数据都会自动跟随 Gradle 配置。

---

## 2. 构建结果

```text
:app:testDebugUnitTest   -> 150 tests / 0 failures
:app:assembleDebug      -> BUILD SUCCESSFUL
:app:assembleRelease    -> BUILD SUCCESSFUL
```

| 检查项 | debug | release |
| --- | --- | --- |
| badging versionCode | 100 | 100 |
| badging versionName | 1.0.0-debug | 1.0.0 |
| application-label | 青苓笺 | 青苓笺 |
| 声明权限 | 仅 `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` | 同 |
| `android.permission.INTERNET` | **无** | **无** |
| 大小 | 18,637,470 B | 1,923,204 B |
| 签名 | debug keystore | `CN=LingSlip` |

---

## 3. 交付物

| 文件 | 大小 | SHA-256 |
| --- | --- | --- |
| `dist/LingSlip-v1.0.0-debug.apk` | 18,637,470 B（17.77 MiB） | `2F309A56D7BE9B0769B38ED9F94E9C3177DAC30610DB7E5B9C95FBA0D66A0D89` |
| `dist/LingSlip-v1.0.0-release.apk` | 1,923,204 B（1.83 MiB） | `94B738DDD1045275C6E8DAFE160FD8209D0DB5A021D55305134E44442806481B` |
| `releases/v1.0.0/LingSlip-src-v1.0.0.zip` | 671,698 B | `6D9B7132A800F93E79C36F23D10BD5BEACB95FA05A435261494EBCBA4F6098FF` |
| `releases/v1.0.0/SOURCE_MANIFEST.txt` | — | 见文件内 |

安装：

```bash
adb install -r dist/LingSlip-v1.0.0-debug.apk
# 或
adb install -r dist/LingSlip-v1.0.0-release.apk
```

升级说明：versionCode 100，可直接覆盖安装；数据库结构为 v13，用户数据随 Room 迁移保留。

---

## 4. 源码归档

- 路径：`releases/v1.0.0/LingSlip-src-v1.0.0.zip`
- 文件数：284；解压后即可用 Android Studio 打开
- 包含：`README.md`（已修正为 `Room（SQLite）` 与 `约 2MB（Release）`）、`LICENSE`（GPL-3.0 全文）、`app/`、`gradle/`、`docs/`、`tools/`
- 排除：`build/`、`.gradle*/`、`.android-sdk/`、`.tmp/`、`dist/`、`releases/`、`backups/`、`*.jks`、`*.apk`

`SOURCE_MANIFEST.txt` 中同时记录了两个 APK 与 zip 的字节数与 SHA-256。

---

## 5. 权限与离线证明

```text
$ aapt2 dump permissions dist/LingSlip-v1.0.0-release.apk
package: com.lingslip.app
permission: com.lingslip.app.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION
uses-permission: name='com.lingslip.app.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION'
```

- merged manifest 中 `uses-permission` 仅上面这一条（AndroidX 自动注入的组件导出保护权限）；
- `android.permission.INTERNET` 在全库源码、源 Manifest、merged manifest、debug/release APK 中均为 **0 处**；
- 源码中 `java.net` / `HttpURLConnection` / `OkHttp` / `Retrofit` / `openConnection` 均为 0 命中；
- 依赖列表无任何网络库或图片加载库。

---

## 6. 已知限制

- 设备级手工回归仍受模拟器 `emu exited early`（WHPX 后退出）限制；本轮为版本号变更，未触达业务逻辑，150 项单测全部通过。
- debug 包体积包含调试符号与未压缩 dex，正式分发请使用 release 包（1.83 MiB）。

## 附：开源前安全加固（同日）

- 签名配置改为外部读取，源码不再含明文口令；
- 删除旧备份、工程副本与旧包名 keystore；
- git ls-files 210 个文件，无 *.jks|*.keystore|*.apk|*.aab|*.db、无 local.properties/keystore.properties、无本地绝对路径；
- release APK 重新构建后哈希更新为 EEE78CE5F975F986B86A4EFF211ADA7C4814E819A16984F1747632F1FA41DB46（证书不变），debug 哈希不变；
- 源码归档重建为 LingSlip-src-v1.0.0.zip，条目数与 SHA-256 见 releases/v1.0.0/SOURCE_MANIFEST.txt。

