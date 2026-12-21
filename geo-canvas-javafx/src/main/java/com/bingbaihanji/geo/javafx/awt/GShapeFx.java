package com.bingbaihanji.geo.javafx.awt;

import com.bingbaihanji.geo.common.awt.GAffineTransform;
import com.bingbaihanji.geo.common.awt.GPathIterator;
import com.bingbaihanji.geo.common.awt.GRectangle;
import com.bingbaihanji.geo.common.awt.GRectangle2D;
import com.bingbaihanji.geo.common.awt.GShape;
import com.bingbaihanji.geo.ggbjdk.java.awt.geom.GeneralPath;
import com.bingbaihanji.geo.ggbjdk.java.awt.geom.Path2D;
import com.bingbaihanji.geo.ggbjdk.java.awt.geom.Rectangle2D;
import com.bingbaihanji.geo.ggbjdk.java.awt.geom.Shape;

/**
 * 通用形状包装: 把任意 ggbjdk {@link Shape} 适配为 {@link GShape}.
 */
public class GShapeFx implements GShape, GgbShapeProvider {

    private final Shape impl;

    public GShapeFx(GShape impl) {
        this.impl = toGgbShape(impl);
    }

    @Override
    public Shape getGgbShape() {
        return impl;
    }

    /**
     * 把跨平台形状转换为 ggbjdk 纯 Java 形状.
     *
     * @param s 跨平台形状
     * @return 底层几何形状, 非 ggbjdk 形状时按路径拷贝
     */
    static Shape toGgbShape(GShape s) {
        if (s == null) {
            return null;
        }
        if (s instanceof Shape) {
            return (Shape) s;
        }
        if (s instanceof GgbShapeProvider) {
            return ((GgbShapeProvider) s).getGgbShape();
        }
        int rule = s.getPathIterator(null).getWindingRule();
        GeneralPath path = new GeneralPath(rule);
        copyPath(s, path);
        return path;
    }

    /**
     * @param r 跨平台矩形 (可为 null)
     * @return 底层纯 Java 矩形
     */
    static Rectangle2D toGgbRect(GRectangle2D r) {
        if (r == null) {
            return null;
        }
        if (r instanceof GgbShapeProvider
                && ((GgbShapeProvider) r).getGgbShape() instanceof Rectangle2D) {
            return (Rectangle2D) ((GgbShapeProvider) r).getGgbShape();
        }
        if (r instanceof Rectangle2D) {
            return (Rectangle2D) r;
        }
        return new Rectangle2D.Double(r.getX(), r.getY(), r.getWidth(), r.getHeight());
    }

    /**
     * 把形状路径追加到给定 {@link Path2D}.
     *
     * @param s 跨平台形状
     * @param path 目标路径
     */
    static void copyPath(GShape s, Path2D path) {
        GPathIterator it = s.getPathIterator(null);
        double[] coords = new double[6];
        while (!it.isDone()) {
            int type = it.currentSegment(coords);
            switch (type) {
                case GPathIterator.SEG_MOVETO:
                    path.moveTo(coords[0], coords[1]);
                    break;
                case GPathIterator.SEG_LINETO:
                    path.lineTo(coords[0], coords[1]);
                    break;
                case GPathIterator.SEG_QUADTO:
                    path.quadTo(coords[0], coords[1], coords[2], coords[3]);
                    break;
                case GPathIterator.SEG_CUBICTO:
                    path.curveTo(coords[0], coords[1], coords[2], coords[3], coords[4], coords[5]);
                    break;
                case GPathIterator.SEG_CLOSE:
                    path.closePath();
                    break;
                default:
                    break;
            }
            it.next();
        }
    }

    @Override
    public boolean intersects(int x, int y, int w, int h) {
        return impl.intersects(x, y, w, h);
    }

    @Override
    public boolean contains(int x, int y) {
        return impl.contains(x, y);
    }

    @Override
    public GRectangle getBounds() {
        return new GRectangleFx(impl.getBounds());
    }

    @Override
    public GRectangle2D getBounds2D() {
        return new GRectangle2DFx(impl.getBounds2D());
    }

    @Override
    public boolean contains(GRectangle2D rectangle) {
        return impl.contains(toGgbRect(rectangle));
    }

    @Override
    public boolean contains(double x, double y) {
        return impl.contains(x, y);
    }

    @Override
    public GPathIterator getPathIterator(GAffineTransform affineTransform) {
        return new GPathIteratorFx(impl.getPathIterator(GAffineTransformFx.getImpl(affineTransform)));
    }

    @Override
    public boolean intersects(double x, double y, double w, double h) {
        return impl.intersects(x, y, w, h);
    }

    @Override
    public boolean intersects(GRectangle2D r) {
        return impl.intersects(toGgbRect(r));
    }
}
