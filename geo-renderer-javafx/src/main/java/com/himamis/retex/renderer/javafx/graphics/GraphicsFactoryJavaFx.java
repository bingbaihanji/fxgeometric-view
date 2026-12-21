package com.himamis.retex.renderer.javafx.graphics;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.util.Base64;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.himamis.retex.renderer.share.platform.graphics.GraphicsFactory;
import com.himamis.retex.renderer.share.platform.graphics.Image;

/**
 * JavaFX 图形工厂: 创建基于 Canvas 的离屏图像, 并使用 JavaFX Image 解码 Base64 与路径图像.
 */
public class GraphicsFactoryJavaFx extends GraphicsFactory {

    private static final Logger LOGGER = Logger.getLogger(GraphicsFactoryJavaFx.class.getName());
    private static final String PNG_BASE64_PREFIX = "data:image/png;base64,";

    @Override
    public Image createImage(int width, int height, int type) {
        return new ImageFx(width, height, type);
    }

    @Override
    public Image createImage(String base64, int width, int height) {
        if (base64 == null) {
            return null;
        }
        String pngBase64 = base64;
        if (pngBase64.startsWith(PNG_BASE64_PREFIX)) {
            pngBase64 = pngBase64.substring(PNG_BASE64_PREFIX.length());
        } else {
            LOGGER.fine("无效的 base64 图像数据");
            return null;
        }
        try {
            byte[] imageData = Base64.getDecoder().decode(pngBase64);
            javafx.scene.image.Image fxImage =
                    new javafx.scene.image.Image(new ByteArrayInputStream(imageData));
            return wrapLoadedImage(fxImage);
        } catch (IllegalArgumentException error) {
            LOGGER.log(Level.FINE, "解码 base64 图像失败", error);
            return null;
        } catch (RuntimeException error) {
            LOGGER.log(Level.FINE, "读取 base64 图像失败", error);
            return null;
        }
    }

    @Override
    public Image createImage(String path) {
        if (path == null || path.isEmpty()) {
            return null;
        }
        try {
            javafx.scene.image.Image fxImage;
            if (path.startsWith("http://") || path.startsWith("https://")) {
                fxImage = new javafx.scene.image.Image(path, false);
            } else {
                File file = new File(path);
                if (!file.isFile()) {
                    LOGGER.fine("图像文件不存在: " + path);
                    return null;
                }
                fxImage = new javafx.scene.image.Image(file.toURI().toString(), false);
            }
            return wrapLoadedImage(fxImage);
        } catch (RuntimeException error) {
            LOGGER.log(Level.FINE, "读取路径图像失败: " + path, error);
            return null;
        }
    }

    private static Image wrapLoadedImage(javafx.scene.image.Image fxImage) {
        if (fxImage == null || fxImage.isError() || fxImage.getWidth() <= 0 || fxImage.getHeight() <= 0) {
            return null;
        }
        int imageWidth = (int) Math.round(fxImage.getWidth());
        int imageHeight = (int) Math.round(fxImage.getHeight());
        ImageFx result = new ImageFx(imageWidth, imageHeight, Image.TYPE_INT_ARGB);
        result.setInitialImage(fxImage);
        return result;
    }
}
