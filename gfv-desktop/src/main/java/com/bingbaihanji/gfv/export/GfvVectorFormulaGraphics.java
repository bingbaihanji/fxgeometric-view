package com.bingbaihanji.gfv.export;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.bingbaihanji.geo.common.awt.GAffineTransform;
import com.bingbaihanji.geo.common.awt.GBasicStroke;
import com.bingbaihanji.geo.common.awt.GColor;
import com.bingbaihanji.geo.common.awt.GPathIterator;
import com.bingbaihanji.geo.common.awt.GShape;
import com.bingbaihanji.geo.common.awt.RenderingHints;
import com.bingbaihanji.geo.javafx.awt.GBasicStrokeFx;
import com.bingbaihanji.geo.javafx.awt.GGeneralPathFx;

import com.himamis.retex.renderer.javafx.font.FontFactoryJavaFx;
import com.himamis.retex.renderer.javafx.font.FontFx;
import com.himamis.retex.renderer.javafx.font.FontRenderContextFx;
import com.himamis.retex.renderer.javafx.graphics.FxAffineTransform;
import com.himamis.retex.renderer.share.platform.font.Font;
import com.himamis.retex.renderer.share.platform.font.FontRenderContext;
import com.himamis.retex.renderer.share.platform.graphics.Graphics2DInterface;
import com.himamis.retex.renderer.share.platform.graphics.Image;

/**
 * LaTeX 公式矢量记录器: 实现 retex {@link Graphics2DInterface}, 把公式绘制操作记录为
 * 已应用变换的用户空间路径与颜色/描边快照, 不直接写入目标图形上下文.
 * <p>
 * 记录阶段遇到缺失字形, 缺少内置字体资源名, 嵌入图像或圆弧等不支持操作时抛出运行时异常,
 * 由 {@link GfvFormulaVectorRenderer} 捕获后整体放弃矢量结果并回退 PNG 图像, 避免输出半截矢量.
 * 字形轮廓来自内置 TrueType 资源, 字号缩放按 JavaFX 字体像素大小 (100px em) 换算后叠加当前变换.
 */
final class GfvVectorFormulaGraphics implements Graphics2DInterface {

    // 当前变换矩阵, 布局 [m00, m10, m01, m11, m02, m12]
    private final double[] transform = GfvVectorPath.identity();

    // 变换栈
    private final Deque<double[]> transformStack = new ArrayDeque<>();

    // 记录下来的绘制操作列表
    private final List<Operation> operations = new ArrayList<>();

    // 渲染提示
    private final Map<Integer, Integer> renderingHints = new HashMap<>();

    // 当前颜色
    private GColor color = GColor.BLACK;

    // 当前描边, 为空时按默认 1px 描边处理
    private GBasicStroke stroke;

    // 当前字体
    private Font font;

    // 是否已释放
    private boolean disposed;

    @Override
    public void setStroke(GBasicStroke stroke) {
        this.stroke = stroke;
    }

    @Override
    public GBasicStroke getStroke() {
        if (stroke == null) {
            stroke = new GBasicStrokeFx(1.0);
        }
        return stroke;
    }

    @Override
    public void setColor(GColor color) {
        this.color = color == null ? GColor.BLACK : color;
    }

    @Override
    public GColor getColor() {
        return color;
    }

    @Override
    public GAffineTransform getTransform() {
        return new FxAffineTransform(
                transform[0], transform[1], transform[2], transform[3], transform[4], transform[5]);
    }

    @Override
    public void saveTransform() {
        transformStack.push(GfvVectorPath.copy(transform));
    }

    @Override
    public void restoreTransform() {
        if (!transformStack.isEmpty()) {
            double[] saved = transformStack.pop();
            System.arraycopy(saved, 0, transform, 0, saved.length);
        }
    }

    @Override
    public Font getFont() {
        if (!(font instanceof FontFx)) {
            font = FontFactoryJavaFx.createDefaultFont();
        }
        return font;
    }

    @Override
    public void setFont(Font font) {
        this.font = font;
    }

    @Override
    public void fillRect(double x, double y, double width, double height) {
        if (disposed) {
            return;
        }
        PathCollector collector = new PathCollector(GPathIterator.WIND_NON_ZERO);
        GfvVectorPath.emitRect(x, y, width, height, transform, collector);
        recordFill(collector);
    }

    @Override
    public void fill(GShape shape) {
        if (disposed || shape == null) {
            return;
        }
        PathCollector collector = new PathCollector(windingRuleOf(shape));
        GfvVectorPath.emit(shape, transform, collector);
        recordFill(collector);
    }

    @Override
    public void draw(GShape shape) {
        if (disposed || shape == null) {
            return;
        }
        PathCollector collector = new PathCollector(windingRuleOf(shape));
        GfvVectorPath.emit(shape, transform, collector);
        recordStroke(collector);
    }

    @Override
    public void drawChars(char[] data, int offset, int length, int x, int y) {
        if (disposed || data == null || length <= 0 || offset < 0 || offset + length > data.length) {
            return;
        }
        Font currentFont = getFont();
        if (!(currentFont instanceof FontFx)) {
            throw new IllegalStateException("矢量公式字体不是内置 JavaFX 字体");
        }
        FontFx fontFx = (FontFx) currentFont;
        String resourceName = fontFx.getResourceName();
        if (resourceName == null || resourceName.isEmpty()) {
            throw new IllegalStateException("矢量公式字体缺少内置资源名, 回退图像渲染");
        }
        GfvTrueTypeFont trueTypeFont = GfvTrueTypeFont.forResource(resourceName);
        double emPixels = fontFx.getFxFont().getSize();
        if (!(emPixels > 0.0) || !Double.isFinite(emPixels)) {
            throw new IllegalStateException("矢量公式字体像素大小无效: " + emPixels);
        }
        double glyphScale = emPixels / trueTypeFont.getUnitsPerEm();
        PathCollector collector = new PathCollector(GPathIterator.WIND_NON_ZERO);
        double penX = x;
        int index = offset;
        int end = offset + length;
        while (index < end) {
            char current = data[index];
            int codePoint = current;
            int consumed = 1;
            if (Character.isHighSurrogate(current) && index + 1 < end
                    && Character.isLowSurrogate(data[index + 1])) {
                codePoint = Character.toCodePoint(current, data[index + 1]);
                consumed = 2;
            }
            int glyphId = trueTypeFont.glyphIndex(codePoint);
            if (glyphId <= 0) {
                throw new IllegalStateException("矢量公式字体缺少字形: " + resourceName
                        + " U+" + Integer.toHexString(codePoint));
            }
            GfvTrueTypeFont.Glyph glyph = trueTypeFont.getGlyph(glyphId);
            if (glyph.hasOutline()) {
                double[] glyphTransform = glyphUserTransform(penX, y, glyphScale);
                GfvVectorPath.emit(glyph.getPath(), glyphTransform, collector);
            }
            penX += glyph.getAdvanceWidth() * glyphScale;
            index += consumed;
        }
        recordFill(collector);
    }

    @Override
    public void drawArc(int x, int y, int width, int height, int startAngle, int arcAngle) {
        if (disposed) {
            return;
        }
        throw new UnsupportedOperationException("矢量公式不支持圆弧绘制");
    }

    @Override
    public void fillArc(int x, int y, int width, int height, int startAngle, int arcAngle) {
        if (disposed) {
            return;
        }
        throw new UnsupportedOperationException("矢量公式不支持圆弧填充");
    }

    @Override
    public void translate(double x, double y) {
        GfvVectorPath.concat(transform, 1, 0, 0, 1, x, y);
    }

    @Override
    public void scale(double x, double y) {
        GfvVectorPath.concat(transform, x, 0, 0, y, 0, 0);
    }

    @Override
    public void rotate(double theta, double x, double y) {
        translate(x, y);
        rotate(theta);
        translate(-x, -y);
    }

    @Override
    public void rotate(double theta) {
        double cos = Math.cos(theta);
        double sin = Math.sin(theta);
        GfvVectorPath.concat(transform, cos, sin, -sin, cos, 0, 0);
    }

    @Override
    public void drawImage(Image image, int x, int y) {
        if (disposed) {
            return;
        }
        throw new UnsupportedOperationException("矢量公式不支持嵌入图像绘制");
    }

    @Override
    public void drawImage(Image image, GAffineTransform imageTransform) {
        if (disposed) {
            return;
        }
        throw new UnsupportedOperationException("矢量公式不支持嵌入图像变换绘制");
    }

    @Override
    public FontRenderContext getFontRenderContext() {
        return new FontRenderContextFx(getFont());
    }

    @Override
    public void setRenderingHint(int key, int value) {
        renderingHints.put(key, value);
    }

    @Override
    public int getRenderingHint(int key) {
        Integer value = renderingHints.get(key);
        if (value != null) {
            return value;
        }
        switch (key) {
            case RenderingHints.KEY_ANTIALIASING:
                return RenderingHints.VALUE_ANTIALIAS_ON;
            case RenderingHints.KEY_RENDERING:
                return RenderingHints.VALUE_RENDER_QUALITY;
            case RenderingHints.KEY_TEXT_ANTIALIASING:
                return RenderingHints.VALUE_TEXT_ANTIALIAS_ON;
            case RenderingHints.KEY_INTERPOLATION:
                return RenderingHints.VALUE_INTERPOLATION_BILINEAR;
            default:
                return -1;
        }
    }

    @Override
    public void dispose() {
        disposed = true;
        transformStack.clear();
    }

    /**
     * 获取记录的操作快照.
     *
     * @return 记录的操作列表
     */
    List<Operation> getOperations() {
        return new ArrayList<>(operations);
    }

    // 记录填充操作
    private void recordFill(PathCollector collector) {
        if (collector.hasGeometry()) {
            operations.add(new Operation(Operation.Kind.FILL, collector.getPath(), color, null));
        }
    }

    // 记录描边操作
    private void recordStroke(PathCollector collector) {
        if (collector.hasGeometry()) {
            operations.add(new Operation(
                    Operation.Kind.STROKE, collector.getPath(), color, scaledStroke()));
        }
    }

    // 按当前变换缩放描边线宽与虚线, 使回放后的线宽与原 Canvas 变换效果一致
    private GBasicStroke scaledStroke() {
        GBasicStroke current = getStroke();
        double scale = GfvVectorPath.scaleFactor(transform);
        double[] dash = current.getDashArray();
        double[] scaledDash = null;
        if (dash != null && dash.length > 0) {
            scaledDash = new double[dash.length];
            for (int i = 0; i < dash.length; i++) {
                scaledDash[i] = dash[i] * scale;
            }
        }
        return new GBasicStrokeFx(
                current.getLineWidth() * scale,
                current.getEndCap(),
                current.getLineJoin(),
                current.getMiterLimit(),
                scaledDash);
    }

    // 读取形状的环绕规则
    private static int windingRuleOf(GShape shape) {
        GPathIterator iterator = shape.getPathIterator(null);
        return iterator == null ? GPathIterator.WIND_NON_ZERO : iterator.getWindingRule();
    }

    // 计算字形字体单位到用户空间的变换矩阵
    private double[] glyphUserTransform(double penX, double baselineY, double glyphScale) {
        double[] matrix = new double[6];
        matrix[0] = transform[0] * glyphScale;
        matrix[1] = transform[1] * glyphScale;
        matrix[2] = -transform[2] * glyphScale;
        matrix[3] = -transform[3] * glyphScale;
        matrix[4] = transform[0] * penX + transform[2] * baselineY + transform[4];
        matrix[5] = transform[1] * penX + transform[3] * baselineY + transform[5];
        return matrix;
    }

    /**
     * 路径收集接收器: 把已变换到用户空间的路径段写入 GGeneralPathFx.
     */
    private static final class PathCollector implements GfvVectorPath.Sink {

        // 收集到的用户空间路径
        private final GGeneralPathFx path;

        // 是否包含有效线段或曲线段
        private boolean geometry;

        PathCollector(int windingRule) {
            this.path = new GGeneralPathFx(windingRule);
        }

        @Override
        public void moveTo(double x, double y) {
            path.moveTo(x, y);
        }

        @Override
        public void lineTo(double x, double y) {
            path.lineTo(x, y);
            geometry = true;
        }

        @Override
        public void quadTo(double x1, double y1, double x, double y) {
            path.quadTo(x1, y1, x, y);
            geometry = true;
        }

        @Override
        public void cubicTo(double x1, double y1, double x2, double y2, double x, double y) {
            path.curveTo(x1, y1, x2, y2, x, y);
            geometry = true;
        }

        @Override
        public void closePath() {
            path.closePath();
        }

        // 是否记录到有效几何
        boolean hasGeometry() {
            return geometry;
        }

        // 获取收集路径
        GGeneralPathFx getPath() {
            return path;
        }
    }

    /**
     * 单次绘制操作快照: 类型, 用户空间路径, 颜色与描边.
     */
    static final class Operation {

        /**
         * 操作类型.
         */
        enum Kind {
            // 填充
            FILL,
            // 描边
            STROKE
        }

        // 操作类型
        private final Kind kind;
        // 用户空间路径
        private final GGeneralPathFx path;
        // 绘制颜色
        private final GColor color;
        // 描边参数, 仅 STROKE 操作非空
        private final GBasicStroke stroke;

        Operation(Kind kind, GGeneralPathFx path, GColor color, GBasicStroke stroke) {
            this.kind = kind;
            this.path = path;
            this.color = color;
            this.stroke = stroke;
        }

        // 获取操作类型
        Kind getKind() {
            return kind;
        }

        // 获取用户空间路径
        GGeneralPathFx getPath() {
            return path;
        }

        // 获取绘制颜色
        GColor getColor() {
            return color;
        }

        // 获取描边参数
        GBasicStroke getStroke() {
            return stroke;
        }
    }
}
