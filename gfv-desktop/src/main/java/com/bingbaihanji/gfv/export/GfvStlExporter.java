package com.bingbaihanji.gfv.export;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Locale;

import com.bingbaihanji.geo.common.util.debug.Log;
import com.bingbaihanji.gfv.euclidian3d.Gfv3DSceneSnapshot;
import com.bingbaihanji.zonem.api.structure.PrimitiveTopology;

/**
 * 将 3D 场景快照导出为 ASCII STL.
 * <p>
 * 仅导出三角网格几何对象, 跳过坐标轴/网格/平面等装饰对象.
 */
public final class GfvStlExporter {

    // 装饰对象键前缀
    private static final String DECORATION_KEY_PREFIX = "decoration:";

    // 工具类禁止实例化
    private GfvStlExporter() {
    }

    /**
     * 导出快照中的三角网格到文件.
     *
     * @param snapshot 3D 场景快照
     * @param file 目标文件
     * @param scale 坐标缩放倍率
     * @return 是否成功
     * @throws IOException 写文件失败
     */
    public static boolean export(Gfv3DSceneSnapshot snapshot, File file, double scale)
            throws IOException {
        if (snapshot == null || file == null) {
            return false;
        }
        String stl = toAscii(snapshot, scale);
        Files.writeString(file.toPath(), stl, StandardCharsets.UTF_8);
        return true;
    }

    /**
     * 生成 ASCII STL 文本.
     *
     * @param snapshot 3D 场景快照
     * @param scale 坐标缩放倍率
     * @return STL 文本
     */
    public static String toAscii(Gfv3DSceneSnapshot snapshot, double scale) {
        StringBuilder sb = new StringBuilder();
        sb.append("solid geogebra\n");
        double s = Double.isFinite(scale) && scale > 0 ? scale : 1.0;
        if (snapshot != null) {
            for (Gfv3DSceneSnapshot.SceneObject object : snapshot.getObjects()) {
                // 跳过装饰对象 (坐标轴/网格/平面底板)
                if (object.getKey() != null
                        && object.getKey().startsWith(DECORATION_KEY_PREFIX)) {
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

    /**
     * 追加一个 STL 三角面片.
     *
     * @param sb 输出缓冲
     * @param vertices 顶点数据
     * @param offset 首个顶点的起始偏移
     * @param stride 每顶点 float 数量
     * @param scale 缩放倍率
     */
    private static void appendTriangle(StringBuilder sb, float[] vertices, int offset,
            int stride, double scale) {
        double[] v1 = geoVertex(vertices, offset, scale);
        double[] v2 = geoVertex(vertices, offset + stride, scale);
        double[] v3 = geoVertex(vertices, offset + 2 * stride, scale);
        double ux = v2[0] - v1[0];
        double uy = v2[1] - v1[1];
        double uz = v2[2] - v1[2];
        double vx = v3[0] - v1[0];
        double vy = v3[1] - v1[1];
        double vz = v3[2] - v1[2];
        double nx = uy * vz - uz * vy;
        double ny = uz * vx - ux * vz;
        double nz = ux * vy - uy * vx;
        double len = Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (len > 1e-12) {
            nx /= len;
            ny /= len;
            nz /= len;
        } else {
            // 退化三角形使用零法向量
            nx = 0.0;
            ny = 0.0;
            nz = 0.0;
        }
        sb.append("facet normal ");
        appendValue(sb, nx);
        sb.append(' ');
        appendValue(sb, ny);
        sb.append(' ');
        appendValue(sb, nz);
        sb.append("\n  outer loop\n");
        appendVertexLine(sb, v1);
        appendVertexLine(sb, v2);
        appendVertexLine(sb, v3);
        sb.append("  endloop\nendfacet\n");
    }

    /**
     * 读取一个顶点并从渲染空间转换回 GeoGebra 坐标.
     *
     * @param vertices 顶点数据
     * @param offset 顶点偏移
     * @param scale 缩放倍率
     * @return GeoGebra 坐标 {x, y, z}
     */
    private static double[] geoVertex(float[] vertices, int offset, double scale) {
        double[] geo = Gfv3DSceneSnapshot.toGeoSpace(vertices[offset], vertices[offset + 1],
                vertices[offset + 2]);
        return new double[] {geo[0] * scale, geo[1] * scale, geo[2] * scale};
    }

    /**
     * 追加一行顶点记录.
     *
     * @param sb 输出缓冲
     * @param vertex 顶点坐标
     */
    private static void appendVertexLine(StringBuilder sb, double[] vertex) {
        sb.append("    vertex ");
        appendValue(sb, vertex[0]);
        sb.append(' ');
        appendValue(sb, vertex[1]);
        sb.append(' ');
        appendValue(sb, vertex[2]);
        sb.append('\n');
    }

    /**
     * 按 ASCII STL 习惯格式化浮点数, 去掉多余尾零.
     *
     * @param sb 输出缓冲
     * @param value 数值
     */
    private static void appendValue(StringBuilder sb, double value) {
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
        } else {
            sb.append(formatted, 0, end + 1);
        }
    }

    /**
     * 记录导出失败日志 (供上层吞掉异常时调用).
     *
     * @param file 目标文件
     * @param error 异常
     */
    public static void logExportFailure(File file, Throwable error) {
        Log.debug("STL export failed: " + file + " - " + error);
    }
}
