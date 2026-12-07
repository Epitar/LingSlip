# 验收报告 · 青苓笺 v1.0.5

> 版本：`1.0.5`（versionCode **105**） · 包名：`com.lingslip.app` · 构建日期：2026-12-07
> 主题：修复“分类数据丢失 + 表单冗余 + 别名检索断层”。

## 1. 交付物

| 文件 | 大小 | SHA-256 |
| --- | ---: | --- |
| `dist/LingSlip-debug.apk`（= `-v1.0.5`） | 18,686,626 B | `05FB95EBD60C7E9354E2DF9D5F33A68B2D0D54D5F69A350468EF914ED8DE7595` |
| `dist/LingSlip-release.apk`（= `-v1.0.5`） | 1,939,796 B | `9F4AD24A06DDC4162E92264550090C58A6CD99520064AD73F0043DCD6A92E7AE` |
| `releases/v1.0.5/LingSlip-src-v1.0.5.zip` | 见同目录 `SHA256SUMS.txt` | 见同目录 `SHA256SUMS.txt` |

> 源码压缩包随最终文档生成，其大小与 SHA-256 记录在 `releases/v1.0.5/SHA256SUMS.txt`，避免文档自引用导致的哈希漂移。

安装：`adb install -r dist/LingSlip-debug.apk`

- merged Manifest 权限仅 `com.lingslip.app.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`，**无 INTERNET**。
- release 由 `app/keystore/lingslip-release.jks`（`CN=LingSlip`）签名，口令仅从 `keystore.properties` / `LINGSLIP_*` 读取。
- 源码归档由 `git ls-files` 生成，共 166 个条目，不含 keystore、APK、数据库。

## 2. 本次修复

### 2.1 内置分类被“其他”覆盖（P0）

- 根因：v1.0.4 新增路径把空分类写成“其他”，读写时 `ifBlank` 又把“其他”视为有效值，遮蔽了 assets 的原始分类。
- 修复：
  - `CatalogLayer.kt`：内置中药分类忽略空白与“其他”，回退 assets。
  - `Repository.healHerbCategories(herbs)`：启动时把覆盖层里变脏的内置中药分类写回 assets 原值；**assets 不存在的自定义药一律跳过**。
  - `LingSlipApp.kt`：`onCreate` 与 `reloadData` 均调用自愈。
- 结果：麻黄、桂枝等恢复“解表药”，自定义药分类不受影响。

### 2.2 商品名并入别名（逻辑废弃）

- `MedStore.mergeBrandsIntoAliases()`：把 `medications.brandNames` 拆分为独立别名写入 `catalog_aliases`，再把并集写回 `brandNames` 作为检索缓存；不物理删列，`MedIndex` 品牌检索继续可用。
- 表单与设置页删除全部“商品名”输入框与文案；新增/编辑只保留一个“别名”区。
- release dex 字符串扫描：`商品名` **0 命中**。

### 2.3 表单极简与拼音

- 新增不显示拼音输入与按钮：保存时自动生成（内置取 assets、自定义取 `Polyphone`），Toast「已自动生成拼音，若检索有误请前往编辑修改」。
- 编辑删除长拼音输入框，仅标题右侧 `✏️`；弹窗逐槽预填，assets 拼音优先。
- 字段定稿：中药=名称/别名/功效分类/特殊煎法；西药/中成药=名称/别名/常用剂型/规格/数量；腧穴=名称/别名/所属经络。
- 别名输入提示统一为「输入别名」。

## 3. 构建与检查

| 检查 | 结果 |
| --- | --- |
| `:app:testDebugUnitTest` | **160 / 0**（新增分类回退用例） |
| `:app:lintDebug` | **0 Error / 2 Warning** |
| `:app:assembleDebug` | 成功，18,686,626 B |
| `:app:assembleRelease` | 成功，1,939,796 B（R8 + resource shrink） |
| `verify_migration` | 无 DB 版本变更（仍为 15），无需迁移 |
| 权限 | 无 INTERNET，无存储/相机等敏感权限 |

## 4. 手工验收步骤

1. 卸载旧版后安装 `dist/LingSlip-debug.apk`，确认关于页版本为 `1.0.5`。
2. 设置 → 内置与自定义数据 → 中药：麻黄/桂枝分类应为“解表药”，不是“其他”。
3. 随意把某味内置药分类改成“其他”并重启，应自动恢复原分类；自定义药不受影响。
4. 打开中药/西药表单：只有名称、别名、分类/剂型、煎法/规格/数量；无拼音输入，无“商品名”。
5. 新增自定义药：保存后弹出拼音提示 Toast；编辑时点 ✏️ 可见已预填拼音。
6. 编辑别名后搜索 `aml`/`amxl` 仍可命中；西药品牌词仍可检索。

## 5. 已知限制

- 模拟器在本机因 WHPX 故障无法启动，本轮未做设备级点击回归；上述结论来自编译、单测、dex 字符串与资源检查。
- 分类自愈只处理 `kind = herb` 的覆盖层记录；其他类型分类不做改写。
