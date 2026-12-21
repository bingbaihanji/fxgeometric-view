package com.bingbaihanji.gfv.export;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.bingbaihanji.geo.common.awt.GColor;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.gfv.euclidian3d.Gfv3DSceneSnapshot;
import com.bingbaihanji.zonem.api.structure.PrimitiveTopology;

/**
 * 将 3D 场景快照导出为 COLLADA 1.5 文档.
 * <p>
 * 仅导出带 GeoElement 的几何对象, 跳过坐标轴/网格/平面底板等装饰对象;
 * 顶点坐标通过 {@link Gfv3DSceneSnapshot#toGeoSpace(float, float, float)} 还原为
 * GeoGebra 坐标并乘以缩放倍率, 法向量单位化.
 */
public final class GfvColladaExporter {

    // 装饰对象键前缀
    private static final String DECORATION_KEY_PREFIX = "decoration:";

    // COLLADA 命名空间
    private static final String COLLADA_NS = "http://www.collada.org/2005/11/COLLADASchema";

    // COLLADA 版本
    private static final String COLLADA_VERSION = "1.5";

    // 默认法向量 (输入法向量退化时的单位回退值)
    private static final double[] DEFAULT_NORMAL = {0.0, 0.0, 1.0};

    // 工具类禁止实例化
    private GfvColladaExporter() {
    }

    /**
     * 导出快照到 COLLADA (.dae) 文件.
     *
     * @param snapshot 3D 场景快照
     * @param file 目标文件
     * @param scale 坐标缩放倍率
     * @return 是否成功, snapshot 或 file 为 null 时返回 false
     * @throws IOException 写文件失败
     */
    public static boolean export(Gfv3DSceneSnapshot snapshot, File file, double scale)
            throws IOException {
        if (snapshot == null || file == null) {
            return false;
        }
        String collada = toCollada(snapshot, scale);
        Files.writeString(file.toPath(), collada, StandardCharsets.UTF_8);
        return true;
    }

    /**
     * 生成 COLLADA 1.5 文本.
     *
     * @param snapshot 3D 场景快照, 为 null 时输出空文档
     * @param scale 坐标缩放倍率, 非正数或非有限值时按 1.0 处理
     * @return COLLADA 文本
     */
    public static String toCollada(Gfv3DSceneSnapshot snapshot, double scale) {
        double normalizedScale = Double.isFinite(scale) && scale > 0 ? scale : 1.0;
        List<ExportObject> objects = collectObjects(snapshot, normalizedScale);

        StringBuilder sb = new StringBuilder(4096);
        sb.append("<?xml version=\"1.0\" encoding=\"utf-8\"?>\n");
        sb.append("<COLLADA xmlns=\"").append(COLLADA_NS).append("\" version=\"")
                .append(COLLADA_VERSION).append("\">\n");
        appendAsset(sb);
        appendEffects(sb, objects);
        appendMaterials(sb, objects);
        appendGeometries(sb, objects);
        appendVisualScenes(sb, objects);
        sb.append("  <scene>\n");
        sb.append("    <instance_visual_scene url=\"#").append(visualSceneId())
                .append("\"/>\n");
        sb.append("  </scene>\n");
        sb.append("</COLLADA>");
        return sb.toString();
    }

    /**
     * 收集可导出的对象及其有效几何批次.
     *
     * @param snapshot 3D 场景快照
     * @param scale 缩放倍率
     * @return 可导出对象列表
     */
    private static List<ExportObject> collectObjects(Gfv3DSceneSnapshot snapshot,
            double scale) {
        List<ExportObject> result = new ArrayList<>();
        if (snapshot == null || snapshot.getObjects() == null) {
            return result;
        }
        for (Gfv3DSceneSnapshot.SceneObject object : snapshot.getObjects()) {
            if (object == null) {
                continue;
            }
            // 跳过装饰对象与缺少 GeoElement 的非几何对象
            if (object.getKey() != null
                    && object.getKey().startsWith(DECORATION_KEY_PREFIX)) {
                continue;
            }
            GeoElement geo = object.getGeo();
            if (geo == null) {
                continue;
            }
            List<ExportBatch> batches = collectBatches(object, geo);
            if (batches.isEmpty()) {
                continue;
            }
            int[] color = pickColor(batches, geo);
            double opacity = pickOpacity(batches);
            int index = result.size() + 1;
            String key = object.getKey();
            String label = safeLabel(geo);
            result.add(new ExportObject(index, key, label, color, opacity, batches, scale));
        }
        return result;
    }

    /**
     * 收集对象中可生成图元的有效网格批次.
     *
     * @param object 场景对象
     * @param geo 对应 GeoElement
     * @return 有效批次列表
     */
    private static List<ExportBatch> collectBatches(
            Gfv3DSceneSnapshot.SceneObject object, GeoElement geo) {
        List<ExportBatch> batches = new ArrayList<>();
        List<Gfv3DSceneSnapshot.MeshBatch> sourceBatches = object.getBatches();
        if (sourceBatches == null) {
            return batches;
        }
        for (Gfv3DSceneSnapshot.MeshBatch batch : sourceBatches) {
            if (batch == null || batch.getTopology() == null) {
                continue;
            }
            float[] vertices = batch.getVertices();
            if (vertices == null) {
                continue;
            }
            int available = vertices.length / Gfv3DSceneSnapshot.VERTEX_FLOATS;
            if (available <= 0) {
                continue;
            }
            PrimitiveTopology topology = batch.getTopology();
            int vertexCount;
            int primitiveCount;
            switch (topology) {
                case TRIANGLES:
                    primitiveCount = available / 3;
                    vertexCount = primitiveCount * 3;
                    break;
                case LINES:
                    primitiveCount = available / 2;
                    vertexCount = primitiveCount * 2;
                    break;
                case POINTS:
                    primitiveCount = available;
                    vertexCount = available;
                    break;
                default:
                    // 未知拓扑直接跳过
                    continue;
            }
            if (primitiveCount <= 0 || vertexCount <= 0) {
                continue;
            }
            double opacity = resolveOpacity(batch, geo);
            batches.add(new ExportBatch(topology, vertices, vertexCount, primitiveCount,
                    opacity));
        }
        return batches;
    }

    /**
     * 解析批次透明度, 非有限值时回退到 GeoElement 透明度或 1.0.
     *
     * @param batch 网格批次
     * @param geo 对应 GeoElement
     * @return 0..1 的透明度
     */
    private static double resolveOpacity(Gfv3DSceneSnapshot.MeshBatch batch,
            GeoElement geo) {
        float batchOpacity = batch.getOpacity();
        if (Float.isFinite(batchOpacity)) {
            return clamp01(batchOpacity);
        }
        double geoAlpha = geo.getAlphaValue();
        if (Double.isFinite(geoAlpha)) {
            return clamp01(geoAlpha);
        }
        return 1.0;
    }

    /**
     * 从首个有效批次顶点颜色提取对象漫反射颜色, 失败时回退到对象颜色.
     *
     * @param batches 有效批次列表
     * @param geo 对应 GeoElement
     * @return sRGB 分量 {r, g, b}, 范围 0..255
     */
    private static int[] pickColor(List<ExportBatch> batches, GeoElement geo) {
        for (ExportBatch batch : batches) {
            int[] vertexColor = extractVertexColor(batch.vertices);
            if (vertexColor != null) {
                return vertexColor;
            }
        }
        GColor objectColor = geo.getObjectColor();
        if (objectColor != null) {
            return new int[] {objectColor.getRed(), objectColor.getGreen(),
                    objectColor.getBlue()};
        }
        return new int[] {255, 255, 255};
    }

    /**
     * 从首个顶点颜色属性提取 sRGB 颜色.
     * <p>
     * 顶点布局: 位置 3 + 法线 3 + UV 2 + 线性化颜色 4 + 切线 4;
     * 颜色通道位于偏移 8..10, 为 0..1 的线性值, 需还原为 sRGB.
     *
     * @param vertices 顶点数据
     * @return sRGB 分量 {r, g, b}, 数据非法时返回 null
     */
    private static int[] extractVertexColor(float[] vertices) {
        int colorOffset = 8;
        if (vertices.length < colorOffset + 3) {
            return null;
        }
        float lr = vertices[colorOffset];
        float lg = vertices[colorOffset + 1];
        float lb = vertices[colorOffset + 2];
        if (!Float.isFinite(lr) || !Float.isFinite(lg) || !Float.isFinite(lb)) {
            return null;
        }
        return new int[] {decodeLinearColor(lr), decodeLinearColor(lg),
                decodeLinearColor(lb)};
    }

    /**
     * 将线性化颜色分量还原为 sRGB 0..255.
     *
     * @param linear 线性分量 0..1
     * @return sRGB 分量 0..255
     */
    private static int decodeLinearColor(float linear) {
        double clamped = Double.isFinite(linear) ? clamp01(linear) : 0.0;
        long srgb = Math.round(255.0 * Math.pow(clamped, 1.0 / 2.2));
        return (int) Math.max(0L, Math.min(255L, srgb));
    }

    /**
     * 选择对象材质透明度: 优先取三角网格批次透明度, 否则取首个批次.
     *
     * @param batches 有效批次列表
     * @return 0..1 的透明度
     */
    private static double pickOpacity(List<ExportBatch> batches) {
        for (ExportBatch batch : batches) {
            if (batch.topology == PrimitiveTopology.TRIANGLES) {
                return batch.opacity;
            }
        }
        return batches.get(0).opacity;
    }

    /**
     * 取对象安全标签文本.
     *
     * @param geo GeoElement
     * @return 标签文本, 不可用时返回 null
     */
    private static String safeLabel(GeoElement geo) {
        String label = geo.getLabelSimple();
        if (label == null || label.isEmpty()) {
            return null;
        }
        return label;
    }

    /**
     * 追加 asset 节点.
     *
     * @param sb 输出缓冲
     */
    private static void appendAsset(StringBuilder sb) {
        sb.append("  <asset>\n");
        sb.append("    <contributor>\n");
        sb.append("      <authoring_tool>GeoFunVis</authoring_tool>\n");
        sb.append("    </contributor>\n");
        sb.append("    <unit name=\"unit\" meter=\"1\"/>\n");
        sb.append("    <up_axis>Z_UP</up_axis>\n");
        sb.append("  </asset>\n");
    }

    /**
     * 追加 effects 库.
     *
     * @param sb 输出缓冲
     * @param objects 可导出对象列表
     */
    private static void appendEffects(StringBuilder sb, List<ExportObject> objects) {
        sb.append("  <library_effects>\n");
        for (ExportObject object : objects) {
            sb.append("    <effect id=\"").append(effectId(object.index)).append("\">\n");
            sb.append("      <profile_COMMON>\n");
            sb.append("        <technique sid=\"common\">\n");
            sb.append("          <lambert>\n");
            sb.append("            <diffuse>\n");
            sb.append("              <color>");
            appendNumber(sb, object.color[0] / 255.0);
            sb.append(' ');
            appendNumber(sb, object.color[1] / 255.0);
            sb.append(' ');
            appendNumber(sb, object.color[2] / 255.0);
            sb.append(" 1</color>\n");
            sb.append("            </diffuse>\n");
            sb.append("            <transparent opaque=\"A_ONE\">\n");
            sb.append("              <color>1 1 1 1</color>\n");
            sb.append("            </transparent>\n");
            sb.append("            <transparency>\n");
            sb.append("              <float>");
            appendNumber(sb, object.opacity);
            sb.append("</float>\n");
            sb.append("            </transparency>\n");
            sb.append("          </lambert>\n");
            sb.append("        </technique>\n");
            sb.append("      </profile_COMMON>\n");
            sb.append("    </effect>\n");
        }
        sb.append("  </library_effects>\n");
    }

    /**
     * 追加 materials 库.
     *
     * @param sb 输出缓冲
     * @param objects 可导出对象列表
     */
    private static void appendMaterials(StringBuilder sb, List<ExportObject> objects) {
        sb.append("  <library_materials>\n");
        for (ExportObject object : objects) {
            sb.append("    <material id=\"").append(materialId(object.index))
                    .append("\" name=\"");
            appendEscaped(sb, object.displayName());
            sb.append("\">\n");
            sb.append("      <instance_effect url=\"#").append(effectId(object.index))
                    .append("\"/>\n");
            sb.append("    </material>\n");
        }
        sb.append("  </library_materials>\n");
    }

    /**
     * 追加 geometries 库.
     *
     * @param sb 输出缓冲
     * @param objects 可导出对象列表
     */
    private static void appendGeometries(StringBuilder sb, List<ExportObject> objects) {
        sb.append("  <library_geometries>\n");
        for (ExportObject object : objects) {
            for (int batchIndex = 0; batchIndex < object.batches.size(); batchIndex++) {
                ExportBatch batch = object.batches.get(batchIndex);
                int serial = batchIndex + 1;
                appendGeometry(sb, object, batch, serial);
            }
        }
        sb.append("  </library_geometries>\n");
    }

    /**
     * 追加单个网格批次对应的 geometry.
     *
     * @param sb 输出缓冲
     * @param object 所属对象
     * @param batch 网格批次
     * @param serial 对象内批次序号 (从 1 开始)
     */
    private static void appendGeometry(StringBuilder sb, ExportObject object,
            ExportBatch batch, int serial) {
        String geometryId = geometryId(object.index, serial);
        String geometryName = object.key != null && !object.key.isEmpty()
                ? object.key : object.displayName();
        String positionSourceId = "gfv_pos_" + object.index + "_" + serial;
        String positionArrayId = "gfv_pos_array_" + object.index + "_" + serial;
        String normalSourceId = "gfv_nrm_" + object.index + "_" + serial;
        String normalArrayId = "gfv_nrm_array_" + object.index + "_" + serial;
        String verticesId = "gfv_vertices_" + object.index + "_" + serial;

        sb.append("    <geometry id=\"").append(geometryId).append("\" name=\"");
        appendEscaped(sb, geometryName);
        sb.append("\">\n");
        sb.append("      <mesh>\n");

        // 位置 source
        sb.append("        <source id=\"").append(positionSourceId).append("\">\n");
        sb.append("          <float_array id=\"").append(positionArrayId)
                .append("\" count=\"").append(batch.vertexCount * 3).append("\">");
        int stride = Gfv3DSceneSnapshot.VERTEX_FLOATS;
        for (int v = 0; v < batch.vertexCount; v++) {
            int offset = v * stride;
            double[] geo = geoVertex(batch.vertices, offset, object.scale);
            if (v > 0) {
                sb.append(' ');
            }
            appendNumber(sb, geo[0]);
            sb.append(' ');
            appendNumber(sb, geo[1]);
            sb.append(' ');
            appendNumber(sb, geo[2]);
        }
        sb.append("</float_array>\n");
        appendAccessor(sb, positionArrayId, batch.vertexCount);

        // 法线 source
        sb.append("        <source id=\"").append(normalSourceId).append("\">\n");
        sb.append("          <float_array id=\"").append(normalArrayId)
                .append("\" count=\"").append(batch.vertexCount * 3).append("\">");
        for (int v = 0; v < batch.vertexCount; v++) {
            int offset = v * stride;
            double[] normal = geoNormal(batch.vertices, offset);
            if (v > 0) {
                sb.append(' ');
            }
            appendNumber(sb, normal[0]);
            sb.append(' ');
            appendNumber(sb, normal[1]);
            sb.append(' ');
            appendNumber(sb, normal[2]);
        }
        sb.append("</float_array>\n");
        appendAccessor(sb, normalArrayId, batch.vertexCount);

        // 顶点属性集合
        sb.append("        <vertices id=\"").append(verticesId).append("\">\n");
        sb.append("          <input semantic=\"POSITION\" source=\"#")
                .append(positionSourceId).append("\"/>\n");
        sb.append("        </vertices>\n");

        // 按拓扑输出图元与索引
        String primitiveTag;
        switch (batch.topology) {
            case TRIANGLES:
                primitiveTag = "triangles";
                break;
            case LINES:
                primitiveTag = "lines";
                break;
            case POINTS:
                primitiveTag = "points";
                break;
            default:
                primitiveTag = "triangles";
                break;
        }
        sb.append("        <").append(primitiveTag).append(" count=\"")
                .append(batch.primitiveCount).append("\" material=\"")
                .append(materialSymbol(object.index)).append("\">\n");
        sb.append("          <input semantic=\"VERTEX\" source=\"#").append(verticesId)
                .append("\" offset=\"0\"/>\n");
        sb.append("          <input semantic=\"NORMAL\" source=\"#").append(normalSourceId)
                .append("\" offset=\"1\"/>\n");
        sb.append("          <p>");
        for (int v = 0; v < batch.vertexCount; v++) {
            if (v > 0) {
                sb.append(' ');
            }
            sb.append(v).append(' ').append(v);
        }
        sb.append("</p>\n");
        sb.append("        </").append(primitiveTag).append(">\n");

        sb.append("      </mesh>\n");
        sb.append("    </geometry>\n");
    }

    /**
     * 追加 float_array 的 accessor.
     *
     * @param sb 输出缓冲
     * @param arrayId 目标 float_array id
     * @param vertexCount 顶点数量
     */
    private static void appendAccessor(StringBuilder sb, String arrayId, int vertexCount) {
        sb.append("          <technique_common>\n");
        sb.append("            <accessor source=\"#").append(arrayId)
                .append("\" count=\"").append(vertexCount).append("\" stride=\"3\">\n");
        sb.append("              <param name=\"X\" type=\"float\"/>\n");
        sb.append("              <param name=\"Y\" type=\"float\"/>\n");
        sb.append("              <param name=\"Z\" type=\"float\"/>\n");
        sb.append("            </accessor>\n");
        sb.append("          </technique_common>\n");
        sb.append("        </source>\n");
    }

    /**
     * 追加 visual_scenes 库与节点.
     *
     * @param sb 输出缓冲
     * @param objects 可导出对象列表
     */
    private static void appendVisualScenes(StringBuilder sb, List<ExportObject> objects) {
        sb.append("  <library_visual_scenes>\n");
        sb.append("    <visual_scene id=\"").append(visualSceneId())
                .append("\" name=\"GeoFunVisScene\">\n");
        for (ExportObject object : objects) {
            sb.append("      <node id=\"").append(nodeId(object.index)).append("\" name=\"");
            appendEscaped(sb, object.displayName());
            sb.append("\" type=\"NODE\">\n");
            for (int batchIndex = 0; batchIndex < object.batches.size(); batchIndex++) {
                int serial = batchIndex + 1;
                sb.append("        <instance_geometry url=\"#")
                        .append(geometryId(object.index, serial)).append("\" name=\"");
                appendEscaped(sb, object.key != null && !object.key.isEmpty()
                        ? object.key : object.displayName());
                sb.append("\">\n");
                sb.append("          <bind_material>\n");
                sb.append("            <technique_common>\n");
                sb.append("              <instance_material symbol=\"")
                        .append(materialSymbol(object.index)).append("\" target=\"#")
                        .append(materialId(object.index)).append("\"/>\n");
                sb.append("            </technique_common>\n");
                sb.append("          </bind_material>\n");
                sb.append("        </instance_geometry>\n");
            }
            sb.append("      </node>\n");
        }
        sb.append("    </visual_scene>\n");
        sb.append("  </library_visual_scenes>\n");
    }

    /**
     * 读取顶点坐标并从渲染空间还原为 GeoGebra 坐标后缩放.
     *
     * @param vertices 顶点数据
     * @param offset 顶点偏移
     * @param scale 缩放倍率
     * @return {x, y, z}
     */
    private static double[] geoVertex(float[] vertices, int offset, double scale) {
        double[] geo = Gfv3DSceneSnapshot.toGeoSpace(vertices[offset],
                vertices[offset + 1], vertices[offset + 2]);
        return new double[] {geo[0] * scale, geo[1] * scale, geo[2] * scale};
    }

    /**
     * 读取顶点法向量, 转换到 GeoGebra 空间并单位化.
     *
     * @param vertices 顶点数据
     * @param offset 顶点偏移
     * @return 单位法向量 {x, y, z}, 退化时返回默认单位向量
     */
    private static double[] geoNormal(float[] vertices, int offset) {
        double[] geo = Gfv3DSceneSnapshot.toGeoSpace(vertices[offset + 3],
                vertices[offset + 4], vertices[offset + 5]);
        double length = Math.sqrt(geo[0] * geo[0] + geo[1] * geo[1] + geo[2] * geo[2]);
        if (!Double.isFinite(length) || length <= 1e-12) {
            return new double[] {DEFAULT_NORMAL[0], DEFAULT_NORMAL[1], DEFAULT_NORMAL[2]};
        }
        return new double[] {geo[0] / length, geo[1] / length, geo[2] / length};
    }

    /**
     * 追加 XML 文本或属性值, 转义 & < > " '.
     *
     * @param sb 输出缓冲
     * @param text 原始文本
     */
    private static void appendEscaped(StringBuilder sb, String text) {
        if (text == null) {
            return;
        }
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            switch (c) {
                case '&':
                    sb.append("&amp;");
                    break;
                case '<':
                    sb.append("&lt;");
                    break;
                case '>':
                    sb.append("&gt;");
                    break;
                case '"':
                    sb.append("&quot;");
                    break;
                case '\'':
                    sb.append("&apos;");
                    break;
                default:
                    // 丢弃非法 XML 1.0 控制字符, 保留制表/换行/回车
                    if (c == '\t' || c == '\n' || c == '\r'
                            || (c >= 0x20 && c != 0xFFFE && c != 0xFFFF)) {
                        sb.append(c);
                    }
                    break;
            }
        }
    }

    /**
     * 按固定精度格式化数值并去除多余尾零.
     *
     * @param sb 输出缓冲
     * @param value 数值
     */
    private static void appendNumber(StringBuilder sb, double value) {
        if (!Double.isFinite(value) || Math.abs(value) < 1e-12) {
            sb.append('0');
            return;
        }
        String formatted = String.format(Locale.ROOT, "%.6f", value);
        int end = formatted.length() - 1;
        while (end > 0 && formatted.charAt(end) == '0') {
            end--;
        }
        if (end >= 0 && formatted.charAt(end) == '.') {
            end--;
        }
        if (end < 0) {
            sb.append('0');
        } else if (end == 1 && formatted.charAt(0) == '-'
                && formatted.charAt(1) == '0') {
            sb.append('0');
        } else {
            sb.append(formatted, 0, end + 1);
        }
    }

    /**
     * 将数值限制在 0..1.
     *
     * @param value 数值
     * @return 限制后的值
     */
    private static double clamp01(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }

    private static String visualSceneId() {
        return "gfv_visual_scene";
    }

    private static String effectId(int index) {
        return "gfv_effect_" + index;
    }

    private static String materialId(int index) {
        return "gfv_material_" + index;
    }

    private static String materialSymbol(int index) {
        return "material_" + index;
    }

    private static String geometryId(int objectIndex, int serial) {
        return "gfv_geometry_" + objectIndex + "_" + serial;
    }

    private static String nodeId(int index) {
        return "gfv_node_" + index;
    }

    /**
     * 可导出对象.
     */
    private static final class ExportObject {
        private final int index;
        private final String key;
        private final String label;
        private final int[] color;
        private final double opacity;
        private final List<ExportBatch> batches;
        private final double scale;

        private ExportObject(int index, String key, String label, int[] color,
                double opacity, List<ExportBatch> batches, double scale) {
            this.index = index;
            this.key = key;
            this.label = label;
            this.color = color;
            this.opacity = opacity;
            this.batches = batches;
            this.scale = scale;
        }

        /**
         * @return 节点与材质显示名, 优先标签, 其次键, 最后序号
         */
        private String displayName() {
            if (label != null && !label.isEmpty()) {
                return label;
            }
            if (key != null && !key.isEmpty()) {
                return key;
            }
            return "object_" + index;
        }
    }

    /**
     * 有效网格批次.
     */
    private static final class ExportBatch {
        private final PrimitiveTopology topology;
        private final float[] vertices;
        private final int vertexCount;
        private final int primitiveCount;
        private final double opacity;

        private ExportBatch(PrimitiveTopology topology, float[] vertices, int vertexCount,
                int primitiveCount, double opacity) {
            this.topology = topology;
            this.vertices = vertices;
            this.vertexCount = vertexCount;
            this.primitiveCount = primitiveCount;
            this.opacity = opacity;
        }
    }
}
