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

import com.bingbaihanji.geo.common.awt.GFontRenderContext;

/**
 * 无头字体渲染上下文: 不携带额外度量信息, 使用单例即可.
 */
public class GgbjdkFontRenderContext implements GFontRenderContext {

    public static final GgbjdkFontRenderContext INSTANCE = new GgbjdkFontRenderContext();

    @Override
    public String toString() {
        return "GgbjdkFontRenderContext";
    }
}
