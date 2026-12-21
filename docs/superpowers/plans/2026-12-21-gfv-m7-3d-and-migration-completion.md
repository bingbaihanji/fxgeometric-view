# GFV M7 3D 功能补全与迁移收尾实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [x]`) syntax for tracking.

**Goal:** 在 M6 基础上继续推进 GeoFunVis 与 GeoGebra Classic 桌面版的 parity，补齐 3D 设置/工具/场景/导出能力，同时收敛剩余 AWT 兜底与代码层面的占位和重复，形成可持续迭代的 M7-M10 路线。

**Architecture:** 继续复用 `geo-common` 内核与 `PropertyView` 属性框架，新增的 3D 能力集中在 `gfv-desktop` 的 `euclidian3d`/`export`/`gui.property` 包；3D 视口仍由 ZONEM OpenGL 渲染，工具交互使用“地面点击 + GPU 拾取”的轻量构造控制器；迁移类任务按 `docs/gfv/swing-a2d-fallback.md` 的 FB 编号逐项退出。

**Tech Stack:** Java 17、JavaFX 17.0.6、GeoGebra `geo-common` 内核、ZONEM OpenGL（LWJGL）、JUnit 5、Maven 离线构建。

---

## 路线图（M7-M10）

| 批次 | 主题 | 主要交付 |
|---|---|---|
| M7-A（本次） | 3D 设置/工具/场景/STL 导出 + 菜单清理 | 3D 设置页签扩展、3D 构造工具（点/线段/直线/平面/球）、双曲线/抛物线绘制、STL 导出、Window > NewWindow |
| M7-B | 导出与扩展视图深化 | 矢量 SVG/PDF 导出、PSTricks/PGF 导出、概率计算器统计页与表格、数据分析回归/检验、表格与 CAS 联动 |
| M8 | AWT 兜底收敛 | FB-01 `geo-renderer-javafx`、FB-07 纯 Java 几何、FB-03 JPEG 清理、FB-06 退役、FB-08 JavaFX MathField |
| M9 | 剩余桌面能力 | 工具管理菜单、第二 2D/平面视图、3D 完整风格栏与设置、3D 其他格式导出 |
| M10 | 代码逻辑与性能 | 拆分 `GfvGuiManager`/`GfvSmokeRunner`、清除占位注释、补充回归测试与性能验证 |

验收总原则：每个批次完成后 `mvn -o clean test` 全绿、标准 smoke 与 fat JAR smoke 均输出 `GFV_SMOKE_OK`，并同步更新 `docs/gfv/swing-a2d-fallback.md` 与 `docs/gfv/architecture.md`。

---

## Task 1: 扩展 3D 设置页签并让颜色/投影设置生效

**Files:**
- Create: `gfv-desktop/src/main/java/com/bingbaihanji/gfv/gui/property/GfvProjectionProperty.java`
- Modify: `gfv-desktop/src/main/java/com/bingbaihanji/gfv/gui/property/GfvPropertiesFactory.java`
- Modify: `gfv-desktop/src/main/java/com/bingbaihanji/gfv/euclidian3d/Gfv3DSceneBuilder.java`
- Test: `gfv-desktop/src/main/java/com/bingbaihanji/gfv/smoke/GfvSmokeRunner.java`（扩展 `settings3dOk`）

- [x] **Step 1: 新增投影属性**

```java
package com.bingbaihanji.gfv.gui.property;

import static java.util.Map.entry;

import java.util.List;

import com.bingbaihanji.geo.common.euclidian3D.EuclidianView3DInterface;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.geo.common.main.settings.EuclidianSettings3D;
import com.bingbaihanji.geo.common.properties.impl.AbstractNamedEnumeratedProperty;

/**
 * GFV 3D 投影属性: 正交/透视两种 GFV 支持的投影模式.
 */
public final class GfvProjectionProperty extends AbstractNamedEnumeratedProperty<Integer> {

    private final EuclidianSettings3D settings;

    public GfvProjectionProperty(Localization localization, EuclidianSettings3D settings) {
        super(localization, "Projection");
        this.settings = settings;
        setNamedValues(List.of(
                entry(EuclidianView3DInterface.PROJECTION_ORTHOGRAPHIC,
                        "stylebar.ParallelProjection"),
                entry(EuclidianView3DInterface.PROJECTION_PERSPECTIVE,
                        "stylebar.PerspectiveProjection")));
    }

    @Override
    public Integer getValue() {
        // GFV 暂不支持眼镜/斜投影, 非透视值统一回显为正交
        return settings.getProjection() == EuclidianView3DInterface.PROJECTION_PERSPECTIVE
                ? EuclidianView3DInterface.PROJECTION_PERSPECTIVE
                : EuclidianView3DInterface.PROJECTION_ORTHOGRAPHIC;
    }

    @Override
    protected void doSetValue(Integer value) {
        settings.setProjection(value);
    }
}
```

- [x] **Step 2: 在 `GfvPropertiesFactory.createGraphics3DProperties` 中注册扩展属性**

```java
        return new PropertiesArray(
                GRAPHICS_3D_TAB,
                localization,
                register(propertiesRegistry,
                        new GridVisibilityProperty(localization, settings),
                        new AxesVisibilityProperty(localization, settings),
                        new PlaneVisibilityProperty(localization, settings),
                        new BackgroundColorProperty(localization, settings),
                        new GridColorProperty(localization, settings),
                        new AxesColorProperty(localization, settings),
                        new AxesColoredProperty(localization, settings),
                        new ClippingBoxSizeProperty(localization, settings),
                        new GfvProjectionProperty(localization, settings)));
```

- [x] **Step 3: 3D 场景坐标轴颜色遵循设置**

在 `Gfv3DSceneBuilder.buildDecorations` 中读取 `settings.getAxesColor()` 与 `((EuclidianSettings3D) settings).getHasColoredAxes()`：彩色坐标轴开启时保持 x 红/y 绿/z 蓝，否则三轴统一使用 `AxesColor`；同时把该颜色用于轴标签与刻度文字。

- [x] **Step 4: 扩展 smoke 回归**

在 `GfvSmokeRunner` 的 3D 设置页签检查中额外验证：
- 设置对话框 3D 页签存在且关闭后无异常；
- 通过 `s3d.setProjection(EuclidianView3DInterface.PROJECTION_PERSPECTIVE)` 切换投影后 `exportView.isOrthographic()` 为 `false`，恢复后为 `true`；
- 通过 `s3d.setBackground(...)` 切换背景色后不抛异常并恢复；
- 切换 `s3d.setHasColoredAxes(false/true)` 触发 `rebuildNow()` 后快照对象数保持不变。

运行：`mvn -o clean test` 与标准 smoke，期望 `settings3d=true` 且 `GFV_SMOKE_OK`。

- [x] **Step 5: 提交**

```bash
git add gfv-desktop/src/main/java/com/bingbaihanji/gfv/gui/property/ gfv-desktop/src/main/java/com/bingbaihanji/gfv/euclidian3d/
git commit -m "扩展 3D 设置页签并支持投影与颜色设置"
```

---

## Task 2: 3D 交互工具（点/线段/直线/平面/球）

**Files:**
- Create: `gfv-desktop/src/main/java/com/bingbaihanji/gfv/euclidian3d/Gfv3DToolController.java`
- Modify: `gfv-desktop/src/main/java/com/bingbaihanji/gfv/euclidian3d/Gfv3DViewport.java`
- Modify: `gfv-desktop/src/main/java/com/bingbaihanji/gfv/euclidian3d/GfvEuclidian3DView.java`
- Modify: `gfv-desktop/src/main/resources/gfv/i18n/gfv.properties`、`gfv_zh_CN.properties`、`gfv_en_US.properties`
- Test: `gfv-desktop/src/test/java/com/bingbaihanji/gfv/euclidian3d/Gfv3DToolControllerTest.java`
- Test: `gfv-desktop/src/main/java/com/bingbaihanji/gfv/smoke/GfvSmokeRunner.java`（3D 工具 smoke）

- [x] **Step 1: 编写工具控制器单元测试（先失败）**

测试用例覆盖：
- `POINT`：点击一次 ground 坐标调用一次 `createPoint`；
- `SEGMENT`/`LINE`：两次点击生成 `Segment(P1,P2)`/`Line(P1,P2)`；
- `PLANE`：三次点击生成 `Plane(P1,P2,P3)`；
- `SPHERE`：两次点击生成 `Sphere(P1,P2)`；
- 已有点标签优先复用（`existingPointLabel != null` 不创建点）；
- 切换工具与完成构造后待选点清空；创建点失败时不派发非法命令。

- [x] **Step 2: 实现 `Gfv3DToolController`**

```java
package com.bingbaihanji.gfv.euclidian3d;

import java.util.ArrayList;
import java.util.List;

/**
 * 3D 交互构造工具控制器: 管理点/线段/直线/平面/球的点击序列与命令派发.
 */
final class Gfv3DToolController {

    /** 3D 工具类型. */
    enum Tool {
        NONE(0), POINT(1), SEGMENT(2), LINE(2), PLANE(3), SPHERE(2);

        final int requiredPoints;

        Tool(int requiredPoints) {
            this.requiredPoints = requiredPoints;
        }
    }

    /** 工具执行上下文 (由视图提供内核调用). */
    interface Context {
        // 在 xOy 平面坐标处创建点并返回标签, 失败返回 null
        String createPoint(double x, double y);

        // 执行 3D 构造命令
        void executeCommand(String command);
    }

    private final Context context;
    private final List<String> points = new ArrayList<>();
    private Tool activeTool = Tool.NONE;

    Gfv3DToolController(Context context) {
        this.context = context;
    }

    void setTool(Tool tool) {
        activeTool = tool == null ? Tool.NONE : tool;
        points.clear();
    }

    Tool getActiveTool() {
        return activeTool;
    }

    boolean isActive() {
        return activeTool != Tool.NONE;
    }

    // 处理一次点击; existingPointLabel 非空表示拾取到已有点
    boolean handleClick(double gx, double gy, String existingPointLabel) {
        if (!isActive()) {
            return false;
        }
        String label;
        if (existingPointLabel != null && !existingPointLabel.isEmpty()) {
            label = existingPointLabel;
        } else {
            if (activeTool == Tool.POINT) {
                return context.createPoint(gx, gy) != null;
            }
            label = context.createPoint(gx, gy);
            if (label == null) {
                points.clear();
                return true;
            }
        }
        if (activeTool == Tool.POINT) {
            return true;
        }
        // 避免重复使用同一点导致构造失败
        if (points.contains(label)) {
            return true;
        }
        points.add(label);
        if (points.size() >= activeTool.requiredPoints) {
            String command = buildCommand();
            points.clear();
            if (command != null) {
                context.executeCommand(command);
            }
        }
        return true;
    }

    // 按当前工具与已选点生成命令
    private String buildCommand() {
        switch (activeTool) {
            case SEGMENT:
                return "Segment(" + points.get(0) + "," + points.get(1) + ")";
            case LINE:
                return "Line(" + points.get(0) + "," + points.get(1) + ")";
            case PLANE:
                return "Plane(" + points.get(0) + "," + points.get(1) + "," + points.get(2) + ")";
            case SPHERE:
                return "Sphere(" + points.get(0) + "," + points.get(1) + ")";
            default:
                return null;
        }
    }
}
```

- [x] **Step 3: 视口工具点击路由改造**

在 `Gfv3DViewport` 中：
- 用 `toolActive`（替换/兼容 `pointToolActive`）表示任意 3D 构造工具激活；
- 工具激活时鼠标主键点击不直接创建点：先计算地面交点（可为 null），再通过现有 GPU 拾取请求触发 `onPickResult`；把地面坐标暂存于 `pendingGroundClick`；
- 暴露 `consumePendingGroundClick()` 与 `setToolActive(boolean)`；无地面交点时仅在拾取到已有点时有效。

在 `GfvEuclidian3DView` 中：
- 新增 `Gfv3DToolController` 字段与 `createPointOnGround`/`executeCommand` 适配；
- `handlePickResult` 先判断工具激活 + 存在待处理点击：取 `snapshot.geoForPickId(pickId)`，若是 `GeoPointND` 则传其标签，否则传 null 给 `controller.handleClick(gx, gy, label)`，然后返回；
- 工具条使用 `ToggleGroup` 放置“选择/点/线段/直线/平面/球”按钮，切换时调用 `controller.setTool(...)` 与 `viewport.setToolActive(...)`；右键菜单/复位不影响工具状态。

- [x] **Step 4: i18n 文案**

在三个 i18n 文件新增：`view3d.tool.select`、`view3d.tool.point`、`view3d.tool.segment`、`view3d.tool.line`、`view3d.tool.plane`、`view3d.tool.sphere` 及对应 `.tip`；`setLabels()` 刷新按钮与提示。

- [x] **Step 5: 测试、smoke 与提交**

运行 `mvn -o clean test`（新增 `Gfv3DToolControllerTest` 全绿）；smoke 中通过工具栏选择线段工具并模拟两次点击，验证 `Segment` 对象创建（或复用控制器公开方法完成构造后对象数增加）；`GFV_SMOKE_OK`。

```bash
git commit -m "实现 3D 交互构造工具并接入工具条与拾取"
```

---

## Task 3: 3D 圆锥曲线补全双曲线/抛物线绘制

**Files:**
- Modify: `gfv-desktop/src/main/java/com/bingbaihanji/gfv/euclidian3d/Gfv3DSceneBuilder.java`
- Test: `gfv-desktop/src/test/java/com/bingbaihanji/gfv/euclidian3d/Gfv3DSceneBuilderTest.java`（或补充到既有 3D 测试）

- [x] **Step 1: 补充双曲线/抛物线采样**

保留现有圆/椭圆采样；当 `conic.isHyperbola()` 时按 `halfAxes[0]=a`、`halfAxes[1]=b` 与特征向量，在 `s ∈ [-sMax, sMax]` 采样 `(±a cosh(s), b sinh(s))` 两支（`sMax` 由视图 extent 限制，默认 `acosh(extent/a)+0.5`，上限 4）；当 `conic.isParabola()` 时按局部参数 `t` 采样 `(p t²/2, p t)`（`p` 从 `conic.getHalfAxes()[0]` 或内核抛物线参数获取，`t` 范围按 extent 截断）。使用 `CoordSys.getPoint` 映射到 3D 平面，非法点断开折线。

- [x] **Step 2: 验证**

`mvn -o clean test` 通过；smoke 的 3D 命令增加 `Hyperbola` 或读取含双曲线/抛物线的 3D 构造（若无简单命令可在单测中构造 `GeoConic3D` 或用现有命令生成），断言 `Gfv3DSceneSnapshot` 对应线批次顶点数大于 0。

```bash
git commit -m "补全 3D 双曲线与抛物线渲染"
```

---

## Task 4: 3D STL 导出

**Files:**
- Create: `gfv-desktop/src/main/java/com/bingbaihanji/gfv/export/GfvStlExporter.java`
- Modify: `gfv-desktop/src/main/java/com/bingbaihanji/gfv/gui/GfvMenuBar.java`
- Modify: `gfv-desktop/src/main/java/com/bingbaihanji/gfv/gui/GfvGuiManager.java`
- Modify: `gfv-desktop/src/main/resources/gfv/i18n/gfv*.properties`
- Create: `gfv-desktop/src/test/java/com/bingbaihanji/gfv/export/GfvStlExporterTest.java`
- Modify: `gfv-desktop/src/main/java/com/bingbaihanji/gfv/smoke/GfvSmokeRunner.java`

- [x] **Step 1: 编写 STL 导出器单元测试（先失败）**

构造包含一个三角形网格批次的 `Gfv3DSceneSnapshot`（只导出 `geo != null` 且 `PrimitiveTopology.TRIANGLES` 的批次，装饰对象 `geo == null` 跳过），断言输出文本包含 `solid geogebra`、`facet normal`、三组 `vertex`、`endsolid geogebra`；断言顶点坐标从渲染空间还原为 GeoGebra 坐标并乘以缩放系数；断言空场景仅输出头尾。

- [x] **Step 2: 实现 `GfvStlExporter`**

```java
/**
 * 将 3D 场景快照导出为 ASCII STL.
 */
public final class GfvStlExporter {

    private GfvStlExporter() {
    }

    // 导出快照中的三角网格到文件
    public static boolean export(Gfv3DSceneSnapshot snapshot, File file, double scale)
            throws IOException {
        if (snapshot == null || file == null) {
            return false;
        }
        String stl = toAscii(snapshot, scale);
        Files.writeString(file.toPath(), stl, StandardCharsets.UTF_8);
        return true;
    }

    // 生成 ASCII STL 文本
    public static String toAscii(Gfv3DSceneSnapshot snapshot, double scale) {
        StringBuilder sb = new StringBuilder();
        sb.append("solid geogebra\n");
        if (snapshot != null) {
            double s = scale <= 0 ? 1.0 : scale;
            for (Gfv3DSceneSnapshot.SceneObject object : snapshot.getObjects()) {
                if (object.getGeo() == null) {
                    continue;
                }
                for (Gfv3DSceneSnapshot.MeshBatch batch : object.getBatches()) {
                    if (batch.getTopology() != PrimitiveTopology.TRIANGLES) {
                        continue;
                    }
                    float[] vertices = batch.getVertices();
                    int stride = Gfv3DSceneSnapshot.VERTEX_FLOATS;
                    for (int i = 0; i + 3 * stride <= vertices.length; i += 3 * stride) {
                        appendTriangle(sb, vertices, i, stride, s);
                    }
                }
            }
        }
        sb.append("endsolid geogebra\n");
        return sb.toString();
    }
    // appendTriangle: 读取 3 个顶点的渲染坐标, 用 toGeoSpace 转回 GeoGebra 坐标并乘以 scale, 叉积求单位法向量, 按 STL facet 格式追加.
}
```

- [x] **Step 3: 接入菜单与导出流程**

`GfvMenuBar.buildFileMenu` 的 Export 子菜单新增启用项 `loc.getMenu("Download.3DPrint")`（或 gfv i18n `export.stl`），动作调用 `gui.show3DStlExport()`；`GfvGuiManager` 新增该方法：通过 `FileChooser` 选择 `.stl` 文件，取 `GfvEuclidian3DView` 当前快照（提供 `getCurrentSnapshot()`），调用 `GfvStlExporter.export(snapshot, file, 1.0)`，状态栏提示路径，失败弹错误提示。

- [x] **Step 4: smoke 与提交**

smoke 在 3D 场景存在对象后导出临时 STL 文件并校验内容；输出 `stl=true`，`GFV_SMOKE_OK`；`mvn -o clean test` 通过。

```bash
git commit -m "实现 3D 场景 STL 导出并接入文件菜单"
```

---

## Task 5: 菜单占位清理与文档同步

**Files:**
- Modify: `gfv-desktop/src/main/java/com/bingbaihanji/gfv/gui/GfvMenuBar.java`
- Modify: `docs/gfv/swing-a2d-fallback.md`
- Modify: `docs/gfv/architecture.md`

- [x] **Step 1: 启用 Window > NewWindow**

`buildWindowMenu` 使用 `item("NewWindow", null, null, gui::openNewWindow)`，同步更新 `Window` 菜单占位说明；检查 `syncViewChecks`/菜单语言切换正常。

- [x] **Step 2: 文档更新**

在 `swing-a2d-fallback.md` M6 后追加 M7 状态记录（3D 设置/工具/双曲线抛物线/STL 导出、Window 菜单），更新 `architecture.md` 的已知简化与冒烟覆盖。

- [x] **Step 3: 全量验证与提交**

```bash
mvn -o clean test
mvn -o install -DskipTests
mvn -o -q -pl gfv-desktop javafx:run -Djavafx.args="--smokeTest=E:/bingbaihanji/FXGeometricView/gfv-desktop/target/smoke/circles.ggb"
```

期望 53+ 测试通过，smoke 输出 `GFV_SMOKE_OK`；重新打包 `bin/GeoFunVis-1.0-SNAPSHOT.jar`（如 `mvn clean` 后需恢复 `circles.ggb` 样本）。

```bash
git commit -m "清理窗口菜单占位并同步 M7 文档"
```

---

## M7-B 第一批完成记录

- [x] PSTricks/PGF/TikZ 矢量导出：复用公共 `GeoGebraToPstricks`/`GeoGebraToPgf`，新增设置/图形工厂/导出服务/JavaFX 对话框，启用 `File > Export` 中 PSTricks 与 PGF 菜单。
- [x] 概率计算器增加可拖拽边界控制点与 `setBoundaryValue`。
- [x] 数据分析增加样本方差、极差、四分位距统计。
- [x] 表格增加剪贴板复制/粘贴/删除快捷键与多单元格制表符粘贴。
- [x] 冒烟回归新增 `GFV_SMOKE_TEX` 与 TeX 导出单元测试。

M7-B 后续待办：CAS 与 `GeoCasCell`/绘图联动、构图协议拖拽排序/断点/HTML 导出、虚拟键盘完整布局、动态练习网页导出 (概率表格、统计子页与导出到绘图区见第三批记录)。

## M7-B 第二批完成记录

- [x] 矢量 SVG 导出：新增 `GfvSvgGraphics2D` 与 `GfvVectorPath`，复用 `EuclidianView.exportPaint` 输出 `<path>`/`<text>` 矢量元素，图像与 LaTeX 标签以 base64 内嵌；`GfvExportService.exportSvg`/`toSvg` 替换原 PNG 位图包装。
- [x] 矢量 PDF 导出：新增 `GfvPdfGraphics2D`（iText 5 底层 `PdfContentByte`），输出矢量路径、Base-14 字体文字与 PNG 图像，支持裁剪、透明度、线型与变换；非 WinAnsi 文本在 JavaFX 线程上栅格化回退；`GfvExportService.exportPdf`/`toPdfBytes` 替换原位图包装。
- [x] 单元测试：`GfvSvgGraphics2DTest`（5 项）与 `GfvPdfGraphics2DTest`（4 项）。
- [x] 冒烟回归：`GFV_SMOKE_EXPORT` 增加 `svgVector`/`pdfVector` 校验；文档 `swing-a2d-fallback.md` FB-04 更新为已迁移并记录 M7-B 第二批状态。

下一批建议：M8（FB-01 retex JavaFX 工厂、FB-07 纯 Java 几何、FB-08 MathField）、CAS 与 `GeoCasCell`/绘图联动、构图协议拖拽排序/断点/HTML 导出。

## M7-B 第三批完成记录

- [x] 概率表格：离散分布右侧概率表格（k 与 P(X=k)/P(X≤k)），支持四项离散分布的行范围计算、区间高亮与选中行反向更新区间。
- [x] 统计子页：新增 `GfvStatisticsCalculator`/`GfvChiSquarePanel`/`GfvStatisticsHtmlRenderer`，TabPane 集成分布/统计页签，复用公共统计处理器支持全部检验、置信区间、卡方/拟合优度网格与 HTML 结果渲染。
- [x] 导出到绘图区：连续/离散分布导出（代数命令创建曲线/积分/柱状图/阶梯图与高亮区间图）并调整绘图区坐标范围。
- [x] 持久化：界面 XML 写出/读取 `<probabilityCalculator>` 与 `<statisticsCollection>`，加载后同步视图与统计状态并修正卡方数据维度。
- [x] 测试：`GfvStatisticsHtmlRendererTest` 与冒烟概率计算器表格/统计/导出回归校验。

M7-B 后续待办：CAS 与 `GeoCasCell`/绘图联动、构图协议拖拽排序/断点/HTML 导出、虚拟键盘完整布局、动态练习网页导出；随后进入 M8 AWT 兜底收敛。
