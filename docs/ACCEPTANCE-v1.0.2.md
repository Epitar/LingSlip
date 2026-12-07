# 青苓笺 v1.0.2 验收报告

- 版本：**1.0.2**（versionCode **102**）
- 基线：v1.0.1（versionCode 101，数据库 v13）
- 本轮范围：模板同名判定纠偏、处方「⇄」显式切换按钮
- 构建：`:app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease` 全部成功

## 一、需求与实现对照

| 需求 | 根因 | 实现 | 结果 |
| --- | --- | --- | --- |
| 模板「名称同、说明不同」应直接并存 | `templates` 的 `index_templates_name` 为 UNIQUE，`saveTemplate` 只看名称 | 索引降级为普通索引（DB v14）；判定改为「名称 + 说明」完全一致才加序号 | ✅ |
| 同名同说明仍要加序号并提示 | 原实现未区分说明 | `Repository.saveTemplate` 返回 `TemplateSaveResult(renamed)`，`TemplateScreens` 弹 Toast「已存在同名同说明模板，已保存为…」 | ✅ |
| 中药行内显式显示 `⇄` | `HerbItemRow` 只把药名做成隐形点击区，从未渲染图标 | 药名右侧 34dp 点击热区 + 18dp `Icons.Outlined.SwapHoriz`，条件 `canSwitch` | ✅ |
| 西药/中成药行内 `⇄` 可点 | 原 16dp 图标嵌在整列点击区内，热区偏小 | 独立 34dp `Box` + 18dp 图标，`onToggleName()` 循环 | ✅ |
| 顺序：通用名 → 中文别名 → 商品名 → 英文名 | 别名命中时 `mode=3` | 保持 `WesternItem.canSwitch` 与 `nextDisplay()` 既有顺序；中药为「通用名 → 命中别名 → 其他别名」 | ✅ |

## 二、数据库迁移（13 → 14）

```kotlin
val MIGRATION_13_14 = object : Migration(13, 14) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("DROP INDEX IF EXISTS index_templates_name")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_templates_name ON templates(name)")
    }
}
```

- 不清库、不重建表，仅替换索引；升级后旧模板全部保留。
- `app/schemas/com.lingslip.app.data.AppDatabase/14.json` 已导出，索引 SQL 为
  `CREATE INDEX IF NOT EXISTS index_templates_name ON templates(name)`（**无 UNIQUE**）。

## 三、代码改动清单

| 文件 | 改动 |
| --- | --- |
| `app/src/main/java/com/lingslip/app/data/Entities.kt` | `TemplateEntity` 索引去掉 `unique = true` |
| `app/src/main/java/com/lingslip/app/data/AppDatabase.kt` | version 14；`MIGRATION_13_14`；加入 `addMigrations` |
| `app/src/main/java/com/lingslip/app/data/Daos.kt` | `TemplateDao.byName(name): List<TemplateEntity>` 取代 `findByName` |
| `app/src/main/java/com/lingslip/app/data/Repository.kt` | `saveTemplate` 按「名称 + 说明」判定；`uniqueTemplateName(base, description)` |
| `app/src/main/java/com/lingslip/app/editor/HerbSheet.kt` | 行内 34dp 热区 + `SwapHoriz`；统一 `canSwitch` 与循环逻辑 |
| `app/src/main/java/com/lingslip/app/editor/WesternSheet.kt` | 图标独立 34dp 热区、18dp |
| `app/src/test/java/com/lingslip/app/editor/PrescriptionNameTest.kt` | 新增 2 条别名/切换用例 |
| `app/build.gradle.kts` | versionCode 102 / versionName 1.0.2 |

## 四、构建与静态检查

| 项目 | 结果 |
| --- | --- |
| 单元测试 | **156 / 0 failed**（新增 2 条，共 156） |
| Lint | **0 errors / 2 warnings**（`MonochromeLauncherIcon` 提示） |
| Debug APK | 18,653,858 B |
| Release APK | 1,923,208 B（R8 + 资源压缩） |
| merged Manifest 权限 | 仅 `com.lingslip.app.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`，**无 INTERNET** |

## 五、交付物与 SHA-256

| 文件 | 大小 | SHA-256 |
| --- | --- | --- |
| `dist/LingSlip-debug.apk` | 18,653,858 B | `7FBEA533B0ADF63FF26E0CCDB11D398C929D32D5F1D969F542528D21FA983346` |
| `dist/LingSlip-debug-v1.0.2.apk` | 18,653,858 B | 同上 |
| `dist/LingSlip-release.apk` | 1,923,208 B | `24522AE4011CA10A2D0637E68DB70FE7F1335947FDA1C5933E63B669735C0FE5` |
| `dist/LingSlip-release-v1.0.2.apk` | 1,923,208 B | 同上 |
| `releases/v1.0.2/LingSlip-src-v1.0.2.zip` | 由暂存区 `git ls-files` 生成（162 文件），哈希见交付报告 |

安装命令：

```bash
adb install -r dist/LingSlip-release.apk
# 或
adb install -r dist/LingSlip-debug.apk
```

## 六、手工验收步骤（设备级）

> 本轮仍无法启动模拟器（WHPX 下 qemu `emu exited early`），以下为安装后的验收路径。

1. **模板同名不同说明**：模板页新建「复诊记录 / 说明 A」→ 再新建「复诊记录 / 说明 B」→ 两条并存，名称均为「复诊记录」，无 Toast。
2. **模板同名同说明**：再新建「复诊记录 / 说明 A」→ 保存为「复诊记录 (1)」，Toast 提示已重命名。
3. **中药切换**：编辑病历 → 中药 → 搜索 `qbg` → 添加「企边桂」→ 行内出现 `⇄` → 点击在「企边桂 / 肉桂 / 桂皮」循环，插入表格文字跟随当前名称。
4. **西药切换**：西药 → 搜索别名（如 `阿莫灵`）→ 添加后行内 `⇄` 可点，按「通用名 → 中文别名 → 商品名 → 英文名」循环。
5. **升级保留**：安装 v1.0.1 造数据 → 覆盖安装 v1.0.2 → 模板/病历/标签全部保留（Room 13→14 仅换索引）。
6. **无网络**：系统设置中查看应用权限，应显示「未请求任何权限」。

## 七、已知限制

- 设备级自动化回归未执行（模拟器环境故障），上述验收需在真机/可用模拟器上人工确认。
- 模板「同名同说明」序号上限 999，超出后退化为时间戳后缀（极端场景）。
