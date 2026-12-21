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

import com.bingbaihanji.geo.common.awt.GBufferedImage;
import com.bingbaihanji.geo.common.awt.GRectangle;
import com.bingbaihanji.geo.common.awt.GTexturePaint;
import com.bingbaihanji.geo.common.awt.MyImage;

/**
 * 无头纹理填充实现: 保存纹理源图像与锚定矩形.
 */
public class GgbjdkTexturePaint implements GTexturePaint {

    private final GBufferedImage bufferedImage;
    private final MyImage myImage;
    private final GRectangle anchorRect;

    /**
     * @param subimage 缓冲图像纹理
     * @param rect 锚定矩形
     */
    public GgbjdkTexturePaint(GBufferedImage subimage, GRectangle rect) {
        this.bufferedImage = subimage;
        this.myImage = null;
        this.anchorRect = rect;
    }

    /**
     * @param subimage 通用图像纹理
     * @param rect 锚定矩形
     */
    public GgbjdkTexturePaint(MyImage subimage, GRectangle rect) {
        this.bufferedImage = null;
        this.myImage = subimage;
        this.anchorRect = rect;
    }

    public GBufferedImage getBufferedImage() {
        return bufferedImage;
    }

    public MyImage getMyImage() {
        return myImage;
    }

    public GRectangle getAnchorRect() {
        return anchorRect;
    }
}
