package com.himamis.retex.renderer.javafx.graphics;

import com.bingbaihanji.geo.common.awt.GBasicStroke;
import com.bingbaihanji.geo.common.awt.GShape;

/**
 * 纯数据描边定义: 仅保存线宽, 端点, 连接与虚线参数, 供 JavaFX GraphicsContext 描边使用.
 */
public class BasicStrokeFx implements GBasicStroke {

    private final double lineWidth;
    private final int endCap;
    private final int lineJoin;
    private final double miterLimit;
    private final double[] dashArray;

    /**
     * 创建默认描边.
     *
     * @param width 线宽
     */
    public BasicStrokeFx(double width) {
        this(width, CAP_SQUARE, JOIN_MITER, 10.0, null);
    }

    /**
     * 创建描边.
     *
     * @param width 线宽
     * @param cap 端点样式
     * @param join 连接样式
     */
    public BasicStrokeFx(double width, int cap, int join) {
        this(width, cap, join, 10.0, null);
    }

    /**
     * 创建带虚线参数的描边.
     *
     * @param width 线宽
     * @param cap 端点样式
     * @param join 连接样式
     * @param miterLimit 斜接限制
     * @param dashes 虚线数组
     */
    public BasicStrokeFx(double width, int cap, int join, double miterLimit, double[] dashes) {
        this.lineWidth = width;
        this.endCap = cap;
        this.lineJoin = join;
        this.miterLimit = miterLimit;
        this.dashArray = dashes == null ? null : dashes.clone();
    }

    @Override
    public GShape createStrokedShape(GShape shape, int capacity) {
        // retex 渲染路径直接通过 GraphicsContext 描边, 轮廓膨胀不参与公式绘制
        return shape;
    }

    @Override
    public int getEndCap() {
        return endCap;
    }

    @Override
    public double getMiterLimit() {
        return miterLimit;
    }

    @Override
    public int getLineJoin() {
        return lineJoin;
    }

    @Override
    public double getLineWidth() {
        return lineWidth;
    }

    @Override
    public double[] getDashArray() {
        return dashArray == null ? null : dashArray.clone();
    }
}
