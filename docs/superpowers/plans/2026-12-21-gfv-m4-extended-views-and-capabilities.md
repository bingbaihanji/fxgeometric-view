# GFV M4 扩展视图与能力实施计划

**Goal:** 在经典主界面基础上补齐 GeoGebra Classic 桌面版的扩展视图与能力：表格、构图协议、CAS、概率计算器、数据分析、虚拟键盘、脚本（GeoGebraScript/Rhino JavaScript/GgbAPI）与图形导出（PNG/SVG/PDF），并给出各能力的 JavaFX 简化实现与兜底登记。

**Architecture:**
- `GfvLayout` 新增右侧扩展视图 `TabPane`（按需显示，默认隐藏）与底部虚拟键盘槽位；View 菜单新增 Spreadsheet / CAS / Construction Protocol / Probability Calculator / Data Analysis / Virtual Keyboard 开关；`GfvGuiManager` 实现对应 `showView/setShowView`、attach/detach 与 getter 钩子。
- 表格基于 `AppCommon.getSpreadsheetTableModel()`（`SpreadsheetTableModelSimple`）与 `DefaultSpreadsheetCellProcessor`，使用 JavaFX `TableView` 网格 + 公式栏编辑，单元格变化经内核 `AlgebraProcessor` 同步；所有几何对象变化实时刷新。
- 构图协议继承公共 `ConstructionProtocolView`，复用 `ConstructionTableData` 行模型，以 JavaFX `TableView` 显示步骤并支持按步骤跳过/滚动；实现 `ConstructionProtocolNavigation` 简版导航条。
- CAS 视图接入 Giac：新增 `GfvCASFactory`（基于 `CASgiacJre` 与 `javagiac64` 原生库类路径加载），`GfvCasView` 使用 `GeoGebraCAS.evaluateGeoGebraCAS` 计算结果并以行列表呈现。
- 概率计算器使用公共 `ProbabilityManager` 的分布参数/概率算法（正态、t、卡方、F、指数、二项、泊松等）与自绘 JavaFX Canvas 密度/分布图；支持分布选择、参数、累计开关、左尾/区间/右尾/双尾模式与结果展示。
- 数据分析为简化单变量分析视图：数据源来自表格列或当前选中数值对象，显示样本数/均值/中位数/最值/四分位/标准差并绘制直方图；不移植完整统计推断/回归面板（登记简化）。
- 脚本：复用 Rhino 1.8.1 实现 `GfvScriptManager`（继承 `ScriptManagerJre`）、`GfvCallJavaScript` 沙箱与 `GfvGgbApi`（基于 `GgbAPIHeadless` + PNG 导出委托），启动 `GeoScriptRunner` 支持 GeoGebraScript 与 JavaScript 对象事件脚本。
- 虚拟键盘：原生 JavaFX 面板（ABC/数字/希腊/数学模式），点击按键向当前输入控件或代数输入栏插入字符；作为底部可切换面板。
- 导出：`GfvExportService` 使用 JavaFX 快照（PNG 原生；SVG 以内嵌 PNG 的 `<image>` 包装；PDF 用本地离线仓库中的 iText 5 嵌入图像）与 `GfvExportDialog` 文件保存；登记 SVG/PDF 首期位图包装简化，后续替换为矢量导出。
- 测试：冒烟测试增加扩展视图打开/交互/截图断言、脚本执行、导出文件存在性断言。

**Tech Stack:** Java 17、JavaFX 17.0.6、Rhino 1.8.1、javagiac 70501 natives、iText 5.5.13.3、Maven、JUnit 5。

**参考：** `docs/superpowers/specs/2026-12-21-gfv-requirements-and-architecture-design.md`、`docs/gfv/swing-a2d-fallback.md`、GeoGebra 源 `source/desktop/desktop`、`source/shared/common`。

---

## Task 1: 扩展视图框架与 View 菜单

**Files:**
- Modify: `gfv-desktop/src/main/java/com/bingbaihanji/gfv/gui/GfvLayout.java`
- Modify: `.../gui/GfvGuiManager.java`
- Modify: `.../gui/GfvMenuBar.java`
- Modify: `gfv-desktop/src/main/resources/gfv/gfv.css`

要点：
- `GfvLayout` 增加扩展视图 `TabPane`（可多标签）、虚拟键盘节点槽位及显示/隐藏 API；`updateVisibility` 将其插入中心 `SplitPane`。
- View 菜单新增六个 CheckMenuItem 并同步选中状态；`GfvGuiManager.showView/setShowView` 支持 `VIEW_SPREADSHEET/VIEW_CAS/VIEW_CONSTRUCTION_PROTOCOL/VIEW_PROBABILITY_CALCULATOR/VIEW_DATA_ANALYSIS`。
- `GfvGuiManager` 懒创建并持有对应视图，实现 `hasSpreadsheetView`、`getCasView`、`hasCasView`、`getProbabilityCalculator`、`hasProbabilityCalculator`、`getConstructionProtocolView`、`hasDataAnalysisView`、`isUsingConstructionProtocol`、`updateConstructionProtocol`、`scrollSpreadsheetToCell` 等钩子；覆写 `getExtraViewsXML` 避免未实现数据分析模型 XML 强转。

## Task 2: 表格与构图协议

**Files:**
- Create: `gfv-desktop/src/main/java/com/bingbaihanji/gfv/gui/view/GfvSpreadsheetView.java`
- Create: `.../gui/view/GfvConstructionProtocolView.java`
- Create: `.../gui/view/GfvConstructionProtocolNavigation.java`

要点：
- `GfvSpreadsheetView`：公式栏（单元格名 + 输入框）+ JavaFX `TableView`（A..J 列、行号列、初始 100 行）；双击/公式栏提交调用 `DefaultSpreadsheetCellProcessor.process(input,row,col)`；模型变化监听刷新；选择变化同步 `SelectionManager`；`scrollToCell`。
- `GfvConstructionProtocolView`：继承 `ConstructionProtocolView`，内部 `ConstructionTableData` 覆写 refresh 回调，JavaFX `TableView` 列（No./Name/Definition/Algebra 等）显示 protocol 行；内置首/上/下/末步与播放按钮；点击行设置构造步骤并重绘；实现 `scrollToConstructionStep`、`setLabels`、`update`。
- `GfvConstructionProtocolNavigation`：实现导航抽象方法，提供 HBox 导航按钮与 `Timeline` 自动播放，供 `GuiManager` 注册与持久化使用。

## Task 3: CAS、概率计算器与数据分析

**Files:**
- Create: `gfv-desktop/src/main/java/com/bingbaihanji/gfv/cas/GfvCASFactory.java`
- Create: `.../gui/view/GfvCasView.java`
- Create: `.../gui/view/GfvProbabilityCalculatorView.java`
- Create: `.../gui/view/GfvDataAnalysisView.java`
- Modify: `gfv-desktop/pom.xml`（javagiac natives 分类依赖、itextpdf）

要点：
- `GfvCASFactory` 从 classpath 提取 `javagiac64.dll`/对应平台库到临时目录并 `System.load`，返回 `CASgiacJre` 实现；`GfvApp` 构造时 `setCASFactory(new GfvCASFactory())`。
- `GfvCasView`：输入框 + Evaluate/Clear + 输出行列表；调用 `kernel.getGeoGebraCAS().evaluateGeoGebraCAS(input, null, StringTemplate.defaultTemplate, kernel)`，异常显示错误；保留最近结果；冒烟验证 `Factor[x^2-1]` 或数值表达。
- `GfvProbabilityCalculatorView`：`ProbabilityManager` + 分布下拉/参数输入/累计复选框/概率模式按钮/下上界输入/结果标签 + Canvas 密度（或 CDF）曲线；计算 `intervalProbability/probability/rightProbability`；提供 `getLastProbability()` 供冒烟断言。
- `GfvDataAnalysisView`：来源选择（表格列 A..J 或选中数值对象）+ 刷新；读取数值并计算 count/mean/median/min/max/Q1/Q3/stddev/sum；Canvas 直方图；提供 `getStatsCount()` 等供冒烟断言。

## Task 4: 脚本（GeoGebraScript/JavaScript/GgbAPI）与虚拟键盘

**Files:**
- Create: `gfv-desktop/src/main/java/com/bingbaihanji/gfv/script/GfvScriptManager.java`
- Create: `.../script/GfvCallJavaScript.java`
- Create: `.../script/GfvGeoGebraGlobal.java`
- Create: `.../script/GfvApiDelegate.java`
- Create: `.../gui/view/GfvVirtualKeyboard.java`
- Modify: `GfvApp.java`（`newScriptManager`、`getGgbApi`、`evalJavaScript`、`startGeoScriptRunner`）

要点：
- Rhino 全局 scope 初始化：`ggbApplet`（`GgbAPIHeadless` 带 PNG 导出委托）+ `alert/prompt` + 全局脚本；沙箱 `ClassShutter` 仅允许 `ScriptUtil` 白名单、GgbAPI 与 adapter1。
- `GfvApp.getGgbApi()` 缓存 `GgbAPIHeadless` 并设置 `GfvApiDelegate`（Open File/PNG base64）；`GfvApp.evalJavaScript` 路由到 `GfvScriptManager`；构造末尾启动 `startGeoScriptRunner()`。
- `GfvVirtualKeyboard`：模式按钮（ABC/123/希腊/数学）+ 按键网格，点击向焦点 TextInputControl 插入字符，否则插入代数输入栏；退格/回车行为；底部槽位显示。

## Task 5: 导出、冒烟与文档

**Files:**
- Create: `gfv-desktop/src/main/java/com/bingbaihanji/gfv/export/GfvExportService.java`
- Create: `.../gui/dialog/GfvExportDialog.java`
- Modify: `GfvGuiManager.java`（`showGraphicExport`）
- Modify: `GfvMenuBar.java`（启用 DrawingPadAsPicture）
- Modify: `GeoFunVisApplication.java`（M4 冒烟断言与截图/导出产物）
- Update: `docs/gfv/swing-a2d-fallback.md`、架构设计决策记录

验收：
- `mvn -o clean test` 通过；`mvn -o install -DskipTests` 通过。
- 冒烟输出含 `sheet=... consprot=... cas=... prob=... stats=... script=... keyboard=... export=...` 且 `GFV_SMOKE_OK`。
- 生成并人工检查 `.spreadsheet.png`、`.construction-protocol.png`、`.cas.png`、`.probability.png`、`.data-analysis.png` 以及导出测试文件。
