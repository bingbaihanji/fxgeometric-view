package com.bingbaihanji.geo.javafx.awt;

/**
 * 内部辅助接口：暴露底层 {@link java.awt.Shape} 几何对象，用于纯几何运算（登记 FB-07）。
 */
interface AwtShapeProvider {

    java.awt.Shape getAwtShape();
}
