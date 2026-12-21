package com.bingbaihanji.geo.javafx.awt;

import java.awt.BasicStroke;

import com.bingbaihanji.geo.common.awt.AwtFactory;
import com.bingbaihanji.geo.common.awt.GBasicStroke;
import com.bingbaihanji.geo.common.awt.GShape;

/**
 * 描边实现：描边参数与轮廓计算基于 {@link BasicStroke}（轮廓生成登记 FB-07）。
 */
public class GBasicStrokeFx implements GBasicStroke {

    private final BasicStroke impl;

    public GBasicStrokeFx(double width) {
        this.impl = new BasicStroke((float) width);
    }

    public GBasicStrokeFx(double width, int cap, int join) {
        this.impl = new BasicStroke((float) width, cap, join);
    }

    public GBasicStrokeFx(double width, int endCap, int lineJoin, double miterLimit, double[] dash) {
        this.impl = new BasicStroke(
                (float) width, endCap, lineJoin, (float) miterLimit, AwtFactory.doubleToFloat(dash), 0f);
    }

    public BasicStroke getImpl() {
        return impl;
    }

    @Override
    public GShape createStrokedShape(GShape shape, int capacity) {
        return new GShapeFx(impl.createStrokedShape(GShapeFx.toAwtShape(shape)));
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
        return AwtFactory.floatToDouble(impl.getDashArray());
    }
}
