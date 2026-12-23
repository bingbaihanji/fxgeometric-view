# GFV Swing/AWT 兜底清单

> 原则：GFV 以 JavaFX 为目标平台。凡 JavaFX 暂无法实现、或首期实现成本过高的组件，允许暂时使用 Swing/AWT（含 `java.awt`/`javax.swing`/`javax.imageio`），但**必须在本表登记**，并给出退出计划。新增兜底项时同步更新本表。

## 登记表

| 编号 | 组件/能力 | 过渡实现 | 原因 | 所在模块/类 | 退出计划 | 阶段 | 状态 |
|---|---|---|---|---|---|---|---|
| FB-01 | LaTeX/公式排版渲染（retex） | M8 已迁移：新增 `geo-renderer-javafx`，按 retex 平台契约实现 JavaFX `GraphicsFactory`/`Graphics2DInterface`/`FontFactory`/`TextLayout`/`FontLoader`（加载 retex TTF 字体），`DrawEquationFx` 与 `LatexRenderer` 经 JavaFX Canvas 渲染并缓存，无 AWT | M1-M7 复用 `geo-renderer-desktop` 在 AWT `BufferedImage` 上离屏渲染；JavaFX retex 工厂移植体量大 | `geo-renderer-javafx`（`gfv-desktop` 依赖） | 已完成（M8）；LaTeX 公式 SVG/PDF 矢量轮廓导出已完成（内置 TTF 字形解析, 不支持字形回退图像） | M1 起过渡；M8 完成迁移 | 已迁移（M8） |
| FB-02 | 文字度量与排版（`GFont`/`GFontRenderContext`/`GTextLayout`） | M6 已迁移：`GTextLayoutFx` 使用 JavaFX `Text`（LOGICAL 度量 + VISUAL 可见边界）计算 advance/ascent/descent/bounds；`GFontFx.canDisplayUpTo` 交给 JavaFX 自动字形回退；`GFontRenderContextFx` 不再持有 AWT 上下文 | M1 首期使用 AWT `FontMetrics`/`TextLayout` 兜底；M6 对照验证 JavaFX advance 与 AWT 一致且与 Canvas 实际绘制对齐 | `geo-canvas-javafx/.../awt/GTextLayoutFx`、`GFontFx` | 已完成（M6） | M1-M6 | 已迁移（M6） |
| FB-03 | 图片编解码（PNG/JPG 等）与剪贴板图片 | M8 已迁移：PNG 编码由纯 Java `FxPngEncoder` 完成，JPEG 编码由纯 Java 基线 JFIF 编码器 `FxJpegEncoder`（`geo-canvas-javafx`）完成，`.ggb` 图片与缩略图写出均不再使用 `ImageIO`；图片读取使用 JavaFX `Image`，剪贴板图片使用 JavaFX `Clipboard` | JavaFX 17 无 PNG/JPEG 写出 API | `geo-canvas-javafx` 的 `FxPngEncoder`/`FxJpegEncoder`、`gfv-desktop` 的 `GfvXmlio`、`ImageManagerFx`、`GfvExportService` | 已完成（M8） | M0-M8 | 已迁移（M8） |
| FB-04 | 导出（PDF/EMF/EPS/GIF 等） | M7-B/M8：PNG 为 JavaFX Canvas 快照 + `FxPngEncoder`；SVG 由 `GfvSvgGraphics2D`（实现 `GGraphics2D`）直接输出矢量 `<path>`/`<text>` 与内嵌图像；PDF 由 `GfvPdfGraphics2D` 通过 iText 5 底层 `PdfContentByte` 输出矢量路径、Base-14 文字与内嵌 PNG；LaTeX 公式标签优先经 `GfvFormulaVectorRenderer`/`GfvTrueTypeFont` 解析内置 TTF 字形并输出矢量路径, 不支持的字形回退为透明图像内嵌；导出服务无 AWT 依赖 | JavaFX 无矢量导出 API，需自研 SVG/PDF 图形上下文复用 `EuclidianView.exportPaint` 渲染管线 | `gfv-desktop` 的 `GfvExportService`、`GfvSvgGraphics2D`、`GfvPdfGraphics2D`、`GfvVectorPath`、`GfvExportDialog` | 几何与文字为矢量、LaTeX 公式矢量轮廓导出已完成；EMF/EPS/GIF 暂缓 | M4-M8 | 已迁移（M7-B/M8） |
| FB-05 | 打印 | M6 已迁移：`GfvPrintPreviewDialog` 使用 JavaFX `javafx.print.PrinterJob` 打印当前 2D 绘图区快照；File > PrintPreview 与 Ctrl+P 已启用 | M4 阶段为占位；JavaFX 17 提供 `PrinterJob` 无需 AWT `Printable` | `gfv-desktop` 的 `GfvPrintPreviewDialog` | 已完成（M6） | M4-M6 | 已迁移（M6） |
| FB-06 | AWT 版 `G*`/`AwtFactory` 实现 | M8 已退役：删除 `geo-canvas-desktop` 与 `geo-renderer-desktop` 模块；无界面测试改用 `geo-ggbjdk` 的 `GgbjdkAwtFactory` | 过渡期供 retex desktop 与无界面测试使用 | 已删除 | M8 已删除，生产与测试代码均无 AWT/Swing/ImageIO 依赖 | M0-M8 | 已退役（M8） |
| FB-07 | 几何布尔/轮廓运算 | M8 已迁移：移植 GeoGebra `ggbjdk` 为 `geo-ggbjdk` 纯 Java 几何模块（GeneralPath/Area/AffineTransform/BasicStroke 等），`geo-canvas-javafx` 全部 `*Fx` 类改用 ggbjdk 类型完成 contains/intersects/布尔加减/描边轮廓/边界计算 | M1-M7 使用 `java.awt.geom`（`Path2D`/`Area`/`BasicStroke`/`Line2D`）做纯数学几何运算 | `geo-ggbjdk`、`geo-canvas-javafx/.../awt/*Fx` | 已完成（M8） | M1-M8 | 已迁移（M8） |
| FB-08 | 公式编辑器 MathField（代数区行内编辑/输入栏公式模板） | M8 已迁移：新增 JavaFX `GfvMathField`（基于 `geo-editor-base` 的 `MathFieldInternal` + JavaFX retex 渲染，含光标/选区/模板编辑/剪贴板/JavaFX 键盘事件），接入 `GfvAlgebraView` 行内编辑与 `GfvSpreadsheetView` 单元格编辑，虚拟键盘支持向 MathField 插入；`GfvAlgebraInput` 按 desktop `AlgebraInputD`/`MathTextField` 保持带补全文本输入 | M2-M7 代数区行内编辑与输入栏使用 JavaFX `TextField` 纯文本 | `gfv-desktop` 的 `GfvMathField`、`GfvAlgebraView`、`GfvSpreadsheetView` | 已完成（M8） | M2-M8 | 已迁移（M8） |

## 说明

- **当前状态注记（后续功能收口）**：在 M10 之后已完成独立 Advanced 设置页、属性停靠/浮动窗口切换、第二 2D 视图 (`VIEW_EUCLIDIAN2`)、完整 Layout 对话框、LaTeX 公式 SVG/PDF 矢量轮廓导出、3D 平面视图 (`EuclidianViewForPlane`) 以及默认窗口尺寸 1260x920/屏幕工作区适配。下文 M4/M5/M8/M9 历史记录中关于“平面视图未移植/EV2 仅兼容别名/LaTeX 公式矢量轮廓暂缓”等表述均为当阶段历史状态，不代表当前能力。当前仍暂缓项见“暂缓项清单”。
- **当前状态注记（HTML/网页导出已移除）**：构图协议 HTML 导出/复制对话框与动态练习网页导出（`GfvWorksheetExporter`/`GfvWorksheetExportDialog`、菜单 `DynamicWorksheetAsWebpage`）已在后续优化中有意移除，相关类、对话框、菜单入口、测试与冒烟标志（`GFV_SMOKE_CONSPROT_HTML`、`GFV_SMOKE_WORKSHEET`）均已删除，File > Export 当前不再提供网页/HTML 导出入口；复用公共 `ConstructionProtocolView.getHTML` 的底层测试 `GfvConstructionProtocolHtmlTest` 保留。下文历史阶段中涉及 HTML/网页导出的条目（如 M4/M5 简化项与 M7-B 第四批）均为历史里程碑记录，不代表当前能力或待办。
- 兜底代码应尽量收敛在少数适配类中，禁止在 `gfv-desktop` 的 UI 代码中直接扩散 `javax.swing`/`java.awt`。
- 每次阶段验收时复核本表：确认新增项已登记、退出项已实现并删除兜底代码。

## M1 状态

- 已落地：FB-01（`DrawEquationFx` AWT 离屏渲染 → JavaFX 图像）、FB-02（`GTextLayoutFx` 使用 AWT `TextLayout` 度量）、FB-03（`GfvXmlio`/`GBufferedImageFx` 用 ImageIO 编解码）、FB-06（测试依赖）、FB-07（`java.awt.geom` 纯几何运算）。
- 实际绘制路径：`EuclidianViewFx` 通过 JavaFX `Canvas` + `GGraphics2DFx`（`GraphicsContext`）直接绘制背景/坐标轴/网格/对象，未使用 Swing 组件；`gfv-desktop` 仅 `DrawEquationFx`、`GfvXmlio`、`GeoFunVisApplication`（冒烟快照）触及 AWT/ImageIO。M6 更新：冒烟逻辑已拆至 `GfvSmokeRunner` 且快照改用 `FxPngEncoder`，运行时 AWT 仅剩 retex 公式离屏渲染与 JPEG 写出。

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
  - 导出 `GfvExportService`/`GfvExportDialog`：PNG 为 JavaFX Canvas 快照经 AWT/ImageIO 编码（FB-03）；SVG（嵌入 PNG `<image>`）与 PDF（iText 5 嵌入 PNG）首期均为位图包装简化，不是矢量导出/不可选中文字，后续替换。M6 更新：PNG 改用纯 Java `FxPngEncoder`，导出服务已无 AWT 依赖。
- M4 简化项（后续补齐）：表格未接入新版 `Spreadsheet` 核心的单元格编辑 MathField、剪贴板/区域填充/样式栏；构图协议未实现拖拽排序、断点勾选和导出 HTML；CAS 视图未与 `GeoCasCell`/绘图/依赖单元格联动；概率计算器未移植概率表格、统计子页、可拖拽区间控制点与导出到绘图区；数据分析未移植统计检验/回归/分布拟合；虚拟键盘为常用键位简版；SVG/PDF 为位图包装。

## M5 状态

- 3D 绘图区未新增 Swing/AWT UI 兜底：渲染后端接入 ZONEM（`zonem-api`/`zonem-foundation`/`zonem-core`/`zonem-draw-opengl` + `openglfx-lwjgl` 的 JavaFX `GLCanvas`，OpenGL 3.3 Core / LWJGL），复用 `OpenGlRenderer`、`ArcballCamera` 与 `RenderFrame`/`RenderItem`/`RenderMeshData` 渲染契约；`Gfv3DViewport` 将 GeoGebra 3D 几何打包为 16 float 标准顶点与点/线/三角形网格批次，标签使用 JavaFX `Canvas` 覆盖层投影绘制。
- 内核复用 `geo-common` 的 `Kernel3D`/`GeoFactory3D`/`CommandDispatcher3DJre` 与 3D 对象（`GeoPoint3D`/`GeoSegment3D`/`GeoLine3D`/`GeoRay3D`/`GeoVector3D`/`GeoPolyLine3D`/`GeoPolygon3D`/`GeoPolyhedron`/`GeoPlane3D`/`GeoQuadric3D`/`GeoQuadric3DPart`/`GeoConic3D` 等）；`GfvApp3DCompanion` 与 `GfvApp.getCompleteUserInterfaceXML` 负责 `<euclidianView3D>` 设置读写。
- 复用既有兜底项：FB-01（代数区/3D 公式仍经 retex AWT 离屏渲染，绘制期间临时切换 `AwtFactoryD` 原型以避免 `Graphics2DD` 对桌面形状的强转失败）；FB-03（3D 截图读取 `renderer.readPixels()` 后用 ImageIO 写 PNG，仅测试/截图路径）。FB-05 打印、FB-08 MathField 状态不变。M6 更新：3D 截图改用 `FxPngEncoder`，FB-05 打印已迁移到 JavaFX `PrinterJob`。
- 兼容 web Classic 3D 导出文件：若文件视角中 2D 绘图区为 EV2（view id 16）且 EV1 隐藏，`MyXMLHandler`/`ConsElementXMLHandler` 将 EV2 设置与对象可见性映射到 GFV 唯一 2D 视图 EV1；`GfvLayout.applyPerspective` 按 `EV1||EV2` 决定 2D 视图可见性；`GfvGuiManager.updateGUIafterLoadFile` 按文件视角自动打开/关闭 3D 绘图区（无视角但存在可见 3D 对象时也自动打开），并调整 2D/3D 分割比例。
- 3D 场景增强：`Gfv3DSceneBuilder` 支持参数曲面 `GeoSurfaceCartesian3D`（三角网格）、3D 参数曲线 `GeoCurveCartesian3D`、`GeoText` 3D 文本覆盖层（含绝对屏幕定位与 LaTeX 公式，LatexRenderer 缓存图像）；按 `EuclidianSettings3D` 角度/比例/投影生成与 GeoGebra 一致的相机姿态（默认/文件保存的旋转角、正交透视、视野范围），绘制坐标轴刻度数字、轴名称、灰色网格底板与网格线。
- M5 简化项（后续补齐）：3D 线宽固定 1px（未实现粗线/线型/虚线）；3D 工具条仅提供“3D 点”落点工具与复位/投影/坐标轴/网格/xOy 平面开关，其余 3D 对象通过输入栏命令或代数区创建（文件视角工具栏中的 3D 工具模式尚未逐项接入交互）；未移植 `EuclidianView3D` 的 JOGL 绘制管线、3D 风格栏、剪裁立方体、斜投影/立体眼镜/AR、3D 设置完整面板与 3D 导出（STL/COLLADA/PSTricks/网页导出）；平面视图（`EuclidianViewForPlane`）未移植；`GeoConic3D` 仅绘制圆/椭圆，双曲线/抛物线、隐式曲线/曲面、三角网格曲面、曲面网格线/样式、角度对象等暂未绘制；3D 标签为覆盖层简化样式（绝对定位文本在窗口小于导出尺寸时自动收敛到视口内）；鼠标仅支持左键拖拽旋转、右键/中键/Shift+左键平移、滚轮缩放、点击 GPU 拾取，暂无惯性/键盘快捷键/悬停预览；辅助对象（多面体棱/面/顶点）不显示标签；EV2 仅作为 EV1 兼容别名，不提供独立第二 2D 视图。

## M6 状态

- 兜底迁移：FB-02 完成 JavaFX 文本度量；FB-03 的 PNG 编码/图片读取/剪贴板迁移到 JavaFX 与纯 Java 编码器（仅 `.ggb` 内嵌 JPEG 写出保留 ImageIO）；FB-04 导出服务无 AWT；FB-05 打印迁移到 `javafx.print.PrinterJob`。仍保留：FB-01（retex AWT 离屏）、FB-06（`geo-canvas-desktop` 过渡/测试）、FB-07（`java.awt.geom` 纯几何）、FB-08（MathField 纯文本编辑）以及 FB-03 的 JPEG 编码残留。
- 收尾优化：冒烟逻辑由 `GeoFunVisApplication` 拆分为 `GfvSmokeRunner`；新增 `GfvInfo` 元信息与 `GfvAboutDialog`；移除 Help 中的手册菜单，仅保留“关于”；复用 FXGeometricView `logo.png` 作为主窗口/对话框/关于图标；File > New Window 支持独立多窗口；File > PrintPreview 与 Edit > DrawingPadToClipboard 启用；Edit > InsertImageFrom File/Clipboard 与 Image 工具接入，修复 2D 外部图片适配并支持 `.ggb` 内嵌图片与缩略图往返；3D 视口支持右键菜单（坐标轴/网格/xOy 平面/投影/复位）；文本输入控件内编辑快捷键不再被菜单 Accelerator 抢占；`LatexRenderer` 512 项 LRU 缓存、3D 标签字体缓存、`GfvIcon` ConcurrentHashMap/预编译正则、纯 Java PNG 编码降低拷贝开销；字体管理按 serif 正确选择字体族。
- 修复 Options -> Advanced 在 3D 视图打开时的空指针：新增 `GfvAppConfig`/`GfvPropertiesFactory` 替换公共 3D 属性工厂（其依赖未移植的 `EuclidianView3D`），提供网格/坐标轴/xOy 平面 3D 设置页签；`GfvEuclidian3DView` 实现 `SettingListener<EuclidianSettings>`，设置变化时同步投影/背景/工具条并重建场景。
- 打包与文档：`gfv-desktop` 新增 maven-shade-plugin 配置，生成 `bin/GeoFunVis-1.0-SNAPSHOT.jar`（入口 `GfvLauncher`，含 JavaFX/ZONEM/Giac 原生库，经 fat JAR 冒烟验证）；新增 `docs/gfv/architecture.md`；更新需求规格决策记录与 README。
- M6 剩余简化：样式栏高级按钮、虚拟键盘简版、CAS/概率/数据分析/表格高级能力、SVG/PDF 矢量导出、3D 工具交互与高级 3D 对象、MathField、retex JavaFX 工厂等继续沿用前述登记。

## M7 状态（第一批）

- 3D 设置页签扩展：在 `GfvPropertiesFactory` 中增加网格颜色、坐标轴颜色/彩色开关、背景色、裁剪盒大小与投影（正交/透视）属性；`Gfv3DSceneBuilder` 按 `AxesColored`/`AxesColor` 绘制坐标轴颜色；属性变更通过 `SettingListener` 驱动视口重绘。
- 3D 交互构造工具：新增 `Gfv3DToolController` 与 3D 工具条“选择/点/线段/直线/平面/球”工具，使用 xOy 平面落点 + GPU 拾取复用已有点，通过内核命令创建 3D 对象。
- 3D 圆锥曲线补全：`GeoConic3D` 支持圆/椭圆/双曲线（左右两支）/抛物线采样绘制。
- 3D STL 导出：新增 `GfvStlExporter`（纯 Java ASCII STL，无 AWT），`File -> Export -> 3D print (.stl)` 导出当前 3D 场景三角网格。
- 菜单与代码逻辑：启用 `Window -> NewWindow`（复用 `GfvGuiManager.openNewWindow`）；`GfvMenuBar` 属性菜单直接调用 `showPropertiesForSelection`。
- 兜底复核：本批未新增 Swing/AWT 兜底项；STL 导出为纯 Java 文本写出。

## M7-B 状态（第一批）

- PSTricks / PGF/TikZ 导出：新增 `GfvTexExportService`/`GfvExportGraphicsFactory`/`GfvTexExportSettings` 与 JavaFX 对话框 `GfvTexExportDialog`，复用 `geo-common` 的 `GeoGebraToPstricks`/`GeoGebraToPgf` 生成矢量 TeX 代码，支持格式/字号/填充类型/单位/导出范围/坐标轴/灰度等选项与 `.tex` 保存；`File -> Export` 中 PSTricks/PGF 菜单已启用。无 AWT 依赖（不等式填充通过 JavaFX 图形上下文委托公共导出器）。
- 概率计算器：Canvas 绘图区增加可拖拽的下界/上界控制点（左尾/右尾/区间/双尾模式对应可用边界），拖拽或调用 `setBoundaryValue` 即时更新概率与结果文本；离散分布自动取整。
- 数据分析：单变量统计新增样本方差、极差与四分位距，并同步统计表格与冒烟校验。
- 表格：新增单元格复制/粘贴/清空（`Ctrl+C`/`Ctrl+V`/`Delete`，支持多行多列制表符粘贴），保留公式栏输入路径。

## M7-B 状态（第二批）

- 矢量 SVG 导出：新增 `GfvSvgGraphics2D`（实现 `GGraphics2D`）与共用工具 `GfvVectorPath`，复用 `EuclidianView.exportPaint` 渲染管线输出 `<path>`（含二次/三次贝塞尔、圆角矩形、虚线、裁剪、透明度）与 `<text>` 文字；LaTeX 公式标签、嵌入图片和缓冲图像以 base64 PNG/SVG 内嵌；`GfvExportService.exportSvg`/`toSvg` 不再输出整张位图。
- 矢量 PDF 导出：新增 `GfvPdfGraphics2D`，通过 iText 5 底层 `PdfContentByte` 输出矢量路径（含裁剪与 ExtGState 透明度）、Base-14 字体 WinAnsi 文字（含比例/旋转变换矩阵）与 PNG 图像；非 WinAnsi 字符在 JavaFX 线程上栅格化后内嵌，离屏线程退化为过滤不支持字符；`GfvExportService.exportPdf`/`toPdfBytes` 输出单页矢量 PDF。
- 单元测试：新增 `GfvSvgGraphics2DTest`（5 项）与 `GfvPdfGraphics2DTest`（4 项），覆盖路径变换/描边/虚线/透明度、奇偶填充与裁剪、文字转义、图像内嵌、PDF 页面尺寸、内容流矢量操作符、裁剪与透明度状态、文本提取、非 WinAnsi 过滤和 PNG 图像嵌入。
- 冒烟回归：`GFV_SMOKE_EXPORT` 新增 `svgVector`/`pdfVector` 检查（SVG 含 `<path>`、PDF 内容流含路径与绘制操作符），并纳入 `exportOk`。
- 兜底复核：SVG/PDF 导出不新增 AWT 依赖；FB-04 更新为已迁移（几何与文字为矢量，LaTeX 公式以图像内嵌）。

## M7-B 状态（第三批）

- 概率表格：`GfvProbabilityCalculatorView` 在离散分布下显示右侧概率表格（`k` 与 `P(X = k)`/`P(X ≤ k)`），支持二项、帕斯卡、泊松与超几何分布的范围与概率计算，按当前概率区间高亮并在选中行后同步更新区间边界；分布/参数/累计模式/边界变化时自动刷新表头、选中行与高亮。
- 统计子页：新增 `GfvStatisticsCalculator`（继承公共 `StatisticsCalculator`，复用 `StatisticsCalculatorProcessor`/`StatisticsCalculatorHTML`/`StatisticsCollection`）与 `GfvChiSquarePanel`（继承公共 `ChiSquarePanel`）及 `GfvStatisticsHtmlRenderer`，以 `TabPane` 的“分布/统计”页签集成到概率计算器；支持全部 12 项单/双样本假设检验与置信区间、卡方检验与拟合优度检验（行列数选择、表头、观测值网格、期望/贡献/行百分比/列百分比显示）及结果表格/纯文本渲染；不新增 Swing/AWT 依赖。
- 导出到绘图区：新增“Copy to Graphics View”按钮与 `exportToGraphicsView()`：连续分布通过代数命令创建分布曲线与积分阴影对象，离散分布创建完整柱状图/阶梯图与高亮区间图，自动调整主绘图区坐标范围并写入状态栏。
- 持久化：`GfvApp`/`GfvGuiManager` 在界面 XML 中写出 `<probabilityCalculator>`（分布参数、区间与统计集合），加载文件后 `syncFromSettings()`/`syncFromCollection()` 同步视图与统计子页状态（含卡方网格维度修正）。
- 测试与冒烟：新增 `GfvStatisticsHtmlRendererTest`；冒烟概率计算器段增加概率表格校验（二项分布 n=20 行数、概率和、高亮行数）、统计子页 Z 检验与卡方检验数值校验、离散与连续分布导出到绘图区校验。
- 兜底复核：统计与卡方面板均为 JavaFX 控件，无新增 Swing/AWT 兜底项。

## M7-B 状态（第四批）

- CAS 单元格联动：`GfvCasView` 保持 JavaFX 节点并经内部 `CASView` 控制器复用公共 `CASInputHandler`，`GfvCasTable` 直接操作构造中的真实 `GeoCasCell` 行，支持依赖单元格与行引用（`$n`/`$`/`#n`）、行编辑/删除/重编号、输出公式渲染与 twin geo 绘图区显隐切换。
- 构图协议增强：断点列与“仅显示断点”开关、TableView 拖拽重排（调用 `Construction.moveInConstructionList` 并处理约束失败）；原 HTML 导出/复制对话框（复用公共 `ConstructionProtocolView.getHTML`，可选绘图区 PNG 图片）已在后续优化中有意移除，当前不再提供 UI 入口。
- 虚拟键盘完整布局：改用 `geo-keyboard-base` 键盘模型与 `KeyboardRowDefinitionProvider`/`LocalizedTemplateKeyProvider`，提供字母/数字/希腊/数学/函数/特殊符号完整布局、大小写切换与模板键，修复 `geo-keyboard-base` 工厂构造器字段自赋值缺陷。
- 动态练习网页导出（已移除）：原新增 `GfvWorksheetExporter`/`GfvWorksheetExportDialog`，复用公共 `HTML5Export` 生成含 `ggbBase64` 的 HTML 页面，支持上方/下方说明文本与宽高参数并启用 File > Export `DynamicWorksheetAsWebpage`；该功能已在后续优化中有意移除，相关类、对话框、菜单入口与测试均已删除，当前不再提供网页导出。`GBufferedImageFx.getBase64()`（`data:image/png;base64,` 前缀，仍用于 SVG/PDF 内嵌图片）保留。
- 概率设置持久化收尾：新增 `GfvProbabilityCalculatorXml`，视图未创建时也能从 `ProbabilityCalculatorSettings` 写出完整 `<probabilityCalculator>`；视图修改分布/参数/累计/区间/统计集合时同步写回设置；`GfvStatisticsHtmlRenderer` 支持常见行内标签、上下标与数字实体。
- 测试与冒烟（历史记录）：新增 `GfvCasCellTest`（6）、`GfvConstructionProtocolHtmlTest`（5）、`GfvVirtualKeyboardLayoutTest`（5）、`GfvWorksheetExporterTest`（11）、`GfvProbabilitySettingsXmlTest`（2）、`GBufferedImageFxTest`（1）并扩展 `GfvStatisticsHtmlRendererTest` 至 9 项；全量测试 116 项通过；当时标准 smoke 输出 `GFV_SMOKE_CONSPROT_HTML`、`GFV_SMOKE_CAS_DEPS`、`GFV_SMOKE_WORKSHEET`、`GFV_SMOKE_PROB_EXPORT ... xml=true` 与 `GFV_SMOKE_OK`。其中 `GfvWorksheetExporterTest` 与 `GFV_SMOKE_CONSPROT_HTML`/`GFV_SMOKE_WORKSHEET` 已随 HTML/网页导出移除而删除；`GfvConstructionProtocolHtmlTest`（底层 `getHTML` 测试）与 `GBufferedImageFxTest` 仍保留。
- 兜底复核：本批均为 JavaFX/纯 Java 实现，无新增 Swing/AWT 兜底项，FB 清单状态不变（FB-01/03/06/07/08 待大块 2 收敛）。

## M8 状态

- FB-01 retex JavaFX 渲染：新增 `geo-renderer-javafx`（`FactoryProviderJavaFx`、`GraphicsFactoryJavaFx`、`Graphics2DInterfaceFx`、`ImageFx`、`FontFactoryJavaFx`/`FontFx`/`TextLayoutFx`/`FontLoaderFx` 等，内置 retex TTF 字体资源），`DrawEquationFx`/`LatexRenderer` 迁移为 JavaFX Canvas 渲染并缓存；`FxPlatform` 处理非 FX 线程同步调度与超时/异常降级；`FactoryProvider` 强制为 JavaFX 实现，移除 `geo-renderer-desktop` 依赖。
- FB-07 纯 Java 几何：新增 `geo-ggbjdk` 模块（移植上游 ggbjdk 41 个文件并改包名，补充纯 Java 无头工厂与最小字体/图像/文本布局实现）；`geo-canvas-javafx` 全部几何类改用 ggbjdk `AffineTransform`/`Area`/`GeneralPath`/`BasicStroke` 等类型，去除 `java.awt`；无头 `.ggb` 往返测试改用 `GgbjdkAwtFactory`。
- FB-03 纯 Java JPEG：新增 `FxJpegEncoder`（基线 JFIF，4:4:4，标准量化/Huffman 表，任意尺寸，透明像素按白色合成），`GfvXmlio` 写出 `.ggb` 内嵌 JPEG 不再使用 `ImageIO`/`BufferedImage`。
- FB-06 退役 AWT 过渡模块：删除 `geo-canvas-desktop` 与 `geo-renderer-desktop` 共 95 个文件及根 POM 模块项，全仓代码/POM 无旧桌面模块引用。
- FB-08 JavaFX MathField：新增 `GfvMathField`/`GfvMathFieldAdapters`，基于 `geo-editor-base` 的 `MathFieldInternal` 与 JavaFX retex 渲染实现公式编辑（选区/光标闪烁/模板/键盘/剪贴板），接入 `GfvAlgebraView` 行内编辑与 `GfvSpreadsheetView` 单元格编辑；`GfvKeyDispatcher` 放行 MathField 编辑快捷键，虚拟键盘支持向 MathField 插入；`GfvAlgebraInput` 保持带补全文本输入（对应 desktop `AlgebraInputD`/`MathTextField`）。
- 加固与测试：`FxPlatform`/`ImageFx`/`FontLoaderFx` 并发、超时、缓存与降级加固；`DrawEquationFx` 实现 `FxLaTeXCache` 并修正像素比缓存顺序；`GfvExportService` 呼叫 FX 线程超时收敛至 5s 并安全降级。新增/扩展 `JavaFxRendererTest`（6）、`JavaFxRendererHardeningTest`（10）、`GfvLatexExportIntegrationTest`（5）、`GfvMathFieldTest`（6）、`GgbjdkGeometryTest`（4）、`GGeometryPureJavaTest`（5）、`FxJpegEncoderTest`（6），全量 160 项测试通过；标准 smoke 新增 `GFV_SMOKE_MATHFIELD ok=true` 并输出 `GFV_SMOKE_OK`。
- 生产源码检查：`geo-*/src/main/java` 与 `gfv-desktop/src/main/java` 无 `import java.awt.*`/`javax.swing.*`/`javax.imageio.*`（`geo-ggbjdk` 仅包名含 `java.awt.geom` 片段）；`fxgeometric-legacy` 旧应用模块计划在大块 4 退役。

## 暂缓项清单（高成本/低收益，后续按需推进）

- 3D 高级对象（隐式曲线/曲面、角度对象、三角网格曲面样式）与 3D 线宽/线型/虚线：受 ZONEM `RenderItem`/`RenderMeshData` 渲染契约限制，需扩展渲染管线。
- 3D 平面视图当前使用平面局部正交坐标回退, 朝向未跟随 3D 相机旋转; 平面视图的 XML 读取自动恢复未接通 (仅支持当前会话创建与写出).
- Options > Advanced 的桌面专属虚拟键盘尺寸/透明度与 Tooltip 语言/超时未纳入; 语言分组菜单按需求暂不实现.
- 默认窗口尺寸为 1260x920, 屏幕较小时按可用工作区收缩; 旧偏好尺寸读取上限为 1260x920 (防止历史最大化窗口尺寸导致启动过大).
- 极端视角文件兼容: 若视角中 EV1 隐藏且仅 EV2 可见, 仍按 web Classic 3D 兼容规则映射到 EV1, 不额外打开 EV2.

## M9 状态

- Tools 菜单：新增 `GfvToolCreationDialog`（复用公共 `ToolCreationDialogModel`，输入/输出对象列表编辑、名称/命令/帮助/图标与 Macro 创建覆盖确认）、`GfvToolManagerDialog`（`ToolManagerDialogModel` 列出/多选删除 Macro 并刷新工具栏）、`GfvToolbarConfigDialog` 与 `GfvToolbarConfigModel`（工具栏定义校验/规范化/默认重置/应用）；Tools 菜单三项已启用并接入 `GfvGuiManager`。
- 3D 风格栏与设置：新增 `GfvEuclidian3DStyleBar`（xOy 平面/裁剪盒/坐标轴/网格开关、视角方向预设菜单、旋转动画开关、正交/透视切换），`Gfv3DViewport` 支持相机姿态角度轻量设置而不重建场景，`GfvEuclidian3DView` 接入风格栏与旋转动画生命周期；`GfvPropertiesFactory` 新增裁剪盒显示/启用属性（`GfvShowClippingProperty`/`GfvUseClippingProperty`）。
- 3D COLLADA 导出：新增 `GfvColladaExporter`（纯 Java 输出 COLLADA 1.5 `.dae`，支持三角网格/线段/点、法线、材质与透明度、坐标还原与缩放、XML 转义），File > Export 启用 `Download.ColladaDae` 并接入 `.dae` 保存流程。
- 2D 样式栏高级选项：`GfvEuclidianStyleBar` 新增点捕捉模式菜单（自动/吸附网格/固定网格/关闭）、角度间隔菜单、GeoText 水平对齐菜单与表格文字格式控件（左右中、括号样式、竖线/横线），同步选区可见性与 `setLabels()`；未引入 Swing/AWT。
- 测试与冒烟：新增 `GfvToolDialogTest`/`GfvToolbarConfigModelTest`（10）、`Gfv3DStyleSettingsTest`（8）、`GfvColladaExporterTest`（5）、`GfvStyleBarAdvancedTest`（5）；全量测试 188 项通过；标准 smoke 新增 `GFV_SMOKE_TOOLS_DIALOGS ok=true`、`GFV_SMOKE_STYLEBAR ok=true`、`GFV_SMOKE_COLLADA ok=true` 并输出 `GFV_SMOKE_OK`。
- 简化项：样式栏文本垂直对齐与文字背景色菜单未加入；3D 风格栏未覆盖 desktop 的全部旋转/裁剪按钮细节；第二 2D 视图/3D 平面视图/LaTeX 公式矢量轮廓已在后续功能收口中补齐（见顶部状态注记），3D 高级对象与线宽线型继续暂缓。

## M10 状态（代码治理与最终验收）

- 拆分 `GfvGuiManager`：提取 `GfvFileWorkflow`、`GfvViewCoordinator`、`GfvExportActions`、`GfvDialogActions`、`GfvImageActions`、`GfvUiRefreshCoordinator`，`GfvGuiManager` 保留全部公开/覆写方法签名并委派，行数由 1957 降至约 994；新增 `GfvGuiManagerSplitTest`。
- 拆分 `GfvSmokeRunner`：提取 `GfvSmokeContext` 与 `GfvSmokeUiChecks`、`GfvSmokeViewChecks`、`GfvSmokeExportChecks`、`GfvSmoke3DChecks`、`GfvSmokeI18nChecks`；`GFV_SMOKE_*` 输出与截图/导出路径保持一致。
- 退役 `fxgeometric-legacy` 过渡模块（删除 222 个已跟踪文件并移除根 POM 模块项），更新 README 为历史参考并修正发布工作流产物路径；清理源码 TODO/占位注释与 10 处仅注释空 catch；确认所有模块 POM 含 `<description>`；新增 `GfvPerformanceRegressionTest`（5 项：SVG/PDF/COLLADA/概率 XML/工具栏配置重复执行稳定性）。
- 最终验证：`mvn -o clean test` 全量 **163 项测试通过**（geo-renderer-javafx 16、geo-ggbjdk 4、geo-common-jre 1、geo-canvas-javafx 18、gfv-desktop 124）；标准 `javafx:run` smoke 与 fat JAR smoke 均输出 `GFV_SMOKE_OK` 且所有标志为 `true`；`bin/GeoFunVis-1.0-SNAPSHOT.jar` 已重建；生产模块无 `java.awt`/`javax.swing`/`javax.imageio` 导入（仅 `geo-ggbjdk` 上游移植的 `sun/awt/geom` 调试 `System.out` 属上游固有代码）。
