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

import com.bingbaihanji.geo.common.awt.GAlphaComposite;

/**
 * 无头透明度混合实现: 保存 0 到 1 之间的归一化透明度.
 */
public class GgbjdkAlphaComposite implements GAlphaComposite {

    private final double alpha;

    /**
     * @param alpha 透明度
     */
    public GgbjdkAlphaComposite(double alpha) {
        this.alpha = Math.max(0, Math.min(1, alpha));
    }

    /**
     * @return 归一化透明度
     */
    public double getAlpha() {
        return alpha;
    }
}
