# 青苓笺 · 图标设计说明（ICON）

> 图标全部由自绘 VectorDrawable / XML 实现，未下载、未引用任何第三方图标、图片或字体素材。

## 1. 设计理念

「青苓笺」记录的是**师生之间、一页一页积累下来的临证经验**。图标以「翻开的跟诊记录册」为主体，
把三件事压缩进一个可在 48px 下识别的轮廓：

1. **翻开的册页**：两张内页从书脊向左右展开，直接对应「老师 → 患者 → 每次就诊病历」的层级记录；
2. **脉象波形**：一道穿过双页的起伏线条，取自中医切诊的脉搏意象，也像一条持续记录的心电轨迹；
3. **朱砂印章**：右上角的方形印章，是中医处方与医案上常见的钤印，代表「这次跟诊已被郑重记下」。

图形数量克制在 3 个元素内，没有中文小字，避免小尺寸下糊成一团。

## 2. 图形结构（108 × 108 viewport）

| 图层 | 造型 | 说明 |
| --- | --- | --- |
| 封皮 | 圆角矩形 `M23,44…85,81` | 深墨绿封皮，托住内页，形成薄册的厚度与层次 |
| 左内页 | 贝塞尔曲边 `M26.5,41 … Z` | 暖米白纸面，靠近书脊处略微上翘 |
| 右内页 | 镜像曲边 | 与左页对称，中缝留 2 单位书脊折痕 |
| 页脚线 | 两条 1.4 宽圆头短线 | 暗示手写病历的行距，不抢主体 |
| 脉象 | 2.8 宽折线，5 个波峰波谷 | 落在双页下半部，避免与印章重叠 |
| 印章 | 7.6 × 8.2 圆角方块 + 镂空印心 | 朱砂色，压在右上页角 |

主体图形位于中心约 **62 × 44** 的区域（x 23–85，y 37–81），完整落在自适应图标
66 × 66 的安全区内，圆形、圆角方形、squircle 裁切均不会切到脉象或印章。

## 3. 配色

| 名称 | HEX | 用途 |
| --- | --- | --- |
| 墨绿（主） | `#16443A` | 自适应图标背景层、品牌主色 |
| 册封绿 | `#1E5B4C` | 前景封皮，比背景略亮，形成层次 |
| 暖米白 | `#F6EFDF` | 内页纸面、印心镂空 |
| 纸影 | `#E2D7BF` | 页脚横线 |
| 书脊 | `#D8CBB1` | 中缝折痕 |
| 赭石 | `#D08A57` | 脉象波形，暖色点缀 |
| 朱砂 | `#B4553C` | 印章，中医处方符号 |

深青绿 + 暖米白为主调，赭石 / 朱砂只做小面积点缀，符合「沉稳、可长时间使用」的定位。

## 4. 资源清单

| 文件 | 作用 |
| --- | --- |
| `app/src/main/res/drawable/ic_launcher_foreground.xml` | 自适应图标前景（108×108，书册 + 脉象 + 印章） |
| `app/src/main/res/drawable/ic_launcher_monochrome.xml` | Android 13 主题图标单色层（纯白描边/填充，由系统取色） |
| `app/src/main/res/drawable/ic_app_logo.xml` | 关于页展示用 108×108 图标（同一图形的自包含版本，可在 Compose 中 `painterResource` 加载） |
| `app/src/main/res/values/ic_launcher_background.xml` | 背景色 `#16443A`，同时定义 `brand_background` |
| `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml` | API 26+ 自适应图标（background + foreground） |
| `app/src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml` | API 26+ 圆形图标 |
| `app/src/main/res/mipmap-anydpi-v33/ic_launcher.xml` | API 33+ 自适应图标，额外含 `<monochrome>` 层 |
| `app/src/main/res/mipmap-anydpi-v33/ic_launcher_round.xml` | API 33+ 圆形图标，含 `<monochrome>` 层 |

`AndroidManifest.xml` 中：

```xml
android:icon="@mipmap/ic_launcher"
android:roundIcon="@mipmap/ic_launcher_round"
```

## 5. 自适应与单色图标

- **前景安全区**：108×108 viewport 中所有可见图形限制在中心 66×66 内（实际 62×44），
  外围留白可被系统裁切为圆形 / 圆角方形 / squircle。
- **背景层**：纯色 `#16443A`，不随主题变化，保证桌面图标在浅色/深色壁纸上都有稳定对比。
- **单色层**：`ic_launcher_monochrome.xml` 只使用 `#FFFFFFFF`，系统在 Android 13+ 主题图标模式下
  按壁纸/主题重新着色；描边宽度 2.4–3.0，保证单色渲染时书页与脉象仍可分辨。
- **无外部素材**：全部 path 数据由本任务手写，矢量资源仅依赖 `android:` 命名空间，无网络、无版权风险。

## 6. 关于页复用

「关于青苓笺」页面使用 `painterResource(R.drawable.ic_app_logo)` 展示同一图形（112dp，26dp 圆角裁切），
下方显示应用名「青苓笺」、版本号（`BuildConfig.VERSION_NAME`）与「完全本地离线运行」说明。

> `ic_app_logo.xml` 是同一图形的自包含矢量版本：adaptive-icon XML（`mipmap-anydpi-*`）不能由
> `painterResource` 加载，早期直接用 `R.mipmap.ic_launcher_round` 会抛
> `IllegalArgumentException: Only VectorDrawables and rasterized asset types are supported`，
> 故关于页单独使用该 drawable，二者图形、配色完全一致。

## 7. 验证方式

```powershell
# 1. 图标资源已打包进 APK
aapt2 dump resources app-debug.apk | Select-String "mipmap/ic_launcher"

# 2. APK 声明的应用图标与名称
aapt2 dump badging app-debug.apk | Select-String "application-icon|application-label"

# 3. 自适应图标 XML 含 monochrome 层（v33）
aapt2 dump xmltree app-debug.apk --file res/mipmap-anydpi-v33/ic_launcher.xml
```

桌面图标已在 Android 15 模拟器（Pixel Launcher）中目视确认：深绿圆角方形、米白册页、赭石脉象、
朱砂印章均正常显示，无破图；「应用信息」页中 adaptive icon 以圆形裁切显示，`<monochrome>` 层由系统
主题图标机制取色。对应截图见 `docs/screenshots/` 与本报告第 5 节。


## v0.0.1 青苓笺图标（用户提供品牌图）

- 素材：用户提供的 2048×2048 三叶+圆点图（浅蓝 `#9BC7E8`、浅绿 `#AAC6B9`、淡紫 `#CCC6E0`、浅黄绿圆点）。
- 处理：Python/Pillow 去白底（软阈值羽化）→ 内容居中放入 108dp 画布，内容占中央 66dp 安全区（比例 0.61）。
- 多密度：`drawable-mdpi/hdpi/xhdpi/xxhdpi/xxxhdpi/ic_launcher_foreground.png`（108/162/216/324/432 px）。
- Adaptive Icon：`mipmap-anydpi-v26` 与 `v33` 的 `ic_launcher(_round).xml`，背景 `#FFFFFF`，前景引用上述 PNG；v33 提供 `ic_launcher_monochrome.xml` 单色剪影供 Android 13 主题图标使用。
- 关于页：`drawable-nodpi/ic_app_logo.png`（白色圆角底 + 同源图形，432 px）。
- 无外部字体、无网络素材，版权随用户提供的品牌图。
