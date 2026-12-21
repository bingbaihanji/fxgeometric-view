package com.bingbaihanji.geo.javafx.awt;

import com.bingbaihanji.geo.ggbjdk.java.awt.geom.Shape;

/**
 * 内部辅助接口: 暴露底层 ggbjdk 纯 Java 几何形状, 用于几何运算与裁剪.
 */
interface GgbShapeProvider {

    /**
     * @return 底层纯 Java 几何形状
     */
    Shape getGgbShape();
}
