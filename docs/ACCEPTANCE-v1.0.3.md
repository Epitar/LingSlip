# 青苓笺 v1.0.3 验收报告

- 版本：**1.0.3**（versionCode **103**）
- 基线：v1.0.2（102，数据库 v14）
- 主题：修复「别名检索添加后 `⇄` 不出现 / 无法切换」的数据断层与布局挤压

## 一、根因（真机现象为何与代码不符）

### 1. 数据断层：`HerbEntry.aliases` 永远是空列表

`HerbPrescriptionSheet` 里构建药材列表的调用是：

```kotlin
CatalogLayer.herbs(catalog, overrides, customHerbs)   // 第 4 个参数 aliases 取了默认 emptyMap()
```

`CatalogLayer.herbs(...)` 的签名是：

```kotlin
fun herbs(catalog, overrides, customs, aliases: Map<String, List<String>> = emptyMap())
...
HerbEntry(..., alias = o?.alias.orEmpty(), aliases = aliases[herb.name].orEmpty(), ...)
```

也就是说：

- 搜索能命中「企边桂」，是因为匹配用的是覆盖层的 `alias` 单字段字符串；
- 但 `herb.aliases` 从未被填充 → `matchedAlias()` 返回 null、`alternates` 为空 → `canSwitch=false` → **`⇄` 一次都不会渲染**；
- 用户点到的只是「药名文字」上的隐形点击区，它同样被 `enabled = canSwitch` 禁用。

**修复**：打开面板时从 `catalog_aliases` 读取别名表并传入：

```kotlin
var aliasMap by remember { mutableStateOf<Map<String, List<String>>>(emptyMap()) }
LaunchedEffect(Unit) {
    aliasMap = runCatching { app.repository.catalogAliases("herb") }.getOrDefault(emptyMap())
}
val herbs = remember(customHerbs, overrides, aliasMap) {
    CatalogLayer.herbs(catalog, overrides, customHerbs, aliasMap).filter { !it.hidden }
}
```

搜索匹配同时使用 `alias` 字段与 `aliases` 列表，保证“能搜到”就“能带上别名”。

### 2. 布局挤压

药名 `Text` 只写了 `weight(1f)`，没有 `maxLines/ellipsis`；`⇄` 用 `size(34.dp)` 但参与 Row 的剩余空间分配。当剂量框（76dp）、单位、删除图标同时存在时，长药名会把按钮挤到边界外。

**修复**：

- 药名 `Text` 加 `maxLines = 1`、`overflow = TextOverflow.Ellipsis`；
- `⇄` 改为固定槽位 `widthIn(min = 32.dp, max = 32.dp).height(32.dp)`，图标 20dp、`primary` 色；
- 图标使用独立 `Box.clickable`，不复用外层 `clickable`，避免事件被吞；
- 西药行同样处理（文本 `weight(1f, fill = false)` + 椭圆、独立 32dp 槽位）。

## 二、改动文件

| 文件 | 改动 |
| --- | --- |
| `app/src/main/java/com/lingslip/app/editor/HerbSheet.kt` | 加载 `catalogAliases("herb")` 并传入 `CatalogLayer.herbs`；搜索合并别名；行内固定 32dp `⇄` 槽位、文本省略 |
| `app/src/main/java/com/lingslip/app/editor/WesternSheet.kt` | 文本省略、固定 32dp 槽位、20dp 图标 |
| `app/src/test/java/com/lingslip/app/editor/PrescriptionNameTest.kt` | 新增 `nextDisplay_cyclesThroughAliases` |
| `app/src/test/java/com/lingslip/app/data/CatalogLayerTest.kt` | 新增 `herbEntries_carryAliasTagsFromDatabase`（验证别名表透传） |
| `app/build.gradle.kts` | versionCode 103 / 1.0.3 |

## 三、测试与构建

| 项目 | 结果 |
| --- | --- |
| 单元测试 | **158 / 0 failed** |
| Lint | **0 errors / 2 warnings** |
| Debug APK | 18,653,858 B |
| Release APK | 1,923,208 B |
| merged Manifest | 仅 `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`，无 INTERNET |

## 四、交付物

| 文件 | 大小 | SHA-256 |
| --- | --- | --- |
| `dist/LingSlip-debug.apk`（含 `-v1.0.3` 副本） | 18,653,858 B | `F07C5CB669B2E555B1BB923AE1E5EECBF2EEAF39D9B5E609228E932C2505D3CA` |
| `dist/LingSlip-release.apk`（含 `-v1.0.3` 副本） | 1,923,208 B | `68DA01C3A5A117D19960AD1378929CDE4FC54687B254C7B5DC700E0D6D61A396` |
| `releases/v1.0.3/LingSlip-src-v1.0.3.zip`（163 文件） | 见交付报告 | 见交付报告 |

```bash
adb install -r dist/LingSlip-release.apk
```

## 五、手工验收步骤

1. 设置 → 内置与自定义数据 → 中药 → 编辑「肉桂」→ 别名标签添加「企边桂」「桂皮」→ 保存。
2. 新开病历 → 中药 → 搜索 `qbg` 或「企边桂」→ 点结果「肉桂」→ 已选行应出现 **⇄**（20dp、主题色）。
3. 点 `⇄`：名称在「企边桂 → 桂皮 → 肉桂」间循环；再次添加时插入文本使用当前显示名。
4. 长药名（如「醋炙延胡索」）下按钮仍在行内可见，不被剂量框挤出。
5. 西药/中成药：搜索别名（如「阿莫灵」）→ 添加后 `⇄` 可点，顺序「通用名 → 中文别名 → 商品名 → 英文名」。
6. 覆盖安装 v1.0.2 → 数据保留（DB 仍为 v14，无迁移）。

## 六、已知限制

- 本轮仍无法启动模拟器（WHPX `emu exited early`），未做设备级自动化；上述步骤需真机确认。
- 若用户从未为某药材配置别名标签，则不会出现 `⇄`（这是正确行为，不是缺陷）。
