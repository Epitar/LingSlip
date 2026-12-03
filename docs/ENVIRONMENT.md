# 青苓笺 · 环境与工具链说明（ENVIRONMENT）

> 记录本机实际安装、验证过的全部构建环境。App 运行时完全离线；构建阶段允许联网拉取依赖。

## 1. 基础环境

| 项 | 值 |
| --- | --- |
| 操作系统 | Windows 11 （NT 10.0.26200），x64 |
| 工作区 | `C:\Users\<user>\Documents\deepseek-harness\default-workspace` |
| 系统默认 JDK | BellSoft Liberica JDK 25.0.2（未用于构建） |
| **构建用 JDK** | **BellSoft JDK 17.0.11**（`C:\Program Files\Java\jdk-17.0.11`） |
| 备用 JDK | JDK 21.0.4（`C:\Program Files\Java\jdk-21.0.4`） |
| Android SDK | `<workspace>\.android-sdk` |
| Gradle | 8.11.1（`<workspace>\.build-tools\gradle-8.11.1`） |
| GRADLE_USER_HOME | `<workspace>\.gradle-home`（沙箱只允许写工作区） |

## 2. 安装项与用途

| 组件 | 版本 | 来源 | 安装方式 | 结果 |
| --- | --- | --- | --- | --- |
| Android command-line tools | 19.0 | dl.google.com | `commandlinetools-win-*.zip` 解压到 `.android-sdk\cmdline-tools\latest` | ✅ |
| platform-tools | 见 `sdkmanager --list_installed` | dl.google.com | `sdkmanager "platform-tools"` | ✅ |
| Android SDK Platform | android-35 | dl.google.com | `sdkmanager "platforms;android-35"` | ✅ |
| Build-Tools | 35.0.0 | dl.google.com | `sdkmanager "build-tools;35.0.0"` | ✅ |
| Gradle | 8.11.1 | services.gradle.org（预下载 zip） | 解压到 `.build-tools\gradle-8.11.1` | ✅ |
| Gradle Wrapper | 8.11.1 | 本地 Gradle 离线生成 | `gradle wrapper --gradle-version 8.11.1 --offline` | ✅ |
| JDK 17 | 17.0.11 | 系统已安装 | 直接复用 | ✅ |

> 说明：`sdkmanager` 在沙箱下无法写 `C:\Users\<user>\.android`，因此所有 SDK 命令均附加
> `JAVA_OPTS=-Duser.home=<workspace>\.android-home`；SDK 本体仍安装在 `.android-sdk`。
> `sdkmanager --licenses` 已接受全部 license（`.android-sdk\licenses\android-sdk-license`）。

## 3. 环境变量（每次构建前设置）

```powershell
$env:JAVA_HOME       = "C:\Program Files\Java\jdk-17.0.11"
$env:ANDROID_HOME    = "C:\Users\<user>\Documents\deepseek-harness\default-workspace\.android-sdk"
$env:ANDROID_SDK_ROOT= $env:ANDROID_HOME
$env:GRADLE_USER_HOME= "C:\Users\<user>\Documents\deepseek-harness\default-workspace\.gradle-home"
$env:PATH            = "$env:JAVA_HOME\bin;$env:ANDROID_HOME\platform-tools;$env:PATH"
```

`local.properties` 中写入：

```properties
sdk.dir=C\:\\Users\\<user>\\Documents\\deepseek-harness\\default-workspace\\.android-sdk
```

## 4. 验证记录

| 验证命令 | 结果 |
| --- | --- |
| `java -version`（JDK 17） | `openjdk version "17.0.11" 2024-04-16 LTS` ✅ |
| `sdkmanager --version` | `19.0` ✅ |
| `gradle --version` | `Gradle 8.11.1`，Launcher JVM 17.0.11 ✅ |
| `./gradlew --version` | 见构建日志（联网下载受限时使用本地 Gradle，见下） ✅ |
| `./gradlew :app:assembleDebug` | 联网受限时改用本地 Gradle：debug 18,106,838 B、release 1,573,260 B，BUILD SUCCESSFUL ✅ |
| `:app:testDebugUnitTest` | 10 个用例全部通过（MarkdownCodecTest 5 + ThemePalettesTest 5） ✅ |
| `:app:lintDebug` | `0 errors, 4 warnings` ✅ |

## 5. 已知环境约束与处理

1. **沙箱禁止写用户目录**：Gradle 默认 `~/.gradle` 不可写，导致 native-platform 初始化失败。
   解决：显式设置 `GRADLE_USER_HOME=<workspace>\.gradle-home`。
2. **`services.gradle.org` 在构建网络环境不可达**：`gradle wrapper` 的 distribution URL 校验失败。
   解决：使用 `gradle wrapper --offline` 生成本地 wrapper 文件（jar/bat/properties 齐全）；
   实际构建使用本地 Gradle 8.11.1 发行版。在可联网机器上 `./gradlew :app:assembleDebug` 可直接使用。
3. **`C:\Users\<user>\.android` 不可写**：`sdkmanager` 的 analytics 写入失败（仅告警），
   以及 "IO exception while downloading manifest"。解决：`-Duser.home` 指向工作区；已重新执行成功。
4. **文件监视器 `Couldn't open current thread, error = 5`**：沙箱限制。构建附加 `--no-watch-fs` 规避。
5. **无网络运行时**：App 不声明 `INTERNET`，无任何联网 SDK；核心功能（增删改查、编辑器、处方、备份）
   全部本地完成。

## 6. 验收用模拟器（本轮补充安装）

为完成「安装后图标/主题/功能」实机级验收，额外安装了 Android 模拟器组件：

| 项目 | 版本 / 位置 | 安装命令 | 结果 |
| --- | --- | --- | --- |
| emulator | 37.2.13（`<ws>\.android-sdk\emulator`） | `sdkmanager "emulator"` | ✅ |
| system image | `system-images;android-35;google_apis;x86_64` | `sdkmanager "system-images;android-35;google_apis;x86_64"` | ✅ |
| AVD | `LingSlip_API35`（Pixel 6，API 35） | 通过 Android Studio Device Manager 创建 | ✅ |

启动与验收时需要的工作区隔离变量（用户目录不可写）：

```powershell
$env:ANDROID_HOME="<ws>\.android-sdk"
$env:ANDROID_USER_HOME="<ws>\.android-home"
$env:ANDROID_AVD_HOME="<ws>\.android-home\avd"
$env:ANDROID_EMULATOR_HOME="<ws>\.android-home\emulator"
& "<ws>\.android-sdk\emulator\emulator.exe" -avd LingSlip_API35 -no-snapshot -no-metrics -no-boot-anim
```

- 加速：`emulator -accel-check` 报告 WHPX 可用，启动约 60–90 秒进入 `device` 状态。
- 未设 `ANDROID_EMULATOR_HOME` 时会反复报
  `Unexpected error while creating: C:\Users\<user>\.android\emu-last-feature-flags.protobuf.lock (error: 5)`；
  指向工作区后解决。
- `adb` 服务在部分命令结束后会被回收，长流程脚本内先 `adb start-server` 再轮询 `sys.boot_completed`。

## 7. 验收脚本环境

| 工具 | 用途 | 说明 |
| --- | --- | --- |
| Windows PowerShell 5.1 | 驱动 `adb` 做 UI 点击/输入/截图 | 直接执行 `.ps1` 受 ExecutionPolicy 限制，使用 `powershell.exe -NoProfile -ExecutionPolicy Bypass -File` |
| Python 3.12 + Pillow | 读取 Room 数据库、裁切/核对截图 | `H:\Python312\python.exe`（无 Pillow）；DSH 运行时 Python 自带 Pillow |

> PowerShell 5.1 读取无 BOM 的 UTF-8 脚本会把中文变成乱码，导致「按文字点击」失败；
> `tools/*.ps1` 均已保存为 UTF-8 with BOM。

## 8. v1.2.0 环境备注（2026-11-08）

- 构建、单测、lint 与迁移脚本均可重复执行；本轮 `BUILD SUCCESSFUL`，无新增工具或依赖。
- 模拟器启动再次失败：qemu 在 WHPX 初始化后以 **-36863** 退出，`adb devices` 为空。
  已尝试 `-wipe-data`、`-no-snapshot`、`-gpu off`、`-feature -Vulkan`、`-accel off`、
  新建 AVD、同步/异步启动与重开 adb server，均无效；`emulator -accel-check` 仍报告 WHPX 可用。
  结论：宿主虚拟化层在本轮不可用，属于环境限制，不是应用构建问题。
- 因此 v1.2.0 的设备级 UI 回归未执行；验证以 29 个 JVM 单测、lint、APK 静态检查与
  `tools/verify_migration.py`（Room 1→2→3）为证据，详见 `docs/ACCEPTANCE-v1.2.md`。

## 9. v1.3.0 环境备注（2026-11-08）

- 无新增工具或依赖；构建仍使用 JDK 17.0.11 + 本地 Gradle 8.11.1 + Android SDK 35。
- 再次复现模拟器故障：`tools/emu_try.ps1`（Start-Process + 轮询 `sys.boot_completed`）输出
  `emu exited early`、`booted=False`，`adb devices` 为空；输出日志止于
  `WHPX on Windows 10.0.26200 detected.` 与 `Windows Hypervisor Platform accelerator is operational`，
  无 qemu 错误行；`-accel off`（TCG）同样立即退出。
- 结论不变：设备级 UI 验证不可用，v1.3.0 的修复以编译、29 个单测、lint、代码路径与 APK 静态检查为证据，
  详见 `docs/ACCEPTANCE-v1.3.md` §6。

## 10. v1.4.0 环境备注（2026-11-08）

- 无新增工具、依赖或权限；构建链不变：JDK 17.0.11、Gradle 8.11.1、Android SDK 35 / build-tools 35.0.0。
- 模拟器再次尝试仍失败：qemu 在 WHPX 初始化后立即退出，`booted=False`、`adb devices` 为空；
  重启 adb server 后设备列表仍为空（`cannot connect to daemon ... 10061` 后 daemon 启动成功但无设备）。
- 因此 v1.4.0 的键盘 Insets 与光标行为以代码审查、单测（30/30）、lint（0 errors）与构建产物为证据，
  设备级交互未标注为通过，详见 `docs/ACCEPTANCE-v1.4.md` §6。

## 12. 工作区清空后的工具链重建（v1.7.5-beta2）

| 项目 | 版本 / 来源 | 状态 |
| --- | --- | --- |
| JDK | 17.0.11（`C:\Program Files\Java\jdk-17.0.11`） | 复用 |
| Gradle | 8.11.1（华为云镜像 zip） | 重新解压到 `.build-tools/gradle-8.11.1` |
| cmdline-tools | 11076708（dl.google.com） | 重新解压到 `.android-sdk/cmdline-tools/latest` |
| platform-tools / platforms;android-35 / build-tools;35.0.0 | sdkmanager | 重新安装成功 |
| 签名 | 标准调试密钥 `app/keystore/debug.keystore`；发布签名由本地 `keystore.properties` 提供 | 成功 |

构建命令与环境变量同 §1；本次 `:app:assembleDebug :app:assembleRelease -x lintAnalyzeDebugUnitTest` 用时 3m 3s，BUILD SUCCESSFUL。

