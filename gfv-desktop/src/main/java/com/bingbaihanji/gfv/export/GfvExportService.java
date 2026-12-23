package com.bingbaihanji.gfv.export;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Base64;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import com.bingbaihanji.geo.common.main.App.ExportType;
import com.bingbaihanji.geo.common.util.debug.Log;
import com.bingbaihanji.geo.javafx.image.FxPngEncoder;
import com.bingbaihanji.gfv.euclidian.EuclidianViewFx;

import javafx.application.Platform;
import javafx.geometry.Rectangle2D;
import javafx.scene.SnapshotParameters;
import javafx.scene.canvas.Canvas;
import javafx.scene.image.WritableImage;
import javafx.scene.transform.Transform;

/**
 * GFV 图形导出服务: PNG 使用 JavaFX Canvas 快照 + 纯 Java PNG 编码 (无 AWT/ImageIO), SVG/PDF 使用矢量图形上下文直接输出矢量路径与文字.
 * <p>
 * SVG 通过 {@link GfvSvgGraphics2D}、PDF 通过 {@link GfvPdfGraphics2D} 复用绘图区 {@code exportPaint} 渲染管线;
 * 内置字体 LaTeX 公式输出为矢量路径, 无法矢量化的公式与嵌入图片以 PNG/SVG 图像内嵌.
 */
public final class GfvExportService {

    // JavaFX 线程同步等待上限, 避免工具包不可用或线程繁忙时无限阻塞导出
    private static final long FX_TIMEOUT_MILLIS = 5000L;

    // 工具类禁止实例化
    private GfvExportService() {
    }

    /**
     * 对绘图区画布执行按比例快照 (可在任意线程调用).
     *
     * @param view 2D 绘图区
     * @param scale 缩放倍率
     * @return 快照图像, 失败或超时返回 null
     */
    public static WritableImage snapshot(EuclidianViewFx view, double scale) {
        if (view == null) {
            return null;
        }
        double s = scale <= 0 ? 1.0 : scale;
        if (isFxThread()) {
            try {
                return snapshotImpl(view, s);
            } catch (Throwable error) {
                logDebugError(error);
                return null;
            }
        }
        WritableImage[] out = new WritableImage[1];
        Throwable[] error = new Throwable[1];
        CountDownLatch latch = new CountDownLatch(1);
        try {
            Platform.runLater(() -> {
                try {
                    out[0] = snapshotImpl(view, s);
                } catch (Throwable t) {
                    error[0] = t;
                } finally {
                    latch.countDown();
                }
            });
        } catch (Throwable unavailable) {
            logDebugError(unavailable);
            return null;
        }
        try {
            if (!latch.await(FX_TIMEOUT_MILLIS, TimeUnit.MILLISECONDS)) {
                Log.debug("等待 JavaFX 线程生成快照超时: " + FX_TIMEOUT_MILLIS + " ms");
                return null;
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            logDebugError(e);
            return null;
        }
        if (error[0] != null) {
            logDebugError(error[0]);
            return null;
        }
        return out[0];
    }

    // 在 JavaFX 线程上对画布按指定倍率快照
    private static WritableImage snapshotImpl(EuclidianViewFx view, double scale) {
        Canvas canvas = view.getCanvas();
        double w = canvas.getWidth();
        double h = canvas.getHeight();
        if (w <= 0 || h <= 0) {
            return null;
        }
        SnapshotParameters params = new SnapshotParameters();
        if (Math.abs(scale - 1.0) > 1e-6) {
            params.setTransform(Transform.scale(scale, scale));
            params.setViewport(new Rectangle2D(0, 0, Math.ceil(w * scale), Math.ceil(h * scale)));
        }
        return canvas.snapshot(params, null);
    }

    /**
     * 把 JavaFX 图像编码为 PNG 字节数组 (纯 Java 实现, 不依赖 ImageIO).
     *
     * @param image JavaFX 图像
     * @return PNG 字节数组
     * @throws IOException 图像无效或编码失败
     */
    public static byte[] toPngBytes(WritableImage image) throws IOException {
        if (image == null) {
            return new byte[0];
        }
        return FxPngEncoder.encode(image);
    }

    /**
     * 导出 PNG 图片.
     *
     * @param file 目标文件
     * @param view 2D 绘图区
     * @param scale 缩放倍率
     * @return 是否成功
     * @throws IOException 写文件失败
     */
    public static boolean exportPng(File file, EuclidianViewFx view, double scale) throws IOException {
        WritableImage image = snapshot(view, scale);
        byte[] bytes = toPngBytes(image);
        if (bytes.length == 0) {
            return false;
        }
        Files.write(file.toPath(), bytes);
        return true;
    }

    /**
     * 生成当前 2D 绘图区的矢量 SVG 文档文本.
     *
     * @param view 2D 绘图区
     * @param scale 缩放倍率
     * @return SVG 文档, 视图无效返回 null
     */
    public static String toSvg(EuclidianViewFx view, double scale) {
        if (view == null) {
            return null;
        }
        double s = scale <= 0 ? 1.0 : scale;
        return callOnFxThread(() -> {
            if (view.getApplication() == null) {
                return null;
            }
            int w = view.getExportWidth();
            int h = view.getExportHeight();
            if (w <= 0 || h <= 0) {
                return null;
            }
            int outW = (int) Math.ceil(w * s);
            int outH = (int) Math.ceil(h * s);
            GfvSvgGraphics2D graphics = new GfvSvgGraphics2D(outW, outH);
            view.exportPaint(graphics, s, false, ExportType.SVG);
            return graphics.toSvg();
        });
    }

    /**
     * 导出矢量 SVG 文件.
     *
     * @param file 目标文件
     * @param view 2D 绘图区
     * @param scale 缩放倍率
     * @return 是否成功
     * @throws IOException 写文件失败
     */
    public static boolean exportSvg(File file, EuclidianViewFx view, double scale) throws IOException {
        String svg = toSvg(view, scale);
        if (svg == null || svg.isEmpty()) {
            return false;
        }
        Files.writeString(file.toPath(), svg, StandardCharsets.UTF_8);
        return true;
    }

    /**
     * 生成当前 2D 绘图区的矢量 PDF 字节.
     *
     * @param view 2D 绘图区
     * @param scale 缩放倍率
     * @return PDF 字节数组, 视图无效返回 null
     * @throws IOException PDF 文档创建或写出失败
     */
    public static byte[] toPdfBytes(EuclidianViewFx view, double scale) throws IOException {
        if (view == null) {
            return null;
        }
        double s = scale <= 0 ? 1.0 : scale;
        try {
            return callOnFxThread(() -> {
                if (view.getApplication() == null) {
                    return null;
                }
                int w = view.getExportWidth();
                int h = view.getExportHeight();
                if (w <= 0 || h <= 0) {
                    return null;
                }
                int outW = (int) Math.ceil(w * s);
                int outH = (int) Math.ceil(h * s);
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                GfvPdfGraphics2D graphics = new GfvPdfGraphics2D(outW, outH, out);
                try {
                    view.exportPaint(graphics, s, false, ExportType.PDF_EMBEDFONTS);
                } finally {
                    graphics.finish();
                }
                return out.toByteArray();
            });
        } catch (RuntimeException ex) {
            if (ex.getCause() instanceof IOException) {
                throw (IOException) ex.getCause();
            }
            throw ex;
        }
    }

    /**
     * 导出矢量 PDF 文件.
     *
     * @param file 目标文件
     * @param view 2D 绘图区
     * @param scale 缩放倍率
     * @return 是否成功
     * @throws IOException 写文件失败
     */
    public static boolean exportPdf(File file, EuclidianViewFx view, double scale) throws IOException {
        byte[] bytes = toPdfBytes(view, scale);
        if (bytes == null || bytes.length == 0) {
            return false;
        }
        Files.write(file.toPath(), bytes);
        return true;
    }

    /**
     * JavaFX 线程任务.
     *
     * @param <T> 返回类型
     */
    @FunctionalInterface
    private interface FxTask<T> {

        // 在 JavaFX 应用线程执行并返回结果
        T run() throws Exception;
    }

    /**
     * 在 JavaFX 应用线程同步执行任务并返回结果.
     *
     * @param task 待执行任务
     * @param <T> 返回类型
     * @return 任务结果
     */
    private static <T> T callOnFxThread(FxTask<T> task) {
        if (isFxThread()) {
            try {
                return task.run();
            } catch (RuntimeException e) {
                throw e;
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }
        Object[] result = new Object[1];
        Throwable[] error = new Throwable[1];
        CountDownLatch latch = new CountDownLatch(1);
        try {
            Platform.runLater(() -> {
                try {
                    result[0] = task.run();
                } catch (Throwable t) {
                    error[0] = t;
                } finally {
                    latch.countDown();
                }
            });
        } catch (Throwable unavailable) {
            logDebugError(unavailable);
            return null;
        }
        try {
            if (!latch.await(FX_TIMEOUT_MILLIS, TimeUnit.MILLISECONDS)) {
                Log.debug("等待 JavaFX 线程导出任务超时: " + FX_TIMEOUT_MILLIS + " ms");
                return null;
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            logDebugError(e);
            return null;
        }
        if (error[0] != null) {
            if (error[0] instanceof RuntimeException) {
                throw (RuntimeException) error[0];
            }
            throw new RuntimeException(error[0]);
        }
        @SuppressWarnings("unchecked")
        T value = (T) result[0];
        return value;
    }

    /**
     * 判断当前线程是否为 JavaFX 应用线程, 工具包不可用时安全返回 false.
     *
     * @return 是 FX 线程返回 true
     */
    private static boolean isFxThread() {
        try {
            return Platform.isFxApplicationThread();
        } catch (Throwable error) {
            logDebugError(error);
            return false;
        }
    }

    /**
     * 安全输出调试异常, 避免 RuntimeException 触发断言型日志实现.
     *
     * @param error 异常
     */
    private static void logDebugError(Throwable error) {
        if (error == null) {
            return;
        }
        if (error instanceof RuntimeException) {
            Log.debug("导出异常: " + error);
        } else {
            Log.debug(error);
        }
    }

    /**
     * 获取当前绘图区 PNG 的 Base64 字符串.
     *
     * @param view 2D 绘图区
     * @param scale 缩放倍率
     * @param transparent 是否透明背景 (保留兼容参数)
     * @return Base64 字符串
     * @throws IOException 编码失败
     */
    public static String pngBase64(EuclidianViewFx view, double scale, boolean transparent)
            throws IOException {
        WritableImage image = snapshot(view, scale);
        byte[] bytes = toPngBytes(image);
        return Base64.getEncoder().encodeToString(bytes);
    }

    /**
     * 按最大宽高限制对绘图区快照 (用于.ggb缩略图等场景).
     *
     * @param view 2D 绘图区
     * @param maxWidth 最大宽度像素
     * @param maxHeight 最大高度像素
     * @return 快照图像, 无法快照返回 null
     */
    public static WritableImage snapshotFitted(EuclidianViewFx view, double maxWidth,
            double maxHeight) {
        if (view == null || maxWidth <= 0 || maxHeight <= 0) {
            return null;
        }
        double w = view.getWidth();
        double h = view.getHeight();
        if (w <= 0 || h <= 0) {
            return null;
        }
        double scale = Math.min(maxWidth / w, maxHeight / h);
        if (scale <= 0) {
            return null;
        }
        return snapshot(view, scale);
    }
}
