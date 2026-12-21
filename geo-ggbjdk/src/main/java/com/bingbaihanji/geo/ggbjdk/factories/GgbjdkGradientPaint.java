/*
 * GeoGebra - Dynamic Mathematics for Everyone
 * Copyright (c) GeoGebra GmbH, Altenbergerstr. 69, 4040 Linz, Austria
 * https://www.geogebra.org
 *
 * This file is licensed by GeoGebra GmbH under the EUPL 1.2 licence and
 * may be used under the EUPL 1.2 in compatible projects (see Article 5
 * and the Appendix of EUPL 1.2 for details).
 * You may obtain a copy of the licence at:
 * https://interoperable-europe.ec.europa.eu/collection/eupl/eupl-text-eupl-12
 *
 * Note: The overall GeoGebra software package is free to use for
 * non-commercial purposes only.
 * See https://www.geogebra.org/license for full licensing details
 */

package com.bingbaihanji.geo.ggbjdk.factories;

import com.bingbaihanji.geo.common.awt.GColor;
import com.bingbaihanji.geo.common.awt.GGradientPaint;

/**
 * 无头线性渐变填充实现: 保存起止点与颜色参数.
 */
public class GgbjdkGradientPaint implements GGradientPaint {

    private final double x1;
    private final double y1;
    private final GColor color1;
    private final double x2;
    private final double y2;
    private final GColor color2;

    /**
     * @param x1 起点横坐标
     * @param y1 起点纵坐标
     * @param color1 起始颜色
     * @param x2 终点横坐标
     * @param y2 终点纵坐标
     * @param color2 终止颜色
     */
    public GgbjdkGradientPaint(
            double x1, double y1, GColor color1, double x2, double y2, GColor color2) {
        this.x1 = x1;
        this.y1 = y1;
        this.color1 = color1;
        this.x2 = x2;
        this.y2 = y2;
        this.color2 = color2;
    }

    public double getX1() {
        return x1;
    }

    public double getY1() {
        return y1;
    }

    public GColor getColor1() {
        return color1;
    }

    public double getX2() {
        return x2;
    }

    public double getY2() {
        return y2;
    }

    public GColor getColor2() {
        return color2;
    }
}
