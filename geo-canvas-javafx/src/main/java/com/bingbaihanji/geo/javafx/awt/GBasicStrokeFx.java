package com.bingbaihanji.geo.javafx.awt;

import com.bingbaihanji.geo.common.awt.GBasicStroke;
import com.bingbaihanji.geo.common.awt.GPoint2D;
import com.bingbaihanji.geo.common.awt.GShape;
import com.bingbaihanji.geo.ggbjdk.java.awt.DefaultBasicStroke;
import com.bingbaihanji.geo.ggbjdk.java.awt.geom.Path2D;

/**
 * 描边实现: 描边参数与轮廓计算基于 ggbjdk 纯 Java {@link DefaultBasicStroke}.
 */
public class GBasicStrokeFx implements GBasicStroke {

    private final DefaultBasicStroke impl;

    public GBasicStrokeFx(double width) {
        this.impl = new DefaultBasicStroke(width);
    }

    public GBasicStrokeFx(double width, int cap, int join) {
        this.impl = new DefaultBasicStroke(width, cap, join);
    }

    public GBasicStrokeFx(double width, int endCap, int lineJoin, double miterLimit, double[] dash) {
        this.impl = new DefaultBasicStroke(width, endCap, lineJoin, miterLimit, dash);
    }

    public DefaultBasicStroke getImpl() {
        return impl;
    }

    @Override
    public GShape createStrokedShape(GShape shape, int capacity) {
        GShape ggbShape = GShapeFx.toGgbShape(shape);
        if (ggbShape instanceof Path2D) {
            GPoint2D current = ((Path2D) ggbShape).getCurrentPoint();
            if (current != null && Double.isNaN(current.getX())) {
                return new GShapeFx(ggbShape);
            }
        }
        return new GShapeFx(impl.createStrokedShape(ggbShape, capacity));
    }

    @Override
    public int getEndCap() {
        return impl.getEndCap();
    }

    @Override
    public double getMiterLimit() {
        return impl.getMiterLimit();
    }

    @Override
    public int getLineJoin() {
        return impl.getLineJoin();
    }

    @Override
    public double getLineWidth() {
        return impl.getLineWidth();
    }

    @Override
    public double[] getDashArray() {
        return impl.getDashArray();
    }
}
