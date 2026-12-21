package com.himamis.retex.renderer.javafx.graphics;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.himamis.retex.renderer.javafx.FxPlatform;
import com.himamis.retex.renderer.share.platform.graphics.Graphics2DInterface;
import com.himamis.retex.renderer.share.platform.graphics.Image;

import javafx.scene.SnapshotParameters;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.PixelFormat;
import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;
import javafx.scene.paint.Color;

/**
 * JavaFX 图像实现: 使用 Canvas 离屏绘制并缓存 WritableImage 快照.
 * <p>
 * JavaFX 线程直接执行绘制并生成快照; 非 FX 线程绘制时先排队, 在获取快照时同步派发到 FX 线程.
 * 工具包不可用, 超时或绘制异常时安全降级为空图, 不向绘制/导出路径抛出异常.
 */
public class ImageFx implements Image {

    private static final Logger LOGGER = Logger.getLogger(ImageFx.class.getName());

    private final int width;
    private final int height;
    private final int type;
    private final Object lock = new Object();
    private final Deque<Consumer<GraphicsContext>> pending = new ArrayDeque<>();
    private Canvas canvas;
    private GraphicsContext graphicsContext;
    private volatile javafx.scene.image.Image initialImage;
    private WritableImage snapshot;
    private boolean dirty = true;

    /**
     * 创建离屏图像.
     *
     * @param width 宽度(像素)
     * @param height 高度(像素)
     * @param type 图像类型
     */
    public ImageFx(int width, int height, int type) {
        this.width = Math.max(1, width);
        this.height = Math.max(1, height);
        this.type = type;
    }

    /**
     * 使用已有 JavaFX 图像内容初始化离屏图像.
     *
     * @param source 初始图像内容
     */
    public void setInitialImage(javafx.scene.image.Image source) {
        this.initialImage = source;
        synchronized (lock) {
            dirty = true;
            snapshot = null;
        }
    }

    @Override
    public int getWidth() {
        return width;
    }

    @Override
    public int getHeight() {
        return height;
    }

    /**
     * @return 图像类型
     */
    public int getType() {
        return type;
    }

    @Override
    public Graphics2DInterface createGraphics2D() {
        return new Graphics2DInterfaceFx(this);
    }

    /**
     * 提交一段在 JavaFX 图形上下文上执行的绘制操作.
     *
     * @param operation 绘制操作
     */
    void submit(Consumer<GraphicsContext> operation) {
        if (operation == null) {
            return;
        }
        if (FxPlatform.isFxThread()) {
            try {
                ensureCanvasOnFx();
                applyInitialImageOnFx();
                operation.accept(graphicsContext);
            } catch (Throwable error) {
                LOGGER.log(Level.FINE, "JavaFX 图形上下文绘制失败", error);
            }
            synchronized (lock) {
                dirty = true;
                snapshot = null;
            }
            return;
        }
        synchronized (lock) {
            pending.add(operation);
            dirty = true;
            snapshot = null;
        }
    }

    /**
     * 获取 JavaFX 图像: 在 FX 线程处理队列并缓存快照, 其他线程同步调度.
     *
     * @return WritableImage 快照, 调度失败时返回降级透明空图, 仍失败时返回 null
     */
    public WritableImage getWritableImage() {
        WritableImage cached = cachedSnapshot();
        if (cached != null) {
            return cached;
        }
        WritableImage result;
        if (FxPlatform.isFxThread()) {
            result = flushAndSnapshotOnFx();
        } else {
            result = FxPlatform.callOnFx(this::flushAndSnapshotOnFx, null);
        }
        if (result != null) {
            return result;
        }
        LOGGER.fine("JavaFX 图像快照不可用, 返回降级空图");
        return createEmptyImage();
    }

    /**
     * 获取当前像素的 ARGB 值数组.
     *
     * @return 非预乘 ARGB 像素数组, 快照不可用时返回空数组
     */
    public int[] getPixels() {
        WritableImage image = getWritableImage();
        if (image == null) {
            return new int[0];
        }
        int imageWidth = (int) Math.round(image.getWidth());
        int imageHeight = (int) Math.round(image.getHeight());
        PixelReader reader = image.getPixelReader();
        if (reader == null || imageWidth <= 0 || imageHeight <= 0) {
            return new int[0];
        }
        int[] pixels = new int[imageWidth * imageHeight];
        reader.getPixels(
                0, 0, imageWidth, imageHeight, PixelFormat.getIntArgbInstance(), pixels, 0, imageWidth);
        return pixels;
    }

    /**
     * 获取指定坐标像素的 ARGB 值.
     *
     * @param x x 坐标
     * @param y y 坐标
     * @return ARGB 值, 坐标越界或无法读取时返回 0
     */
    public int getPixelArgb(int x, int y) {
        if (x < 0 || y < 0 || x >= width || y >= height) {
            return 0;
        }
        WritableImage image = getWritableImage();
        if (image == null) {
            return 0;
        }
        PixelReader reader = image.getPixelReader();
        if (reader == null) {
            return 0;
        }
        return reader.getArgb(x, y);
    }

    private WritableImage cachedSnapshot() {
        synchronized (lock) {
            if (!dirty && pending.isEmpty() && snapshot != null) {
                return snapshot;
            }
            return null;
        }
    }

    /**
     * 在 JavaFX 线程执行排队操作并生成快照; 非 FX 线程调用时会同步派发到 FX 线程.
     *
     * @return 新的快照, 工具包不可用或快照失败时返回降级结果或 null
     */
    public WritableImage flushAndSnapshotOnFx() {
        if (!FxPlatform.isFxThread()) {
            return FxPlatform.callOnFx(this::flushAndSnapshotOnFx, null);
        }
        try {
            ensureCanvasOnFx();
            applyInitialImageOnFx();
            List<Consumer<GraphicsContext>> operations;
            synchronized (lock) {
                operations = new ArrayList<>(pending);
                pending.clear();
            }
            boolean drew = false;
            for (Consumer<GraphicsContext> operation : operations) {
                try {
                    operation.accept(graphicsContext);
                } catch (Throwable error) {
                    LOGGER.log(Level.FINE, "JavaFX 排队绘制操作失败", error);
                }
                drew = true;
            }
            WritableImage cached;
            synchronized (lock) {
                cached = (!dirty && snapshot != null) ? snapshot : null;
            }
            if (!drew && cached != null) {
                return cached;
            }
            SnapshotParameters parameters = new SnapshotParameters();
            parameters.setFill(Color.TRANSPARENT);
            WritableImage result = canvas.snapshot(parameters, null);
            synchronized (lock) {
                if (pending.isEmpty()) {
                    snapshot = result;
                    dirty = false;
                } else {
                    snapshot = null;
                    dirty = true;
                }
            }
            return result;
        } catch (Throwable error) {
            LOGGER.log(Level.FINE, "生成 JavaFX 图像快照失败", error);
            return null;
        }
    }

    private WritableImage createEmptyImage() {
        try {
            return new WritableImage(width, height);
        } catch (Throwable error) {
            LOGGER.log(Level.FINE, "创建降级空图失败", error);
            return null;
        }
    }

    private void ensureCanvasOnFx() {
        if (canvas == null) {
            canvas = new Canvas(width, height);
            graphicsContext = canvas.getGraphicsContext2D();
        }
    }

    private void applyInitialImageOnFx() {
        javafx.scene.image.Image source = initialImage;
        if (source == null) {
            return;
        }
        initialImage = null;
        if (graphicsContext != null) {
            graphicsContext.drawImage(source, 0, 0);
        }
    }
}
