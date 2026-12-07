# 青苓笺 (LingSlip)

> 青衿习案，指下成笺

<p>
  <img alt="Platform" src="https://img.shields.io/badge/Platform-Android%208.0%2B-3DDC84?logo=android&logoColor=white">
  <img alt="Kotlin" src="https://img.shields.io/badge/Kotlin-2.0-7F52FF?logo=kotlin&logoColor=white">
  <img alt="Compose" src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white">
  <img alt="Room" src="https://img.shields.io/badge/Room-SQLite-003B57">
  <img alt="Offline" src="https://img.shields.io/badge/Offline-No%20INTERNET-2E7D6B">
  <img alt="License" src="https://img.shields.io/badge/License-GPL--3.0-blue">
</p>

**青苓笺** 是一款专为医学生（尤其是中医学生）打造的离线病历记录软件。它非常适合用于**跟诊、见习、实习**等临床场景下的病历快速记录。

软件完全本地运行，**无需联网、无广告、无需注册账号**，并采用 GPL-3.0 协议开源。所有数据仅保存在您的设备上，把最纯粹的记录体验还给用户。

- **应用名**：青苓笺
- **包名**：`com.lingslip.app`
- **兼容性**：Android 8.0 (API 26) 及以上
- **下载体验**：请前往 [Releases](https://github.com/Epitar/LingSlip/releases) 页面下载最新 APK。

---

## ✨ 核心特性

- 🗂️ **临床层级记录**：严格按照「医生 → 患者 → 病历」层级记录，使用场景明确，操作逻辑简单易上手。

- 🧾 **中医专属处方笺**：支持中药处方一键生成模拟真实处方笺的 **4 列多行居中表格**（包含剂量与特殊煎法）；针灸处方一键生成顿号分隔格式。示例：
  
  | 人参 9g  | 茯苓 9g | 白术 9g | 甘草 9g |
  |:------:|:-----:|:-----:|:-----:|
  | 熟地黄 9g | 当归 9g | 白芍 9g | 川芎 9g |

- 💊 **多形态处方支持**：支持西药、中成药生成 2 列处方表格，包含药品名、剂型、规格与数量。示例：
  
  | 硝酸甘油 | 片剂 0.5mg 1瓶 |
  |:----:|:-----------:|
  | 归脾丸  | 水丸 6g 1盒    |

- 🔎 **极速拼音检索**：强大的底层引擎，支持“汉字 | 全拼 | 首字母 | 混合前缀”。例如搜 `hq` 或 `hqi` 秒出“黄芪”。支持自定义别名及拼音纠错。

- 📝 **所见即所得编辑器**：底层采用 Markdown 保存，支持加粗、列表、引用、图片、视频及待办，支持长按拖动排序工具栏。

- 🎨 **极致的个性化**：内置青苓、莫奈、马卡龙、莫兰迪四大系列共 40 套配色，支持浅色/深色模式，支持导入本地字体。

- 📤 **离线局部分享**：采用收件箱机制，方便医生间通过微信/QQ分享典型病案，且自带数据隔离保护，防止污染主列表。

- 💾 **数据自由与安全**：支持单文件 ZIP 全量备份（可选密码加密）。可选 SAF 目录同步，将病历直接导出为带 YAML 头的 `.md` 文件。

---

## 🤖 关于开发：一次纯粹的 Vibe Coding 尝试

本项目是 **Vibe Coding（氛围编程）** 的一次深度实践。整个软件的从 0 到 1，**100% 的代码均由 AI 智能体（DeepSeek Harness）编写生成**。

---

## 🚀 快速上手

1. **建医生**：在首页点击右下角“+”新建医生档案。
2. **建患者**：进入医生详情页，点击“+”添加患者。
3. **写病历**：进入患者详情，点击“+”新建病历，在正文区域使用工具栏自由排版。
4. **开处方**：点击底部处方图标，搜索药物并一键插入。
5. **重备份**：前往「设置 -> 备份与恢复」定期导出 ZIP 备份以防丢失。

*(更详细的操作说明，请前往软件内的「关于青苓笺 -> 使用指南」查看。)*

---

## 🧱 技术栈

| 层次  | 选择                                       |
| --- | ---------------------------------------- |
| 语言  | Kotlin                                   |
| UI  | Jetpack Compose + Material Design 3      |
| 持久化 | Room（SQLite）+ DataStore Preferences |
| 文件  | SAF（Storage Access Framework）+ 应用私有目录    |
| 加密  | `javax.crypto` AES-256-GCM + PBKDF2      |
| 构建  | Gradle (Kotlin DSL) + R8 + 资源压缩          |

> **依赖极简**：无 Firebase、无广告 SDK、无网络库、无第三方图片加载库。极致轻量，安装包仅约 2MB（Release）。

---

## 🛠️ 编译指南

### 环境要求

- JDK 17
- Android SDK Platform 35、Build-Tools 35.0.0
- 环境变量 `ANDROID_HOME` / `ANDROID_SDK_ROOT` 指向 SDK 目录

### 克隆与打包

```bash
git clone https://github.com/Epitar/LingSlip.git
cd LingSlip

# macOS / Linux
./gradlew assembleDebug

# Windows
gradlew.bat assembleDebug
```

安装到设备：

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

---

## 📁 数据与隐私

- **数据库**：应用私有目录 `databases/lingslip.db`（Room，不加密）。
- **附件与字体**：保存在应用私有目录，随系统应用卸载而清除（请务必定期备份）。
- **权限说明**：应用**不申请** `INTERNET` 权限，没有任何上传数据的可能。拍照、选图使用系统原生 API；导入导出使用 SAF 授权。

---

## ⚖️ 免责声明

本项目仅供**医学学习与交流**使用，所记录内容**不可作为临床诊疗依据**。任何擅自将本应用内容用于医疗决策的行为，后果由使用者自行承担。

---

## 📄 许可证

Copyright (c) 2026 Epitar

本项目采用 **GNU General Public License v3.0** 许可，全文见 [LICENSE](LICENSE)。
你可以自由使用、修改与分发，但衍生作品必须以相同协议开源，且不提供任何担保。

> 当前版本：**1.1.0**（versionCode 111）。
