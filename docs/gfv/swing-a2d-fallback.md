# GFV Swing/AWT 兜底清单

> 原则：GFV 以 JavaFX 为目标平台。凡 JavaFX 暂无法实现、或首期实现成本过高的组件，允许暂时使用 Swing/AWT（含 `java.awt`/`javax.swing`/`javax.imageio`），但**必须在本表登记**，并给出退出计划。新增兜底项时同步更新本表。

## 登记表

| 编号 | 组件/能力 | 过渡实现 | 原因 | 所在模块/类 | 退出计划 | 阶段 | 状态 |
|---|---|---|---|---|---|---|---|
| FB-01 | LaTeX/公式排版渲染（retex） | 复用 `geo-renderer-desktop`，在 AWT `BufferedImage` 上离屏渲染后转为 JavaFX `Image` 贴到 Canvas | retex 的图形工厂目前只有 desktop(AWT) 与 web 实现；移植到 JavaFX 工具体量大 | `geo-renderer-desktop`（过渡模块） | 新建 `renderer-javafx`，按 `com.himamis.retex.renderer.share` 契约实现 JavaFX `GraphicsFactory`/`FontFactory`，替换离屏路径 | M1 起过渡；M4 前替换 | 已登记 |
| FB-02 | 文字度量与排版（`GFont`/`GFontRenderContext`/`GTextLayout`） | 首期 `GTextLayoutFx` 借助 AWT `FontMetrics`/`TextLayout` 获取度量与基线 | JavaFX `Text` 的字体度量与 AWT 存在差异，直接切换会导致标签/刻度排版偏移，影响与 GeoGebra 的一致性 | `geo-canvas-javafx` | 在 `canvas-javafx` 内建立 JavaFX 度量实现并用对照测试验证后切换 | M1 起过渡；M3 前替换 | 已登记 |
| FB-03 | 图片编解码（PNG/JPG 等）与剪贴板图片 | 首期用 `javax.imageio.ImageIO` 读写后在 AWT `BufferedImage` 与 JavaFX `WritableImage` 间转换 | 兼容 `.ggb` 内嵌图片与缩略图读写；JavaFX `Image` 编解码能力有限 | `geo-common-jre` / `gfv-desktop` 的 `GfvXmlio`、图片服务 | 评估 JavaFX `Image` 原生能力后替换仅限打开/保存图片的部分；导出编码保留 AWT 并持续登记 | M0-M1 | 已登记 |
| FB-04 | 导出（PDF/EMF/EPS/GIF 等） | 后续阶段按需复用 freehep/AWT 或动画 GIF 编码实现 | GeoGebra desktop 的导出实现基于 AWT/Graphics2D | 待定（导出阶段） | 优先 PNG/SVG 走 JavaFX 原生；其余保留 AWT 并登记 | M4 | 预留 |
| FB-05 | 打印 | 后续阶段通过 AWT `Printable`/JavaFX `PrinterJob` 实现 | JavaFX 17 无内置打印 API | 待定 | 引入 `javafx.print.PrinterJob`，必要时用 AWT 兜底 | M4 | 预留 |
| FB-06 | AWT 版 `G*`/`AwtFactory` 实现 | 复制 `desktop/canvas-desktop` 为 `geo-canvas-desktop`，供过渡期 `geo-renderer-desktop` 与无界面测试（`.ggb` 往返）使用 | `renderer-desktop` 依赖其 AWT 类；无界面冒烟测试需要可用的 `AwtFactory` | `geo-canvas-desktop` | 新 UI 全部走 `geo-canvas-javafx`；retex 迁移后不再作为运行时依赖，仅测试保留 | M0 起过渡 | 已登记 |
| FB-07 | 几何布尔/轮廓运算 | `geo-canvas-javafx` 中 `GGeneralPathFx`/`GAreaFx`/`GBasicStrokeFx`/各 `GRectangle2DFx` 等用 `java.awt.geom`（`Path2D`/`Area`/`BasicStroke`/`Line2D` 等）做纯数学几何运算（contains/intersects/布尔加减/描边轮廓/边界计算），不涉及 AWT 绘制或 Swing 组件 | JavaFX `GraphicsContext` 只提供绘制，无路径包含判断、区域布尔运算、描边轮廓 API | `geo-canvas-javafx/.../awt/*Fx` | 如需彻底去除 AWT，可在后续用纯 Java 几何实现替换（性能敏感处已按需缓存）；当前不作为渲染路径 | M1 | 已登记 |
| FB-08 | 公式编辑器 MathField（代数区行内编辑/输入栏公式模板） | 代数区行内编辑与输入栏使用 JavaFX `TextField` 纯文本，按 `getDefinitionForInputBar()` 定义字符串编辑与解析（LaTeX 仅用于只读显示，经 retex 渲染） | `editor-desktop` 的 `MathFieldD` 为 Swing 组件且依赖整个 `editor-desktop` 模块，数学模板/符号键盘/结构化编辑完整移植成本高 | `gfv-desktop` 的 `GfvAlgebraView`、`GfvAlgebraInput` | 后续移植 `editor-desktop`（或以 `SwingNode` 包装 `MathFieldD` 过渡）替换为数学公式编辑器，并移除纯文本编辑路径 | M2 | 已登记 |

## 说明

- 兜底代码应尽量收敛在少数适配类中，禁止在 `gfv-desktop` 的 UI 代码中直接扩散 `javax.swing`/`java.awt`。
- 每次阶段验收时复核本表：确认新增项已登记、退出项已实现并删除兜底代码。

## M1 状态

- 已落地：FB-01（`DrawEquationFx` AWT 离屏渲染 → JavaFX 图像）、FB-02（`GTextLayoutFx` 使用 AWT `TextLayout` 度量）、FB-03（`GfvXmlio`/`GBufferedImageFx` 用 ImageIO 编解码）、FB-06（测试依赖）、FB-07（`java.awt.geom` 纯几何运算）。
- 实际绘制路径：`EuclidianViewFx` 通过 JavaFX `Canvas` + `GGraphics2DFx`（`GraphicsContext`）直接绘制背景/坐标轴/网格/对象，未使用 Swing 组件；`gfv-desktop` 仅 `DrawEquationFx`、`GfvXmlio`、`GeoFunVisApplication`（冒烟快照）触及 AWT/ImageIO。

## M2 状态

- 新增：FB-08（公式编辑器 MathField 暂用 JavaFX `TextField` 纯文本编辑）。
- 经典面板均为原生 JavaFX 控件：菜单栏 `GfvMenuBar`、工具栏 `GfvToolbar`（geo-common 内置工具图标）、代数区 `GfvAlgebraView`（LaTeX 经 retex 离屏渲染并缓存，沿用 FB-01）、输入栏 `GfvAlgebraInput`/`GfvInputField`/`GfvInputHelpPanel`、样式栏 `GfvEuclidianStyleBar`、绘图区/空白处/代数区右键菜单、生命周期与对话框管理 `GfvGuiManager`/`GfvDialogManager`、快捷键 `GfvKeyDispatcher`。未引入 Swing 组件。
- 简化项（后续补齐）：样式栏暂未实现点捕捉下拉、角度间隔、表格文字对齐/括号等少数高级按钮；`GfvDialogManager` 的属性/高级选项对话框为占位（M3 实现）；代数区分组为 JavaFX 简化分组视图。

## M3 状态

- 对象属性与设置对话框均为原生 JavaFX：`GfvPropertyPanel` 递归渲染 `geo-common` 的 `PropertyView` 属性树（复选框、下拉框、可编辑组合框、文本/多行文本、图标单选、颜色面板/取色器、滑块、可展开分组、相关属性组、按钮行、标签页等），`GfvPropertiesDialog` 复用 `PropertyViewFactory.propertyViewOfObjectSettings/propertyViewOfAppSettings`；图标优先复用 geo-common PNG，其余以 JavaFX Canvas 自绘或文字回退（`GfvPropertyIcons`）。未引入 Swing 组件。
- 工具输入/创建对话框为 JavaFX 非模态工具窗：数字/角度/带变号输入（`NumberInputHandler`/`NumberChangeSignInputHandler`）、线段/圆/旋转/缩放/正多边形/角度固定（复用 `DialogManager` 静态创建流程）、滑块创建（`SliderInputDialogModel`）、复选框创建（`GeoBoolean` 显示条件）、按钮/输入框创建（`ButtonDialogModel`）、重定义（`RedefineInputHandler`）、文本编辑（`TextArea` + LaTeX 复选框 + 对话框内 retex 预览；复用 `TextBuilder` 与 `changeGeoElement`）。
- 偏好设置由 `GfvPreferences` 持久化：`prefs.xml`（`app.getPreferencesXML()`）+ `prefs.properties`（语言、最近文件、窗口尺寸），支持 `-Dgfv.prefs.dir` 覆盖；Options 菜单已接入全语言切换、Advanced 设置对话框、保存设置与恢复默认设置；字号通过 `GfvGuiManager.updateFonts` 与代数区 LaTeX 字号联动。
- 简化项：文本输入对话框未移植 desktop 的符号/LaTeX 插入面板与 MathField 结构化编辑（仍沿用 FB-08 简化编辑）；文本预览在对话框内显示而非嵌入绘图区；属性面板中图片选择器为基础文件选择实现；少数高级属性视图（概率结果行）只做基础渲染。上述简化不影响 M3 验收路径，后续阶段继续补齐。

## M4 状态

- 扩展视图全部基于 JavaFX 控件，未新增 Swing 组件：
  - 表格 `GfvSpreadsheetView`（TableView + 公式栏，复用 `SpreadsheetTableModelSimple` 与 `DefaultSpreadsheetCellProcessor`，单元格输入同步内核并在代数区/绘图区生效）；
  - 构图协议 `GfvConstructionProtocolView`（复用公共 `ConstructionProtocolView` 行模型与 TableView 列展示、步骤选择与播放）、`GfvConstructionProtocolNavigation`（JavaFX 导航条）；
  - CAS `GfvCasView`（输入/输出行）+ `GfvCASFactory`（基于 `CASgiacJre` 与 javagiac 原生库）；原生库由 Maven `dependency:unpack` 从本地仓库的 natives jar 解包到 `gfv-desktop/target/classes/com/bingbaihanji/gfv/cas/natives` 后由 `GfvCASFactory` 提取/加载（避免 JavaFX Maven 插件将 classifier 非法的自动模块 jar 排除出 classpath）；
  - 概率计算器 `GfvProbabilityCalculatorView`（复用 `ProbabilityManager` 概率算法，JavaFX Canvas 自绘密度/CDF 图与区间着色）；
  - 数据分析 `GfvDataAnalysisView`（表格列/选中对象单变量描述统计 + Canvas 直方图）；
  - 虚拟键盘 `GfvVirtualKeyboard`（ABC/123/希腊/数学四组按键，向当前焦点输入控件或代数输入栏插入）；
  - 脚本 `GfvScriptManager`/`GfvCallJavaScript`/`GfvGeoGebraGlobal`/`GfvApiDelegate`（Rhino 1.8.1，沙箱 ClassShutter 白名单，`ggbApplet` 复用 `GgbAPIHeadless`，接入 `GeoScriptRunner`；GgbAPI PNG 导出调用导出服务）；
  - 导出 `GfvExportService`/`GfvExportDialog`：PNG 为 JavaFX Canvas 快照经 AWT/ImageIO 编码（FB-03）；SVG（嵌入 PNG `<image>`）与 PDF（iText 5 嵌入 PNG）首期均为位图包装简化，不是矢量导出/不可选中文字，后续替换。
- M4 简化项（后续补齐）：表格未接入新版 `Spreadsheet` 核心的单元格编辑 MathField、剪贴板/区域填充/样式栏；构图协议未实现拖拽排序、断点勾选和导出 HTML；CAS 视图未与 `GeoCasCell`/绘图/依赖单元格联动；概率计算器未移植概率表格、统计子页、可拖拽区间控制点与导出到绘图区；数据分析未移植统计检验/回归/分布拟合；虚拟键盘为常用键位简版；SVG/PDF 为位图包装。

## M5 状态

- 3D 绘图区未新增 Swing/AWT UI 兜底：渲染后端接入 ZONEM（`zonem-api`/`zonem-foundation`/`zonem-core`/`zonem-draw-opengl` + `openglfx-lwjgl` 的 JavaFX `GLCanvas`，OpenGL 3.3 Core / LWJGL），复用 `OpenGlRenderer`、`ArcballCamera` 与 `RenderFrame`/`RenderItem`/`RenderMeshData` 渲染契约；`Gfv3DViewport` 将 GeoGebra 3D 几何打包为 16 float 标准顶点与点/线/三角形网格批次，标签使用 JavaFX `Canvas` 覆盖层投影绘制。
- 内核复用 `geo-common` 的 `Kernel3D`/`GeoFactory3D`/`CommandDispatcher3DJre` 与 3D 对象（`GeoPoint3D`/`GeoSegment3D`/`GeoLine3D`/`GeoRay3D`/`GeoVector3D`/`GeoPolyLine3D`/`GeoPolygon3D`/`GeoPolyhedron`/`GeoPlane3D`/`GeoQuadric3D`/`GeoQuadric3DPart`/`GeoConic3D` 等）；`GfvApp3DCompanion` 与 `GfvApp.getCompleteUserInterfaceXML` 负责 `<euclidianView3D>` 设置读写。
- 复用既有兜底项：FB-01（代数区/3D 公式仍经 retex AWT 离屏渲染，绘制期间临时切换 `AwtFactoryD` 原型以避免 `Graphics2DD` 对桌面形状的强转失败）；FB-03（3D 截图读取 `renderer.readPixels()` 后用 ImageIO 写 PNG，仅测试/截图路径）。FB-05 打印、FB-08 MathField 状态不变。
- 兼容 web Classic 3D 导出文件：若文件视角中 2D 绘图区为 EV2（view id 16）且 EV1 隐藏，`MyXMLHandler`/`ConsElementXMLHandler` 将 EV2 设置与对象可见性映射到 GFV 唯一 2D 视图 EV1；`GfvLayout.applyPerspective` 按 `EV1||EV2` 决定 2D 视图可见性；`GfvGuiManager.updateGUIafterLoadFile` 按文件视角自动打开/关闭 3D 绘图区（无视角但存在可见 3D 对象时也自动打开），并调整 2D/3D 分割比例。
- 3D 场景增强：`Gfv3DSceneBuilder` 支持参数曲面 `GeoSurfaceCartesian3D`（三角网格）、3D 参数曲线 `GeoCurveCartesian3D`、`GeoText` 3D 文本覆盖层（含绝对屏幕定位与 LaTeX 公式，LatexRenderer 缓存图像）；按 `EuclidianSettings3D` 角度/比例/投影生成与 GeoGebra 一致的相机姿态（默认/文件保存的旋转角、正交透视、视野范围），绘制坐标轴刻度数字、轴名称、灰色网格底板与网格线。
- M5 简化项（后续补齐）：3D 线宽固定 1px（未实现粗线/线型/虚线）；3D 工具条仅提供“3D 点”落点工具与复位/投影/坐标轴/网格/xOy 平面开关，其余 3D 对象通过输入栏命令或代数区创建（文件视角工具栏中的 3D 工具模式尚未逐项接入交互）；未移植 `EuclidianView3D` 的 JOGL 绘制管线、3D 风格栏、剪裁立方体、斜投影/立体眼镜/AR、3D 设置完整面板与 3D 导出（STL/COLLADA/PSTricks/网页导出）；平面视图（`EuclidianViewForPlane`）未移植；`GeoConic3D` 仅绘制圆/椭圆，双曲线/抛物线、隐式曲线/曲面、三角网格曲面、曲面网格线/样式、角度对象等暂未绘制；3D 标签为覆盖层简化样式（绝对定位文本在窗口小于导出尺寸时自动收敛到视口内）；鼠标仅支持左键拖拽旋转、右键/中键/Shift+左键平移、滚轮缩放、点击 GPU 拾取，暂无惯性/键盘快捷键/悬停预览；辅助对象（多面体棱/面/顶点）不显示标签；EV2 仅作为 EV1 兼容别名，不提供独立第二 2D 视图。
