package com.bingbaihanji.gfv.io;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.zip.ZipInputStream;

import com.bingbaihanji.geo.common.awt.MyImage;
import com.bingbaihanji.geo.common.jre.headless.AppDI;
import com.bingbaihanji.geo.common.jre.io.MyXMLioJre;
import com.bingbaihanji.geo.common.kernel.Construction;
import com.bingbaihanji.geo.common.kernel.Kernel;
import com.bingbaihanji.geo.common.util.debug.Log;
import com.bingbaihanji.geo.javafx.awt.MyImageFx;
import com.bingbaihanji.geo.javafx.image.FxJpegEncoder;
import com.bingbaihanji.geo.javafx.image.FxPngEncoder;

import javafx.scene.image.Image;

/**
 * GFV 的 .ggb 读写实现（对照 GeoGebra desktop 的 MyXMLioD 移植）。
 */
public class GfvXmlio extends MyXMLioJre {

    public GfvXmlio(Kernel kernel, Construction cons) {
        super(kernel, cons);
    }

    @Override
    protected void loadSVG(String svg, String name) {
        ((AppDI) app).addExternalImage(name, new MyImageFx(svg));
    }

    @Override
    protected void loadBitmap(ZipInputStream zip, String name) {
        try {
            if ("".equals(name)) {
                Log.warn("image in zip file with empty name");
                return;
            }
            String lower = name.toLowerCase(java.util.Locale.ROOT);
            if (!lower.endsWith(".png") && !lower.endsWith(".jpg") && !lower.endsWith(".jpeg")
                    && !lower.endsWith(".gif") && !lower.endsWith(".bmp")
                    && !lower.endsWith(".jpe")) {
                // 非图片条目（例如 2D 应用中的 geogebra_defaults3d.xml）忽略
                return;
            }
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            byte[] chunk = new byte[8192];
            int read;
            while ((read = zip.read(chunk)) > 0) {
                buffer.write(chunk, 0, read);
            }
            Image image = new Image(new ByteArrayInputStream(buffer.toByteArray()));
            if (image.isError()) {
                Log.warn("image could not be loaded: " + name);
                return;
            }
            ((AppDI) app).addExternalImage(name, new MyImageFx(image));
        } catch (Exception e) {
            Log.debug("readZipFromInputStream: image could not be loaded: " + name);
            Log.debug(e);
        }
    }

    @Override
    protected MyImage getExportImage(double width, double height) {
        return ((AppDI) app).getExportImage(width, height);
    }

    @Override
    protected MyImage getExternalImage(String fileName) {
        return ((AppDI) app).getExternalImage(fileName);
    }

    @Override
    protected void writeImage(MyImage img, String ext, OutputStream os) throws IOException {
        if (!(img instanceof MyImageFx)) {
            return;
        }
        Image image = ((MyImageFx) img).getImage();
        if (image == null) {
            return;
        }
        int width = (int) Math.round(image.getWidth());
        int height = (int) Math.round(image.getHeight());
        if (width <= 0 || height <= 0) {
            return;
        }
        boolean jpeg = "jpg".equalsIgnoreCase(ext) || "jpeg".equalsIgnoreCase(ext);
        if (jpeg) {
            // JPEG 由纯 Java 编码器写出, 不依赖 AWT/ImageIO
            FxJpegEncoder.write(image, os);
            return;
        }
        // PNG 由纯 Java 编码器写出, 不依赖 AWT/ImageIO
        FxPngEncoder.write(image, os);
    }
}
