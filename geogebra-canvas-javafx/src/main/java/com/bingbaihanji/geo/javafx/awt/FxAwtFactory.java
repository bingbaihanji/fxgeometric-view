package com.bingbaihanji.geo.javafx.awt;

import com.bingbaihanji.geo.common.awt.AwtFactory;
import com.bingbaihanji.geo.common.awt.GAffineTransform;
import com.bingbaihanji.geo.common.awt.GAlphaComposite;
import com.bingbaihanji.geo.common.awt.GArc2D;
import com.bingbaihanji.geo.common.awt.GArea;
import com.bingbaihanji.geo.common.awt.GBasicStroke;
import com.bingbaihanji.geo.common.awt.GBufferedImage;
import com.bingbaihanji.geo.common.awt.GColor;
import com.bingbaihanji.geo.common.awt.GDimension;
import com.bingbaihanji.geo.common.awt.GEllipse2DDouble;
import com.bingbaihanji.geo.common.awt.GFont;
import com.bingbaihanji.geo.common.awt.GFontRenderContext;
import com.bingbaihanji.geo.common.awt.GGeneralPath;
import com.bingbaihanji.geo.common.awt.GGradientPaint;
import com.bingbaihanji.geo.common.awt.GLine2D;
import com.bingbaihanji.geo.common.awt.GPaint;
import com.bingbaihanji.geo.common.awt.GQuadCurve2D;
import com.bingbaihanji.geo.common.awt.GRectangle;
import com.bingbaihanji.geo.common.awt.GRectangle2D;
import com.bingbaihanji.geo.common.awt.GRoundRectangle2D;
import com.bingbaihanji.geo.common.awt.GShape;
import com.bingbaihanji.geo.common.awt.MyImage;
import com.bingbaihanji.geo.common.awt.font.GTextLayout;

/**
 * JavaFX 平台的 {@link AwtFactory} 实现：几何对象为 JavaFX/纯 Java 实现，离屏绘制基于 JavaFX Canvas。
 */
public class FxAwtFactory extends AwtFactory {

    @Override
    public GAffineTransform newAffineTransform() {
        return new GAffineTransformFx();
    }

    @Override
    public GRectangle2D newRectangle2D() {
        return new GRectangle2DFx();
    }

    @Override
    public GRectangle newRectangle(int x, int y, int width, int height) {
        return new GRectangleFx(x, y, width, height);
    }

    @Override
    public GRoundRectangle2D newRoundRectangle2D() {
        return new GRoundRectangle2DFx();
    }

    @Override
    public GBufferedImage newBufferedImage(int pixelWidth, int pixelHeight, double pixelRatio) {
        return new GBufferedImageFx(pixelWidth, pixelHeight);
    }

    @Override
    public GBufferedImage createBufferedImage(int width, int height, boolean transparency) {
        return new GBufferedImageFx(width, height);
    }

    @Override
    public GDimension newDimension(int width, int height) {
        return new GDimensionFx(width, height);
    }

    @Override
    public GRectangle newRectangle(int width, int height) {
        return new GRectangleFx(width, height);
    }

    @Override
    public GRectangle newRectangle() {
        return new GRectangleFx();
    }

    @Override
    public GGeneralPath newGeneralPath() {
        return new GGeneralPathFx();
    }

    @Override
    public GBasicStroke newMyBasicStroke(double f) {
        return new GBasicStrokeFx(f, GBasicStroke.CAP_ROUND, GBasicStroke.JOIN_ROUND);
    }

    @Override
    public GBasicStroke newBasicStroke(double f, int cap, int join) {
        return new GBasicStrokeFx(f, cap, join);
    }

    @Override
    public GBasicStroke newBasicStroke(
            double width, int endCap, int lineJoin, double miterLimit, double[] dash) {
        return new GBasicStrokeFx(width, endCap, lineJoin, miterLimit, dash);
    }

    @Override
    public GBasicStroke newBasicStroke(double f) {
        return new GBasicStrokeFx(f);
    }

    @Override
    public GLine2D newLine2D() {
        return new GLine2DFx();
    }

    @Override
    public GRectangle newRectangle(GRectangle bb) {
        return new GRectangleFx(bb);
    }

    @Override
    public GEllipse2DDouble newEllipse2DDouble() {
        return new GEllipse2DFx();
    }

    @Override
    public GEllipse2DDouble newEllipse2DDouble(double x, double y, double width, double height) {
        return new GEllipse2DFx(x, y, width, height);
    }

    @Override
    public GArc2D newArc2D() {
        return new GArc2DFx();
    }

    @Override
    public GQuadCurve2D newQuadCurve2D() {
        return new GQuadCurve2DFx();
    }

    @Override
    public GArea newArea() {
        return new GAreaFx();
    }

    @Override
    public GArea newArea(GShape shape) {
        return new GAreaFx(shape);
    }

    @Override
    public GGeneralPath newGeneralPath(int rule) {
        return new GGeneralPathFx(rule);
    }

    @Override
    public GTextLayout newTextLayout(String string, GFont fontLine, GFontRenderContext frc) {
        return new GTextLayoutFx(string, fontLine);
    }

    @Override
    public GAlphaComposite newAlphaComposite(double alpha) {
        return new GAlphaCompositeFx(alpha);
    }

    @Override
    public GBasicStroke newBasicStrokeJoinMitre(double f) {
        return new GBasicStrokeFx(f, GBasicStroke.CAP_SQUARE, GBasicStroke.JOIN_MITER);
    }

    @Override
    public GGradientPaint newGradientPaint(
            double x1, double y1, GColor color1, double x2, double y2, GColor color2) {
        return new GGradientPaintFx(x1, y1, color1, x2, y2, color2);
    }

    @Override
    public GPaint newTexturePaint(GBufferedImage subimage, GRectangle rect) {
        return new GTexturePaintFx(subimage, rect);
    }

    @Override
    public GPaint newTexturePaint(MyImage subimage, GRectangle rect) {
        return new GTexturePaintFx(subimage, rect);
    }

    @Override
    public GFont newFont(String name, int style, double size) {
        return new GFontFx(name, style, size);
    }
}
