package com.bingbaihanji.gfv.util;

import java.io.ByteArrayInputStream;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

import com.bingbaihanji.geo.common.awt.MyImage;
import com.bingbaihanji.geo.common.util.ImageManager;
import com.bingbaihanji.geo.common.util.debug.Log;
import com.bingbaihanji.geo.javafx.awt.MyImageFx;

import javafx.scene.image.Image;

/**
 * JavaFX 平台的图片管理器（最小实现：外部图片存取）。
 */
public class ImageManagerFx extends ImageManager {

    private final Map<String, MyImage> externalImages = new HashMap<>();

    @Override
    public void addExternalImage(String filename0, String urlBase64) {
        if (filename0 == null || urlBase64 == null) {
            return;
        }
        try {
            String marker = "base64,";
            int index = urlBase64.indexOf(marker);
            if (index < 0) {
                Log.debug("unsupported image url format: " + filename0);
                return;
            }
            byte[] data = Base64.getDecoder().decode(urlBase64.substring(index + marker.length()));
            Image image = new Image(new ByteArrayInputStream(data));
            if (!image.isError()) {
                externalImages.put(filename0, new MyImageFx(image));
            }
        } catch (Exception e) {
            Log.debug(e);
        }
    }

    @Override
    public void addExternalImage(MyImage image, String path) {
        if (image != null && path != null) {
            externalImages.put(path, image);
        }
    }

    @Override
    public MyImage getExternalImage(String path) {
        return path == null ? null : externalImages.get(path);
    }
}
