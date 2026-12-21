package com.himamis.retex.renderer.javafx.graphics;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

import com.bingbaihanji.geo.common.awt.GAffineTransform;
import com.bingbaihanji.geo.common.awt.GBasicStroke;
import com.bingbaihanji.geo.common.awt.GColor;
import com.bingbaihanji.geo.common.awt.GShape;
import com.bingbaihanji.geo.common.awt.RenderingHints;

import com.himamis.retex.renderer.javafx.font.FontFactoryJavaFx;
import com.himamis.retex.renderer.javafx.font.FontFx;
import com.himamis.retex.renderer.javafx.font.FontRenderContextFx;
import com.himamis.retex.renderer.share.platform.font.Font;
import com.himamis.retex.renderer.share.platform.font.FontRenderContext;
import com.himamis.retex.renderer.share.platform.graphics.Graphics2DInterface;
import com.himamis.retex.renderer.share.platform.graphics.Image;

import javafx.geometry.VPos;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.WritableImage;
import javafx.scene.paint.Color;
import javafx.scene.shape.ArcType;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;
import javafx.scene.text.TextAlignment;

/**
 * 基于 JavaFX Canvas GraphicsContext 的 retex Graphics2DInterface 实现.
 * <p>
 * 维护变换, 裁剪, 颜色, 描边, 透明度与字体状态; 所有绘制操作通过不可变状态快照提交给 ImageFx,
 * 在 FX 线程直接执行, 非 FX 线程自动排队并在快照时同步到 FX 线程.
 */
public class Graphics2DInterfaceFx implements Graphics2DInterface {

    private final ImageFx target;
    private final Deque<FxAffineTransform> transformStack = new ArrayDeque<>();
    private final Map<Integer, Integer> renderingHints = new HashMap<>();
    private FxAffineTransform transform = new FxAffineTransform();
    private GColor color = GColor.BLACK;
    private GBasicStroke stroke;
    private Font font;
    private double alpha = 1.0;
    private PathData clipDevicePath;
    private boolean disposed;

    /**
     * 创建绘制上下文.
     *
     * @param target 目标图像
     */
    public Graphics2DInterfaceFx(ImageFx target) {
        this.target = target;
    }

    @Override
    public void setStroke(GBasicStroke stroke) {
        this.stroke = stroke;
    }

    @Override
    public GBasicStroke getStroke() {
        if (stroke == null) {
            stroke = new BasicStrokeFx(1.0);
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

    /**
     * 设置全局透明度.
     *
     * @param alpha 透明度, 范围 0 到 1
     */
    public void setAlpha(double alpha) {
        if (alpha < 0.0) {
            this.alpha = 0.0;
        } else if (alpha > 1.0) {
            this.alpha = 1.0;
        } else {
            this.alpha = alpha;
        }
    }

    /**
     * @return 当前全局透明度
     */
    public double getAlpha() {
        return alpha;
    }

    @Override
    public GAffineTransform getTransform() {
        return transform.copy();
    }

    @Override
    public void saveTransform() {
        transformStack.push(transform.copy());
    }

    @Override
    public void restoreTransform() {
        if (!transformStack.isEmpty()) {
            transform = transformStack.pop();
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
        DrawState state = captureState();
        submit(state, graphics -> {
            configureFill(graphics, state);
            graphics.fillRect(x, y, width, height);
        });
    }

    @Override
    public void fill(GShape shape) {
        if (disposed) {
            return;
        }
        PathData path = PathData.fromShape(shape);
        if (path.isEmpty()) {
            return;
        }
        DrawState state = captureState();
        submit(state, graphics -> {
            configureFill(graphics, state);
            drawPath(graphics, path, true);
        });
    }

    @Override
    public void draw(GShape shape) {
        if (disposed) {
            return;
        }
        PathData path = PathData.fromShape(shape);
        if (path.isEmpty()) {
            return;
        }
        DrawState state = captureState();
        submit(state, graphics -> {
            configureStroke(graphics, state);
            drawPath(graphics, path, false);
        });
    }

    @Override
    public void drawChars(char[] data, int offset, int length, int x, int y) {
        if (disposed || data == null || length <= 0 || offset < 0 || offset + length > data.length) {
            return;
        }
        final String text = new String(data, offset, length);
        DrawState state = captureState();
        submit(state, graphics -> drawText(graphics, state, text, x, y));
    }

    /**
     * 使用当前字体绘制文本.
     *
     * @param text 文本
     * @param x x 坐标
     * @param y y 坐标(基线)
     */
    public void drawString(String text, double x, double y) {
        if (disposed || text == null || text.isEmpty()) {
            return;
        }
        DrawState state = captureState();
        submit(state, graphics -> drawText(graphics, state, text, x, y));
    }

    @Override
    public void drawArc(int x, int y, int width, int height, int startAngle, int arcAngle) {
        if (disposed) {
            return;
        }
        DrawState state = captureState();
        submit(state, graphics -> {
            configureStroke(graphics, state);
            graphics.strokeArc(x, y, width, height, startAngle, arcAngle, ArcType.OPEN);
        });
    }

    @Override
    public void fillArc(int x, int y, int width, int height, int startAngle, int arcAngle) {
        if (disposed) {
            return;
        }
        DrawState state = captureState();
        submit(state, graphics -> {
            configureFill(graphics, state);
            graphics.fillArc(x, y, width, height, startAngle, arcAngle, ArcType.ROUND);
        });
    }

    @Override
    public void translate(double x, double y) {
        transform.translate(x, y);
    }

    @Override
    public void scale(double x, double y) {
        transform.scale(x, y);
    }

    @Override
    public void rotate(double theta, double x, double y) {
        transform.rotate(theta, x, y);
    }

    @Override
    public void rotate(double theta) {
        transform.rotate(theta);
    }

    @Override
    public void drawImage(Image image, int x, int y) {
        if (disposed || !(image instanceof ImageFx source)) {
            return;
        }
        DrawState state = captureState();
        submit(state, graphics -> {
            WritableImage sourceImage = source.flushAndSnapshotOnFx();
            if (sourceImage == null) {
                return;
            }
            graphics.setImageSmoothing(state.imageSmoothing);
            graphics.setGlobalAlpha(state.alpha);
            graphics.drawImage(sourceImage, x, y);
        });
    }

    @Override
    public void drawImage(Image image, GAffineTransform imageTransform) {
        if (disposed || imageTransform == null || !(image instanceof ImageFx source)) {
            return;
        }
        FxAffineTransform combined = transform.copy();
        combined.concatenate(imageTransform);
        DrawState state = captureState(combined);
        submit(state, graphics -> {
            WritableImage sourceImage = source.flushAndSnapshotOnFx();
            if (sourceImage == null) {
                return;
            }
            graphics.setImageSmoothing(state.imageSmoothing);
            graphics.setGlobalAlpha(state.alpha);
            graphics.drawImage(sourceImage, 0, 0);
        });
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
        clipDevicePath = null;
    }

    /**
     * 以当前变换后的路径设置裁剪区域.
     *
     * @param shape 裁剪形状
     */
    public void clip(GShape shape) {
        if (shape == null) {
            clipDevicePath = null;
            return;
        }
        clipDevicePath = PathData.fromShape(shape).transformed(transform);
    }

    /**
     * 以当前变换后的矩形设置裁剪区域.
     *
     * @param x 左上角 x
     * @param y 左上角 y
     * @param width 宽度
     * @param height 高度
     */
    public void clipRect(double x, double y, double width, double height) {
        FxRectangle2D rectangle = new FxRectangle2D(x, y, width, height);
        clipDevicePath = PathData.fromShape(rectangle).transformed(transform);
    }

    /**
     * 清除裁剪区域.
     */
    public void clearClip() {
        clipDevicePath = null;
    }

    private DrawState captureState() {
        return captureState(transform.copy());
    }

    private DrawState captureState(FxAffineTransform capturedTransform) {
        GBasicStroke currentStroke = getStroke();
        Font currentFont = getFont();
        javafx.scene.text.Font fxFont = currentFont instanceof FontFx
                ? ((FontFx) currentFont).getFxFont()
                : FontFactoryJavaFx.createDefaultFont().getFxFont();
        int interpolation = getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        boolean smoothing = interpolation != RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR;
        return new DrawState(
                capturedTransform,
                FxColorUtil.toFxColor(color),
                alpha,
                StrokeData.copyOf(currentStroke),
                fxFont,
                clipDevicePath,
                smoothing);
    }

    private void submit(DrawState state, Consumer<GraphicsContext> action) {
        target.submit(graphics -> {
            graphics.save();
            try {
                applyClip(graphics, state.clipDevicePath);
                applyTransform(graphics, state.transform);
                action.accept(graphics);
            } finally {
                graphics.restore();
            }
        });
    }

    private static void applyClip(GraphicsContext graphics, PathData clip) {
        if (clip == null || clip.isEmpty()) {
            return;
        }
        graphics.setTransform(1, 0, 0, 1, 0, 0);
        graphics.beginPath();
        clip.appendTo(graphics);
        graphics.setFillRule(clip.getFillRule());
        graphics.clip();
    }

    private static void applyTransform(GraphicsContext graphics, FxAffineTransform value) {
        graphics.setTransform(
                value.getScaleX(),
                value.getShearY(),
                value.getShearX(),
                value.getScaleY(),
                value.getTranslateX(),
                value.getTranslateY());
    }

    private static void configureFill(GraphicsContext graphics, DrawState state) {
        graphics.setFill(state.color);
        graphics.setGlobalAlpha(state.alpha);
    }

    private static void configureStroke(GraphicsContext graphics, DrawState state) {
        graphics.setStroke(state.color);
        graphics.setGlobalAlpha(state.alpha);
        state.strokeData.apply(graphics);
    }

    private static void drawPath(GraphicsContext graphics, PathData path, boolean fill) {
        graphics.beginPath();
        path.appendTo(graphics);
        graphics.setFillRule(path.getFillRule());
        if (fill) {
            graphics.fill();
        } else {
            graphics.stroke();
        }
    }

    private static void drawText(
            GraphicsContext graphics, DrawState state, String text, double x, double y) {
        configureFill(graphics, state);
        graphics.setFont(state.font);
        graphics.setTextAlign(TextAlignment.LEFT);
        graphics.setTextBaseline(VPos.BASELINE);
        graphics.fillText(text, x, y);
    }

    private static StrokeLineCap toLineCap(int cap) {
        switch (cap) {
            case GBasicStroke.CAP_ROUND:
                return StrokeLineCap.ROUND;
            case GBasicStroke.CAP_SQUARE:
                return StrokeLineCap.SQUARE;
            case GBasicStroke.CAP_BUTT:
            default:
                return StrokeLineCap.BUTT;
        }
    }

    private static StrokeLineJoin toLineJoin(int join) {
        switch (join) {
            case GBasicStroke.JOIN_ROUND:
                return StrokeLineJoin.ROUND;
            case GBasicStroke.JOIN_BEVEL:
                return StrokeLineJoin.BEVEL;
            case GBasicStroke.JOIN_MITER:
            default:
                return StrokeLineJoin.MITER;
        }
    }

    /**
     * 绘制状态快照, 保证非 FX 线程排队执行时参数不变.
     */
    private static final class DrawState {

        private final FxAffineTransform transform;
        private final Color color;
        private final double alpha;
        private final StrokeData strokeData;
        private final javafx.scene.text.Font font;
        private final PathData clipDevicePath;
        private final boolean imageSmoothing;

        DrawState(
                FxAffineTransform transform,
                Color color,
                double alpha,
                StrokeData strokeData,
                javafx.scene.text.Font font,
                PathData clipDevicePath,
                boolean imageSmoothing) {
            this.transform = transform;
            this.color = color;
            this.alpha = alpha;
            this.strokeData = strokeData;
            this.font = font;
            this.clipDevicePath = clipDevicePath;
            this.imageSmoothing = imageSmoothing;
        }
    }

    /**
     * 不可变描边参数快照.
     */
    private static final class StrokeData {

        private final double width;
        private final int cap;
        private final int join;
        private final double miterLimit;
        private final double[] dashes;

        private StrokeData(double width, int cap, int join, double miterLimit, double[] dashes) {
            this.width = width;
            this.cap = cap;
            this.join = join;
            this.miterLimit = miterLimit;
            this.dashes = dashes;
        }

        static StrokeData copyOf(GBasicStroke stroke) {
            if (stroke == null) {
                return new StrokeData(1.0, GBasicStroke.CAP_SQUARE, GBasicStroke.JOIN_MITER, 10.0, null);
            }
            double[] source = stroke.getDashArray();
            double[] copy = source == null ? null : source.clone();
            return new StrokeData(
                    stroke.getLineWidth(),
                    stroke.getEndCap(),
                    stroke.getLineJoin(),
                    stroke.getMiterLimit(),
                    copy);
        }

        void apply(GraphicsContext graphics) {
            graphics.setLineWidth(Math.max(0.0, width));
            graphics.setLineCap(toLineCap(cap));
            graphics.setLineJoin(toLineJoin(join));
            graphics.setMiterLimit(miterLimit > 0.0 ? miterLimit : 10.0);
            if (dashes != null && dashes.length > 0) {
                graphics.setLineDashes(dashes);
            } else {
                graphics.setLineDashes();
            }
        }
    }
}
