package com.bingbaihanji.geo.javafx.awt;

import com.bingbaihanji.geo.ggbjdk.java.awt.geom.Shape;
import com.bingbaihanji.geo.ggbjdk.java.awt.geom.AffineTransform;
import com.bingbaihanji.geo.ggbjdk.java.awt.geom.Area;
import java.util.ArrayDeque;
import java.util.Deque;

import com.bingbaihanji.geo.common.awt.GBasicStroke;
import com.bingbaihanji.geo.common.awt.GBufferedImage;
import com.bingbaihanji.geo.common.awt.GColor;
import com.bingbaihanji.geo.common.awt.GComposite;
import com.bingbaihanji.geo.common.awt.GFont;
import com.bingbaihanji.geo.common.awt.GFontRenderContext;
import com.bingbaihanji.geo.common.awt.GGraphics2D;
import com.bingbaihanji.geo.common.awt.GPaint;
import com.bingbaihanji.geo.common.awt.GPathIterator;
import com.bingbaihanji.geo.common.awt.GShape;
import com.bingbaihanji.geo.common.awt.MyImage;

import javafx.geometry.VPos;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.paint.Paint;
import javafx.scene.shape.FillRule;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;
import javafx.scene.text.TextAlignment;
import javafx.scene.transform.Affine;

/**
 * 基于 JavaFX {@link GraphicsContext} 的 {@link GGraphics2D} 实现。
 * <p>
 * 每次绘制操作前保存上下文、应用变换/裁剪/状态，绘制后恢复，避免状态泄漏。
 */
public class GGraphics2DFx implements GGraphics2D {

    private final GraphicsContext gc;
    private final Runnable modifyHook;

    private Affine transform = new Affine();
    private GColor color = GColor.BLACK;
    private GColor background = GColor.WHITE;
    private GPaint paintOverride;
    private GFont font = new GFontFx("SansSerif", GFont.PLAIN, 12);
    private GBasicStroke stroke = new GBasicStrokeFx(1.0);
    private GComposite composite = new GAlphaCompositeFx(1.0);
    private double globalAlpha = 1.0;
    private Area clip;
    private final Deque<Area> clipStack = new ArrayDeque<>();
    private final Deque<Affine> transformStack = new ArrayDeque<>();
    private boolean interpolation;

    public GGraphics2DFx(GraphicsContext gc) {
        this(gc, null);
    }

    /**
     * @param gc 目标 JavaFX 画布上下文
     * @param modifyHook 每次绘制后回调（用于离屏缓冲图像的脏标记）
     */
    public GGraphics2DFx(GraphicsContext gc, Runnable modifyHook) {
        this.gc = gc;
        this.modifyHook = modifyHook;
    }

    // ------------------------------------------------------------------
    // 绘制核心
    // ------------------------------------------------------------------

    private void begin() {
        gc.save();
        if (clip != null) {
            gc.setTransform(1, 0, 0, 1, 0, 0);
            gc.beginPath();
            appendShape(clip);
            gc.clip();
        }
        gc.setTransform(
                transform.getMxx(), transform.getMyx(), transform.getMxy(),
                transform.getMyy(), transform.getTx(), transform.getTy());
        applyState();
    }

    private void end() {
        gc.restore();
        if (modifyHook != null) {
            modifyHook.run();
        }
    }

    private Paint fxPaint() {
        if (paintOverride instanceof GGradientPaintFx) {
            Paint p = ((GGradientPaintFx) paintOverride).toFxPaint();
            if (p != null) {
                return p;
            }
        } else if (paintOverride instanceof GTexturePaintFx) {
            Paint p = ((GTexturePaintFx) paintOverride).toFxPaint();
            if (p != null) {
                return p;
            }
        }
        return FxColorUtil.toFxColor(color);
    }

    private void applyState() {
        Paint paint = fxPaint();
        gc.setFill(paint);
        gc.setStroke(paint);
        if (stroke != null) {
            gc.setLineWidth(stroke.getLineWidth());
            gc.setLineCap(toLineCap(stroke.getEndCap()));
            gc.setLineJoin(toLineJoin(stroke.getLineJoin()));
            double[] dashes = stroke.getDashArray();
            gc.setLineDashes(dashes == null || dashes.length == 0 ? null : dashes);
        }
        gc.setFont(GFontFx.toFxFont(font));
        gc.setTextAlign(TextAlignment.LEFT);
        gc.setTextBaseline(VPos.BASELINE);
        gc.setGlobalAlpha(Math.max(0, Math.min(1, globalAlpha)));
        gc.setFillRule(FillRule.NON_ZERO);
        gc.setImageSmoothing(interpolation);
    }

    private static StrokeLineCap toLineCap(int cap) {
        switch (cap) {
            case GBasicStroke.CAP_ROUND:
                return StrokeLineCap.ROUND;
            case GBasicStroke.CAP_SQUARE:
                return StrokeLineCap.SQUARE;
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
            default:
                return StrokeLineJoin.MITER;
        }
    }

    private void appendShape(GShape shape) {
        appendShape(GShapeFx.toGgbShape(shape));
    }

    private void appendShape(Shape shape) {
        GPathIterator it = shape.getPathIterator(null);
        double[] c = new double[6];
        while (!it.isDone()) {
            int type = it.currentSegment(c);
            switch (type) {
                case GPathIterator.SEG_MOVETO:
                    gc.moveTo(c[0], c[1]);
                    break;
                case GPathIterator.SEG_LINETO:
                    gc.lineTo(c[0], c[1]);
                    break;
                case GPathIterator.SEG_QUADTO:
                    gc.quadraticCurveTo(c[0], c[1], c[2], c[3]);
                    break;
                case GPathIterator.SEG_CUBICTO:
                    gc.bezierCurveTo(c[0], c[1], c[2], c[3], c[4], c[5]);
                    break;
                case GPathIterator.SEG_CLOSE:
                    gc.closePath();
                    break;
                default:
                    break;
            }
            it.next();
        }
    }

    private AffineTransform toGgbTransform() {
        return new AffineTransform(
                transform.getMxx(), transform.getMyx(), transform.getMxy(),
                transform.getMyy(), transform.getTx(), transform.getTy());
    }

    // ------------------------------------------------------------------
    // GGraphics2D
    // ------------------------------------------------------------------

    @Override
    public void draw(GShape s) {
        begin();
        gc.beginPath();
        appendShape(s);
        gc.stroke();
        end();
    }

    @Override
    public void fill(GShape s) {
        begin();
        gc.beginPath();
        appendShape(s);
        int rule = s.getPathIterator(null).getWindingRule();
        gc.setFillRule(rule == GPathIterator.WIND_EVEN_ODD ? FillRule.EVEN_ODD : FillRule.NON_ZERO);
        gc.fill();
        end();
    }

    @Override
    public void drawImage(GBufferedImage img, int x, int y) {
        if (img instanceof GBufferedImageFx) {
            Image snapshot = ((GBufferedImageFx) img).getSnapshot();
            if (snapshot != null) {
                begin();
                gc.drawImage(snapshot, x, y);
                end();
            }
        }
    }

    @Override
    public void drawImage(MyImage img, int x, int y) {
        Image image = fxImage(img);
        if (image != null) {
            begin();
            gc.drawImage(image, x, y);
            end();
        }
    }

    @Override
    public void drawImage(MyImage img, int dx, int dy, int dw, int dh) {
        Image image = fxImage(img);
        if (image != null) {
            begin();
            gc.drawImage(image, dx, dy, dw, dh);
            end();
        }
    }

    @Override
    public void drawImage(MyImage img, int sx, int sy, int sw, int sh, int dx, int dy, int dw, int dh) {
        Image image = fxImage(img);
        if (image != null) {
            begin();
            gc.drawImage(image, sx, sy, sw, sh, dx, dy, dw, dh);
            end();
        }
    }

    private static Image fxImage(MyImage img) {
        if (img instanceof MyImageFx) {
            return ((MyImageFx) img).getImage();
        }
        return null;
    }

    @Override
    public void drawString(String str, int x, int y) {
        drawString(str, (double) x, (double) y);
    }

    @Override
    public void drawString(String str, double x, double y) {
        if (str == null || str.isEmpty()) {
            return;
        }
        begin();
        gc.fillText(str, x, y);
        end();
    }

    @Override
    public void setComposite(GComposite comp) {
        if (comp != null) {
            composite = comp;
            if (comp instanceof GAlphaCompositeFx) {
                globalAlpha = ((GAlphaCompositeFx) comp).getAlpha();
            }
        }
    }

    @Override
    public void setPaint(GPaint paint) {
        if (paint instanceof GColor) {
            color = (GColor) paint;
            paintOverride = null;
        } else if (paint != null) {
            paintOverride = paint;
        }
    }

    @Override
    public void setStroke(GBasicStroke s) {
        if (s != null) {
            stroke = s;
        }
    }

    @Override
    public void setRenderingHint(int hintKey, int hintValue) {
        // JavaFX 画布默认抗锯齿，无需设置
    }

    @Override
    public void translate(double tx, double ty) {
        transform.appendTranslation(tx, ty);
    }

    @Override
    public void scale(double sx, double sy) {
        transform.appendScale(sx, sy);
    }

    @Override
    public void transform(com.bingbaihanji.geo.common.awt.GAffineTransform tx) {
        if (tx instanceof GAffineTransformFx) {
            transform.append(((GAffineTransformFx) tx).toFxAffine());
        }
    }

    @Override
    public GComposite getComposite() {
        return composite;
    }

    @Override
    public GColor getBackground() {
        return background;
    }

    @Override
    public GFontRenderContext getFontRenderContext() {
        return GFontRenderContextFx.INSTANCE;
    }

    @Override
    public GColor getColor() {
        return color;
    }

    @Override
    public GFont getFont() {
        return font;
    }

    @Override
    public void setFont(GFont font) {
        if (font != null) {
            this.font = font;
        }
    }

    @Override
    public void setColor(GColor color) {
        if (color != null) {
            this.color = color;
            this.paintOverride = null;
        }
    }

    @Override
    public void fillRect(int x, int y, int w, int h) {
        begin();
        gc.fillRect(x, y, w, h);
        end();
    }

    @Override
    public void clearRect(int x, int y, int w, int h) {
        begin();
        gc.clearRect(x, y, w, h);
        end();
    }

    @Override
    public void drawLine(int x1, int y1, int x2, int y2) {
        begin();
        gc.strokeLine(x1, y1, x2, y2);
        end();
    }

    @Override
    public void setClip(GShape shape) {
        if (shape == null) {
            resetClip();
            return;
        }
        Area deviceArea = new Area(toGgbTransform().createTransformedShape(GShapeFx.toGgbShape(shape)));
        if (clip != null) {
            clipStack.push(clip);
            deviceArea.intersect(clip);
        }
        clip = deviceArea;
    }

    @Override
    public void resetClip() {
        if (clipStack.isEmpty()) {
            clip = null;
        } else {
            clip = clipStack.pop();
        }
    }

    @Override
    public void drawRect(int x, int y, int width, int height) {
        begin();
        gc.strokeRect(x, y, width, height);
        end();
    }

    @Override
    public void setClip(double x, double y, double width, double height) {
        GGeneralPathFx path = new GGeneralPathFx();
        path.moveTo(x, y);
        path.lineTo(x + width, y);
        path.lineTo(x + width, y + height);
        path.lineTo(x, y + height);
        path.closePath();
        setClip(path);
    }

    @Override
    public void setClip(double x, double y, double width, double height, boolean saveContext) {
        setClip(x, y, width, height);
    }

    @Override
    public void drawRoundRect(int x, int y, int width, int height, int arcWidth, int arcHeight) {
        begin();
        gc.strokeRoundRect(x, y, width, height, arcWidth, arcHeight);
        end();
    }

    @Override
    public void fillRoundRect(int x, int y, int width, int height, int arcWidth, int arcHeight) {
        begin();
        gc.fillRoundRect(x, y, width, height, arcWidth, arcHeight);
        end();
    }

    @Override
    public void setAntialiasing() {
        interpolation = true;
    }

    @Override
    public void setTransparent() {
        // 透明画布由 clearRect 处理
    }

    @Override
    public Object setInterpolationHint(boolean needsInterpolationRenderingHint) {
        Object old = interpolation;
        interpolation = needsInterpolationRenderingHint;
        return old;
    }

    @Override
    public void resetInterpolationHint(Object oldInterpolationHint) {
        interpolation = oldInterpolationHint instanceof Boolean && (Boolean) oldInterpolationHint;
    }

    @Override
    public void updateCanvasColor() {
        // JavaFX 画布无背景色状态，由 clearRect 处理
    }

    @Override
    public void drawStraightLine(double x1, double y1, double x2, double y2) {
        begin();
        gc.strokeLine(x1, y1, x2, y2);
        end();
    }

    @Override
    public void saveTransform() {
        transformStack.push(new Affine(transform));
    }

    @Override
    public void restoreTransform() {
        if (!transformStack.isEmpty()) {
            transform = transformStack.pop();
        }
    }

    @Override
    public void startGeneralPath() {
        // 与 desktop 实现一致：无需累积路径
    }

    @Override
    public void addStraightLineToGeneralPath(double x1, double y1, double x2, double y2) {
        drawStraightLine(x1, y1, x2, y2);
    }

    @Override
    public void endAndDrawGeneralPath() {
        // 与 desktop 实现一致：线段已在添加时绘制
    }

    @Override
    public void setShadowProperties(
            String color, double shadowOffsetX, double shadowOffsetY, double shadowBlur) {
        // 仅 Web 使用
    }

    @Override
    public void clearShadow() {
        // 仅 Web 使用
    }
}
