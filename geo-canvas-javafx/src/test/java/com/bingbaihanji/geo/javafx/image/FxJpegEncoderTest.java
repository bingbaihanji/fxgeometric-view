package com.bingbaihanji.geo.javafx.image;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;

import javafx.scene.image.Image;
import javafx.scene.image.PixelWriter;
import javafx.scene.image.WritableImage;

class FxJpegEncoderTest {

    @Test
    void encodesGradientWithJpegMarkersAndLowError() throws IOException {
        int width = 16;
        int height = 16;
        int[] argb = new int[width * height];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int red = x * 16;
                int green = y * 16;
                int blue = (x + y) * 8;
                argb[y * width + x] = 0xFF000000 | (red << 16) | (green << 8) | blue;
            }
        }
        byte[] jpeg = FxJpegEncoder.encode(width, height, argb);
        assertJpegMarkers(jpeg);
        BufferedImage decoded = decode(jpeg);
        assertEquals(width, decoded.getWidth());
        assertEquals(height, decoded.getHeight());
        double mae = meanAbsoluteError(argb, width, height, decoded);
        assertTrue(mae < 10.0, "Gradient MAE too high: " + mae);
    }

    @Test
    void encodesNonMultipleOfEightCheckerboard() throws IOException {
        int width = 17;
        int height = 13;
        int[] argb = new int[width * height];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                boolean dark = ((x / 4) + (y / 4)) % 2 == 0;
                int value = dark ? 30 : 225;
                argb[y * width + x] = 0xFF000000 | (value << 16) | (value << 8) | value;
            }
        }
        byte[] jpeg = FxJpegEncoder.encode(width, height, argb);
        assertJpegMarkers(jpeg);
        BufferedImage decoded = decode(jpeg);
        assertEquals(width, decoded.getWidth());
        assertEquals(height, decoded.getHeight());
        double mae = meanAbsoluteError(argb, width, height, decoded);
        assertTrue(mae < 25.0, "Checkerboard MAE too high: " + mae);
    }

    @Test
    void compositesTransparentPixelsOverWhite() throws IOException {
        int width = 16;
        int height = 16;
        int[] argb = new int[width * height];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                // 左半部分为完全透明的红色, 右半部分为不透明蓝色
                argb[y * width + x] = x < width / 2 ? 0x00FF0000 : 0xFF0000FF;
            }
        }
        byte[] jpeg = FxJpegEncoder.encode(width, height, argb);
        assertJpegMarkers(jpeg);
        BufferedImage decoded = decode(jpeg);
        int white = decoded.getRGB(3, 8);
        assertTrue(((white >>> 16) & 0xFF) >= 245, "Red channel should be near white");
        assertTrue(((white >>> 8) & 0xFF) >= 245, "Green channel should be near white");
        assertTrue((white & 0xFF) >= 245, "Blue channel should be near white");
        int blue = decoded.getRGB(12, 8);
        assertTrue(((blue >>> 16) & 0xFF) <= 15, "Red channel should be near zero");
        assertTrue(((blue >>> 8) & 0xFF) <= 15, "Green channel should be near zero");
        assertTrue((blue & 0xFF) >= 240, "Blue channel should remain blue");
    }

    @Test
    void encodesJavaFxImageAndWritesToStream() throws IOException {
        int width = 16;
        int height = 16;
        WritableImage source = new WritableImage(width, height);
        PixelWriter writer = source.getPixelWriter();
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int red = 40 + x * 10;
                int green = 30 + y * 12;
                int blue = 180;
                writer.setArgb(x, y, 0xFF000000 | (red << 16) | (green << 8) | blue);
            }
        }
        byte[] jpeg = FxJpegEncoder.encode(source);
        assertJpegMarkers(jpeg);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        FxJpegEncoder.write(source, out);
        assertTrue(java.util.Arrays.equals(jpeg, out.toByteArray()));

        BufferedImage decoded = decode(jpeg);
        assertEquals(width, decoded.getWidth());
        assertEquals(height, decoded.getHeight());
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int original = source.getPixelReader().getArgb(x, y);
                assertColorNear(original, decoded.getRGB(x, y), 25);
            }
        }
        // 验证 JavaFX 自身可以解码编码结果
        Image fxDecoded = new Image(new ByteArrayInputStream(jpeg));
        assertFalse(fxDecoded.isError(), "JavaFX should decode the JPEG");
        assertEquals(width, (int) Math.round(fxDecoded.getWidth()));
        assertEquals(height, (int) Math.round(fxDecoded.getHeight()));
    }

    @Test
    void encodesSolidColorExactly() throws IOException {
        int width = 8;
        int height = 8;
        int[] argb = new int[width * height];
        int color = 0xFF3399CC;
        java.util.Arrays.fill(argb, color);
        byte[] jpeg = FxJpegEncoder.encode(width, height, argb, 0.9);
        assertJpegMarkers(jpeg);
        BufferedImage decoded = decode(jpeg);
        int actual = decoded.getRGB(4, 4);
        assertColorNear(color, actual, 4);
    }

    @Test
    void rejectsInvalidArguments() {
        int[] pixels = new int[16];
        assertThrows(NullPointerException.class, () -> FxJpegEncoder.encode(4, 4, null));
        assertThrows(NullPointerException.class, () -> FxJpegEncoder.encode((Image) null));
        assertThrows(IllegalArgumentException.class, () -> FxJpegEncoder.encode(0, 4, pixels));
        assertThrows(IllegalArgumentException.class, () -> FxJpegEncoder.encode(4, 0, pixels));
        assertThrows(IllegalArgumentException.class, () -> FxJpegEncoder.encode(-2, 4, pixels));
        assertThrows(IllegalArgumentException.class, () -> FxJpegEncoder.encode(4, 4, new int[15]));
        assertThrows(IllegalArgumentException.class,
                () -> FxJpegEncoder.encode(65536, 1, new int[65536]));
        assertThrows(IllegalArgumentException.class,
                () -> FxJpegEncoder.encode(4, 4, pixels, -0.1));
        assertThrows(IllegalArgumentException.class,
                () -> FxJpegEncoder.encode(4, 4, pixels, 1.1));
        assertThrows(IllegalArgumentException.class,
                () -> FxJpegEncoder.encode(4, 4, pixels, Double.NaN));
        assertThrows(NullPointerException.class,
                () -> FxJpegEncoder.write(null, new ByteArrayOutputStream()));
    }

    private static void assertJpegMarkers(byte[] jpeg) {
        assertNotNull(jpeg);
        assertTrue(jpeg.length > 4, "JPEG output too short");
        assertEquals((byte) 0xFF, jpeg[0]);
        assertEquals((byte) 0xD8, jpeg[1]);
        assertEquals((byte) 0xFF, jpeg[jpeg.length - 2]);
        assertEquals((byte) 0xD9, jpeg[jpeg.length - 1]);
    }

    private static BufferedImage decode(byte[] jpeg) throws IOException {
        BufferedImage image = ImageIO.read(new ByteArrayInputStream(jpeg));
        assertNotNull(image, "ImageIO should decode the JPEG");
        return image;
    }

    private static double meanAbsoluteError(int[] argb, int width, int height,
            BufferedImage decoded) {
        long total = 0;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int expected = argb[y * width + x];
                int actual = decoded.getRGB(x, y);
                total += Math.abs(((expected >>> 16) & 0xFF) - ((actual >>> 16) & 0xFF));
                total += Math.abs(((expected >>> 8) & 0xFF) - ((actual >>> 8) & 0xFF));
                total += Math.abs((expected & 0xFF) - (actual & 0xFF));
            }
        }
        return (double) total / (width * height * 3.0);
    }

    private static void assertColorNear(int expected, int actual, int tolerance) {
        int expectedRed = (expected >>> 16) & 0xFF;
        int expectedGreen = (expected >>> 8) & 0xFF;
        int expectedBlue = expected & 0xFF;
        int actualRed = (actual >>> 16) & 0xFF;
        int actualGreen = (actual >>> 8) & 0xFF;
        int actualBlue = actual & 0xFF;
        assertTrue(Math.abs(expectedRed - actualRed) <= tolerance, "Red channel mismatch");
        assertTrue(Math.abs(expectedGreen - actualGreen) <= tolerance, "Green channel mismatch");
        assertTrue(Math.abs(expectedBlue - actualBlue) <= tolerance, "Blue channel mismatch");
    }
}
