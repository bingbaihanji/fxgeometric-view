package com.bingbaihanji.gfv.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.bingbaihanji.geo.common.awt.MyImage;
import com.bingbaihanji.geo.javafx.awt.MyImageFx;

import javafx.scene.image.WritableImage;
import javafx.scene.paint.Color;

class ImageManagerFxTest {

    @Test
    void createExternalImageStoresGeoGebraStyleMd5Path() {
        ImageManagerFx manager = new ImageManagerFx();
        WritableImage image = new WritableImage(3, 2);
        image.getPixelWriter().setColor(0, 0, Color.rgb(255, 0, 0, 1.0));
        image.getPixelWriter().setColor(2, 1, Color.rgb(0, 0, 255, 0.5));

        String path = manager.createExternalImage(image, "C:\\images\\Photo.PNG");

        assertNotNull(path);
        assertTrue(path.matches("[0-9a-f]{32}/Photo\\.PNG"), "unexpected path: " + path);
        MyImage stored = manager.getExternalImage(path);
        assertNotNull(stored);
        assertTrue(stored instanceof MyImageFx);
        assertEquals(3, stored.getWidth());
        assertEquals(2, stored.getHeight());

        // 同一图片再次登记应返回相同路径
        String again = manager.createExternalImage(image, "C:\\other\\Photo.PNG");
        assertEquals(path, again);
    }

    @Test
    void createExternalImageAddsPngExtensionWhenMissing() {
        ImageManagerFx manager = new ImageManagerFx();
        WritableImage image = new WritableImage(2, 2);
        String path = manager.createExternalImage(image, "clipboard");
        assertNotNull(path);
        assertTrue(path.endsWith("/clipboard.png"), "unexpected path: " + path);
    }
}
