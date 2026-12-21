package com.bingbaihanji.gfv.euclidian3d;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import com.bingbaihanji.geo.common.awt.GColor;
import com.bingbaihanji.geo.common.awt.GFont;
import com.bingbaihanji.geo.common.geogebra3D.kernel3D.geos.GeoAxis3D;
import com.bingbaihanji.geo.common.geogebra3D.kernel3D.geos.GeoClippingCube3D;
import com.bingbaihanji.geo.common.geogebra3D.kernel3D.geos.GeoConic3D;
import com.bingbaihanji.geo.common.geogebra3D.kernel3D.geos.GeoCurveCartesian3D;
import com.bingbaihanji.geo.common.geogebra3D.kernel3D.geos.GeoCoordSys1D;
import com.bingbaihanji.geo.common.geogebra3D.kernel3D.geos.GeoCursor3D;
import com.bingbaihanji.geo.common.geogebra3D.kernel3D.geos.GeoElement3D;
import com.bingbaihanji.geo.common.geogebra3D.kernel3D.geos.GeoLine3D;
import com.bingbaihanji.geo.common.geogebra3D.kernel3D.geos.GeoPlane3D;
import com.bingbaihanji.geo.common.geogebra3D.kernel3D.geos.GeoPlane3DConstant;
import com.bingbaihanji.geo.common.geogebra3D.kernel3D.geos.GeoPoint3D;
import com.bingbaihanji.geo.common.geogebra3D.kernel3D.geos.GeoPolyLine3D;
import com.bingbaihanji.geo.common.geogebra3D.kernel3D.geos.GeoPolygon3D;
import com.bingbaihanji.geo.common.geogebra3D.kernel3D.geos.GeoPolyhedron;
import com.bingbaihanji.geo.common.geogebra3D.kernel3D.geos.GeoQuadric3D;
import com.bingbaihanji.geo.common.geogebra3D.kernel3D.geos.GeoQuadric3DLimited;
import com.bingbaihanji.geo.common.geogebra3D.kernel3D.geos.GeoRay3D;
import com.bingbaihanji.geo.common.geogebra3D.kernel3D.geos.GeoSegment3D;
import com.bingbaihanji.geo.common.geogebra3D.kernel3D.geos.GeoSpace;
import com.bingbaihanji.geo.common.geogebra3D.kernel3D.geos.GeoSurfaceCartesian3D;
import com.bingbaihanji.geo.common.geogebra3D.kernel3D.geos.GeoVector3D;
import com.bingbaihanji.geo.common.kernel.Kernel;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.GeoPoint;
import com.bingbaihanji.geo.common.kernel.geos.GeoPoly;
import com.bingbaihanji.geo.common.kernel.geos.GeoText;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoPointND;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoQuadricNDConstants;
import com.bingbaihanji.geo.common.kernel.matrix.CoordSys;
import com.bingbaihanji.geo.common.kernel.matrix.Coords;
import com.bingbaihanji.geo.common.main.App;
import com.bingbaihanji.geo.common.main.settings.EuclidianSettings;
import com.bingbaihanji.geo.common.main.settings.EuclidianSettings3D;
import com.bingbaihanji.geo.common.util.debug.Log;
import com.bingbaihanji.zonem.api.structure.PrimitiveTopology;

/**
 * 将 GeoGebra 3D 构造转换为 ZONEM 渲染快照.
 * <p>
 * 支持点, 线段/直线/射线/向量/折线, 多边形与多面体表面, 平面, 二次曲面(球/椭球/锥/柱),
 * 圆/椭圆, 以及坐标轴, xOy 网格与平面底板装饰.
 */
public final class Gfv3DSceneBuilder {

    /** 装饰元素键前缀. */
    private static final String DECORATION_KEY = "decoration:";

    /** 选中高亮颜色. */
    private static final int[] SELECTED_COLOR = {230, 60, 40};

    private Gfv3DSceneBuilder() {
    }

    /**
     * 根据当前构造生成 3D 场景快照.
     *
     * @param app 应用对象
     * @param selected 当前选中对象集合
     * @return 场景快照
     */
    public static Gfv3DSceneSnapshot build(App app, Set<GeoElement> selected) {
        return build(app, selected, 8.0f);
    }

    /**
     * 根据当前构造与视图范围生成 3D 场景快照.
     *
     * @param app 应用对象
     * @param selected 当前选中对象集合
     * @param extent 坐标轴/网格/平面半边长 (世界单位)
     * @return 场景快照
     */
    public static Gfv3DSceneSnapshot build(App app, Set<GeoElement> selected, float extent) {
        Gfv3DSceneSnapshot.Builder builder = new Gfv3DSceneSnapshot.Builder();
        Kernel kernel = app.getKernel();
        EuclidianSettings settings = app.getSettings().getEuclidian(-1);
        float safeExtent = Math.max(2.0f, Math.min(80.0f, extent));
        int baseFontSize = app.getFontSize();
        // 1) 绘制坐标轴/网格/底板装饰
        buildDecorations(builder, settings, safeExtent);
        // 2) 遍历构造中的对象
        for (GeoElement geo : kernel.getConstruction().getGeoSetConstructionOrder()) {
            if (shouldSkipGeo(geo)) {
                continue;
            }
            boolean isSelected = selected != null && selected.contains(geo);
            buildGeo(builder, geo, isSelected, safeExtent, baseFontSize);
        }
        return builder.build();
    }

    /**
     * 判断对象是否应跳过绘制.
     *
     * @param geo 对象
     * @return 是否跳过
     */
    private static boolean shouldSkipGeo(GeoElement geo) {
        if (geo == null || !geo.isDefined() || !geo.isEuclidianVisible()) {
            return true;
        }
        // 视图内部伪对象与装饰对象
        if (geo instanceof GeoAxis3D || geo instanceof GeoPlane3DConstant
                || geo instanceof GeoClippingCube3D || geo instanceof GeoSpace
                || geo instanceof GeoCursor3D || geo instanceof GeoQuadric3DLimited
                || geo instanceof GeoPolyhedron) {
            return true;
        }
        if (geo instanceof GeoElement3D && !geo.isVisibleInView3D()) {
            return true;
        }
        return false;
    }

    /**
     * 生成装饰对象(坐标轴, xOy 网格, xOy 平面底板).
     *
     * @param builder 快照构建器
     * @param settings 3D 视图设置
     * @param extent 坐标轴/平面半边长
     */
    private static void buildDecorations(Gfv3DSceneSnapshot.Builder builder,
            EuclidianSettings settings, float extent) {
        int gridR = 180;
        int gridG = 179;
        int gridB = 186;
        GColor gridColor = settings == null ? null : settings.getGridColor();
        if (gridColor != null) {
            gridR = gridColor.getRed();
            gridG = gridColor.getGreen();
            gridB = gridColor.getBlue();
        }
        boolean[] showAxes = settings == null
                ? new boolean[] {true, true, true}
                : settings.getShowAxes();
        boolean[] showAxisNumbers = settings == null
                ? new boolean[] {true, true, true}
                : settings.getShowAxisNumbers();
        boolean showGrid = settings == null || settings.getShowGrid();
        boolean showPlate = settings instanceof EuclidianSettings3D s3d && s3d.getShowPlate();
        float gridStep = chooseGridStep(settings, extent);
        float tickStep = chooseTickStep(settings, extent, gridStep);

        // 1) 坐标轴 (GeoGebra 颜色: x 红, y 绿, z 蓝; 关闭彩色坐标轴时使用统一坐标轴颜色)
        Gfv3DSceneSnapshot.FloatList axisLines = new Gfv3DSceneSnapshot.FloatList();
        int[][] axisColors = {{210, 45, 45}, {35, 150, 60}, {45, 75, 210}};
        boolean coloredAxes = !(settings instanceof EuclidianSettings3D s3d)
                || s3d.getHasColoredAxes();
        GColor axesColor = settings == null ? null : settings.getAxesColor();
        int[] uniformAxisColor = axesColor == null ? null
                : new int[] {axesColor.getRed(), axesColor.getGreen(), axesColor.getBlue()};
        String[] axisLabels = {"x", "y", "z"};
        String[] customLabels = settings == null ? null : settings.getAxesLabels();
        float[][] dirs = {{1, 0, 0}, {0, 1, 0}, {0, 0, 1}};
        for (int i = 0; i < 3; i++) {
            if (!showAxes[i]) {
                continue;
            }
            int[] col = !coloredAxes && uniformAxisColor != null
                    ? uniformAxisColor : axisColors[i];
            float[] p1 = Gfv3DSceneSnapshot.toRenderSpace(-extent * dirs[i][0],
                    -extent * dirs[i][1], -extent * dirs[i][2]);
            float[] p2 = Gfv3DSceneSnapshot.toRenderSpace(extent * dirs[i][0],
                    extent * dirs[i][1], extent * dirs[i][2]);
            addLineSegment(axisLines, p1, p2, col[0], col[1], col[2]);
            // 轴名称放在正半轴靠末端
            float labelDist = extent * 0.62f;
            float[] labelPos = Gfv3DSceneSnapshot.toRenderSpace(
                    labelDist * dirs[i][0], labelDist * dirs[i][1], labelDist * dirs[i][2]);
            String labelText = customLabels != null && customLabels[i] != null
                    && !customLabels[i].isEmpty() ? customLabels[i] : axisLabels[i];
            builder.addLabel(new Gfv3DSceneSnapshot.Label(labelText, labelPos[0], labelPos[1],
                    labelPos[2], col[0], col[1], col[2], false));
            // 坐标轴刻度数字
            if (showAxisNumbers.length > i && showAxisNumbers[i] && tickStep > 0) {
                int maxTick = (int) Math.floor(extent / tickStep);
                for (int k = -maxTick; k <= maxTick; k++) {
                    if (k == 0) {
                        continue;
                    }
                    float t = k * tickStep;
                    float[] tickPos = Gfv3DSceneSnapshot.toRenderSpace(
                            t * dirs[i][0], t * dirs[i][1], t * dirs[i][2]);
                    String num = formatTick(t);
                    builder.addLabel(new Gfv3DSceneSnapshot.Label(num, tickPos[0], tickPos[1],
                            tickPos[2], col[0], col[1], col[2], false, false, 0f, 0f, 11f,
                            false, false, false, false, true));
                }
            }
        }
        if (!axisLines.isEmpty()) {
            List<Gfv3DSceneSnapshot.MeshBatch> batches = new ArrayList<>();
            batches.add(new Gfv3DSceneSnapshot.MeshBatch(PrimitiveTopology.LINES,
                    axisLines.toArray(), 1.0f, true));
            builder.addObject(new Gfv3DSceneSnapshot.SceneObject(DECORATION_KEY + "axes", 0,
                    null, batches));
        }

        // 2) xOy 平面底板 (半透明灰色, 对齐 GeoGebra 3D 默认网格底板)
        if (showPlate) {
            float h = extent;
            float[] a = Gfv3DSceneSnapshot.toRenderSpace(-h, -h, 0);
            float[] b = Gfv3DSceneSnapshot.toRenderSpace(h, -h, 0);
            float[] c = Gfv3DSceneSnapshot.toRenderSpace(h, h, 0);
            float[] d = Gfv3DSceneSnapshot.toRenderSpace(-h, h, 0);
            Gfv3DSceneSnapshot.FloatList plateTris = new Gfv3DSceneSnapshot.FloatList();
            int[] plateColor = {135, 135, 140};
            addTriangle(plateTris, a, b, c, plateColor[0], plateColor[1], plateColor[2]);
            addTriangle(plateTris, a, c, d, plateColor[0], plateColor[1], plateColor[2]);
            List<Gfv3DSceneSnapshot.MeshBatch> batches = new ArrayList<>();
            batches.add(new Gfv3DSceneSnapshot.MeshBatch(PrimitiveTopology.TRIANGLES,
                    plateTris.toArray(), 0.60f, true));
            builder.addObject(new Gfv3DSceneSnapshot.SceneObject(DECORATION_KEY + "plate", 0,
                    null, batches));
        }

        // 3) xOy 网格
        if (showGrid) {
            int count = (int) Math.floor(extent / gridStep);
            Gfv3DSceneSnapshot.FloatList gridLines = new Gfv3DSceneSnapshot.FloatList();
            // 加深网格线颜色, 保证在灰色底板上清晰可见
            int[] lineColor = blendColor(gridR, gridG, gridB, 40, 40, 45, 0.35f);
            for (int i = -count; i <= count; i++) {
                float v = i * gridStep;
                float[] p1 = Gfv3DSceneSnapshot.toRenderSpace(-extent, v, 0);
                float[] p2 = Gfv3DSceneSnapshot.toRenderSpace(extent, v, 0);
                addLineSegment(gridLines, p1, p2, lineColor[0], lineColor[1], lineColor[2]);
                float[] q1 = Gfv3DSceneSnapshot.toRenderSpace(v, -extent, 0);
                float[] q2 = Gfv3DSceneSnapshot.toRenderSpace(v, extent, 0);
                addLineSegment(gridLines, q1, q2, lineColor[0], lineColor[1], lineColor[2]);
            }
            List<Gfv3DSceneSnapshot.MeshBatch> batches = new ArrayList<>();
            batches.add(new Gfv3DSceneSnapshot.MeshBatch(PrimitiveTopology.LINES,
                    gridLines.toArray(), 1.0f, true));
            builder.addObject(new Gfv3DSceneSnapshot.SceneObject(DECORATION_KEY + "grid", 0,
                    null, batches));
        }
    }

    /**
     * 计算网格步长.
     *
     * @param settings 视图设置
     * @param extent 场景半边长
     * @return 步长
     */
    private static float chooseGridStep(EuclidianSettings settings, float extent) {
        double[] distances = settings == null ? null : settings.getGridDistances();
        if (distances != null && distances.length > 0 && distances[0] > 1e-6) {
            return (float) distances[0];
        }
        double scale = settings == null ? 50.0 : Math.max(1.0, settings.getXscale());
        float step = niceStep(36.0 / scale);
        while (extent / step > 80) {
            step *= 2.0f;
        }
        while (extent / step < 4 && step > 1e-4f) {
            step /= 2.0f;
        }
        return step;
    }

    /**
     * 计算坐标轴刻度数字步长.
     *
     * @param settings 视图设置
     * @param extent 场景半边长
     * @param gridStep 网格步长
     * @return 刻度步长
     */
    private static float chooseTickStep(EuclidianSettings settings, float extent,
            float gridStep) {
        double scale = settings == null ? 50.0 : Math.max(1.0, settings.getXscale());
        float step = Math.max(gridStep, niceStep(40.0 / scale));
        while (extent / step > 24) {
            step *= 2.0f;
        }
        return step;
    }

    /**
     * 取接近 1/2/5×10^n 的整齐步长.
     *
     * @param raw 原始步长
     * @return 整齐步长
     */
    private static float niceStep(double raw) {
        if (!(raw > 0) || Double.isInfinite(raw)) {
            return 1.0f;
        }
        double exp = Math.floor(Math.log10(raw));
        double base = Math.pow(10.0, exp);
        double fraction = raw / base;
        if (fraction <= 1.0) {
            return (float) base;
        }
        if (fraction <= 2.0) {
            return (float) (2.0 * base);
        }
        if (fraction <= 5.0) {
            return (float) (5.0 * base);
        }
        return (float) (10.0 * base);
    }

    /**
     * 格式化刻度数字.
     *
     * @param value 数值
     * @return 文本
     */
    private static String formatTick(float value) {
        if (Math.abs(value - Math.round(value)) < 1e-4f) {
            return Integer.toString(Math.round(value));
        }
        return String.format(java.util.Locale.ROOT, "%.1f", value);
    }

    /**
     * 将对象几何加入快照.
     *
     * @param builder 快照构建器
     * @param geo 对象
     * @param selected 是否选中
     * @param extent 无限直线裁剪范围
     */
    private static void buildGeo(Gfv3DSceneSnapshot.Builder builder, GeoElement geo,
            boolean selected, float extent, int baseFontSize) {
        int[] color = selected ? SELECTED_COLOR : rgb(geo.getObjectColor());
        Gfv3DSceneSnapshot.FloatList points = new Gfv3DSceneSnapshot.FloatList();
        Gfv3DSceneSnapshot.FloatList lines = new Gfv3DSceneSnapshot.FloatList();
        Gfv3DSceneSnapshot.FloatList triangles = new Gfv3DSceneSnapshot.FloatList();
        float surfaceOpacity = 1.0f;
        List<Gfv3DSceneSnapshot.Label> labels = new ArrayList<>();

        if (geo instanceof GeoPoint3D || geo instanceof GeoPoint) {
            double[] p = point3(geo);
            float[] w = toRender(p);
            addPointVertex(points, w, color[0], color[1], color[2]);
            addGeoLabel(labels, geo, p, color, selected);
        } else if (geo instanceof GeoSegment3D seg) {
            double[] p1 = coords3(seg.getStartInhomCoords());
            double[] p2 = coords3(seg.getEndInhomCoords());
            float[] w1 = toRender(p1);
            float[] w2 = toRender(p2);
            addLineSegment(lines, w1, w2, color[0], color[1], color[2]);
            addGeoLabelAt(labels, geo, midpoint(p1, p2), color, selected);
        } else if (geo instanceof GeoVector3D vec) {
            double[] start = new double[] {0, 0, 0};
            GeoPointND sp = vec.getStartPoint();
            if (sp != null) {
                start = point3(sp);
            }
            double[] v = raw3(vec.getCoords());
            double[] end = {start[0] + v[0], start[1] + v[1], start[2] + v[2]};
            addLineSegment(lines, toRender(start), toRender(end), color[0], color[1], color[2]);
            addGeoLabelAt(labels, geo, midpoint(start, end), color, selected);
        } else if (geo instanceof GeoRay3D ray) {
            addRayOrLine(lines, ray, true, extent, color);
            addGeoLabelAt(labels, geo, geoLabelPos(geo, ray.getCoordSys().getOrigin()),
                    color, selected);
        } else if (geo instanceof GeoLine3D line && !(geo instanceof GeoAxis3D)) {
            addRayOrLine(lines, line, false, extent, color);
            addGeoLabelAt(labels, geo, geoLabelPos(geo, line.getCoordSys().getOrigin()),
                    color, selected);
        } else if (geo instanceof GeoCoordSys1D segLike) {
            addRayOrLine(lines, segLike, false, extent, color);
        } else if (geo instanceof GeoPolyLine3D polyLine) {
            GeoPointND[] pts = polyLine.getPointsND();
            if (pts != null) {
                for (int i = 0; i + 1 < pts.length; i++) {
                    double[] p1 = point3(pts[i]);
                    double[] p2 = point3(pts[i + 1]);
                    addLineSegment(lines, toRender(p1), toRender(p2), color[0], color[1],
                            color[2]);
                }
                if (pts.length > 0) {
                    addGeoLabelAt(labels, geo, point3(pts[0]), color, selected);
                }
            }
        } else if (geo instanceof GeoPoly poly) {
            GeoPointND[] pts = poly.getPoints();
            if (pts != null && pts.length >= 3) {
                double[][] p3 = new double[pts.length][];
                for (int i = 0; i < pts.length; i++) {
                    p3[i] = point3(pts[i]);
                }
                for (int i = 1; i + 1 < p3.length; i++) {
                    addTriangle(triangles, toRender(p3[0]), toRender(p3[i]),
                            toRender(p3[i + 1]), color[0], color[1], color[2]);
                }
                surfaceOpacity = (float) Math.max(0.05, Math.min(1.0, geo.getAlphaValue()));
                addGeoLabelAt(labels, geo, geoLabelPos(geo, null), color, selected);
            }
        } else if (geo instanceof GeoPlane3D plane) {
            addPlane(lines, triangles, plane, color, extent);
            surfaceOpacity = (float) Math.max(0.05, Math.min(1.0, plane.getAlphaValue()));
            addGeoLabelAt(labels, geo, geoLabelPos(geo, plane.getCoordSys().getOrigin()),
                    color, selected);
        } else if (geo instanceof GeoQuadric3D quadric) {
            addQuadric(lines, triangles, quadric, color, extent);
            surfaceOpacity = (float) Math.max(0.05, Math.min(1.0, geo.getAlphaValue()));
            addGeoLabelAt(labels, geo, quadricLabelPos(quadric), color, selected);
        } else if (geo instanceof GeoConic3D conic) {
            addConic(lines, conic, color, extent);
            addGeoLabelAt(labels, geo, geoLabelPos(geo, conic.getMidpoint3D()), color, selected);
        } else if (geo instanceof GeoSurfaceCartesian3D surface) {
            addSurface(triangles, surface, color);
            surfaceOpacity = clampOpacity(geo.getAlphaValue());
            // 曲面标签与 GeoGebra 3D 一致不显示
        } else if (geo instanceof GeoCurveCartesian3D curve3d) {
            addCurve3D(lines, curve3d, color);
            addGeoLabelAt(labels, geo, geoLabelPos(geo, null), color, selected);
        } else if (geo instanceof GeoText text) {
            addTextOverlay(labels, text, color, selected, baseFontSize);
        }
        // 其它未支持的 3D 类型静默跳过 (登记为 M5 简化)

        List<Gfv3DSceneSnapshot.MeshBatch> batches = new ArrayList<>();
        if (!points.isEmpty()) {
            batches.add(new Gfv3DSceneSnapshot.MeshBatch(PrimitiveTopology.POINTS,
                    points.toArray(), 1.0f, true));
        }
        if (!lines.isEmpty()) {
            batches.add(new Gfv3DSceneSnapshot.MeshBatch(PrimitiveTopology.LINES,
                    lines.toArray(), 1.0f, true));
        }
        if (!triangles.isEmpty()) {
            batches.add(new Gfv3DSceneSnapshot.MeshBatch(PrimitiveTopology.TRIANGLES,
                    triangles.toArray(), surfaceOpacity, true));
        }
        if (!batches.isEmpty()) {
            int pickId = builder.nextPickId();
            String key = "geo:" + geo.getLabelSimple() + "#" + pickId;
            builder.addObject(new Gfv3DSceneSnapshot.SceneObject(key, pickId, geo, batches));
        }
        for (Gfv3DSceneSnapshot.Label label : labels) {
            builder.addLabel(label);
        }
    }

    /**
     * 添加世界空间线段顶点.
     *
     * @param data 缓冲
     * @param p1 起点
     * @param p2 终点
     * @param r 红
     * @param g 绿
     * @param b 蓝
     */
    private static void addLineSegment(Gfv3DSceneSnapshot.FloatList data, float[] p1, float[] p2,
            int r, int g, int b) {
        Gfv3DSceneSnapshot.appendVertex(data, p1[0], p1[1], p1[2], 0, 1, 0, r, g, b);
        Gfv3DSceneSnapshot.appendVertex(data, p2[0], p2[1], p2[2], 0, 1, 0, r, g, b);
    }

    /**
     * 添加三角形顶点.
     *
     * @param data 缓冲
     * @param p1 顶点 1
     * @param p2 顶点 2
     * @param p3 顶点 3
     * @param r 红
     * @param g 绿
     * @param b 蓝
     */
    private static void addTriangle(Gfv3DSceneSnapshot.FloatList data, float[] p1, float[] p2,
            float[] p3, int r, int g, int b) {
        float nx = 0;
        float ny = 1;
        float nz = 0;
        // 计算面法线使法线字段非零且有效
        float ux = p2[0] - p1[0];
        float uy = p2[1] - p1[1];
        float uz = p2[2] - p1[2];
        float vx = p3[0] - p1[0];
        float vy = p3[1] - p1[1];
        float vz = p3[2] - p1[2];
        float cx = uy * vz - uz * vy;
        float cy = uz * vx - ux * vz;
        float cz = ux * vy - uy * vx;
        float len = (float) Math.sqrt(cx * cx + cy * cy + cz * cz);
        if (len > 1e-9f) {
            nx = cx / len;
            ny = cy / len;
            nz = cz / len;
        }
        Gfv3DSceneSnapshot.appendVertex(data, p1[0], p1[1], p1[2], nx, ny, nz, r, g, b);
        Gfv3DSceneSnapshot.appendVertex(data, p2[0], p2[1], p2[2], nx, ny, nz, r, g, b);
        Gfv3DSceneSnapshot.appendVertex(data, p3[0], p3[1], p3[2], nx, ny, nz, r, g, b);
    }

    /**
     * 添加点图元顶点.
     *
     * @param data 缓冲
     * @param p 渲染空间坐标
     * @param r 红
     * @param g 绿
     * @param b 蓝
     */
    private static void addPointVertex(Gfv3DSceneSnapshot.FloatList data, float[] p, int r, int g,
            int b) {
        Gfv3DSceneSnapshot.appendVertex(data, p[0], p[1], p[2], 0, 1, 0, r, g, b);
    }

    /**
     * 绘制直线或射线(裁剪到视图包围盒).
     *
     * @param data 线段缓冲
     * @param line 直线/射线
     * @param isRay 是否射线
     * @param extent 半边长
     * @param color 颜色
     */
    private static void addRayOrLine(Gfv3DSceneSnapshot.FloatList data, GeoCoordSys1D line,
            boolean isRay, float extent, int[] color) {
        CoordSys cs = line.getCoordSys();
        if (cs == null || !cs.isDefined()) {
            return;
        }
        double[] o = coords3(cs.getOrigin());
        double[] v = raw3(line.getDirectionInD3());
        double len = Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
        if (len < 1e-12) {
            return;
        }
        v[0] /= len;
        v[1] /= len;
        v[2] /= len;
        // 射线参数 t >= 0, 直线参数 t 任意
        double tMin = isRay ? 0.0 : -Double.MAX_VALUE;
        double tMax = Double.MAX_VALUE;
        for (int axis = 0; axis < 3; axis++) {
            if (Math.abs(v[axis]) < 1e-12) {
                if (o[axis] < -extent - 1e-6 || o[axis] > extent + 1e-6) {
                    return;
                }
                continue;
            }
            double t1 = (-extent - o[axis]) / v[axis];
            double t2 = (extent - o[axis]) / v[axis];
            double lo = Math.min(t1, t2);
            double hi = Math.max(t1, t2);
            tMin = Math.max(tMin, lo);
            tMax = Math.min(tMax, hi);
        }
        if (!(tMin <= tMax)) {
            return;
        }
        if (Math.abs(tMin) > extent * 4) {
            tMin = -extent * 2;
        }
        if (Math.abs(tMax) > extent * 4) {
            tMax = extent * 2;
        }
        double[] p1 = {o[0] + v[0] * tMin, o[1] + v[1] * tMin, o[2] + v[2] * tMin};
        double[] p2 = {o[0] + v[0] * tMax, o[1] + v[1] * tMax, o[2] + v[2] * tMax};
        addLineSegment(data, toRender(p1), toRender(p2), color[0], color[1], color[2]);
    }

    /**
     * 绘制平面: 半透明四边形与边框/网格.
     *
     * @param lines 线缓冲
     * @param triangles 三角形缓冲
     * @param plane 平面
     * @param color 颜色
     * @param extent 覆盖半径
     */
    private static void addPlane(Gfv3DSceneSnapshot.FloatList lines,
            Gfv3DSceneSnapshot.FloatList triangles, GeoPlane3D plane, int[] color, float extent) {
        CoordSys cs = plane.getCoordSys();
        if (cs == null || !cs.isDefined()) {
            return;
        }
        Coords originC = cs.getOrigin();
        if (originC == null) {
            return;
        }
        double[] o = coords3(originC);
        double[] vx = raw3(cs.getVx());
        double[] vy = raw3(cs.getVy());
        normalize(vx);
        normalize(vy);
        double r = Math.min(extent, 8.0);
        double[][] corners = new double[4][];
        corners[0] = add(o, vx, -r, vy, -r);
        corners[1] = add(o, vx, r, vy, -r);
        corners[2] = add(o, vx, r, vy, r);
        corners[3] = add(o, vx, -r, vy, r);
        float[] c0 = toRender(corners[0]);
        float[] c1 = toRender(corners[1]);
        float[] c2 = toRender(corners[2]);
        float[] c3 = toRender(corners[3]);
        addTriangle(triangles, c0, c1, c2, color[0], color[1], color[2]);
        addTriangle(triangles, c0, c2, c3, color[0], color[1], color[2]);
        addLineSegment(lines, c0, c1, color[0], color[1], color[2]);
        addLineSegment(lines, c1, c2, color[0], color[1], color[2]);
        addLineSegment(lines, c2, c3, color[0], color[1], color[2]);
        addLineSegment(lines, c3, c0, color[0], color[1], color[2]);
        // 子网格线
        double step = Math.max(1.0, r / 4.0);
        for (double t = -r + step; t < r - 1e-6; t += step) {
            double[] l1 = add(o, vx, t, vy, -r);
            double[] l2 = add(o, vx, t, vy, r);
            double[] m1 = add(o, vx, -r, vy, t);
            double[] m2 = add(o, vx, r, vy, t);
            addLineSegment(lines, toRender(l1), toRender(l2), color[0], color[1], color[2]);
            addLineSegment(lines, toRender(m1), toRender(m2), color[0], color[1], color[2]);
        }
    }

    /**
     * 绘制二次曲面(球/椭球/锥/柱/抛物面等)参数网格.
     *
     * @param lines 线缓冲
     * @param triangles 三角形缓冲
     * @param quadric 二次曲面
     * @param color 颜色
     * @param extent 无限参数截断范围
     */
    private static void addQuadric(Gfv3DSceneSnapshot.FloatList lines,
            Gfv3DSceneSnapshot.FloatList triangles, GeoQuadric3D quadric, int[] color,
            float extent) {
        int type = quadric.getType();
        if (type == GeoQuadricNDConstants.QUADRIC_NOT_CLASSIFIED) {
            quadric.ensureClassified();
            type = quadric.getType();
        }
        // 跳过不适合作表面网格的类型 (平面/直线/单点)
        if (type == GeoQuadricNDConstants.QUADRIC_PLANE
                || type == GeoQuadricNDConstants.QUADRIC_LINE
                || type == GeoQuadricNDConstants.QUADRIC_SINGLE_POINT) {
            return;
        }
        double uMin = quadric.getMinParameter(0);
        double uMax = quadric.getMaxParameter(0);
        double vMin = quadric.getMinParameter(1);
        double vMax = quadric.getMaxParameter(1);
        boolean closedU = true;
        if (!Double.isFinite(uMin) || !Double.isFinite(uMax)) {
            uMin = 0;
            uMax = 2 * Math.PI;
        }
        double vLimit = Math.max(4.0, extent * 0.6);
        if (!Double.isFinite(vMin)) {
            vMin = type == GeoQuadricNDConstants.QUADRIC_PARABOLOID
                    || type == GeoQuadricNDConstants.QUADRIC_PARABOLIC_CYLINDER ? 0 : -vLimit;
        }
        if (!Double.isFinite(vMax)) {
            vMax = vLimit;
        }
        if (vMax - vMin > vLimit * 2) {
            vMax = vMin + vLimit * 2;
        }
        int uSteps = closedU ? 28 : 24;
        int vSteps = (type == GeoQuadricNDConstants.QUADRIC_SPHERE
                || type == GeoQuadricNDConstants.QUADRIC_ELLIPSOID) ? 14 : 12;
        double[][] grid = new double[(uSteps + 1) * (vSteps + 1)][];
        Coords tmp = new Coords(4);
        for (int iu = 0; iu <= uSteps; iu++) {
            double u = uMin + (uMax - uMin) * iu / uSteps;
            for (int iv = 0; iv <= vSteps; iv++) {
                double v = vMin + (vMax - vMin) * iv / vSteps;
                quadric.evaluatePoint(u, v, tmp);
                grid[iu * (vSteps + 1) + iv] = coords3(tmp);
            }
        }
        for (int iu = 0; iu < uSteps; iu++) {
            for (int iv = 0; iv < vSteps; iv++) {
                double[] p00 = grid[iu * (vSteps + 1) + iv];
                double[] p10 = grid[(iu + 1) * (vSteps + 1) + iv];
                double[] p01 = grid[iu * (vSteps + 1) + iv + 1];
                double[] p11 = grid[(iu + 1) * (vSteps + 1) + iv + 1];
                if (p00 == null || p10 == null || p01 == null || p11 == null
                        || !finite(p00) || !finite(p10) || !finite(p01) || !finite(p11)) {
                    continue;
                }
                // 极点处退化三角形跳过
                if (distance(p00, p01) > 1e-9 || distance(p00, p10) > 1e-9) {
                    addTriangle(triangles, toRender(p00), toRender(p10), toRender(p11),
                            color[0], color[1], color[2]);
                }
                if (distance(p00, p10) > 1e-9 || distance(p10, p11) > 1e-9) {
                    addTriangle(triangles, toRender(p00), toRender(p11), toRender(p01),
                            color[0], color[1], color[2]);
                }
            }
        }
    }

    /**
     * 绘制 3D 圆锥曲线(圆/椭圆/双曲线/抛物线)折线.
     *
     * @param lines 线缓冲
     * @param conic 圆锥曲线
     * @param color 颜色
     * @param extent 场景范围, 用于裁剪无界曲线参数
     */
    private static void addConic(Gfv3DSceneSnapshot.FloatList lines, GeoConic3D conic,
            int[] color, float extent) {
        Coords mid = conic.getMidpoint2D();
        double[] half = conic.getHalfAxes();
        if (mid == null || half == null || half.length < 2) {
            return;
        }
        CoordSys cs = conic.getCoordSys();
        if (cs == null || !cs.isDefined()) {
            return;
        }
        double e0x = conic.eigenvec[0].getX();
        double e0y = conic.eigenvec[0].getY();
        double e1x = conic.eigenvec[1].getX();
        double e1y = conic.eigenvec[1].getY();
        if (conic.isCircle() || conic.isEllipse()) {
            addConicEllipse(lines, cs, mid, half, e0x, e0y, e1x, e1y, color);
        } else if (conic.isHyperbola()) {
            addConicHyperbola(lines, cs, mid, half, e0x, e0y, e1x, e1y, color, extent);
        } else if (conic.isParabola()) {
            addConicParabola(lines, conic.p, cs, mid, e0x, e0y, e1x, e1y, color, extent);
        }
    }

    /**
     * 采样圆/椭圆闭合曲线.
     */
    private static void addConicEllipse(Gfv3DSceneSnapshot.FloatList lines,
            CoordSys cs, Coords mid, double[] half, double e0x, double e0y, double e1x,
            double e1y, int[] color) {
        double a = half[0];
        double b = half[1];
        if (!Double.isFinite(a) || !Double.isFinite(b)) {
            return;
        }
        int steps = 64;
        Coords tmp = new Coords(4);
        float[] prev = null;
        for (int i = 0; i <= steps; i++) {
            double t = 2 * Math.PI * i / steps;
            double lx = mid.getX() + a * Math.cos(t) * e0x + b * Math.sin(t) * e1x;
            double ly = mid.getY() + a * Math.cos(t) * e0y + b * Math.sin(t) * e1y;
            prev = appendConicPoint(lines, cs, tmp, lx, ly, color, prev);
        }
    }

    /**
     * 采样双曲线左右两支: 局部坐标 (±a cosh(s), b sinh(s)).
     */
    private static void addConicHyperbola(Gfv3DSceneSnapshot.FloatList lines,
            CoordSys cs, Coords mid, double[] half, double e0x, double e0y, double e1x,
            double e1y, int[] color, float extent) {
        double a = half[0];
        double b = half[1];
        if (!Double.isFinite(a) || !Double.isFinite(b) || a <= 0 || b <= 0) {
            return;
        }
        double limit = Math.max(2.0, extent);
        double sMaxX = acosh(limit / a);
        double sMaxY = asinh(limit / b);
        double sMax = Math.min(sMaxX, sMaxY);
        if (!Double.isFinite(sMax) || sMax < 0.05) {
            sMax = 2.0;
        }
        sMax = Math.min(sMax, 4.0);
        int steps = 96;
        Coords tmp = new Coords(4);
        for (int branch = -1; branch <= 1; branch += 2) {
            float[] prev = null;
            for (int i = 0; i <= steps; i++) {
                double s = -sMax + 2.0 * sMax * i / steps;
                double x = branch * a * Math.cosh(s);
                double y = b * Math.sinh(s);
                double lx = mid.getX() + x * e0x + y * e1x;
                double ly = mid.getY() + x * e0y + y * e1y;
                prev = appendConicPoint(lines, cs, tmp, lx, ly, color, prev);
            }
        }
    }

    /**
     * 采样抛物线: 局部坐标 (p t^2 / 2, p t).
     */
    private static void addConicParabola(Gfv3DSceneSnapshot.FloatList lines,
            double parabolaP, CoordSys cs, Coords mid, double e0x, double e0y, double e1x,
            double e1y, int[] color, float extent) {
        double p = Math.abs(parabolaP);
        if (!Double.isFinite(p) || p < 1e-9) {
            return;
        }
        double limit = Math.max(2.0, extent);
        double tMax = Math.sqrt(2.0 * limit / p);
        if (!Double.isFinite(tMax) || tMax <= 0) {
            tMax = 2.0;
        }
        tMax = Math.min(tMax, 8.0);
        int steps = 96;
        Coords tmp = new Coords(4);
        float[] prev = null;
        for (int i = 0; i <= steps; i++) {
            double t = -tMax + 2.0 * tMax * i / steps;
            double x = p * t * t / 2.0;
            double y = p * t;
            double lx = mid.getX() + x * e0x + y * e1x;
            double ly = mid.getY() + x * e0y + y * e1y;
            prev = appendConicPoint(lines, cs, tmp, lx, ly, color, prev);
        }
    }

    /**
     * 将平面局部坐标映射到 3D 并追加一段折线, 返回当前渲染坐标.
     */
    private static float[] appendConicPoint(Gfv3DSceneSnapshot.FloatList lines, CoordSys cs,
            Coords tmp, double lx, double ly, int[] color, float[] prev) {
        cs.getPoint(lx, ly, tmp);
        double[] p = coords3(tmp);
        if (!finite(p)) {
            return null;
        }
        float[] w = toRender(p);
        if (prev != null) {
            addLineSegment(lines, prev, w, color[0], color[1], color[2]);
        }
        return w;
    }

    /**
     * 反双曲正弦.
     */
    private static double asinh(double x) {
        return Math.log(x + Math.sqrt(x * x + 1.0));
    }

    /**
     * 反双曲余弦, 参数小于 1 时按 1 处理.
     */
    private static double acosh(double x) {
        double v = Math.max(1.0, x);
        return Math.log(v + Math.sqrt(v * v - 1.0));
    }

    /**
     * 限制表面透明度到合理范围.
     *
     * @param alpha GeoElement 透明度
     * @return 0.05..1
     */
    private static float clampOpacity(double alpha) {
        if (alpha <= 0.0) {
            return 1.0f;
        }
        return (float) Math.max(0.05, Math.min(1.0, alpha));
    }

    /**
     * 绘制参数曲面 (GeoSurfaceCartesian3D) 三角网格.
     *
     * @param triangles 三角形缓冲
     * @param surface 参数曲面
     * @param color 颜色
     */
    private static void addSurface(Gfv3DSceneSnapshot.FloatList triangles,
            GeoSurfaceCartesian3D surface, int[] color) {
        double uMin = surface.getMinParameter(0);
        double uMax = surface.getMaxParameter(0);
        double vMin = surface.getMinParameter(1);
        double vMax = surface.getMaxParameter(1);
        if (!Double.isFinite(uMin) || !Double.isFinite(uMax)
                || !Double.isFinite(vMin) || !Double.isFinite(vMax)
                || uMax <= uMin || vMax <= vMin) {
            return;
        }
        // 限制采样密度, 避免极端参数范围导致卡顿
        int uSteps = 36;
        int vSteps = 44;
        double uSpan = uMax - uMin;
        double vSpan = vMax - vMin;
        if (uSpan > 100 * Math.PI) {
            uSteps = 64;
        }
        Coords tmp = new Coords(4);
        double[][] grid = new double[(uSteps + 1) * (vSteps + 1)][];
        for (int iu = 0; iu <= uSteps; iu++) {
            double u = uMin + uSpan * iu / uSteps;
            for (int iv = 0; iv <= vSteps; iv++) {
                double v = vMin + vSpan * iv / vSteps;
                try {
                    surface.evaluatePoint(u, v, tmp);
                } catch (RuntimeException e) {
                    grid[iu * (vSteps + 1) + iv] = null;
                    continue;
                }
                double[] p = coords3(tmp);
                grid[iu * (vSteps + 1) + iv] = finite(p) ? p : null;
            }
        }
        for (int iu = 0; iu < uSteps; iu++) {
            for (int iv = 0; iv < vSteps; iv++) {
                double[] p00 = grid[iu * (vSteps + 1) + iv];
                double[] p10 = grid[(iu + 1) * (vSteps + 1) + iv];
                double[] p01 = grid[iu * (vSteps + 1) + iv + 1];
                double[] p11 = grid[(iu + 1) * (vSteps + 1) + iv + 1];
                if (p00 == null || p10 == null || p01 == null || p11 == null) {
                    continue;
                }
                addTriangleChecked(triangles, p00, p10, p11, color);
                addTriangleChecked(triangles, p00, p11, p01, color);
            }
        }
    }

    /**
     * 添加非退化三角形 (GeoGebra 坐标).
     *
     * @param triangles 缓冲
     * @param a 点 A
     * @param b 点 B
     * @param c 点 C
     * @param color 颜色
     */
    private static void addTriangleChecked(Gfv3DSceneSnapshot.FloatList triangles, double[] a,
            double[] b, double[] c, int[] color) {
        double ab2 = distanceSquared(a, b);
        double bc2 = distanceSquared(b, c);
        double ca2 = distanceSquared(c, a);
        if (ab2 < 1e-18 || bc2 < 1e-18 || ca2 < 1e-18) {
            return;
        }
        addTriangle(triangles, toRender(a), toRender(b), toRender(c), color[0], color[1],
                color[2]);
    }

    /**
     * 计算两点距离平方.
     *
     * @param a 点 A
     * @param b 点 B
     * @return 距离平方
     */
    private static double distanceSquared(double[] a, double[] b) {
        double dx = a[0] - b[0];
        double dy = a[1] - b[1];
        double dz = a[2] - b[2];
        return dx * dx + dy * dy + dz * dz;
    }

    /**
     * 绘制 3D 参数曲线 (GeoCurveCartesian3D).
     *
     * @param lines 线缓冲
     * @param curve 曲线
     * @param color 颜色
     */
    private static void addCurve3D(Gfv3DSceneSnapshot.FloatList lines,
            GeoCurveCartesian3D curve, int[] color) {
        double tMin = curve.getMinParameter();
        double tMax = curve.getMaxParameter();
        if (!Double.isFinite(tMin) || !Double.isFinite(tMax) || tMax <= tMin) {
            return;
        }
        int steps = 100;
        float[] prev = null;
        for (int i = 0; i <= steps; i++) {
            double t = tMin + (tMax - tMin) * i / steps;
            double[] p;
            try {
                p = coords3(curve.evaluateCurve3D(t));
            } catch (RuntimeException e) {
                prev = null;
                continue;
            }
            if (!finite(p)) {
                prev = null;
                continue;
            }
            float[] w = toRender(p);
            if (prev != null) {
                addLineSegment(lines, prev, w, color[0], color[1], color[2]);
            }
            prev = w;
        }
    }

    /**
     * 添加 3D 视图中的文本对象 (GeoText) 覆盖层标签.
     *
     * @param labels 标签列表
     * @param text 文本对象
     * @param color 颜色
     * @param selected 是否选中
     * @param baseFontSize 应用基础字号
     */
    private static void addTextOverlay(List<Gfv3DSceneSnapshot.Label> labels, GeoText text,
            int[] color, boolean selected, int baseFontSize) {
        if (!text.isVisibleInView3D()) {
            return;
        }
        String content = text.getTextStringSafe();
        if (content == null || content.isEmpty()) {
            return;
        }
        int style = text.getFontStyle();
        boolean bold = (style & GFont.BOLD) != 0;
        boolean italic = (style & GFont.ITALIC) != 0;
        boolean serif = text.isSerifFont();
        boolean latex = text.isLaTeX();
        float fontSize = (float) Math.max(8.0, text.getFontSize(baseFontSize));
        if (text.isAbsoluteScreenLocActive()) {
            labels.add(new Gfv3DSceneSnapshot.Label(content, 0f, 0f, 0f, color[0], color[1],
                    color[2], selected, true, text.getAbsoluteScreenLocX(),
                    text.getAbsoluteScreenLocY(), fontSize, bold, italic, serif, latex, false));
            return;
        }
        if (text.getStartPoint() != null) {
            double[] p = point3(text.getStartPoint());
            if (finite(p)) {
                float[] w = toRender(p);
                labels.add(new Gfv3DSceneSnapshot.Label(content, w[0], w[1], w[2], color[0],
                        color[1], color[2], selected, false, 0f, 0f, fontSize, bold, italic,
                        serif, latex, false));
            }
        }
    }

    /**
     * 添加对象标签 (使用标签位置).
     *
     * @param labels 标签列表
     * @param geo 对象
     * @param pos GeoGebra 坐标
     * @param color 颜色
     * @param selected 是否选中
     */
    private static void addGeoLabelAt(List<Gfv3DSceneSnapshot.Label> labels, GeoElement geo,
            double[] pos, int[] color, boolean selected) {
        // 辅助对象 (多面体棱/面/顶点等) 不绘制标签, 避免标签重叠
        if (!geo.isLabelVisible() || geo.isAuxiliaryObject() || pos == null) {
            return;
        }
        String text = geo.getLabelSimple();
        if (text == null || text.isEmpty()) {
            return;
        }
        float[] w = toRender(pos);
        labels.add(new Gfv3DSceneSnapshot.Label(text, w[0], w[1], w[2], color[0], color[1],
                color[2], selected));
    }

    /**
     * 添加对象标签 (优先使用对象自带标签位置).
     *
     * @param labels 标签列表
     * @param geo 对象
     * @param fallback 回退坐标
     * @param color 颜色
     * @param selected 是否选中
     */
    private static void addGeoLabel(List<Gfv3DSceneSnapshot.Label> labels, GeoElement geo,
            double[] fallback, int[] color, boolean selected) {
        if (!geo.isLabelVisible()) {
            return;
        }
        double[] pos = fallback;
        if (geo instanceof GeoElement3D e3) {
            Coords lp = e3.getLabelPosition();
            if (lp != null) {
                double[] p = coords3(lp);
                if (finite(p)) {
                    pos = p;
                }
            }
        }
        addGeoLabelAt(labels, geo, pos, color, selected);
    }

    /**
     * 获取对象标签位置 (无则回退).
     *
     * @param geo 对象
     * @param fallback 回退坐标
     * @return GeoGebra 坐标
     */
    private static double[] geoLabelPos(GeoElement geo, Coords fallback) {
        if (geo instanceof GeoElement3D e3) {
            Coords lp = e3.getLabelPosition();
            if (lp != null) {
                double[] p = coords3(lp);
                if (finite(p)) {
                    return p;
                }
            }
        }
        if (fallback != null) {
            double[] p = coords3(fallback);
            if (finite(p)) {
                return p;
            }
        }
        return null;
    }

    /**
     * 获取二次曲面的标签位置 (球心/原点).
     *
     * @param quadric 二次曲面
     * @return 坐标
     */
    private static double[] quadricLabelPos(GeoQuadric3D quadric) {
        try {
            Coords mid = quadric.getMidpoint3D();
            if (mid != null) {
                double[] p = coords3(mid);
                if (finite(p)) {
                    return p;
                }
            }
        } catch (RuntimeException e) {
            // 部分类型没有中点, 使用原点
            Log.debug(e);
        }
        return new double[] {0, 0, 0};
    }

    /**
     * 获取点对象的 3D 坐标.
     *
     * @param p GeoPointND 或 GeoElement
     * @return GeoGebra 坐标
     */
    private static double[] point3(Object p) {
        if (p instanceof GeoPoint3D) {
            return coords3(((GeoPoint3D) p).getInhomCoordsInD3());
        }
        if (p instanceof GeoPoint gp) {
            return new double[] {gp.inhomX, gp.inhomY, 0};
        }
        if (p instanceof GeoPointND gp) {
            return coords3(gp.getInhomCoordsInD3());
        }
        if (p instanceof Coords c) {
            return coords3(c);
        }
        return new double[] {0, 0, 0};
    }

    /**
     * 将 Coords 转换为非齐次 3D 坐标.
     *
     * @param c 坐标
     * @return {x, y, z}
     */
    private static double[] coords3(Coords c) {
        if (c == null) {
            return new double[] {Double.NaN, Double.NaN, Double.NaN};
        }
        double x = c.getX();
        double y = c.getY();
        double z = c.getZ();
        try {
            double w = c.getW();
            if (Double.isFinite(w) && Math.abs(w) > 1e-15 && Math.abs(w - 1.0) > 1e-12) {
                return new double[] {x / w, y / w, z / w};
            }
        } catch (RuntimeException e) {
            // 维度不足 4 的坐标直接使用 x/y/z
            Log.debug(e);
        }
        return new double[] {x, y, z};
    }

    /**
     * 读取向量或点的原始前三个分量 (不除以 w).
     *
     * @param c 坐标
     * @return {x, y, z}
     */
    private static double[] raw3(Coords c) {
        return new double[] {c.getX(), c.getY(), c.getZ()};
    }

    /**
     * 对象颜色转 RGB 数组.
     *
     * @param color GColor
     * @return {r, g, b}
     */
    private static int[] rgb(GColor color) {
        if (color == null) {
            return new int[] {60, 60, 60};
        }
        return new int[] {color.getRed(), color.getGreen(), color.getBlue()};
    }

    /**
     * 判断坐标是否有限.
     *
     * @param p 坐标
     * @return 是否有限
     */
    private static boolean finite(double[] p) {
        return p != null && Double.isFinite(p[0]) && Double.isFinite(p[1])
                && Double.isFinite(p[2]);
    }

    /**
     * GeoGebra 坐标转渲染空间坐标.
     *
     * @param p GeoGebra 坐标
     * @return 渲染空间坐标
     */
    private static float[] toRender(double[] p) {
        return Gfv3DSceneSnapshot.toRenderSpace(p[0], p[1], p[2]);
    }

    /**
     * 计算两点中点.
     *
     * @param a 点 A
     * @param b 点 B
     * @return 中点
     */
    private static double[] midpoint(double[] a, double[] b) {
        return new double[] {(a[0] + b[0]) / 2, (a[1] + b[1]) / 2, (a[2] + b[2]) / 2};
    }

    /**
     * 计算两点距离.
     *
     * @param a 点 A
     * @param b 点 B
     * @return 距离
     */
    private static double distance(double[] a, double[] b) {
        double dx = a[0] - b[0];
        double dy = a[1] - b[1];
        double dz = a[2] - b[2];
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    /**
     * 归一化向量.
     *
     * @param v 向量
     */
    private static void normalize(double[] v) {
        double len = Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
        if (len > 1e-12) {
            v[0] /= len;
            v[1] /= len;
            v[2] /= len;
        }
    }

    /**
     * 计算 o + vx*ax + vy*ay.
     *
     * @param o 原点
     * @param vx 基向量 x
     * @param ax x 系数
     * @param vy 基向量 y
     * @param ay y 系数
     * @return 结果点
     */
    private static double[] add(double[] o, double[] vx, double ax, double[] vy, double ay) {
        return new double[] {
            o[0] + vx[0] * ax + vy[0] * ay,
            o[1] + vx[1] * ax + vy[1] * ay,
            o[2] + vx[2] * ax + vy[2] * ay
        };
    }

    /**
     * 混色.
     *
     * @param r1 颜色 1 红
     * @param g1 颜色 1 绿
     * @param b1 颜色 1 蓝
     * @param r2 颜色 2 红
     * @param g2 颜色 2 绿
     * @param b2 颜色 2 蓝
     * @param t 颜色 2 权重 0..1
     * @return 混合颜色
     */
    private static int[] blendColor(int r1, int g1, int b1, int r2, int g2, int b2, float t) {
        return new int[] {
            Math.round(r1 + (r2 - r1) * t),
            Math.round(g1 + (g2 - g1) * t),
            Math.round(b1 + (b2 - b1) * t)
        };
    }
}
