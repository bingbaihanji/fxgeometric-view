package com.bingbaihanji.geo.javafx.awt;

import com.bingbaihanji.geo.common.awt.GAlphaComposite;

/**
 * 透明度混合实现。
 */
public class GAlphaCompositeFx implements GAlphaComposite {

    private final double alpha;

    public GAlphaCompositeFx(double alpha) {
        this.alpha = Math.max(0, Math.min(1, alpha));
    }

    public double getAlpha() {
        return alpha;
    }
}
