package com.bingbaihanji.gfv.euclidian3d;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.zonem.api.structure.PrimitiveTopology;

/**
 * GFV 3D 场景快照: 由 JavaFX 线程根据 GeoGebra 构造生成, 由 GL 线程消费上传.
 * <p>
 * 不可变数据对象; 坐标统一转换到 ZONEM 的 Y 轴向上渲染空间:
 * GeoGebra {@code (x, y, z)} -> 渲染空间 {@code (x, z, -y)}.
 */
public final class Gfv3DSceneSnapshot {

    /** ZONEM 标准顶点格式的 float 数量: 位置 3 + 法线 3 + UV 2 + 颜色 4 + 切线 4. */
    public static final int VERTEX_FLOATS = 16;

    private final List<SceneObject> objects;
    private final List<Label> labels;
    private final List<GeoElement> pickables;

    private Gfv3DSceneSnapshot(List<SceneObject> objects, List<Label> labels,
            List<GeoElement> pickables) {
        this.objects = Collections.unmodifiableList(objects);
        this.labels = Collections.unmodifiableList(labels);
        this.pickables = Collections.unmodifiableList(pickables);
    }

    /**
     * @return 场景对象列表
     */
    public List<SceneObject> getObjects() {
        return objects;
    }

    /**
     * @return 标签列表
     */
    public List<Label> getLabels() {
        return labels;
    }

    /**
     * @return 可拾取对象数量
     */
    public int getPickableCount() {
        return pickables.size();
    }

    /**
     * @return 标签数量
     */
    public int getLabelCount() {
        return labels.size();
    }

    /**
     * 按 ZONEM pickId 查找 GeoElement.
     *
     * @param pickId ZONEM GPU 拾取返回的 id
     * @return 对应对象, 未知 id 返回 null
     */
    public GeoElement geoForPickId(int pickId) {
        if (pickId <= 0 || pickId > pickables.size()) {
            return null;
        }
        return pickables.get(pickId - 1);
    }

    /**
     * 将 GeoGebra 三维坐标转换到渲染空间 (Y 轴向上, 右手系).
     *
     * @param x GeoGebra x
     * @param y GeoGebra y
     * @param z GeoGebra z
     * @return 渲染空间坐标 {x, z, -y}
     */
    public static float[] toRenderSpace(double x, double y, double z) {
        return new float[] {(float) x, (float) z, (float) -y};
    }

    /**
     * 将渲染空间坐标还原为 GeoGebra 三维坐标.
     *
     * @param rx 渲染空间 x
     * @param ry 渲染空间 y
     * @param rz 渲染空间 z
     * @return GeoGebra 坐标 {rx, -rz, ry}
     */
    public static double[] toGeoSpace(float rx, float ry, float rz) {
        return new double[] {rx, -rz, ry};
    }

    /**
     * 将 sRGB 颜色分量线性化, 抵消 ZONEM Phong 通道输出 gamma 2.2 校正.
     *
     * @param channel sRGB 分量 0..255
     * @return 线性化后的分量
     */
    public static float linearizeColor(int channel) {
        double c = Math.max(0.0, Math.min(255.0, channel)) / 255.0;
        return (float) Math.pow(c, 2.2);
    }

    /**
     * 写入一个 ZONEM 标准格式顶点.
     *
     * @param data 目标缓冲
     * @param x 渲染空间 x
     * @param y 渲染空间 y
     * @param z 渲染空间 z
     * @param nx 法线 x
     * @param ny 法线 y
     * @param nz 法线 z
     * @param r sRGB 红色分量 0..255
     * @param g sRGB 绿色分量 0..255
     * @param b sRGB 蓝色分量 0..255
     */
    public static void appendVertex(FloatList data, float x, float y, float z,
            float nx, float ny, float nz, int r, int g, int b) {
        // 位置
        data.add(x);
        data.add(y);
        data.add(z);
        // 法线
        data.add(nx);
        data.add(ny);
        data.add(nz);
        // UV
        data.add(0.0f);
        data.add(0.0f);
        // 顶点颜色: 线性化 RGB, alpha 固定为 1 (透明度由材质控制)
        data.add(linearizeColor(r));
        data.add(linearizeColor(g));
        data.add(linearizeColor(b));
        data.add(1.0f);
        // 切线 (默认正交基向量, 避免着色器归一化零向量)
        data.add(1.0f);
        data.add(0.0f);
        data.add(0.0f);
        data.add(1.0f);
    }

    /**
     * 单个网格批次: 一种图元拓扑与对应顶点数据.
     */
    public static final class MeshBatch {
        private final PrimitiveTopology topology;
        private final float[] vertices;
        private final float opacity;
        private final boolean doubleSided;

        /**
         * 构造网格批次.
         *
         * @param topology 图元拓扑
         * @param vertices 顶点数据 (每顶点 16 float)
         * @param opacity 材质透明度 0..1
         * @param doubleSided 是否双面渲染
         */
        public MeshBatch(PrimitiveTopology topology, float[] vertices, float opacity,
                boolean doubleSided) {
            this.topology = topology;
            this.vertices = vertices;
            this.opacity = opacity;
            this.doubleSided = doubleSided;
        }

        /**
         * @return 图元拓扑
         */
        public PrimitiveTopology getTopology() {
            return topology;
        }

        /**
         * @return 顶点数据
         */
        public float[] getVertices() {
            return vertices;
        }

        /**
         * @return 材质透明度
         */
        public float getOpacity() {
            return opacity;
        }

        /**
         * @return 是否双面渲染
         */
        public boolean isDoubleSided() {
            return doubleSided;
        }
    }

    /**
     * 场景对象: 一个 GeoElement 或装饰元素(坐标轴/网格) 对应的渲染条目.
     */
    public static final class SceneObject {
        private final String key;
        private final int pickId;
        private final GeoElement geo;
        private final List<MeshBatch> batches;

        /**
         * 构造场景对象.
         *
         * @param key 唯一键
         * @param pickId 拾取 id (0 表示不可拾取)
         * @param geo 对应 GeoElement, 装饰对象为 null
         * @param batches 网格批次
         */
        public SceneObject(String key, int pickId, GeoElement geo, List<MeshBatch> batches) {
            this.key = key;
            this.pickId = pickId;
            this.geo = geo;
            this.batches = batches;
        }

        /**
         * @return 唯一键
         */
        public String getKey() {
            return key;
        }

        /**
         * @return 拾取 id
         */
        public int getPickId() {
            return pickId;
        }

        /**
         * @return 对应 GeoElement
         */
        public GeoElement getGeo() {
            return geo;
        }

        /**
         * @return 网格批次列表
         */
        public List<MeshBatch> getBatches() {
            return batches;
        }
    }

    /**
     * 叠加层标签 (JavaFX Canvas 投影绘制).
     */
    public static final class Label {
        private final String text;
        private final float x;
        private final float y;
        private final float z;
        private final int r;
        private final int g;
        private final int b;
        private final boolean selected;
        private final boolean absolute;
        private final float absX;
        private final float absY;
        private final float fontSize;
        private final boolean bold;
        private final boolean italic;
        private final boolean serif;
        private final boolean latex;
        private final boolean centered;

        /**
         * 构造世界空间普通标签.
         *
         * @param text 文本
         * @param x 渲染空间 x
         * @param y 渲染空间 y
         * @param z 渲染空间 z
         * @param r sRGB 红色分量
         * @param g sRGB 绿色分量
         * @param b sRGB 蓝色分量
         * @param selected 是否选中高亮
         */
        public Label(String text, float x, float y, float z, int r, int g, int b,
                boolean selected) {
            this(text, x, y, z, r, g, b, selected, false, 0f, 0f, 13f, false, false, false,
                    false, false);
        }

        /**
         * 构造完整属性标签.
         *
         * @param text 文本
         * @param x 渲染空间 x
         * @param y 渲染空间 y
         * @param z 渲染空间 z
         * @param r sRGB 红色分量
         * @param g sRGB 绿色分量
         * @param b sRGB 蓝色分量
         * @param selected 是否选中高亮
         * @param absolute 是否绝对屏幕位置
         * @param absX 绝对屏幕 x (逻辑像素)
         * @param absY 绝对屏幕 y (逻辑像素, 顶部为 0)
         * @param fontSize 字号像素
         * @param bold 是否加粗
         * @param italic 是否斜体
         * @param serif 是否衬线字体
         * @param latex 是否 LaTeX 公式
         * @param centered 是否居中绘制 (坐标轴刻度)
         */
        public Label(String text, float x, float y, float z, int r, int g, int b,
                boolean selected, boolean absolute, float absX, float absY, float fontSize,
                boolean bold, boolean italic, boolean serif, boolean latex, boolean centered) {
            this.text = text;
            this.x = x;
            this.y = y;
            this.z = z;
            this.r = r;
            this.g = g;
            this.b = b;
            this.selected = selected;
            this.absolute = absolute;
            this.absX = absX;
            this.absY = absY;
            this.fontSize = fontSize;
            this.bold = bold;
            this.italic = italic;
            this.serif = serif;
            this.latex = latex;
            this.centered = centered;
        }

        /**
         * @return 文本
         */
        public String getText() {
            return text;
        }

        /**
         * @return 渲染空间 x
         */
        public float getX() {
            return x;
        }

        /**
         * @return 渲染空间 y
         */
        public float getY() {
            return y;
        }

        /**
         * @return 渲染空间 z
         */
        public float getZ() {
            return z;
        }

        /**
         * @return sRGB 红色分量
         */
        public int getR() {
            return r;
        }

        /**
         * @return sRGB 绿色分量
         */
        public int getG() {
            return g;
        }

        /**
         * @return sRGB 蓝色分量
         */
        public int getB() {
            return b;
        }

        /**
         * @return 是否选中高亮
         */
        public boolean isSelected() {
            return selected;
        }

        /**
         * @return 是否绝对屏幕位置
         */
        public boolean isAbsolute() {
            return absolute;
        }

        /**
         * @return 绝对屏幕 x
         */
        public float getAbsX() {
            return absX;
        }

        /**
         * @return 绝对屏幕 y
         */
        public float getAbsY() {
            return absY;
        }

        /**
         * @return 字号像素
         */
        public float getFontSize() {
            return fontSize;
        }

        /**
         * @return 是否加粗
         */
        public boolean isBold() {
            return bold;
        }

        /**
         * @return 是否斜体
         */
        public boolean isItalic() {
            return italic;
        }

        /**
         * @return 是否衬线字体
         */
        public boolean isSerif() {
            return serif;
        }

        /**
         * @return 是否 LaTeX 公式
         */
        public boolean isLatex() {
            return latex;
        }

        /**
         * @return 是否居中绘制
         */
        public boolean isCentered() {
            return centered;
        }
    }

    /**
     * 快照构建器.
     */
    public static final class Builder {
        private final List<SceneObject> objects = new ArrayList<>();
        private final List<Label> labels = new ArrayList<>();
        private final List<GeoElement> pickables = new ArrayList<>();

        /**
         * 添加场景对象.
         *
         * @param object 场景对象
         */
        public void addObject(SceneObject object) {
            objects.add(object);
            if (object.getPickId() > 0 && object.getGeo() != null) {
                while (pickables.size() < object.getPickId()) {
                    pickables.add(null);
                }
                pickables.set(object.getPickId() - 1, object.getGeo());
            }
        }

        /**
         * 分配下一个拾取 id.
         *
         * @return 新的 pickId
         */
        public int nextPickId() {
            return pickables.size() + 1;
        }

        /**
         * 添加叠加层标签.
         *
         * @param label 标签
         */
        public void addLabel(Label label) {
            labels.add(label);
        }

        /**
         * 构建快照.
         *
         * @return 不可变快照
         */
        public Gfv3DSceneSnapshot build() {
            return new Gfv3DSceneSnapshot(objects, labels, pickables);
        }
    }

    /**
     * 可增长 float 缓冲.
     */
    public static final class FloatList {
        private float[] data = new float[256];
        private int size;

        /**
         * 追加一个 float.
         *
         * @param value 值
         */
        public void add(float value) {
            if (size == data.length) {
                float[] next = new float[data.length * 2];
                System.arraycopy(data, 0, next, 0, size);
                data = next;
            }
            data[size++] = value;
        }

        /**
         * @return 当前元素数量
         */
        public int size() {
            return size;
        }

        /**
         * @return 是否为空
         */
        public boolean isEmpty() {
            return size == 0;
        }

        /**
         * @return 拷贝后的数组
         */
        public float[] toArray() {
            float[] result = new float[size];
            System.arraycopy(data, 0, result, 0, size);
            return result;
        }
    }
}
