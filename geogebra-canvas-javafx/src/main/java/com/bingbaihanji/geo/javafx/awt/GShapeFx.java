package com.bingbaihanji.geo.javafx.awt;

import java.awt.Shape;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;

import com.bingbaihanji.geo.common.awt.GAffineTransform;
import com.bingbaihanji.geo.common.awt.GPathIterator;
import com.bingbaihanji.geo.common.awt.GRectangle;
import com.bingbaihanji.geo.common.awt.GRectangle2D;
import com.bingbaihanji.geo.common.awt.GShape;

/**
 * 通用形状包装：把任意 {@link Shape} 适配为 {@link GShape}。
 */
public class GShapeFx implements GShape, AwtShapeProvider {

    private final Shape impl;

    public GShapeFx(Shape impl) {
        this.impl = impl;
    }

    @Override
    public Shape getAwtShape() {
        return impl;
    }

    /**
     * @param s 跨平台形状
     * @return 底层几何形状（纯数学运算，登记 FB-07）
     */
    static Shape toAwtShape(GShape s) {
        if (s == null) {
            return null;
        }
        if (s instanceof AwtShapeProvider) {
            return ((AwtShapeProvider) s).getAwtShape();
        }
        Path2D.Double path = new Path2D.Double();
        copyPath(s, path);
        return path;
    }

    /**
     * @param r 跨平台矩形（可为 null）
     * @return 底层 AWT 矩形
     */
    static Rectangle2D toAwtRect(GRectangle2D r) {
        if (r == null) {
            return null;
        }
        if (r instanceof AwtShapeProvider && ((AwtShapeProvider) r).getAwtShape() instanceof Rectangle2D) {
            return (Rectangle2D) ((AwtShapeProvider) r).getAwtShape();
        }
        return new Rectangle2D.Double(r.getX(), r.getY(), r.getWidth(), r.getHeight());
    }

    /**
     * 把形状路径追加到给定 {@link Path2D}。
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
        return impl.contains(toAwtRect(rectangle));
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
        return impl.intersects(toAwtRect(r));
    }
}
