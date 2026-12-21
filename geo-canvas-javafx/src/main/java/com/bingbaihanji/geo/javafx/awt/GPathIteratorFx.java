package com.bingbaihanji.geo.javafx.awt;

import com.bingbaihanji.geo.common.awt.GPathIterator;

/**
 * 路径迭代器实现: 委托底层纯 Java {@link GPathIterator} (几何运算已去除 AWT 依赖).
 */
public class GPathIteratorFx implements GPathIterator {

    private final GPathIterator impl;

    public GPathIteratorFx(GPathIterator impl) {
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
