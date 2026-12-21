package com.bingbaihanji.gfv.export;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Base64;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import javax.imageio.ImageIO;

import com.bingbaihanji.gfv.euclidian.EuclidianViewFx;

import javafx.application.Platform;
import javafx.geometry.Rectangle2D;
import javafx.scene.SnapshotParameters;
import javafx.scene.canvas.Canvas;
import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;
import javafx.scene.transform.Transform;

/**
 * GFV 图形导出服务：PNG 使用 JavaFX Canvas 快照 + ImageIO 编码（FB-03）；
 * SVG 以合法 SVG 文档内嵌 PNG 图像；PDF 通过 iText 5 嵌入图像。
 * <p>
 * 首期 SVG/PDF 为位图包装（非矢量/非可选中文字），已在兜底清单登记，后续替换为矢量导出。
 */
public final class GfvExportService {

    private GfvExportService() {
    }

    public static WritableImage snapshot(EuclidianViewFx view, double scale) {
        if (view == null) {
            return null;
        }
        double s = scale <= 0 ? 1.0 : scale;
        if (Platform.isFxApplicationThread()) {
            return snapshotImpl(view, s);
        }
        WritableImage[] out = new WritableImage[1];
        Throwable[] error = new Throwable[1];
        CountDownLatch latch = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                out[0] = snapshotImpl(view, s);
            } catch (Throwable t) {
                error[0] = t;
            } finally {
                latch.countDown();
            }
        });
        try {
            latch.await(5, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        if (error[0] != null) {
            throw new RuntimeException(error[0]);
        }
        return out[0];
    }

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

    public static byte[] toPngBytes(WritableImage image) throws IOException {
        if (image == null) {
            return new byte[0];
        }
        int w = (int) Math.round(image.getWidth());
        int h = (int) Math.round(image.getHeight());
        if (w <= 0 || h <= 0) {
            return new byte[0];
        }
        BufferedImage buffered = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        PixelReader reader = image.getPixelReader();
        int[] pixels = new int[w * h];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                pixels[y * w + x] = reader.getArgb(x, y);
            }
        }
        buffered.setRGB(0, 0, w, h, pixels, 0, w);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(buffered, "png", out);
        return out.toByteArray();
    }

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
     * 导出 SVG：首期以 PNG 位图嵌入合法 SVG 文档（登记简化）。
     */
    public static boolean exportSvg(File file, EuclidianViewFx view, double scale) throws IOException {
        WritableImage image = snapshot(view, scale);
        byte[] png = toPngBytes(image);
        if (png.length == 0) {
            return false;
        }
        int w = (int) Math.round(image.getWidth());
        int h = (int) Math.round(image.getHeight());
        String base64 = Base64.getEncoder().encodeToString(png);
        String svg = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n"
                + "<svg xmlns=\"http://www.w3.org/2000/svg\" "
                + "xmlns:xlink=\"http://www.w3.org/1999/xlink\" "
                + "width=\"" + w + "\" height=\"" + h + "\" viewBox=\"0 0 " + w + " " + h + "\">\n"
                + "<image x=\"0\" y=\"0\" width=\"" + w + "\" height=\"" + h + "\" "
                + "xlink:href=\"data:image/png;base64," + base64 + "\"/>\n"
                + "</svg>\n";
        Files.writeString(file.toPath(), svg, StandardCharsets.UTF_8);
        return true;
    }

    /**
     * 导出 PDF：使用 iText 5 将 PNG 快照嵌入单页 PDF（登记为位图包装简化）。
     */
    public static boolean exportPdf(File file, EuclidianViewFx view, double scale) throws IOException {
        WritableImage image = snapshot(view, scale);
        byte[] png = toPngBytes(image);
        if (png.length == 0) {
            return false;
        }
        float w = (float) image.getWidth();
        float h = (float) image.getHeight();
        com.itextpdf.text.Document document = new com.itextpdf.text.Document(
                new com.itextpdf.text.Rectangle(w, h));
        try (FileOutputStream out = new FileOutputStream(file)) {
            com.itextpdf.text.pdf.PdfWriter.getInstance(document, out);
            document.open();
            com.itextpdf.text.Image pdfImage = com.itextpdf.text.Image.getInstance(png);
            pdfImage.scaleAbsolute(w, h);
            document.add(pdfImage);
            document.close();
        } catch (com.itextpdf.text.DocumentException e) {
            throw new IOException(e);
        }
        return true;
    }

    public static String pngBase64(EuclidianViewFx view, double scale, boolean transparent)
            throws IOException {
        WritableImage image = snapshot(view, scale);
        byte[] bytes = toPngBytes(image);
        return Base64.getEncoder().encodeToString(bytes);
    }
}
