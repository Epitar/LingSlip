# 青苓笺 v1.0.1 验收报告（P0 抢修）

## 1. 交付物
| 文件 | 大小 (B) | SHA-256 |
|---|---:|---|
| dist/LingSlip-debug.apk | 18,637,474 | 2F20C1657C9E1E946665659594CB383A63AB223389799E37B492FD572F2B9EAD |
| dist/LingSlip-release.apk | 1,923,204 | 672BF463B925E19F39AFCE1255C7198E8E981B7B0936879DD29AACC4EFEF4429 |
| 
eleases/v1.0.1/LingSlip-src-v1.0.1.zip | 见 SOURCE_MANIFEST.txt | 见 SOURCE_MANIFEST.txt |

- 版本：versionCode **101** / versionName **1.0.1**
- 包名：com.lingslip.app；label：青苓笺
- 安装：db install -r dist/LingSlip-debug.apk
- release 签名：CN=LingSlip, O=LingSlip, C=CN（SHA-256 3264fe6b…cbaa）

## 2. 四个 P0 根因与修复
| 问题 | 根因 | 修复 |
|---|---|---|
| 同名模板闪退 | 	emplates 有唯一索引 index_templates_name；TemplateDao.insert 默认 ABORT；Repository.saveTemplate 与 UI 协程均未捕获 SQLiteConstraintException | saveTemplate 改为 	ry/catch 返回 TemplateSaveResult；保存前查重名，自动生成 名称 (1)…(999)；失败返回 0 由 UI Toast，不崩溃 |
| 同名医生「进入已有医生」闪退 | 导航从 Dialog 回调发起，与 Dialog 销毁同帧；
unCatching 未覆盖目的地；无 launchSingleTop；未校验医生是否已软删 | 弹窗只写 pendingTeacherId；屏幕级 LaunchedEffect 延迟一帧、getTeacher 校验 deletedAt、launchSingleTop、异常 Toast；成功后清空 |
| 处方别名添加后显示通用名 / 无切换 | HerbSheet.add 固定 
ame = herb.name，不记录命中的别名；PrescriptionItem.display 未赋值；行内切换条件写成 lternates.size > 1 | 新增行按搜索词匹配别名写入 display 与 lternates；⇄ 在 通用名 → 别名1 → 别名2 间循环；插入取 display；西药/中成药模式顺序调整为 通用名 → 中文别名 → 商品名 → 英文名，无候选时隐藏 |
| 添加标签看不到全局标签 | TagDao.observeAll() 带 EXISTS 过滤，零引用标签不返回；手输标签只在保存病历时落库 | 选择器改用 observeLibrary()；确认时立即 ddTag（INSERT OR IGNORE），未保存病历也可复用 |

## 3. 构建与静态检查
- :app:testDebugUnitTest：**154 / 0 失败**（新增 PrescriptionNameTest 4 条）
- :app:lintDebug：**0 Error / 2 Warning**（仅 MonochromeLauncherIcon）
- :app:assembleDebug / :app:assembleRelease：BUILD SUCCESSFUL
- merged manifest：ndroid.permission.INTERNET 出现 **0** 次；APK 权限仅 DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION

## 4. 手工验收步骤
1. 新建模板 A，再次新建同名模板（说明不同）→ 保存为 A (1) 并 Toast，无闪退。
2. 新建同名医生 → 弹窗「进入已有医生」→ 关闭弹窗后进入详情；医生已删除时 Toast「未找到该医生信息」。
3. 中药搜索 qbg → 添加企边桂 → 已选行显示「企边桂」，点击 ⇄ 在 企边桂/肉桂 间切换；插入表格为「企边桂 10g」。
4. 西药搜索别名添加 → 行名显示别名，⇄ 依次切换通用名/别名/商品名/英文名；插入表格使用当前名称。
5. 添加标签弹窗显示所有历史标签（含未被引用的）；输入新标签确定后，其他病历的标签弹窗立即可见。
6. 回归：中药 4 列居中、西药 2 列居中、针灸顿号、草稿保留、回收站、备份、主题切换、使用指南。

## 5. 已知限制
- 设备级验证仍受模拟器 emu exited early 限制，本轮以单元测试、静态检查与安装包结构校验为准。
- 同名模板自动加序号后不覆盖原模板，用户可在列表中按需删除。
