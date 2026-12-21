package com.bingbaihanji.geo.javafx.image;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.zip.CRC32;
import java.util.zip.Deflater;

import javafx.scene.image.Image;
import javafx.scene.image.PixelFormat;
import javafx.scene.image.PixelReader;

/**
 * 纯 Java 的 PNG 编码器: 直接把 JavaFX 图像编码为 8 位 RGBA PNG, 不依赖 AWT/ImageIO.
 */
public final class FxPngEncoder {

    // PNG 文件签名
    private static final byte[] SIGNATURE = {
        (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A
    };

    // 压缩输出缓冲区大小
    private static final int DEFLATE_BUFFER_SIZE = 16384;

    // 工具类禁止实例化
    private FxPngEncoder() {
        throw new AssertionError("No instances");
    }

    /**
     * 把 JavaFX 图像编码为 PNG 字节数组.
     *
     * @param image JavaFX 图像
     * @return PNG 字节数组
     * @throws IOException 图像无法读取或写出失败
     */
    public static byte[] encode(Image image) throws IOException {
        Objects.requireNonNull(image, "image");
        int width = (int) Math.round(image.getWidth());
        int height = (int) Math.round(image.getHeight());
        if (width <= 0 || height <= 0) {
            throw new IOException("Invalid image size: " + width + "x" + height);
        }
        PixelReader reader = image.getPixelReader();
        if (reader == null) {
            throw new IOException("Image has no pixel reader");
        }
        int[] pixels = new int[width * height];
        reader.getPixels(0, 0, width, height, PixelFormat.getIntArgbInstance(), pixels, 0, width);
        return encodeArgb(pixels, width, height);
    }

    /**
     * 把非预乘 ARGB 像素数组编码为 PNG 字节数组.
     *
     * @param pixels ARGB 像素数组, 长度至少为 width * height
     * @param width 图像宽度
     * @param height 图像高度
     * @return PNG 字节数组
     * @throws IOException 压缩或写出失败
     */
    public static byte[] encodeArgb(int[] pixels, int width, int height) throws IOException {
        Objects.requireNonNull(pixels, "pixels");
        if (width <= 0 || height <= 0) {
            throw new IOException("Invalid image size: " + width + "x" + height);
        }
        if (pixels.length < width * height) {
            throw new IllegalArgumentException("Pixel array too small");
        }
        // 每行: 1 字节滤波类型 (0=None) + width * RGBA(4 字节)
        int rowStride = 1 + width * 4;
        byte[] raw = new byte[rowStride * height];
        int out = 0;
        for (int y = 0; y < height; y++) {
            raw[out++] = 0;
            int rowStart = y * width;
            for (int x = 0; x < width; x++) {
                int argb = pixels[rowStart + x];
                raw[out++] = (byte) (argb >>> 16);
                raw[out++] = (byte) (argb >>> 8);
                raw[out++] = (byte) argb;
                raw[out++] = (byte) (argb >>> 24);
            }
        }
        byte[] compressed = deflate(raw);

        ByteArrayOutputStream outBytes = new ByteArrayOutputStream(compressed.length + 64);
        outBytes.write(SIGNATURE);
        // IHDR: width, height, bitDepth, colorType(RGBA=6), compression, filter, interlace
        ByteArrayOutputStream ihdr = new ByteArrayOutputStream(13);
        try (DataOutputStream header = new DataOutputStream(ihdr)) {
            header.writeInt(width);
            header.writeInt(height);
            header.writeByte(8);
            header.writeByte(6);
            header.writeByte(0);
            header.writeByte(0);
            header.writeByte(0);
        }
        writeChunk(outBytes, "IHDR", ihdr.toByteArray());
        writeChunk(outBytes, "IDAT", compressed);
        writeChunk(outBytes, "IEND", new byte[0]);
        return outBytes.toByteArray();
    }

    /**
     * 把 JavaFX 图像直接写入输出流 (PNG 格式).
     *
     * @param image JavaFX 图像
     * @param out 输出流
     * @throws IOException 写出失败
     */
    public static void write(Image image, OutputStream out) throws IOException {
        Objects.requireNonNull(out, "out");
        out.write(encode(image));
    }

    // 使用 zlib 压缩扫描线数据
    private static byte[] deflate(byte[] raw) {
        Deflater deflater = new Deflater(Deflater.BEST_SPEED);
        try {
            deflater.setInput(raw);
            deflater.finish();
            ByteArrayOutputStream compressed =
                    new ByteArrayOutputStream(Math.max(64, raw.length / 4));
            byte[] buffer = new byte[DEFLATE_BUFFER_SIZE];
            while (!deflater.finished()) {
                int count = deflater.deflate(buffer);
                if (count > 0) {
                    compressed.write(buffer, 0, count);
                }
            }
            return compressed.toByteArray();
        } finally {
            deflater.end();
        }
    }

    // 写出一个 PNG 数据块 (长度 + 类型 + 数据 + CRC32)
    private static void writeChunk(OutputStream out, String type, byte[] data) throws IOException {
        byte[] typeBytes = type.getBytes(StandardCharsets.US_ASCII);
        CRC32 crc = new CRC32();
        crc.update(typeBytes);
        crc.update(data);
        DataOutputStream stream = new DataOutputStream(out);
        stream.writeInt(data.length);
        stream.write(typeBytes);
        stream.write(data);
        stream.writeInt((int) crc.getValue());
        stream.flush();
    }
}
