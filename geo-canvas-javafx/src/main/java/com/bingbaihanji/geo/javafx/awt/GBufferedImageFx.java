package com.bingbaihanji.geo.javafx.awt;

import java.io.ByteArrayOutputStream;
import java.util.Base64;

import com.bingbaihanji.geo.common.awt.GBufferedImage;
import com.bingbaihanji.geo.common.awt.GGraphics2D;
import com.bingbaihanji.geo.javafx.image.FxPngEncoder;

import javafx.scene.canvas.Canvas;
import javafx.scene.image.Image;

/**
 * 离屏缓冲图像实现：以 JavaFX {@link Canvas} 承载绘制，需要作为图片绘制时通过快照转换并使用纯 Java PNG 编码。
 */
public class GBufferedImageFx implements GBufferedImage {

    // PNG data URI 前缀, 与 GBufferedImage 接口约定及桌面实现保持一致
    private static final String PNG_DATA_URI_PREFIX = "data:image/png;base64,";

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

    /**
     * 将当前画布内容编码为带 data URI 前缀的 PNG Base64 字符串, 需在 JavaFX 应用线程调用.
     *
     * @return data:image/png;base64 字符串, 编码失败或图像无效返回 null
     */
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
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            FxPngEncoder.write(img, bos);
            return PNG_DATA_URI_PREFIX + Base64.getEncoder().encodeToString(bos.toByteArray());
        } catch (Exception e) {
            // 快照或纯 Java PNG 编码失败时由调用方按无预览图处理
            return null;
        }
    }
}
