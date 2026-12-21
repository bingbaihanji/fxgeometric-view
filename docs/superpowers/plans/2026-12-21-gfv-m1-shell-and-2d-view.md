# GFV M1 主壳与 2D 绘图区实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 让 GFV 以 JavaFX 应用形态跑起来：主窗口可打开/保存 `.ggb`，2D 绘图区由 JavaFX Canvas 渲染 GeoGebra 构造，支持平移、缩放、选择与基础工具绘制。

**Architecture:**
- `geogebra-canvas-javafx`：实现 `com.bingbaihanji.geo.common.awt` 的 G* 接口与 `AwtFactory`。几何/变换/路径/描边为 JavaFX/纯 Java 实现；绘制统一走 JavaFX `GraphicsContext`；文字度量与 LaTeX 走 AWT 离屏兜底（FB-01/FB-02），图片编解码兜底（FB-03）。
- `gfv-desktop`：`GeoFunVisApplication`（JavaFX 入口）→ `GfvApp extends AppCommon`（覆写视图/控制器/XML/DrawEquation/ImageManager 钩子）→ `EuclidianViewFx`（含 `Canvas`）→ `EuclidianControllerFx`（JavaFX 事件转 `AbstractEvent`）。
- 序列化：复制 `GFileHandler` 逻辑，`GfvXmlio extends MyXMLioJre`。

**Tech Stack:** Java 17、JavaFX 17.0.6、Maven、JUnit 5。

**参考：** `docs/superpowers/specs/2026-12-21-gfv-requirements-and-architecture-design.md`、`docs/gfv/swing-a2d-fallback.md`、GeoGebra 源 `D:/javaProject/github/ggb/geogebra/source`。

---

## Task 1: `geogebra-canvas-javafx` 值类型与工厂

**Files:**
- Create: `geogebra-canvas-javafx/src/main/java/com/bingbaihanji/geo/javafx/awt/FxAwtFactory.java`
- Create: `.../GAffineTransformFx.java` `GRectangleFx.java` `GRectangle2DFx.java` `GLine2DFx.java` `GEllipse2DFx.java` `GArc2DFx.java` `GQuadCurve2DFx.java` `GRoundRectangle2DFx.java` `GGeneralPathFx.java` `GPathIteratorFx.java` `GAreaFx.java` `GBasicStrokeFx.java` `GAlphaCompositeFx.java` `GGradientPaintFx.java` `GTexturePaintFx.java` `GDimensionFx.java` `GFontFx.java` `GFontRenderContextFx.java` `GTextLayoutFx.java` `GBufferedImageFx.java` `MyImageFx.java` `GGraphics2DFx.java` `AbstractRectangularShapeFx.java`
- Test: `geogebra-canvas-javafx/src/test/java/com/bingbaihanji/geo/javafx/awt/FxAwtFactoryTest.java`（变换、路径、矩形、描边等纯逻辑）

要点：
- `GGeneralPathFx` 内部保存路径段列表（moveTo/lineTo/quadTo/curveTo/closePath），`GPathIteratorTx` 遍历并支持 `GAffineTransform` 变换；`contains/intersects/getBounds2D` 使用 `java.awt.geom.Path2D.Double` 做纯几何计算（登记 FB-07）。
- `GAreaFx` 内部用 `java.awt.geom.Area` 实现 `add/subtract/intersect/exclusiveOr`（FB-07）。
- `GBasicStrokeFx` 保存线宽/cap/join/miter/dash，`createStrokedShape` 用 `java.awt.BasicStroke` 生成轮廓（FB-07）。
- `GFontFx` 保存家族名/样式/字号并映射为 JavaFX `Font`；`GTextLayoutFx` 用 `java.awt.FontMetrics`/`TextLayout` 度量（FB-02），`draw` 委托 `GGraphics2D.drawString`。
- `GBufferedImageFx` 基于 JavaFX `Canvas`（`createGraphics()` 返回其 `GGraphics2DFx`）；`MyImageFx` 包装 JavaFX `Image`（含 SVG 文本字段占位）。
- `GGraphics2DFx`：包装 JavaFX `GraphicsContext`，维护自身 `Affine` 变换栈与裁剪栈；每个绘制操作 `gc.save(); gc.setTransform(transform); ...; gc.restore();`；`GShape` 通过 `GPathIterator` 重放为 `gc.beginPath()/moveTo/lineTo/quadraticCurveTo/bezierCurveTo/closePath` 后 `fill/stroke`；文字使用 `gc.fillText`（`VPos.BASELINE`、`TextAlignment.LEFT`）；图片 `gc.drawImage`；支持 `setPaint(GColor/GGradientPaint)`、`setStroke`、`setComposite`（全局 alpha）、`setClip/resetClip`、`saveTransform/restoreTransform`、`startGeneralPath/addStraightLineToGeneralPath/endAndDrawGeneralPath`。

验证：`mvn -o -pl geogebra-canvas-javafx -am test` 通过。

## Task 2: `gfv-desktop` 应用壳与 2D 绘图区

**Files:**
- Create: `gfv-desktop/src/main/java/com/bingbaihanji/gfv/GeoFunVisApplication.java`
- Create: `.../gfv/GfvApp.java`（extends `com.bingbaihanji.geo.common.jre.headless.AppCommon`）
- Create: `.../gfv/GfvFrame.java`（Stage/Scene：MenuBar + 简易工具栏 + Canvas）
- Create: `.../gfv/euclidian/EuclidianViewFx.java`（extends `EuclidianView`）
- Create: `.../gfv/euclidian/EuclidianControllerFx.java`（extends `EuclidianController`）
- Create: `.../gfv/euclidian/MouseEventFx.java`（extends `AbstractEvent`）
- Create: `.../gfv/io/GfvXmlio.java`（extends `MyXMLioJre`）
- Create: `.../gfv/io/GFileHandler.java`（移植自 GeoGebra desktop/headless/GFileHandler）
- Create: `.../gfv/euclidian/DrawEquationFx.java`（extends `DrawEquation`，AWT 离屏 retex 渲染 → JavaFX Image，FB-01）
- Create: `.../gfv/util/ImageManagerFx.java`（extends `ImageManager`）
- Modify: `gfv-desktop/pom.xml`（增加 `geogebra-renderer-desktop`、`javafx-swing`、junit 测试依赖）

要点：
- `GfvApp` 覆写：`newEuclidianController`、`newEuclidianView`、`getDrawEquation`、`createXMLio`、`getImageManager`、`invokeLater`；提供 `loadFile(File)`/`saveFile(File)`（走 `GFileHandler` / `GfvXmlio.writeGeoGebraFile`）。
- `EuclidianViewFx`：持有 JavaFX `Canvas`；实现 `EuclidianView` 全部抽象方法：`repaint()` 合并重绘（`Platform.runLater`），绘制时调用 `super.paint(new GGraphics2DFx(canvas.getGraphicsContext2D()))`；`paintBackground` 执行 `clearBackground(g2); drawBackground(g2);`；宽高取自 Canvas；Canvas 尺寸监听调用 `updateSize()`；注册鼠标/滚轮/退出/进入事件委托 `EuclidianControllerFx`。
- `EuclidianControllerFx`：包装 JavaFX `MouseEvent` → `MouseEventFx`，调用 `wrapMousePressed/Dragged/Released/Moved/Entered/Exited/WheelMoved`。
- `GfvFrame`：菜单 文件→打开 `.ggb`/保存 `.ggb`/退出；简易工具栏按钮（移动、点、直线、线段、圆、多边形）调用 `app.setMode(EuclidianConstants.MODE_*)`；打开文件后刷新标题并重绘。
- `GfvXmlio`：`loadBitmap` 用 JavaFX `Image` 加载并 `MyImageFx`；`loadSVG` 存文本；`getExportImage` 返回 null（缩略图可选）；`writeImage` 用 `SwingFXUtils` + `ImageIO` 输出 PNG（FB-03）。
- `GeoFunVisApplication` 支持 `--smokeTest=<file.ggb>`：启动窗口、加载文件、将构造 XML 写回并退出（用于无人工干预的冒烟验证）。

验证：`mvn -o clean test` 通过；用 `mvn -o -pl gfv-desktop javafx:run -Djavafx.args="--smokeTest=..."`（或等价 `java` 启动）验证启动、加载、保存、退出。

## Task 3: 文档与兜底清单同步

- 更新 `docs/gfv/swing-a2d-fallback.md`：新增 FB-07（`java.awt.geom` 纯几何运算）并更新 FB-01/02/03 状态。
- 记录 M1 完成情况与已知缺口（样式栏/工具栏图标/属性对话框等归 M2/M3）。
