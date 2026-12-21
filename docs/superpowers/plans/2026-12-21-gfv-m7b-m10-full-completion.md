# GeoFunVis M7-B 收尾至 M10 全量补全实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 在 `36ac097` 基础上完成 M7-B 剩余扩展视图、M8 AWT 兜底收敛、M9 剩余桌面能力中可迁移项与 M10 代码治理，所有可实现项迁移到 JavaFX/纯 Java，高成本低收益项明确登记暂缓。

**Architecture:** 大块（Block）串行推进，每块内多个子代理在独立 git worktree 并行开发互不重叠的文件，主代理统一合并、接线共享文件（菜单/i18n/GuiManager/SmokeRunner/文档）、执行全量测试与冒烟后提交，再进入下一大块。新模块 `geo-renderer-javafx` 承担 retex 的 JavaFX 图形与字体工厂，`geo-ggbjdk` 提供纯 Java `java.awt.geom` 替代实现；`geo-canvas-desktop` 与 `geo-renderer-desktop` 在 FB-01/FB-06/FB-07 完成后整体退役。

**Tech Stack:** Java 17、JavaFX 17.0.6、GeoGebra `geo-common` 内核、ZONEM（OpenGL 3.3 Core / LWJGL）、JUnit 5、Maven 离线构建（`MAVEN_OPTS="-Xmx512m" mvn -o ...`）。

---

## 一、迁移可行性判定

| 待办项 | 判定 | 依据与路径 |
|---|---|---|
| CAS 与 `GeoCasCell`/绘图/依赖单元格联动 | 立即迁移 | 公共 `CASView`/`CASInputHandler`/`CASTable`/`GeoCasCell` 已存在；参考 desktop `CASViewD`/`CASTableD`，JavaFX 重写表格与编辑器 |
| 构图协议拖拽排序/断点勾选/HTML 导出 | 立即迁移 | 公共 `ConstructionTableData`、`Construction.moveInConstructionList`、`GeoElement.setConsProtocolBreakpoint`、`ConstructionProtocolView.getHTML` 已存在 |
| 虚拟键盘完整布局 | 立即迁移 | `geo-keyboard-base` 模型工厂与 `KeyboardRowDefinitionProvider`/`LocalizedTemplateKeyProvider` 已存在，JavaFX 渲染行/加权键 |
| 动态练习网页导出 | 立即迁移 | 公共 `HTML5Export.getFullString(app)` 已存在；补齐 `GfvApp` 宽高与预览图 base64 后写出 HTML |
| 概率 XML 视图未创建时保留 + 统计 HTML 渲染 | 立即修复 | `ProbabilityCalculatorSettings`/`StatisticsCollection` 已持数据，抽取 XML 写出器；渲染器补齐常用行内标签 |
| FB-01 retex AWT 离屏渲染 | 立即迁移 | 平台接口约 1300 行、desktop 实现约 1200 行；新增 `geo-renderer-javafx` 以 JavaFX Canvas/Text 实现 |
| FB-07 `java.awt.geom` 纯几何运算 | 立即迁移 | GeoGebra `source/shared/ggbjdk` 为纯 Java 几何实现（41 文件约 2.18 万行，无 `java.awt` 依赖），移植为 `geo-ggbjdk` 并适配 13 个 `*Fx` 类 |
| FB-03 `.ggb` JPEG 写出残留 | 立即迁移 | 自研纯 Java 基线 JPEG 编码器 `FxJpegEncoder`，替换 `GfvXmlio` 的 `ImageIO`/`BufferedImage` |
| FB-06 `geo-canvas-desktop` 过渡模块 | 立即迁移 | FB-01 完成后 `geo-renderer-desktop` 不再被引用；`GgbRoundTripTest` 改用 `geo-ggbjdk` 无头工厂后删除两个 AWT 模块 |
| FB-08 MathField 纯文本编辑 | 立即迁移 | `geo-editor-base` 的 `MathFieldInternal` 已含全部编辑逻辑，`MathFieldD` 仅约 200 行展示层；实现 JavaFX `GfvMathField` 并接入代数区行内编辑 |
| Tools 菜单（自定义/新建/管理工具） | 立即迁移 | 公共 `ToolCreationDialogModel`/`ToolManagerDialogModel` 已存在；JavaFX 对话框 + 工具栏定义编辑对话框 |
| 3D 完整风格栏与设置扩展 | 立即迁移 | 在现 3D 工具条基础上增加风格栏按钮：平面/裁剪盒/视角方向/旋转动画/投影/点样式等，并扩展 3D 设置属性 |
| 3D COLLADA 导出 | 立即迁移 | 基于 `Gfv3DSceneSnapshot` 输出 COLLADA 1.5 XML（纯 Java），菜单与 `.dae` 保存 |
| 样式栏高级按钮（点捕捉/文本对齐等） | 可迁移子集 | `EuclidianSettings.setPointCapturing` 已由公共控制器消费；实现点捕捉模式与文本对齐等已有属性，其余视依赖情况登记简化 |
| `GfvGuiManager`/`GfvSmokeRunner` 拆分 | 代码治理 | 按职责提取协作类，保持外部 API 与 smoke 输出不变 |
| 清理占位/TODO、补充回归与性能验证、退役 `fxgeometric-legacy` | 代码治理 | 扫描主源码 TODO/占位；新增回归与性能稳定性测试；删除过渡模块 |
| LaTeX 公式矢量导出（SVG/PDF 曲线/文字） | **暂缓** | 需将 retex `Graphics2DInterface` 的字形绘制完整桥接到 SVG path / PDF 数学字体，工作量大；FB-01 后以 JavaFX 渲染透明图像内嵌，已无 AWT 依赖且清晰 |
| 第二 2D 视图（EV2） | **暂缓** | GFV 为单 2D 视图架构，`GfvApp`/`GfvLayout`/`MyXMLHandler`（含 web Classic 3D 兼容映射）全链路需重构，风险高且 Classic 默认不显示 |
| 3D 平面视图（`EuclidianViewForPlane`） | **暂缓** | 依赖 3D 绘图区平面停靠、3D drawable 与独立 2D 视图联动，改造成本高 |
| 3D 高级对象（隐式曲线/曲面、角度对象、曲面样式）与 3D 线宽/线型/虚线 | **暂缓** | ZONEM `RenderItem`/`RenderMeshData` 无独立线宽/虚线/高级样式字段，需扩展渲染管线与专用着色器；当前主对象族覆盖已满足主要场景 |

---

## 二、执行与验证规则（所有子代理必须遵守）

1. 编码规范：4 空格缩进、UTF-8、无通配符导入、`switch` 必须有 `default`、禁止空 `catch`、禁止 `// TODO` 占位、生产代码禁止 `System.out/err`（`GfvSmokeRunner` 既有日志输出除外）、工具类 `final` + 私有构造器抛 `AssertionError`、类/方法/关键步骤中文注释且注释与日志**标点必须用英文**（`,` `.` `:` `;` `(` `)` 等）。
2. 所有新模块 `pom.xml` 必须包含 `<description>`。
3. 子代理在独立 git worktree 中工作，只修改各自任务列出的文件；禁止修改 `gfv-desktop/src/main/resources/gfv/i18n/gfv*.properties`、`GfvMenuBar.java`、`GfvApp.java`、`GfvSmokeRunner.java` 等共享文件（任务明确分配的除外），需要的接线与 i18n key 在最终报告中列明，由主代理统一处理。
4. 子代理完成实现后运行相关模块测试（`mvn -o -pl <module> -am -Dtest=<Test>` 或 `mvn -o -pl <module> -am test`），提交一个聚焦 commit（中文简要说明、无 `feat:/fix:` 前缀、贡献者不得出现 `claude`），报告 commit hash/分支、改动文件、测试输出与待接线事项；不在子代理阶段运行完整 smoke/fat JAR。
5. 主代理每块合并后：审查代码规范 → 接入共享菜单/i18n/冒烟 → `mvn -o clean test` 全绿 → 复制 GeoGebra e2e `circles.ggb` 到 `gfv-desktop/target/smoke/circles.ggb` → 运行标准 smoke 确认 `GFV_SMOKE_OK` → 更新文档并提交 → 进入下一块。
6. 最终块额外执行 `mvn -o -q install -DskipTests` 重建 `bin/GeoFunVis-1.0-SNAPSHOT.jar` 并运行 fat JAR smoke；确认工作树只剩既有预存无关项（`.claude/settings.local.json`、`.idea/*`、`.xcodemap/*`、`dependency-reduced-pom.xml`、预存 `AM AppBoot.java`、`.claude/skills/`、`bin/`、`fxgeometric/`、`fxgeometric-legacy/dependency-reduced-pom.xml`、`hs_err_pid29564.log`、`修复列表`）。

---

## 大块 1：M7-B 收尾（扩展视图补全）

### Task 1.1 CAS 与 `GeoCasCell`/绘图/依赖单元格联动

**Files:**
- Modify: `gfv-desktop/src/main/java/com/bingbaihanji/gfv/gui/view/GfvCasView.java`
- Create: `gfv-desktop/src/main/java/com/bingbaihanji/gfv/gui/view/GfvCasTable.java`
- Create（可选）: `gfv-desktop/src/main/java/com/bingbaihanji/gfv/gui/view/GfvCasCellEditor.java`
- Test: `gfv-desktop/src/test/java/com/bingbaihanji/gfv/gui/view/GfvCasCellTest.java`

**Requirements:**
- `GfvCasView` 改为 `extends com.bingbaihanji.geo.common.cas.view.CASView` 并实现 `View`（保留 `(GfvApp, GfvGuiManager)` 构造器及 smoke 使用的 `evaluateInput(String)`、`getRowCount()`、`getLastOutput()`、`getInputText()`、`setInputText()`、`clear()` 兼容语义）。
- 实现 JavaFX `GfvCasTable`（`TableView` 或自绘行列表）实现公共 `CASTable`；行数据来自 `construction.getCasCell(i)` / `GeoCasCell`，编辑提交经 `CASInputHandler`/`CASView.processInput` 创建真实 `GeoCasCell` 并加入构造，支持计算依赖（上/下行引用 `$n`）、输出 LaTeX/文本显示、删除行、空行自动补足、`twinGeo` 显示/隐藏（在绘图区/代数区出现对应对象）。
- `evaluateInput` 返回评估结果（`Giac` 错误时返回错误信息并保持行可编辑），非 FX 线程调用时通过 `Platform.runLater` 更新 UI 并同步返回结果文本。
- 参考：`/d/javaProject/github/ggb/geogebra/source/desktop/desktop/src/main/java/org/geogebra/desktop/cas/view/CASViewD.java`、`CASTableD.java`，公共 `CASView`/`CASInputHandler`/`CASTable`/`GeoCasCell`。
- 单元测试覆盖：通过 `GfvCasTable`/辅助逻辑创建 `GeoCasCell` 行、输入 `a=1` 后依赖行 `a+1` 计算结果、删除行重编号；若 GUI 依赖 FX 线程，测试中启动 JavaFX toolkit 或抽取纯模型辅助类测试。

**Commit:** `补全 CAS 单元格编辑、依赖计算与绘图对象联动`

### Task 1.2 构图协议拖拽排序、断点勾选与 HTML 导出

**Files:**
- Modify: `gfv-desktop/src/main/java/com/bingbaihanji/gfv/gui/view/GfvConstructionProtocolView.java`
- Create: `gfv-desktop/src/main/java/com/bingbaihanji/gfv/gui/view/GfvConstructionProtocolExportDialog.java`
- Test: `gfv-desktop/src/test/java/com/bingbaihanji/gfv/gui/view/GfvConstructionProtocolHtmlTest.java`

**Requirements:**
- 表格增加“断点”列（CheckBox/布尔列，切换 `GeoElement.setConsProtocolBreakpoint` 并刷新，配合 `kernel.getConstruction().setShowOnlyBreakpoints` / `showOnlyBreakpointsAction` 显示/隐藏非断点行），工具栏增加“仅显示断点”开关与“导出/复制 HTML”按钮。
- 支持 JavaFX TableView 行拖拽排序（drag-and-drop 重排），调用 `kernel.getConstruction().moveInConstructionList(geo, targetIndex)`，失败时回退原顺序并刷新；保持步骤选择、播放与 `ConstructionTableView` 数据同步。
- `GfvConstructionProtocolExportDialog`：JavaFX 对话框提供“插入绘图区图片”（用 `GfvExportService` 生成 PNG base64）、“彩色构造协议”选项，调用公共 `ConstructionProtocolView.getHTML(base64, loc, kernel, columns, useColors)` 生成 HTML；支持保存 `.html` 与复制到 JavaFX `Clipboard`。
- 测试 `GfvConstructionProtocolHtmlTest`：对含点/线对象的构造调用 `getHTML` 验证 `<table`、断点列、base64 图片片段；对重排辅助方法验证合法性约束（依赖对象不可越过定义对象或按 `moveInConstructionList` 返回结果刷新）。

**Commit:** `补全构图协议拖拽排序、断点开关与 HTML 导出`

### Task 1.3 虚拟键盘完整布局

**Files:**
- Modify: `gfv-desktop/src/main/java/com/bingbaihanji/gfv/gui/view/GfvVirtualKeyboard.java`
- Create: `gfv-desktop/src/main/java/com/bingbaihanji/gfv/gui/view/GfvKeyboardModels.java`
- Test: `gfv-desktop/src/test/java/com/bingbaihanji/gfv/gui/view/GfvVirtualKeyboardLayoutTest.java`

**Requirements:**
- 基于 `geo-keyboard-base` 的 `DefaultKeyboardFactory`/`KeyboardModelFactory` 构建完整布局：字母（QWERTY 三行 + 大小写切换 `CapsLockModifier`）、数字/运算符、函数（sin/cos/tan/ln/log/sqrt/abs/π 等）、希腊字母、特殊符号与常用模板（上标/下标/分数/根号等），支持退格、回车、清空、删除。
- 将模型行/加权按钮渲染为 JavaFX `HBox` + 加权 `Button`（保持 `gfv-vk-key`/`gfv-vk-action` 样式与 `focusTraversable=false`），模式切换保留 ABC/123/希腊/数学 四组入口并映射到对应 `Keyboard`。
- 保持 `getKeyButtonCount()`、`selectMathMode()`、`setLabels()` 与向当前焦点 `TextInputControl` 或 `GfvAlgebraInput` 插入字符的行为兼容；预留 `insertIntoFocused(Node, String)` 以便后续 `GfvMathField` 接入（`GfvMathField` 实现 `TextInputControl` 无关接口时可由主代理在 Block 2 补接）。
- 测试验证各模式行数/按键数、大小写切换后键帽文本变化、退格/回车动作定义；不依赖 FX 线程的模型测试优先。

**Commit:** `改用 geo-keyboard-base 完整键盘布局并重写虚拟键盘视图`

### Task 1.4 动态练习网页导出

**Files:**
- Create: `gfv-desktop/src/main/java/com/bingbaihanji/gfv/export/GfvWorksheetExporter.java`
- Create: `gfv-desktop/src/main/java/com/bingbaihanji/gfv/gui/dialog/GfvWorksheetExportDialog.java`
- Create: `gfv-desktop/src/main/java/com/bingbaihanji/gfv/io/GfvWorksheetAppSupport.java`（可选，复用/覆写钩子）
- Test: `gfv-desktop/src/test/java/com/bingbaihanji/gfv/export/GfvWorksheetExporterTest.java`

**Requirements:**
- `GfvWorksheetExporter` 调用公共 `HTML5Export.getFullString(app)` 生成完整 HTML5 页面（含 `deployggb.js`、`ggbBase64`、视图参数与预览图），提供 `insertTextAboveBelow(html, above, below)` 将对话框输入的教学说明插入 `<body>` 内；提供 `exportHtml(app, file, above, below)` 写 UTF-8 文件。
- 核查并补齐 `HTML5Export` 依赖：确保 `app.getGgbApi().getBase64(false)`、`app.getWidth()/getHeight()`（`GfvApp` 覆写返回窗口/绘图区尺寸）、`getActiveEuclidianView().getExportImage(1)` 的 `GBufferedImage.getBase64()` 在 JavaFX 下可用（必要时在 `GBufferedImageFx` 以 `FxPngEncoder`+纯 Java Base64 实现，不引入 AWT）；若 `convertImageToDataURIIfPossible` 需要资源加载则保留安全降级。
- `GfvWorksheetExportDialog`：JavaFX 对话框含“标题上方文本”“底部文本”输入、`Export` 保存 `.html` 并通过 `HostServices.showDocument` 打开浏览器、`Cancel`；可由主代理在 `GfvGuiManager` 中实例化。
- 测试 `GfvWorksheetExporterTest`：纯 Java 验证文本插入位置与转义；在测试中构造 AppCommon 的最小替身或复用 `GfvApp`（FX 线程）校验输出含关键标记；主代理 smoke 增加真实导出文件校验。

**Commit:** `实现动态练习网页导出与说明文本插入`

### Task 1.5 概率设置持久化收尾与统计 HTML 渲染扩展

**Files:**
- Create: `gfv-desktop/src/main/java/com/bingbaihanji/gfv/gui/view/GfvProbabilityCalculatorXml.java`
- Modify: `gfv-desktop/src/main/java/com/bingbaihanji/gfv/gui/view/GfvProbabilityCalculatorView.java`
- Modify: `gfv-desktop/src/main/java/com/bingbaihanji/gfv/gui/GfvGuiManager.java`（仅 `getProbabilityCalculatorXML` 与相关方法）
- Modify: `gfv-desktop/src/main/java/com/bingbaihanji/gfv/gui/view/GfvStatisticsHtmlRenderer.java`
- Test: `gfv-desktop/src/test/java/com/bingbaihanji/gfv/gui/view/GfvProbabilitySettingsXmlTest.java`
- Test: `gfv-desktop/src/test/java/com/bingbaihanji/gfv/gui/view/GfvStatisticsHtmlRendererTest.java`（补充用例）

**Requirements:**
- 将 `GfvProbabilityCalculatorView.getXML` 的写出逻辑抽为 `GfvProbabilityCalculatorXml.write(XMLStringBuilder, ProbabilityCalculatorSettings, boolean statsActive)`，在概率视图已创建时继续由视图同步写出；`GfvGuiManager.getProbabilityCalculatorXML` 在 `probabilityView == null` 且 `settings.getProbCalcSettings().isIntervalSet()` 时也写出同结构 `<probabilityCalculator>`（含 `<distribution>`、`<interval>`、`<statisticsCollection>`，统计激活状态默认视图未激活）。
- 视图参数/分布/累计/区间/统计集合变化时同步写回 `app.getSettings().getProbCalcSettings()`（`setDistributionType/setParameters/setCumulative/setProbInterval/setCollection`），保证保存与再次加载一致；加载后 `syncFromSettings()` 仍保持现有行为。
- `GfvStatisticsHtmlRenderer` 扩展支持 `<b>/<strong>/<i>/<em>/<sup>/<sub>/<u>/<p>/<span>/<font>` 等常见行内标签（保留加粗/斜体/上下标/换行/表格），并解码数字实体；无法识别标签安全剥离，不破坏纯文本导出。
- 测试：`GfvProbabilitySettingsXmlTest` 设置二项分布/区间/统计集合并断言 XML 标签属性；渲染器测试补充行内标签与上标下标。

**Commit:** `完善概率设置未打开视图时的 XML 保留并扩展统计结果渲染`

### 大块 1 主代理接线

- `GfvMenuBar`：File > Export 启用“动态练习网页导出”项并调用 `gui.showWorksheetExportDialog()`；构图协议视图导出按钮已在视图内部实现，无需菜单。
- `GfvGuiManager`：新增 `showWorksheetExportDialog()`；`getProbabilityCalculatorXML` 接入 fallback XML；确认 `attachCasView()` 与新 `GfvCasView` 兼容（必要时更新创建/attach 逻辑）。
- i18n 三个文件补充新增菜单/对话框/键盘/导出文案（英文标点；中文简体/英文/默认三份一致）。
- `GfvApp`：覆写 `getWidth()/getHeight()` 返回窗口/绘图区有效尺寸（`HTML5Export` 需要）。
- `GfvSmokeRunner`：扩展 CAS 依赖单元格与 twin geo 校验、构图协议断点/HTML 导出校验、虚拟键盘完整布局按键数、网页导出文件内容校验（`deployggb.js`/`ggbBase64`）、概率 XML 视图未创建时写出校验；全部纳入既有标志并打印新 `GFV_SMOKE_*` 行。
- 文档：`swing-a2d-fallback.md` 增加 M7-B 第四批状态（无新增 AWT）；`architecture.md` 冒烟覆盖与已知简化更新；计划文档追加本批完成记录。

---

## 大块 2：AWT 兜底收敛（M8）

### 2A 阶段（并行）

#### Task 2.1 FB-07：`geo-ggbjdk` 纯 Java 几何与 `geo-canvas-javafx` 去 AWT

**Files:**
- Create: `geo-ggbjdk/pom.xml` + `geo-ggbjdk/src/main/java/com/bingbaihanji/geo/ggbjdk/**`（移植 `/d/javaProject/github/ggb/geogebra/source/shared/ggbjdk/src/main/java/org/geogebra/ggbjdk/**`，包名 `org.geogebra.ggbjdk.*` 改为 `com.bingbaihanji.geo.ggbjdk.*`，`org.geogebra.common.awt` 引用改为 `com.bingbaihanji.geo.common.awt`；保留 EUPL 许可头与注释风格）
- Create: `geo-ggbjdk/src/main/java/com/bingbaihanji/geo/ggbjdk/factories/AwtFactoryHeadless.java`（具体无头工厂；补齐 `AwtFactory` 抽象方法）
- Modify: `pom.xml`（`<module>geo-ggbjdk</module>`）
- Modify: `geo-canvas-javafx/pom.xml`（依赖 `geo-ggbjdk`）
- Modify: `geo-canvas-javafx/src/main/java/com/bingbaihanji/geo/javafx/awt/GAffineTransformFx.java`、`GArc2DFx.java`、`GAreaFx.java`、`GBasicStrokeFx.java`、`GEllipse2DFx.java`、`GGeneralPathFx.java`、`GGraphics2DFx.java`、`GLine2DFx.java`、`GQuadCurve2DFx.java`、`GRectangle2DFx.java`、`GRectangleFx.java`、`GRoundRectangle2DFx.java`、`GShapeFx.java`、`GPathIteratorFx.java`（替换 `java.awt`/`java.awt.geom` 为 `geo-ggbjdk` 纯 Java 类型；删除或重新定义 `AwtShapeProvider` 避免暴露 AWT 类型）
- Modify: `geo-common-jre/pom.xml`（移除 `geo-canvas-desktop` test 依赖）
- Modify: `geo-common-jre/src/test/java/com/bingbaihanji/geo/common/jre/io/GgbRoundTripTest.java`（改用 `geo-ggbjdk` 无头工厂）
- Test: `geo-canvas-javafx/src/test/java/com/bingbaihanji/geo/javafx/awt/GGeometryPureJavaTest.java`、`geo-ggbjdk/src/test/java/com/bingbaihanji/geo/ggbjdk/GeometryTest.java`

**Requirements:**
- 运行 `grep -rn "java\.awt\|javax\.swing" geo-canvas-javafx/src/main/java geo-ggbjdk/src/main/java` 必须为空。
- 保持 `GGraphics2DFx`、`GAreaFx`、`GGeneralPathFx`、`GBasicStrokeFx` 行为（路径变换、布尔运算 `Area`、描边轮廓、contains/intersects/边界）；`G*Fx` 仍实现各自 `G*` 接口，绘制路径继续走 JavaFX `GraphicsContext`。
- 测试覆盖：`GeneralPath` 变换/合并、`Area` 相加/相减/相交与 contains、`BasicStroke` `createStrokedShape`、矩形/圆/圆弧/椭圆几何；`GgbRoundTripTest` 在新无头工厂下通过。

**Commit:** `新增纯 Java ggbjdk 几何模块并迁移 JavaFX 几何运算去除 AWT`

#### Task 2.2 FB-01：`geo-renderer-javafx` 模块与公式渲染迁移

**Files:**
- Create: `geo-renderer-javafx/pom.xml` + 源码包 `com.himamis.retex.renderer.javafx`：
  - `FactoryProviderJavaFx.java`
  - `graphics/GraphicsFactoryJavaFx.java`、`graphics/ImageFx.java`、`graphics/Graphics2DInterfaceFx.java`
  - `font/FontFactoryJavaFx.java`、`font/FontFx.java`、`font/TextLayoutFx.java`、`font/FontLoaderFx.java`、`font/TextAttributeProviderFx.java`、`font/TextAttributeFx.java`、`font/FontRenderContextFx.java`
  - `IconHelperFx.java`（把 `TeXIcon` 绘制为 JavaFX 图像/Canvas 节点）
- Modify: `pom.xml`（新增模块，位于 `geo-canvas-javafx` 之后）
- Modify: `gfv-desktop/pom.xml`（依赖 `geo-renderer-javafx`，移除对 `geo-renderer-desktop`/`geo-canvas-desktop` 的依赖）
- Modify: `gfv-desktop/src/main/java/com/bingbaihanji/gfv/euclidian/DrawEquationFx.java`
- Modify: `gfv-desktop/src/main/java/com/bingbaihanji/gfv/gui/algebra/LatexRenderer.java`
- Test: `geo-renderer-javafx/src/test/java/com/bingbaihanji/geo/renderer/javafx/JavaFxRendererTest.java`
- Test: `gfv-desktop/src/test/java/com/bingbaihanji/gfv/euclidian/DrawEquationFxTest.java`

**Requirements:**
- 实现 retex `GraphicsFactory`/`Graphics2DInterface`/`FontFactory`/`TextLayout`/`Font`/`FontLoader`/`TextAttributeProvider`/`FontRenderContext` 全部契约，使用 JavaFX `Canvas`+`GraphicsContext`、`javafx.scene.text.Font`/`Text` 度量与绘制；支持变换、裁剪、颜色/透明度、描边/填充、文本绘制、图像绘制（若需要 `Icon` 图标绘制）；字体加载复用 retex 资源（参考 `FontLoaderD`/`FontFactoryDesktop` 及 `geo-renderer-base` 资源，JavaFX `Font.loadFont` 加载 TTF 字节）。
- 线程规则：在 FX 线程直接渲染并生成 `WritableImage`；非 FX 线程调用（如导出服务/测试）通过 `Platform.runLater` + `CountDownLatch` 同步到 FX 线程，超时或 toolkit 未启动时安全降级（记录日志并返回空/占位尺寸，不抛未捕获异常）。
- `DrawEquationFx`/`LatexRenderer` 不再使用 `BufferedImage`/`Graphics2DD`/`AwtFactoryD`/`FactoryProviderDesktop`；保留缓存、`measureEquation`、`getCachedDimensions`、`drawEquation` 的 `GGraphics2D` 接口行为（绘制到 `GGraphics2DFx` 时用 `MyImageFx` 包装 JavaFX 图像）。
- 测试：JavaFX toolkit 初始化后渲染简单公式（如 `x^2+1`）得到非空透明像素且尺寸 > 0；验证字体度量/画笔状态；`DrawEquationFxTest` 验证 `drawEquation`/`measureEquation` 在 FX 线程工作且无 AWT 类引用（可静态扫描源文件 import）。

**Commit:** `新增 JavaFX retex 渲染模块并将公式渲染迁移到 JavaFX`

#### Task 2.3 FB-03：纯 Java JPEG 编码器并移除 ImageIO 残留

**Files:**
- Create: `geo-canvas-javafx/src/main/java/com/bingbaihanji/geo/javafx/image/FxJpegEncoder.java`
- Modify: `gfv-desktop/src/main/java/com/bingbaihanji/gfv/io/GfvXmlio.java`
- Test: `geo-canvas-javafx/src/test/java/com/bingbaihanji/geo/javafx/image/FxJpegEncoderTest.java`

**Requirements:**
- 纯 Java 实现基线 JPEG（JFIF，8-bit，标准量化表与 Huffman 表，4:4:4 或 4:2:0，透明像素按白色背景合成），不依赖 `java.awt`/`javax.imageio`；API 接受 `WritableImage` 或 ARGB 像素数组，返回 `byte[]`。
- `GfvXmlio.writeImage` JPEG 分支改为调用 `FxJpegEncoder`，移除 `BufferedImage`/`ImageIO` 导入；PNG 路径保持现有 `FxPngEncoder`。
- 测试：编码小尺寸渐变/棋盘图，验证 SOI `FF D8`/EOI `FF D9`、解码后尺寸正确且像素误差在容差内（测试中可用 `javafx.scene.image.Image` 或测试范围 `ImageIO` 解码）；验证透明像素背景正确；确认生产源码无 `javax.imageio`/`java.awt`。

**Commit:** `实现纯 Java JPEG 编码器并移除 .ggb 图片写出的 ImageIO 依赖`

### 2B 阶段（2A 合并后并行）

#### Task 2.5 FB-08：JavaFX `GfvMathField` 与代数区行内编辑接入

**Files:**
- Create: `gfv-desktop/src/main/java/com/bingbaihanji/gfv/gui/algebra/GfvMathField.java`
- Create: `gfv-desktop/src/main/java/com/bingbaihanji/gfv/gui/algebra/GfvMathFieldAdapters.java`（JavaFX Key/Mouse/Focus 事件到 `geo-editor-base` 事件接口适配）
- Modify: `gfv-desktop/src/main/java/com/bingbaihanji/gfv/gui/algebra/GfvAlgebraView.java`（`startEditItem`/`commitEditing`/`RowNode.showEditor` 等改用 `GfvMathField`；保留 `GfvMathField` 与 `GfvMathField` 文本接口测试钩子）
- Modify: `gfv-desktop/src/main/java/com/bingbaihanji/gfv/gui/view/GfvSpreadsheetView.java`（若定位容易，将单元格编辑器替换为 `GfvMathField`；否则在报告中登记并保留文本回退）
- Test: `gfv-desktop/src/test/java/com/bingbaihanji/gfv/gui/algebra/GfvMathFieldTest.java`

**Requirements:**
- `GfvMathField` 实现 `com.bingbaihanji.geo.editor.share.editor.MathField`，内部持有 `MathFieldInternal`（`Formula(new TemplateCatalog())`，`enableSubstitutions`/`setForceBracketAfterFunction(true)` 与 `MathFieldD` 一致，`SyntaxAdapterImpl(app.getKernel())`，`setSelectionMode(true)`），用 JavaFX `Canvas` 经 `geo-renderer-javafx` 绘制 `TeXIcon`（含光标闪烁 `Timeline` 与 `SelectionBox`），不依赖 AWT/Swing。
- 事件适配：JavaFX 键盘事件用 `JavaKeyCodes` 映射到 `com.bingbaihanji.geo.editor.share.event.KeyEvent`/`KeyListener`；鼠标按下/拖动/释放映射 `ClickListener`（含选区拖拽）；焦点监听转 `FocusListener`；支持 `Ctrl+C/V/X/A`/退格/方向键/Enter（提交）/Esc（取消）；剪贴板使用 JavaFX `Clipboard` 与 `SyntaxAdapter.convert` 处理粘贴。
- 提供 `getText()`（经 `GeoGebraSerializer`/`MathFieldInternal` 得到纯 GGB 语法）、`setText/parse(String)`、`insertString(String)`、`requestViewFocus()`、`setTeXIcon(TeXIcon)`、`getInternal()`；`GfvAlgebraView` 行内编辑通过 `MathFieldListener` 提交/取消，保持原有错误处理与 `changeGeoElement` 流程；`GfvAlgebraInput` 保留带命令补全/历史的自定义文本输入（若核查 desktop 输入栏使用 MathField，再同步迁移并说明）。
- 测试：FX 线程初始化后构造 `GfvMathField`，`parse("x^2+1")` 后 `getText()` 可往返、`insertString` 更新公式、`setTeXIcon` 尺寸/画布像素非空；`GfvAlgebraView` 编辑提交路径在 smoke 中验证。

**Commit:** `实现基于编辑器的 JavaFX MathField 并接入代数区行内编辑`

#### Task 2.6 FB-06：退役 `geo-canvas-desktop` 与 `geo-renderer-desktop`

**Files:**
- Delete: `geo-canvas-desktop/**`、`geo-renderer-desktop/**`
- Modify: `pom.xml`（移除两个 `<module>`）
- Modify: `gfv-desktop/pom.xml`（确认无残留依赖）
- Modify: `geo-common-jre/pom.xml` / `GgbRoundTripTest.java`（确认只依赖 `geo-ggbjdk` 无头工厂）
- Test: 运行全量测试与静态扫描

**Requirements:**
- `grep -rn "geo-canvas-desktop\|geo-renderer-desktop\|com.bingbaihanji.geo.desktop\|com.himamis.retex.renderer.desktop" --include="*.java" --include="pom.xml" .`（排除 `docs/`、`fxgeometric-legacy/dependency-reduced-pom.xml` 预存无关项）结果为空；无 `java.awt`/`javax.swing`/`javax.imageio` 生产源码残留（`fxgeometric-legacy` 由 Block 4 删除）。
- 不修改 `bin/` 等预存无关文件。

**Commit:** `退役 AWT 过渡模块并移除桌面画布与旧公式渲染依赖`

#### Task 2.7 retex JavaFX 导出/线程路径加固与回归测试

**Files:**
- Modify: `geo-renderer-javafx` 相关线程/缓存/字体加载实现（按需）
- Modify: `gfv-desktop/src/main/java/com/bingbaihanji/gfv/euclidian/DrawEquationFx.java`、`LatexRenderer.java`（按需）
- Test: `gfv-desktop/src/test/java/com/bingbaihanji/gfv/export/GfvLatexExportIntegrationTest.java`、`geo-renderer-javafx/src/test/...`

**Requirements:**
- 验证带 LaTeX 标签的对象在 PNG/SVG/PDF 导出、打印预览、3D 覆盖层标签下通过 JavaFX retex 渲染不崩溃、输出非空且不依赖 AWT；离屏/非 FX 线程调用同步调度正确，工具关闭后不产生悬挂线程（避免阻塞 `Platform.runLater` 导致 smoke 退出卡死，导出流程已有 `GfvExportService.callOnFxThread` 超时保护）。
- 回归测试覆盖：`TeXIcon` 多次渲染缓存命中/颜色与字号变化、`DrawEquationFx.getCachedDimensions` 与 `measureEquation` 一致、SVG/PDF 导出含公式图像数据。

**Commit:** `加固 JavaFX 公式渲染的导出线程路径并补充回归测试`

### 大块 2 主代理接线

- 合并 root `pom.xml` 模块列表冲突；确认 `geo-renderer-javafx`/`geo-ggbjdk` 均含 `<description>`。
- `GfvSmokeRunner`：增加 FB-01/07/08/03 校验（公式渲染非空、`GfvMathField` 解析/往返、纯 Java JPEG 往返、SVG/PDF 导出含公式内容、无 AWT 兜底静态检查）并保持 `GFV_SMOKE_OK`。
- `swing-a2d-fallback.md`：FB-01、FB-03、FB-06、FB-07、FB-08 状态更新为已迁移/已退役，保留“LaTeX 公式矢量导出暂缓”说明；记录 M8 状态。
- `architecture.md`：模块分层新增 `geo-ggbjdk`、`geo-renderer-javafx`，移除 `geo-canvas-desktop`/`geo-renderer-desktop` 描述；更新数据流（LaTeX 公式走 JavaFX retex）与已知简化。
- 计划文档追加 M8 完成记录与暂缓项。

---

## 大块 3：M9 剩余桌面能力（可迁移子集）

### Task 3.1 Tools 菜单三个对话框

**Files:**
- Create: `gfv-desktop/src/main/java/com/bingbaihanji/gfv/gui/dialog/GfvToolCreationDialog.java`
- Create: `gfv-desktop/src/main/java/com/bingbaihanji/gfv/gui/dialog/GfvToolManagerDialog.java`
- Create: `gfv-desktop/src/main/java/com/bingbaihanji/gfv/gui/dialog/GfvToolbarConfigDialog.java`
- Create（可选）: `gfv-desktop/src/main/java/com/bingbaihanji/gfv/gui/dialog/GfvToolbarConfigModel.java`（解析/格式化工具栏定义，纯 Java）
- Test: `gfv-desktop/src/test/java/com/bingbaihanji/gfv/gui/dialog/GfvToolbarConfigModelTest.java` 或 `GfvToolDialogTest.java`

**Requirements:**
- 参考 desktop `ToolCreationDialogD`/`ToolManagerDialogD`/`ToolbarConfigDialog` 与公共 `ToolCreationDialogModel`/`ToolManagerDialogModel`：
  - 新建工具：输入对象列表/输出对象列表（添加当前选中对象、上移/下移/删除）、工具名称、工具帮助、命令/图标（如模型支持）、Create/Cancel；
  - 管理工具：列出所有 `Macro` 工具，支持删除选中、恢复默认/完成提交，更新工具栏与内核；
  - 自定义工具栏：JavaFX 对话框展示当前工具栏定义（工具编号分组文本），支持重置默认（如 `ToolBar.getAllTools(app)`/经典定义）、应用（`gui.setToolBarDefinition` + `updateToolbar()` + `app.setUnsaved()`）、关闭；可编辑字符串并校验非法工具编号。
- 对话框仅使用 JavaFX 控件；构造函数接受 `(GfvApp app, GfvGuiManager gui)` 或回调，主代理负责菜单接线。
- 测试覆盖工具栏定义解析/格式化/非法编号回退与模型创建宏工具（必要时 FX 线程）。

**Commit:** `新增新建工具、管理工具与自定义工具栏 JavaFX 对话框`

### Task 3.2 3D 风格栏与设置扩展

**Files:**
- Create: `gfv-desktop/src/main/java/com/bingbaihanji/gfv/gui/stylebar/GfvEuclidian3DStyleBar.java`（或扩展现有 3D 视图工具条并抽取风格栏类）
- Modify: `gfv-desktop/src/main/java/com/bingbaihanji/gfv/euclidian3d/GfvEuclidian3DView.java`
- Modify: `gfv-desktop/src/main/java/com/bingbaihanji/gfv/euclidian3d/Gfv3DViewport.java`（按需暴露相机视角设置/旋转动画/裁剪盒显示开关）
- Modify: `gfv-desktop/src/main/java/com/bingbaihanji/gfv/gui/property/GfvPropertiesFactory.java`（扩展 3D 设置页签，新增可用的裁剪盒可见性/视角相关属性；检查已有 `ClippingBoxSizeProperty`）
- Test: `gfv-desktop/src/test/java/com/bingbaihanji/gfv/euclidian3d/Gfv3DStyleSettingsTest.java`

**Requirements:**
- 参考 desktop `EuclidianStyleBar3D` 与 `EuclidianSettings3D` API，实现：显示/隐藏 xOy 平面、裁剪盒显示开关与大小（属性已有则复用）、视角方向预设（默认/正面 xy/xz/yz 等，设置相机旋转角并重建）、旋转动画开关（ZONEM 相机/定时器驱动）、正交/透视投影切换、坐标轴/网格开关、点样式（若设置 API 支持）。
- 风格栏按钮使用 JavaFX `ToggleButton`/`MenuButton`，同步 `EuclidianSettings3D` 与 `GfvEuclidian3DView` 状态，设置变化经 `SettingListener`/`rebuildNow()` 生效；`setLabels()` 支持多语言。
- 测试与冒烟：切换视角预设/裁剪盒/平面/投影后 `Gfv3DSceneSnapshot` 重建不崩溃、对象数与相机参数符合预期；`GfvPropertiesFactory` 新增属性项可读写。

**Commit:** `扩展 3D 风格栏与设置页签支持裁剪盒、视角预设与旋转动画`

### Task 3.3 3D COLLADA 导出

**Files:**
- Create: `gfv-desktop/src/main/java/com/bingbaihanji/gfv/export/GfvColladaExporter.java`
- Test: `gfv-desktop/src/test/java/com/bingbaihanji/gfv/export/GfvColladaExporterTest.java`

**Requirements:**
- 复用 `Gfv3DSceneSnapshot`（`SceneObject`/`MeshBatch`，只导出 `geo != null` 的三角网格/线/点批次）生成 COLLADA 1.5 XML：`<COLLADA xmlns="http://www.collada.org/2005/11/COLLADASchema" version="1.5">`、`asset`、`library_geometries`（positions/normals 或 triangles/lines/points）、`library_effects`/`library_materials`（按颜色/透明度）、`library_visual_scenes` 与 `scene`；顶点坐标与 STL 导出一致从渲染空间还原为 GeoGebra 坐标并乘以 `scale`；XML 特殊字符转义。
- 提供 `toCollada(snapshot, scale)` 与 `export(snapshot, file, scale)`（UTF-8 写入 `.dae`），空场景输出合法空场景文档。
- 测试：构造含三角形、线段批次的快照，验证 XML 头、`library_geometries`、`<triangles`/`<lines`、材质颜色、顶点数量与坐标；空快照合法闭合；非法文件/空参数返回 false。

**Commit:** `实现基于 3D 场景快照的 COLLADA 导出`

### Task 3.4 样式栏高级选项（可迁移子集）

**Files:**
- Modify: `gfv-desktop/src/main/java/com/bingbaihanji/gfv/gui/stylebar/GfvEuclidianStyleBar.java`
- Modify（按需）: `gfv-desktop/src/main/java/com/bingbaihanji/gfv/euclidian/EuclidianViewFx.java`、`gfv-desktop/src/main/java/com/bingbaihanji/gfv/gui/view/GfvSpreadsheetView.java`（若涉及表格文字对齐）
- Test: `gfv-desktop/src/test/java/com/bingbaihanji/gfv/gui/stylebar/GfvStyleBarAdvancedTest.java`（或补充现有测试）

**Requirements:**
- 实现点捕捉模式菜单（自动/吸附网格/固定网格/关闭，写 `app.getSettings().getEuclidian(1).setPointCapturing(mode)` 并通知视图控制器刷新），确认公共 `EuclidianController` capture 逻辑实际读取该设置；
- 为选中 `GeoText` 增加对齐方式菜单（左/中/右）与背景/文字样式已有属性操作（如 `GeoText`/`GeoElement` API 可用）；清理当前 `pointCaptureIndex` 未使用字段，`setLabels()`/`updateGUI()` 同步选中状态。
- 对照 desktop `EuclidianStyleBarD`/`SpreadsheetStyleBarD` 复核“角度间隔/表格文字对齐/括号”等，能无依赖实现的一并补齐；受公共 API 或视图缺失限制的在最终报告与 `swing-a2d-fallback.md` 中登记为简化项，不留 `TODO` 占位。

**Commit:** `补全样式栏点捕捉模式与文本样式选项`

### 大块 3 主代理接线

- `GfvMenuBar.buildToolsMenu` 启用三项菜单（`Toolbar.Customize`、`Tool.CreateNew`、`Tool.Manage`）并接入对话框；`GfvGuiManager` 新增 `showToolCreationDialog/showToolManagerDialog/showToolbarConfigDialog`。
- `GfvMenuBar` File > Export 新增 COLLADA 项（复用/新增本地化 key），`GfvGuiManager.show3DColladaExport()` 文件选择 `.dae` + `GfvColladaExporter.export` + 状态栏提示/错误弹窗。
- i18n 三份文件补齐新文案；`GfvSmokeRunner` 增加 Tools 对话框打开/关闭、工具栏定义应用、3D 风格栏切换、COLLADA 导出校验（`<COLLADA`/`<library_geometries`）、样式栏点捕捉与文本对齐校验。
- 文档更新 M9 状态；登记暂缓项（第二 2D 视图/平面视图/3D 高级对象/线宽线型）。

---

## 大块 4：M10 代码治理、清理与最终验收

### Task 4.1 拆分 `GfvGuiManager`

**Files:**
- Modify: `gfv-desktop/src/main/java/com/bingbaihanji/gfv/gui/GfvGuiManager.java`
- Create（按需，职责单一）: `gfv-desktop/src/main/java/com/bingbaihanji/gfv/gui/GfvFileWorkflow.java`、`GfvViewCoordinator.java`、`GfvExportActions.java`、`GfvDialogActions.java`
- Test: `gfv-desktop/src/test/java/com/bingbaihanji/gfv/gui/GfvGuiManagerSplitTest.java`（覆盖提取后的纯逻辑/协作接口）

**Requirements:**
- 按职责把文件打开/保存/最近文件、视图显示/隐藏/附加/分离、导出动作与对话框入口迁入协作类；`GfvGuiManager` 保留全部 public/override 方法并委托，保持 `GfvApp`/`GfvMenuBar`/`GfvSmokeRunner` 与公共 `GuiManager` 契约不变；目标使 `GfvGuiManager` 降至约 1000 行以内且各新类职责清晰、无循环依赖。
- 新类与方法按规范补全中文注释（英文标点）；所有字段/初始化顺序保证兼容现有启动流程。

**Commit:** `按职责拆分 GfvGuiManager 为文件流程、视图协调、导出与对话框协作类`

### Task 4.2 拆分 `GfvSmokeRunner`

**Files:**
- Modify: `gfv-desktop/src/main/java/com/bingbaihanji/gfv/smoke/GfvSmokeRunner.java`
- Create: `gfv-desktop/src/main/java/com/bingbaihanji/gfv/smoke/GfvSmokeContext.java`、`GfvSmokeUiChecks.java`、`GfvSmokeViewChecks.java`、`GfvSmokeExportChecks.java`、`GfvSmoke3DChecks.java`、`GfvSmokeI18nChecks.java`（按现有段落合理拆分）
- Test: 由 smoke 运行验证

**Requirements:**
- 保持 `run()` 入口、`--smokeTest` 参数行为、所有既有 `GFV_SMOKE_*` 输出行与 `GFV_SMOKE_OK`/`GFV_SMOKE_FAIL` 语义完全一致，截图路径/文件名不变；拆分后各 Check 类按领域接收 `GfvSmokeContext` 与共享标志对象，避免重复代码与超长方法。
- 每个方法/类中文注释、英文标点；不新增占位或未实现分支。

**Commit:** `按检查领域拆分 GfvSmokeRunner 冒烟回归逻辑`

### Task 4.3 清理、退役 `fxgeometric-legacy` 与性能回归

**Files:**
- Delete: `fxgeometric-legacy/**`
- Modify: `pom.xml`（移除 `<module>fxgeometric-legacy</module>`）
- Modify（按需）: `gfv-desktop` 中仍有 `TODO`/占位注释的类（不含预存 `AppBoot.java`；保留暂缓功能对应说明但去除 `// TODO` 占位）
- Create: `gfv-desktop/src/test/java/com/bingbaihanji/gfv/GfvPerformanceRegressionTest.java`
- Modify: `README.md`/`docs/gfv/architecture.md` 等说明中可能引用 legacy 的段落（主代理统一整合）

**Requirements:**
- 静态扫描 `gfv-desktop/src/main/java`、`geo-canvas-javafx/src/main/java`、`geo-renderer-javafx/src/main/java`、`geo-ggbjdk/src/main/java` 无 `// TODO`、无空 catch、无新增 `System.out/err`（`GfvSmokeRunner` 既有输出除外）、无中文标点注释/日志（新增/修改文件）；所有 `pom.xml` 有 `<description>`。
- 性能回归测试（宽松阈值、避免 flaky）：验证连续 SVG/PDF 导出路径写入（纯图形上下文）若干次稳定完成且输出非空、概率表格/统计计算与 MathField 序列化重复操作无异常；记录耗时并设置宽松上限（例如单批 20 次 < 10s）或仅断言完成与结果正确。
- 删除 `fxgeometric-legacy` 后确认无模块引用；保留未跟踪 `fxgeometric/` 与 `fxgeometric-legacy/dependency-reduced-pom.xml` 等预存项不动。

**Commit:** `清理遗留占位与过渡模块并补充性能回归测试`

### 大块 4 主代理最终验收

1. 合并所有子代理 commit 并解决冲突；检查 `git status` 仅剩预存无关项。
2. 更新 `docs/gfv/swing-a2d-fallback.md`：FB-01/FB-03/FB-04/FB-06/FB-07/FB-08 最终状态，保留 FB-04“LaTeX 公式以 JavaFX 渲染图像内嵌（矢量曲线化暂缓）”；新增“暂缓项清单”（LaTeX 矢量导出、第二 2D 视图、3D 平面视图、3D 高级对象与线宽线型、样式栏受依赖限制项）。
3. 更新 `docs/gfv/architecture.md`：模块表（新增 `geo-ggbjdk`、`geo-renderer-javafx`，移除 `geo-canvas-desktop`/`geo-renderer-desktop`/`fxgeometric-legacy`）、数据流与冒烟覆盖、已知简化。
4. 本计划文档勾选完成项并追加 M7-B 第四批、M8、M9、M10 完成记录与最终测试统计。
5. 全量验证：
   - `MAVEN_OPTS="-Xmx512m" mvn -o clean test` 全绿；
   - 复制 `circles.ggb` 到 `gfv-desktop/target/smoke/circles.ggb`；
   - `MAVEN_OPTS="-Xmx512m" mvn -o -q -pl gfv-desktop javafx:run -Djavafx.args="--smokeTest=E:/bingbaihanji/FXGeometricView/gfv-desktop/target/smoke/circles.ggb"` 输出 `GFV_SMOKE_OK`；
   - `MAVEN_OPTS="-Xmx512m" mvn -o -q install -DskipTests` 重建 `bin/GeoFunVis-1.0-SNAPSHOT.jar`；
   - `java -jar bin/GeoFunVis-1.0-SNAPSHOT.jar --smokeTest=gfv-desktop/target/smoke/circles.ggb` 输出 `GFV_SMOKE_OK`。
6. 按功能聚焦提交（中文简要说明、无前缀、无 `claude`），只 `git add` 本轮文件。

---

## 风险与回退

- 并行 worktree 合并时 `pom.xml`/`GfvGuiManager.java` 等共享文件以主线整合为准；子代理禁止修改共享文件，减少冲突。
- 若 `FxJpegEncoder` 质量/兼容性测试不通过，保留 `FxJpegEncoder` 实现并修正测试覆盖；只有在确认无法满足时回退到保留 JPEG 残留并在兜底清单登记（不静默失败）。
- 若 `GfvMathField` 与 `GfvAlgebraView` 集成出现不可控事件冲突，可保留 `TextField` 回退路径但必须保留 `GfvMathField` 可独立使用与测试，并在文档中如实登记集成范围。
- FB-01 若个别 retex 平台契约（如图标资源/字体）难以在 JavaFX 完全覆盖，允许最小兼容实现但不得引用 `java.awt`；测试必须证明公式正常渲染。

---

## 完成记录

### 大块 1 完成记录（M7-B 第四批）

- [x] Task 1.1 CAS 与 `GeoCasCell`/绘图/依赖单元格联动：`8aa5b56`（`GfvCasView` 内部 `CASView` 控制器 + `GfvCasTable`/`GfvCasCellEditor`，6 个测试）。
- [x] Task 1.2 构图协议增强：`b1d43c1`（断点列/仅显示断点/拖拽重排/HTML 导出与复制，5 个测试）。
- [x] Task 1.3 虚拟键盘完整布局：`1d55460`（`geo-keyboard-base` 模型工厂 + 四模式完整键盘，5 个测试；修复 `DefaultKeyboardModelFactory`/`MathKeyboardFactory` 构造器字段自赋值）。
- [x] Task 1.4 动态练习网页导出：`93a1b46`（`GfvWorksheetExporter`/`GfvWorksheetExportDialog`/`GBufferedImageFx` data URI 前缀，11 + 1 个测试）。
- [x] Task 1.5 概率持久化收尾与统计渲染：`63ab2ea`（`GfvProbabilityCalculatorXml`、视图状态写回设置、行内标签渲染，2 + 9 个测试）。
- [x] 主代理接线：启用 `DynamicWorksheetAsWebpage` 菜单与 `GfvGuiManager.showWebpageExport()`，`GfvApp` 覆写窗口宽高，冒烟增加 CAS 依赖/twin geo、构图协议 HTML/断点、概率 XML、网页导出校验；修复 JavaFX 测试工具包跨测试类复用问题。
- 验证：全量测试 116 项通过；标准 smoke 全部标志 `true` 并输出 `GFV_SMOKE_OK`（`GFV_SMOKE_CAS_DEPS dep=2 rowRef=7 twin=true`、`GFV_SMOKE_CONSPROT_HTML ok=true`、`GFV_SMOKE_PROB_EXPORT ... xml=true`、`GFV_SMOKE_WORKSHEET ok=true`）。

### 大块 2 完成记录（M8 AWT 兜底收敛）

- [x] FB-07 `geo-ggbjdk`：`da71afc`（新增纯 Java 几何模块，移植 41 个上游文件并补充无头工厂；`geo-canvas-javafx` 全部去除 `java.awt`；`GgbRoundTripTest` 改用 `GgbjdkAwtFactory`；4 + 5 个测试）。
- [x] FB-03 纯 Java JPEG：`4ab3eb2`（`FxJpegEncoder` 基线 JFIF 编码器，6 个测试；`GfvXmlio` 去除 `ImageIO`/`BufferedImage`）。
- [x] FB-01 retex JavaFX：`b3b5f6d` + `d10b2f8`（新增 `geo-renderer-javafx` 模块与 46 个 retex TTF 字体，`DrawEquationFx`/`LatexRenderer` 迁移 JavaFX；修正 SVG/PDF 矩形裁剪环绕规则；6 个渲染测试 + 2 个公式测试；`GFV_SMOKE_EXPORT` 矢量校验保持通过）。
- [x] FB-06 退役 AWT 模块：`fba215a`（删除 `geo-canvas-desktop`/`geo-renderer-desktop` 95 个文件并移除根 POM 模块）。
- [x] retex 线程/导出加固：`fa1274c`（`FxPlatform`/`ImageFx`/`FontLoaderFx`/`DrawEquationFx`/`LatexRenderer`/`GfvExportService` 安全降级、缓存与并发加固；新增 10 + 5 个测试）。
- [x] FB-08 JavaFX MathField：`8c916cb`（`GfvMathField`/`GfvMathFieldAdapters`，接入 `GfvAlgebraView` 行内编辑、`GfvSpreadsheetView` 单元格编辑与虚拟键盘插入，6 个测试；主代理完成 `GfvKeyDispatcher` 焦点快捷键适配、冒烟 `GFV_SMOKE_MATHFIELD` 与 i18n 架构说明更新）。
- 验证：全量测试 160 项通过；标准 smoke `GFV_SMOKE_OK`（`GFV_SMOKE_MATHFIELD ok=true text=x^(2)+1`）；生产模块 `geo-*/src/main/java` 与 `gfv-desktop/src/main/java` 无 `java.awt`/`javax.swing`/`javax.imageio` 导入；`geo-canvas-desktop`/`geo-renderer-desktop` 已从仓库删除。

### 大块 3 完成记录（M9 可迁移桌面能力）

- [x] Task 3.1 Tools 对话框：`cf5e49b`（`GfvToolCreationDialog`、`GfvToolManagerDialog`、`GfvToolbarConfigDialog`、`GfvToolbarConfigModel`，10 个测试；主代理启用 Tools 菜单三项并接入 `GfvGuiManager`）。
- [x] Task 3.2 3D 风格栏与设置：`5201c21`（`GfvEuclidian3DStyleBar`、相机姿态轻量更新、裁剪盒属性与 3D 设置扩展，8 个测试；主代理补齐 14 个 `view3d.*` i18n key 与冒烟）。
- [x] Task 3.3 COLLADA 导出：`c71120c`（`GfvColladaExporter`，5 个测试；主代理启用 `Download.ColladaDae` 菜单、`show3DColladaExport` 保存流程与烟测）。
- [x] Task 3.4 样式栏高级选项：`acff285`（点捕捉模式、角度间隔、GeoText 水平对齐、表格文字格式，5 个测试；无新增 i18n）。
- [x] 主代理接线：Tools/COLLADA 菜单与 `GfvGuiManager` 方法、`gfv*.properties` 新增 Tools/3D 风格栏文案、冒烟新增 `GFV_SMOKE_TOOLS_DIALOGS`/`GFV_SMOKE_STYLEBAR`/`GFV_SMOKE_COLLADA` 及 3D 裁剪盒/视角角度校验、修正 3D 风格栏注释标点。
- 验证：全量测试 188 项通过；标准 smoke 全部标志 `true` 并输出 `GFV_SMOKE_OK`；生产模块仍无 AWT/Swing/ImageIO 导入。
- 暂缓保留：LaTeX 公式矢量轮廓导出、第二 2D 视图、3D 平面视图、3D 高级对象与线宽线型、样式栏垂直对齐/文字背景色等（已登记 `swing-a2d-fallback.md`）。

### 大块 4 完成记录（M10 代码治理与最终验收）

- [x] Task 4.1 拆分 `GfvGuiManager`：`7857605`（1957 → 994 行，新增 6 个协作类与 `GfvGuiManagerSplitTest` 3 项测试）。
- [x] Task 4.2 拆分 `GfvSmokeRunner`：`9cf8933`（新增 `GfvSmokeContext` 与 5 个领域检查类，输出与拆分前 diff 为空）。
- [x] Task 4.3 清理/退役/性能回归：`cf5d55c`（删除 `fxgeometric-legacy` 222 个文件并移除根 POM 模块，清理 TODO/占位注释与 10 处空 catch，新增 `GfvPerformanceRegressionTest` 5 项测试）。
- [x] 主代理收尾：修正新拆分文件尾随空格；更新 `README.md`（legacy 退役与 fat JAR 名称）、`.github/workflows/maven-publish.yml` 产物路径、`architecture.md`/`swing-a2d-fallback.md` 最终状态与暂缓项清单。
- 最终验证：
  - `MAVEN_OPTS="-Xmx512m" mvn -o clean test`：全量 163 项测试通过（geo-renderer-javafx 16、geo-ggbjdk 4、geo-common-jre 1、geo-canvas-javafx 18、gfv-desktop 124）。
  - 标准 `mvn -o -q -pl gfv-desktop javafx:run -Djavafx.args="--smokeTest=..."` 输出 `GFV_SMOKE_OK` 且全部标志为 `true`。
  - `mvn -o -q install -DskipTests` 重建 `bin/GeoFunVis-1.0-SNAPSHOT.jar` 并运行 fat JAR smoke 输出 `GFV_SMOKE_OK`。
  - `geo-*/src/main/java` 与 `gfv-desktop/src/main/java` 无 `java.awt`/`javax.swing`/`javax.imageio` 导入；`fxgeometric-legacy` 已从构建与仓库移除。
