package com.bingbaihanji.geo.javafx.awt;

import com.bingbaihanji.geo.common.awt.GPathIterator;

/**
 * 路径迭代器实现：委托 {@link java.awt.geom.PathIterator}（纯几何运算，登记 FB-07）。
 */
public class GPathIteratorFx implements GPathIterator {

    private final java.awt.geom.PathIterator impl;

    public GPathIteratorFx(java.awt.geom.PathIterator impl) {
        this.impl = impl;
    }

    @Override
    public int getWindingRule() {
        return impl.getWindingRule();
    }

    @Override
    public boolean isDone() {
        return impl.isDone();
    }

    @Override
    public void next() {
        impl.next();
    }

    @Override
    public int currentSegment(double[] coords) {
        return impl.currentSegment(coords);
    }
}
