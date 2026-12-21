package com.bingbaihanji.geo.javafx.awt;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.Base64;

import javax.imageio.ImageIO;

import com.bingbaihanji.geo.common.awt.GBufferedImage;
import com.bingbaihanji.geo.common.awt.GGraphics2D;

import javafx.scene.canvas.Canvas;
import javafx.scene.image.Image;
import javafx.scene.image.PixelReader;

/**
 * 离屏缓冲图像实现：以 JavaFX {@link Canvas} 承载绘制，需要作为图片绘制时通过快照转换（登记 FB-03 图片编解码）。
 */
public class GBufferedImageFx implements GBufferedImage {

    private final int width;
    private final int height;
    private final Canvas canvas;
    private GGraphics2DFx graphics;
    private Image snapshot;
    private boolean dirty = true;

    public GBufferedImageFx(int width, int height) {
        this.width = Math.max(0, width);
        this.height = Math.max(0, height);
        this.canvas = new Canvas(this.width, this.height);
    }

    public Canvas getCanvas() {
        return canvas;
    }

    @Override
    public int getWidth() {
        return width;
    }

    @Override
    public int getHeight() {
        return height;
    }

    @Override
    public GGraphics2D createGraphics() {
        if (graphics == null) {
            graphics = new GGraphics2DFx(canvas.getGraphicsContext2D(), () -> dirty = true);
        }
        return graphics;
    }

    /**
     * @return 当前内容的 JavaFX 快照（需在 JavaFX 应用线程调用）
     */
    Image getSnapshot() {
        if (snapshot == null || dirty) {
            snapshot = canvas.snapshot(null, null);
            dirty = false;
        }
        return snapshot;
    }

    void markDirty() {
        dirty = true;
    }

    @Override
    public GBufferedImage getSubimage(int x, int y, int w, int h) {
        GBufferedImageFx sub = new GBufferedImageFx(w, h);
        GGraphics2D g = sub.createGraphics();
        Image src = getSnapshot();
        if (src != null) {
            g.drawImage(new MyImageFx(src), x, y, w, h, 0, 0, w, h);
        }
        return sub;
    }

    @Override
    public void flush() {
        snapshot = null;
        dirty = true;
    }

    @Override
    public String getBase64() {
        Image img = getSnapshot();
        if (img == null) {
            return null;
        }
        int w = (int) Math.round(img.getWidth());
        int h = (int) Math.round(img.getHeight());
        if (w <= 0 || h <= 0) {
            return null;
        }
        try {
            BufferedImage bi = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            PixelReader reader = img.getPixelReader();
            int[] pixels = new int[w * h];
            for (int yy = 0; yy < h; yy++) {
                for (int xx = 0; xx < w; xx++) {
                    pixels[yy * w + xx] = reader.getArgb(xx, yy);
                }
            }
            bi.setRGB(0, 0, w, h, pixels, 0, w);
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            ImageIO.write(bi, "png", bos);
            return Base64.getEncoder().encodeToString(bos.toByteArray());
        } catch (Exception e) {
            return null;
        }
    }
}
