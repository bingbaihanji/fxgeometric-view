package com.bingbaihanji.geo.javafx.awt;

import com.bingbaihanji.geo.common.awt.GBufferedImage;
import com.bingbaihanji.geo.common.awt.GRectangle;
import com.bingbaihanji.geo.common.awt.GTexturePaint;
import com.bingbaihanji.geo.common.awt.MyImage;

import javafx.scene.image.Image;
import javafx.scene.paint.ImagePattern;
import javafx.scene.paint.Paint;

/**
 * 纹理填充实现（基于 JavaFX {@link ImagePattern}）。
 */
public class GTexturePaintFx implements GTexturePaint {

    private final GBufferedImage bufferedImage;
    private final MyImage myImage;
    private final GRectangle anchorRect;

    public GTexturePaintFx(GBufferedImage subimage, GRectangle rect) {
        this.bufferedImage = subimage;
        this.myImage = null;
        this.anchorRect = rect;
    }

    public GTexturePaintFx(MyImage subimage, GRectangle rect) {
        this.bufferedImage = null;
        this.myImage = subimage;
        this.anchorRect = rect;
    }

    /**
     * @return JavaFX 图片填充（无可用图片时返回 null）
     */
    public Paint toFxPaint() {
        Image image = null;
        if (bufferedImage instanceof GBufferedImageFx) {
            image = ((GBufferedImageFx) bufferedImage).getSnapshot();
        } else if (myImage instanceof MyImageFx) {
            image = ((MyImageFx) myImage).getImage();
        }
        if (image == null) {
            return null;
        }
        double x = anchorRect == null ? 0 : anchorRect.getX();
        double y = anchorRect == null ? 0 : anchorRect.getY();
        double w = anchorRect == null ? image.getWidth() : anchorRect.getWidth();
        double h = anchorRect == null ? image.getHeight() : anchorRect.getHeight();
        if (w <= 0 || h <= 0) {
            return null;
        }
        return new ImagePattern(image, x, y, w, h, false);
    }
}
