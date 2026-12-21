package com.bingbaihanji.geo.javafx.image;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.IOException;

import org.junit.jupiter.api.Test;

import javafx.scene.image.Image;
import javafx.scene.image.PixelWriter;
import javafx.scene.image.WritableImage;
import javafx.scene.paint.Color;

class FxPngEncoderTest {

    @Test
    void encodesDecodableRgbaPngWithAlpha() throws IOException {
        int width = 4;
        int height = 3;
        WritableImage source = new WritableImage(width, height);
        PixelWriter writer = source.getPixelWriter();
        writer.setColor(0, 0, Color.rgb(255, 0, 0, 1.0));
        writer.setColor(1, 0, Color.rgb(0, 255, 0, 0.5));
        writer.setColor(2, 1, Color.rgb(0, 0, 255, 0.25));
        writer.setColor(3, 2, Color.rgb(10, 20, 30, 1.0));

        byte[] png = FxPngEncoder.encode(source);
        assertTrue(png.length > 8);
        // PNG 签名
        assertEquals((byte) 0x89, png[0]);
        assertEquals('P', png[1]);
        assertEquals('N', png[2]);
        assertEquals('G', png[3]);

        Image decoded = new Image(new ByteArrayInputStream(png));
        assertEquals(width, (int) Math.round(decoded.getWidth()));
        assertEquals(height, (int) Math.round(decoded.getHeight()));
        int argb00 = decoded.getPixelReader().getArgb(0, 0);
        int argb10 = decoded.getPixelReader().getArgb(1, 0);
        int argb21 = decoded.getPixelReader().getArgb(2, 1);
        int argb32 = decoded.getPixelReader().getArgb(3, 2);
        assertEquals(255, (argb00 >>> 24) & 0xFF);
        assertEquals(255, (argb00 >>> 16) & 0xFF);
        assertEquals(0, (argb00 >>> 8) & 0xFF);
        assertEquals(0, argb00 & 0xFF);
        assertEquals(128, (argb10 >>> 24) & 0xFF);
        assertEquals(0, (argb10 >>> 16) & 0xFF);
        assertEquals(64, (argb21 >>> 24) & 0xFF);
        assertEquals(0, (argb21 >>> 16) & 0xFF);
        assertEquals(0, (argb21 >>> 8) & 0xFF);
        assertEquals(255, argb21 & 0xFF);
        assertEquals(255, (argb32 >>> 24) & 0xFF);
        assertEquals(10, (argb32 >>> 16) & 0xFF);
        assertEquals(20, (argb32 >>> 8) & 0xFF);
        assertEquals(30, argb32 & 0xFF);
    }
}
