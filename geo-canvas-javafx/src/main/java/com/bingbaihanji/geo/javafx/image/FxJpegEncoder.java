package com.bingbaihanji.geo.javafx.image;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.Objects;

import javafx.scene.image.Image;
import javafx.scene.image.PixelFormat;
import javafx.scene.image.PixelReader;

/**
 * 纯 Java 的 JPEG 编码器: 把图像编码为基线 JFIF JPEG, 不依赖 AWT/ImageIO.
 * <p>
 * 实现特点: 8 位采样精度, 4:4:4 不降采样, 标准量化表与标准 Huffman DC/AC 表,
 * 透明像素按白色背景合成, 非 8 像素倍数的宽高通过边缘像素复制填充.
 */
public final class FxJpegEncoder {

    // 默认编码质量 (0.0 - 1.0)
    private static final double DEFAULT_QUALITY = 0.9;

    // JPEG SOF0 宽高字段为 16 位无符号数, 最大支持 65535
    private static final int MAX_DIMENSION = 0xFFFF;

    // 基线 JPEG 的 AC 量化系数绝对值上限
    private static final int MAX_AC_COEFFICIENT = 1023;

    // 标准亮度量化表 (自然顺序)
    private static final int[] STD_LUMINANCE_QUANT = {
        16, 11, 10, 16, 24, 40, 51, 61,
        12, 12, 14, 19, 26, 58, 60, 55,
        14, 13, 16, 24, 40, 57, 69, 56,
        14, 17, 22, 29, 51, 87, 80, 62,
        18, 22, 37, 56, 68, 109, 103, 77,
        24, 35, 55, 64, 81, 104, 113, 92,
        49, 64, 78, 87, 103, 121, 120, 101,
        72, 92, 95, 98, 112, 100, 103, 99
    };

    // 标准色度量化表 (自然顺序)
    private static final int[] STD_CHROMINANCE_QUANT = {
        17, 18, 24, 47, 99, 99, 99, 99,
        18, 21, 26, 66, 99, 99, 99, 99,
        24, 26, 56, 99, 99, 99, 99, 99,
        47, 66, 99, 99, 99, 99, 99, 99,
        99, 99, 99, 99, 99, 99, 99, 99,
        99, 99, 99, 99, 99, 99, 99, 99,
        99, 99, 99, 99, 99, 99, 99, 99,
        99, 99, 99, 99, 99, 99, 99, 99
    };

    // zigzag 序号到自然顺序下标的映射
    private static final int[] ZIGZAG_TO_NATURAL = {
        0, 1, 8, 16, 9, 2, 3, 10,
        17, 24, 32, 25, 18, 11, 4, 5,
        12, 19, 26, 33, 40, 48, 41, 34,
        27, 20, 13, 6, 7, 14, 21, 28,
        35, 42, 49, 56, 57, 50, 43, 36,
        29, 22, 15, 23, 30, 37, 44, 51,
        58, 59, 52, 45, 38, 31, 39, 46,
        53, 60, 61, 54, 47, 55, 62, 63
    };

    // 标准 DC 亮度 Huffman 表: 各码长的码字数量 (长度 1 - 16)
    private static final int[] DC_LUMINANCE_BITS = {
        0, 1, 5, 1, 1, 1, 1, 1, 1, 0, 0, 0, 0, 0, 0, 0
    };

    // 标准 DC 色度 Huffman 表: 各码长的码字数量 (长度 1 - 16)
    private static final int[] DC_CHROMINANCE_BITS = {
        0, 3, 1, 1, 1, 1, 1, 1, 1, 1, 1, 0, 0, 0, 0, 0
    };

    // 标准 DC Huffman 表的符号列表 (亮度与色度共用 0 - 11)
    private static final int[] DC_VALUES = {
        0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11
    };

    // 标准 AC 亮度 Huffman 表: 各码长的码字数量 (长度 1 - 16)
    private static final int[] AC_LUMINANCE_BITS = {
        0x00, 0x02, 0x01, 0x03, 0x03, 0x02, 0x04, 0x03,
        0x05, 0x05, 0x04, 0x04, 0x00, 0x00, 0x01, 0x7D
    };

    // 标准 AC 亮度 Huffman 表的符号列表
    private static final int[] AC_LUMINANCE_VALUES = {
        0x01, 0x02, 0x03, 0x00, 0x04, 0x11, 0x05, 0x12,
        0x21, 0x31, 0x41, 0x06, 0x13, 0x51, 0x61, 0x07,
        0x22, 0x71, 0x14, 0x32, 0x81, 0x91, 0xA1, 0x08,
        0x23, 0x42, 0xB1, 0xC1, 0x15, 0x52, 0xD1, 0xF0,
        0x24, 0x33, 0x62, 0x72, 0x82, 0x09, 0x0A, 0x16,
        0x17, 0x18, 0x19, 0x1A, 0x25, 0x26, 0x27, 0x28,
        0x29, 0x2A, 0x34, 0x35, 0x36, 0x37, 0x38, 0x39,
        0x3A, 0x43, 0x44, 0x45, 0x46, 0x47, 0x48, 0x49,
        0x4A, 0x53, 0x54, 0x55, 0x56, 0x57, 0x58, 0x59,
        0x5A, 0x63, 0x64, 0x65, 0x66, 0x67, 0x68, 0x69,
        0x6A, 0x73, 0x74, 0x75, 0x76, 0x77, 0x78, 0x79,
        0x7A, 0x83, 0x84, 0x85, 0x86, 0x87, 0x88, 0x89,
        0x8A, 0x92, 0x93, 0x94, 0x95, 0x96, 0x97, 0x98,
        0x99, 0x9A, 0xA2, 0xA3, 0xA4, 0xA5, 0xA6, 0xA7,
        0xA8, 0xA9, 0xAA, 0xB2, 0xB3, 0xB4, 0xB5, 0xB6,
        0xB7, 0xB8, 0xB9, 0xBA, 0xC2, 0xC3, 0xC4, 0xC5,
        0xC6, 0xC7, 0xC8, 0xC9, 0xCA, 0xD2, 0xD3, 0xD4,
        0xD5, 0xD6, 0xD7, 0xD8, 0xD9, 0xDA, 0xE1, 0xE2,
        0xE3, 0xE4, 0xE5, 0xE6, 0xE7, 0xE8, 0xE9, 0xEA,
        0xF1, 0xF2, 0xF3, 0xF4, 0xF5, 0xF6, 0xF7, 0xF8,
        0xF9, 0xFA
    };

    // 标准 AC 色度 Huffman 表: 各码长的码字数量 (长度 1 - 16)
    private static final int[] AC_CHROMINANCE_BITS = {
        0x00, 0x02, 0x01, 0x02, 0x04, 0x04, 0x03, 0x04,
        0x07, 0x05, 0x04, 0x04, 0x00, 0x01, 0x02, 0x77
    };

    // 标准 AC 色度 Huffman 表的符号列表
    private static final int[] AC_CHROMINANCE_VALUES = {
        0x00, 0x01, 0x02, 0x03, 0x11, 0x04, 0x05, 0x21,
        0x31, 0x06, 0x12, 0x41, 0x51, 0x07, 0x61, 0x71,
        0x13, 0x22, 0x32, 0x81, 0x08, 0x14, 0x42, 0x91,
        0xA1, 0xB1, 0xC1, 0x09, 0x23, 0x33, 0x52, 0xF0,
        0x15, 0x62, 0x72, 0xD1, 0x0A, 0x16, 0x24, 0x34,
        0xE1, 0x25, 0xF1, 0x17, 0x18, 0x19, 0x1A, 0x26,
        0x27, 0x28, 0x29, 0x2A, 0x35, 0x36, 0x37, 0x38,
        0x39, 0x3A, 0x43, 0x44, 0x45, 0x46, 0x47, 0x48,
        0x49, 0x4A, 0x53, 0x54, 0x55, 0x56, 0x57, 0x58,
        0x59, 0x5A, 0x63, 0x64, 0x65, 0x66, 0x67, 0x68,
        0x69, 0x6A, 0x73, 0x74, 0x75, 0x76, 0x77, 0x78,
        0x79, 0x7A, 0x82, 0x83, 0x84, 0x85, 0x86, 0x87,
        0x88, 0x89, 0x8A, 0x92, 0x93, 0x94, 0x95, 0x96,
        0x97, 0x98, 0x99, 0x9A, 0xA2, 0xA3, 0xA4, 0xA5,
        0xA6, 0xA7, 0xA8, 0xA9, 0xAA, 0xB2, 0xB3, 0xB4,
        0xB5, 0xB6, 0xB7, 0xB8, 0xB9, 0xBA, 0xC2, 0xC3,
        0xC4, 0xC5, 0xC6, 0xC7, 0xC8, 0xC9, 0xCA, 0xD2,
        0xD3, 0xD4, 0xD5, 0xD6, 0xD7, 0xD8, 0xD9, 0xDA,
        0xE2, 0xE3, 0xE4, 0xE5, 0xE6, 0xE7, 0xE8, 0xE9,
        0xEA, 0xF2, 0xF3, 0xF4, 0xF5, 0xF6, 0xF7, 0xF8,
        0xF9, 0xFA
    };

    // 由标准表构造的 Huffman 编码表
    private static final HuffmanTable DC_LUMINANCE_TABLE =
            buildTable(DC_LUMINANCE_BITS, DC_VALUES);
    private static final HuffmanTable AC_LUMINANCE_TABLE =
            buildTable(AC_LUMINANCE_BITS, AC_LUMINANCE_VALUES);
    private static final HuffmanTable DC_CHROMINANCE_TABLE =
            buildTable(DC_CHROMINANCE_BITS, DC_VALUES);
    private static final HuffmanTable AC_CHROMINANCE_TABLE =
            buildTable(AC_CHROMINANCE_BITS, AC_CHROMINANCE_VALUES);

    // DCT 余弦表: COS[u][x] = cos((2 * x + 1) * u * PI / 16)
    private static final double[][] COS = new double[8][8];

    // DCT 归一化系数: u 为 0 时取 1 / sqrt(2), 其余取 1
    private static final double[] COS_SCALE = new double[8];

    static {
        // 预计算 8x8 DCT 所需的余弦值与归一化系数
        for (int u = 0; u < 8; u++) {
            COS_SCALE[u] = u == 0 ? 1.0 / Math.sqrt(2.0) : 1.0;
            for (int x = 0; x < 8; x++) {
                COS[u][x] = Math.cos(((2 * x + 1) * u * Math.PI) / 16.0);
            }
        }
    }

    // 工具类禁止实例化
    private FxJpegEncoder() {
        throw new AssertionError("No instances");
    }

    /**
     * 把 JavaFX 图像编码为 JPEG 字节数组 (默认质量 0.9).
     *
     * @param image JavaFX 图像
     * @return JPEG 字节数组
     * @throws IOException 图像无法读取或尺寸非法
     */
    public static byte[] encode(Image image) throws IOException {
        return encode(image, DEFAULT_QUALITY);
    }

    /**
     * 把 JavaFX 图像编码为 JPEG 字节数组.
     *
     * @param image JavaFX 图像
     * @param quality 质量, 取值范围 0.0 - 1.0
     * @return JPEG 字节数组
     * @throws IOException 图像无法读取或尺寸非法
     */
    public static byte[] encode(Image image, double quality) throws IOException {
        Objects.requireNonNull(image, "image");
        validateQuality(quality);
        int width = (int) Math.round(image.getWidth());
        int height = (int) Math.round(image.getHeight());
        if (width <= 0 || height <= 0) {
            throw new IOException("Invalid image size: " + width + "x" + height);
        }
        long pixelCount = (long) width * height;
        if (pixelCount > Integer.MAX_VALUE) {
            throw new IOException("Image too large: " + width + "x" + height);
        }
        PixelReader reader = image.getPixelReader();
        if (reader == null) {
            throw new IOException("Image has no pixel reader");
        }
        int[] pixels = new int[(int) pixelCount];
        reader.getPixels(0, 0, width, height, PixelFormat.getIntArgbInstance(), pixels, 0, width);
        return encode(width, height, pixels, quality);
    }

    /**
     * 把非预乘 ARGB 像素数组编码为 JPEG 字节数组 (默认质量 0.9).
     *
     * @param width 图像宽度 (1 - 65535)
     * @param height 图像高度 (1 - 65535)
     * @param argb ARGB 像素数组, 长度至少为 width * height
     * @return JPEG 字节数组
     */
    public static byte[] encode(int width, int height, int[] argb) {
        return encode(width, height, argb, DEFAULT_QUALITY);
    }

    /**
     * 把非预乘 ARGB 像素数组编码为 JPEG 字节数组.
     *
     * @param width 图像宽度 (1 - 65535)
     * @param height 图像高度 (1 - 65535)
     * @param argb ARGB 像素数组, 长度至少为 width * height
     * @param quality 质量, 取值范围 0.0 - 1.0
     * @return JPEG 字节数组
     */
    public static byte[] encode(int width, int height, int[] argb, double quality) {
        Objects.requireNonNull(argb, "argb");
        validateSize(width, height);
        validateQuality(quality);
        if ((long) width * height > argb.length) {
            throw new IllegalArgumentException("Pixel array too small");
        }
        int[] luminanceQuant = scaleQuantTable(STD_LUMINANCE_QUANT, quality);
        int[] chrominanceQuant = scaleQuantTable(STD_CHROMINANCE_QUANT, quality);
        long estimated = (long) width * height / 2 + 256;
        int initialCapacity = (int) Math.min(16L * 1024 * 1024, Math.max(1024L, estimated));
        ByteArrayOutputStream out = new ByteArrayOutputStream(initialCapacity);
        // 写出文件头, 包含 SOI/APP0/DQT/SOF0/DHT/SOS 标记段
        writeHeaders(out, width, height, luminanceQuant, chrominanceQuant);
        // 编码扫描数据并写出熵编码字节
        BitWriter writer = new BitWriter(out);
        encodeScan(writer, width, height, argb, luminanceQuant, chrominanceQuant);
        writer.finish();
        // 写出 EOI 结束标记
        out.write(0xFF);
        out.write(0xD9);
        return out.toByteArray();
    }

    /**
     * 把 JavaFX 图像直接写入输出流 (JPEG 格式, 默认质量 0.9).
     *
     * @param image JavaFX 图像
     * @param out 输出流
     * @throws IOException 写出失败
     */
    public static void write(Image image, OutputStream out) throws IOException {
        write(image, out, DEFAULT_QUALITY);
    }

    /**
     * 把 JavaFX 图像直接写入输出流 (JPEG 格式).
     *
     * @param image JavaFX 图像
     * @param out 输出流
     * @param quality 质量, 取值范围 0.0 - 1.0
     * @throws IOException 写出失败
     */
    public static void write(Image image, OutputStream out, double quality) throws IOException {
        Objects.requireNonNull(out, "out");
        out.write(encode(image, quality));
    }

    // 校验图像宽高是否合法
    private static void validateSize(int width, int height) {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Invalid image size: " + width + "x" + height);
        }
        if (width > MAX_DIMENSION || height > MAX_DIMENSION) {
            throw new IllegalArgumentException("Image size exceeds JPEG limit: " + width + "x" + height);
        }
    }

    // 校验质量参数是否在 0.0 - 1.0 范围内
    private static void validateQuality(double quality) {
        if (Double.isNaN(quality) || quality < 0.0 || quality > 1.0) {
            throw new IllegalArgumentException("Invalid JPEG quality: " + quality);
        }
    }

    // 按 IJG 质量缩放规则生成量化表
    private static int[] scaleQuantTable(int[] base, double quality) {
        int qualityPercent = (int) Math.round(quality * 100.0);
        if (qualityPercent < 1) {
            qualityPercent = 1;
        } else if (qualityPercent > 100) {
            qualityPercent = 100;
        }
        int scale = qualityPercent < 50
                ? 5000 / qualityPercent
                : 200 - qualityPercent * 2;
        int[] scaled = new int[64];
        for (int i = 0; i < 64; i++) {
            int value = (base[i] * scale + 50) / 100;
            if (value < 1) {
                value = 1;
            } else if (value > 255) {
                value = 255;
            }
            scaled[i] = value;
        }
        return scaled;
    }

    // 根据码长计数与符号列表构造规范 Huffman 编码表
    private static HuffmanTable buildTable(int[] bits, int[] values) {
        int[] codes = new int[256];
        int[] lengths = new int[256];
        int code = 0;
        int index = 0;
        for (int length = 1; length <= 16; length++) {
            int count = bits[length - 1];
            for (int i = 0; i < count; i++) {
                int symbol = values[index++];
                codes[symbol] = code;
                lengths[symbol] = length;
                code++;
            }
            code <<= 1;
        }
        if (index != values.length) {
            throw new IllegalStateException("Huffman table size mismatch");
        }
        return new HuffmanTable(codes, lengths);
    }

    // 写出 JPEG 文件头与各标记段 (SOI/APP0/DQT/SOF0/DHT/SOS)
    private static void writeHeaders(ByteArrayOutputStream out, int width, int height,
            int[] luminanceQuant, int[] chrominanceQuant) {
        // SOI 起始标记
        out.write(0xFF);
        out.write(0xD8);
        // APP0 段: JFIF 头部信息
        out.write(0xFF);
        out.write(0xE0);
        writeUInt16(out, 16);
        out.write('J');
        out.write('F');
        out.write('I');
        out.write('F');
        out.write(0);
        out.write(1);
        out.write(1);
        out.write(0);
        writeUInt16(out, 1);
        writeUInt16(out, 1);
        out.write(0);
        out.write(0);
        // DQT 段: 亮度量化表 (表号 0) 与色度量化表 (表号 1)
        writeQuantTable(out, 0, luminanceQuant);
        writeQuantTable(out, 1, chrominanceQuant);
        // SOF0 段: 8 位基线帧头, 3 个分量均不降采样 (4:4:4)
        out.write(0xFF);
        out.write(0xC0);
        writeUInt16(out, 17);
        out.write(8);
        writeUInt16(out, height);
        writeUInt16(out, width);
        out.write(3);
        writeComponent(out, 1, 0x11, 0);
        writeComponent(out, 2, 0x11, 1);
        writeComponent(out, 3, 0x11, 1);
        // DHT 段: 标准 DC/AC 亮度与色度 Huffman 表
        writeHuffmanTable(out, 0x00, DC_LUMINANCE_BITS, DC_VALUES);
        writeHuffmanTable(out, 0x10, AC_LUMINANCE_BITS, AC_LUMINANCE_VALUES);
        writeHuffmanTable(out, 0x01, DC_CHROMINANCE_BITS, DC_VALUES);
        writeHuffmanTable(out, 0x11, AC_CHROMINANCE_BITS, AC_CHROMINANCE_VALUES);
        // SOS 段: 3 个分量使用对应的 DC/AC Huffman 表
        out.write(0xFF);
        out.write(0xDA);
        writeUInt16(out, 12);
        out.write(3);
        out.write(1);
        out.write(0x00);
        out.write(2);
        out.write(0x11);
        out.write(3);
        out.write(0x11);
        out.write(0);
        out.write(63);
        out.write(0);
    }

    // 写出一个量化表段, 表内数据按 zigzag 顺序排列
    private static void writeQuantTable(ByteArrayOutputStream out, int tableId, int[] quant) {
        out.write(0xFF);
        out.write(0xDB);
        writeUInt16(out, 67);
        // 8 位精度 (高 4 位为 0) 与表号 (低 4 位)
        out.write(tableId & 0x0F);
        for (int k = 0; k < 64; k++) {
            out.write(quant[ZIGZAG_TO_NATURAL[k]] & 0xFF);
        }
    }

    // 写出一个 Huffman 表段
    private static void writeHuffmanTable(ByteArrayOutputStream out, int tableInfo,
            int[] bits, int[] values) {
        out.write(0xFF);
        out.write(0xC4);
        writeUInt16(out, 3 + bits.length + values.length);
        // 高 4 位为表类别 (0 表示 DC, 1 表示 AC), 低 4 位为表号
        out.write(tableInfo);
        for (int bit : bits) {
            out.write(bit & 0xFF);
        }
        for (int value : values) {
            out.write(value & 0xFF);
        }
    }

    // 写出帧头中的单个分量描述
    private static void writeComponent(ByteArrayOutputStream out, int id,
            int sampling, int quantTableId) {
        out.write(id);
        out.write(sampling);
        out.write(quantTableId);
    }

    // 按大端序写出 16 位无符号整数
    private static void writeUInt16(ByteArrayOutputStream out, int value) {
        out.write((value >>> 8) & 0xFF);
        out.write(value & 0xFF);
    }

    // 按 8x8 MCU 顺序编码扫描数据
    private static void encodeScan(BitWriter writer, int width, int height, int[] argb,
            int[] luminanceQuant, int[] chrominanceQuant) {
        // 复用块缓冲区, 避免每个块重复分配
        int[] yBlock = new int[64];
        int[] cbBlock = new int[64];
        int[] crBlock = new int[64];
        int[] coefficients = new int[64];
        double[] temp = new double[64];
        // 各分量的 DC 预测值: 下标 0 为 Y, 1 为 Cb, 2 为 Cr
        int[] previousDc = new int[3];
        int mcuCols = (width + 7) / 8;
        int mcuRows = (height + 7) / 8;
        for (int mcuRow = 0; mcuRow < mcuRows; mcuRow++) {
            int baseY = mcuRow * 8;
            for (int mcuCol = 0; mcuCol < mcuCols; mcuCol++) {
                int baseX = mcuCol * 8;
                // 采样 8x8 块, 超出图像边界的像素复制最近的边缘像素
                for (int dy = 0; dy < 8; dy++) {
                    int sy = baseY + dy;
                    if (sy >= height) {
                        sy = height - 1;
                    }
                    int rowOffset = sy * width;
                    int blockOffset = dy * 8;
                    for (int dx = 0; dx < 8; dx++) {
                        int sx = baseX + dx;
                        if (sx >= width) {
                            sx = width - 1;
                        }
                        int argbPixel = argb[rowOffset + sx];
                        int alpha = (argbPixel >>> 24) & 0xFF;
                        int red = (argbPixel >>> 16) & 0xFF;
                        int green = (argbPixel >>> 8) & 0xFF;
                        int blue = argbPixel & 0xFF;
                        // 透明像素按白色背景合成
                        if (alpha < 255) {
                            int inverse = 255 - alpha;
                            red = (red * alpha + 255 * inverse + 127) / 255;
                            green = (green * alpha + 255 * inverse + 127) / 255;
                            blue = (blue * alpha + 255 * inverse + 127) / 255;
                        }
                        // RGB 转 YCbCr (JFIF 全范围公式)
                        int y = (int) Math.round(0.299 * red + 0.587 * green + 0.114 * blue);
                        int cb = (int) Math.round(
                                -0.168736 * red - 0.331264 * green + 0.5 * blue + 128.0);
                        int cr = (int) Math.round(
                                0.5 * red - 0.418688 * green - 0.081312 * blue + 128.0);
                        int index = blockOffset + dx;
                        yBlock[index] = clampToByte(y) - 128;
                        cbBlock[index] = clampToByte(cb) - 128;
                        crBlock[index] = clampToByte(cr) - 128;
                    }
                }
                // 依次对 Y/Cb/Cr 三个块做 DCT, 量化并做熵编码
                transformAndQuantize(yBlock, luminanceQuant, coefficients, temp);
                encodeBlock(writer, coefficients, previousDc, 0,
                        DC_LUMINANCE_TABLE, AC_LUMINANCE_TABLE);
                transformAndQuantize(cbBlock, chrominanceQuant, coefficients, temp);
                encodeBlock(writer, coefficients, previousDc, 1,
                        DC_CHROMINANCE_TABLE, AC_CHROMINANCE_TABLE);
                transformAndQuantize(crBlock, chrominanceQuant, coefficients, temp);
                encodeBlock(writer, coefficients, previousDc, 2,
                        DC_CHROMINANCE_TABLE, AC_CHROMINANCE_TABLE);
            }
        }
    }

    // 把数值限制在 0 - 255 范围内
    private static int clampToByte(int value) {
        if (value < 0) {
            return 0;
        }
        if (value > 255) {
            return 255;
        }
        return value;
    }

    // 对 8x8 块做二维 DCT 变换并量化, 结果按自然顺序写入 output
    private static void transformAndQuantize(int[] block, int[] quant,
            int[] output, double[] temp) {
        // 行方向一维 DCT
        for (int y = 0; y < 8; y++) {
            int rowOffset = y * 8;
            for (int u = 0; u < 8; u++) {
                double sum = 0.0;
                double[] cosRow = COS[u];
                for (int x = 0; x < 8; x++) {
                    sum += block[rowOffset + x] * cosRow[x];
                }
                temp[rowOffset + u] = sum * COS_SCALE[u];
            }
        }
        // 列方向一维 DCT, 同时除以量化步长并四舍五入取整
        for (int u = 0; u < 8; u++) {
            for (int v = 0; v < 8; v++) {
                double sum = 0.0;
                double[] cosRow = COS[v];
                for (int y = 0; y < 8; y++) {
                    sum += temp[y * 8 + u] * cosRow[y];
                }
                double dct = 0.25 * sum * COS_SCALE[v];
                int naturalIndex = v * 8 + u;
                output[naturalIndex] = (int) Math.round(dct / quant[naturalIndex]);
            }
        }
    }

    // 对单个 8x8 量化系数块做 DC 差分与 AC 游程 Huffman 编码
    private static void encodeBlock(BitWriter writer, int[] coefficients, int[] previousDc,
            int component, HuffmanTable dcTable, HuffmanTable acTable) {
        // DC 系数做差分编码
        int dc = coefficients[0];
        int difference = dc - previousDc[component];
        previousDc[component] = dc;
        int category = bitLength(difference);
        dcTable.write(writer, category);
        writeAmplitude(writer, difference, category);
        // AC 系数按 zigzag 顺序做零游程编码
        int zeroRun = 0;
        for (int zigzagIndex = 1; zigzagIndex < 64; zigzagIndex++) {
            int value = coefficients[ZIGZAG_TO_NATURAL[zigzagIndex]];
            // 基线 JPEG 约束 AC 系数在 -1023 - 1023 范围内
            if (value > MAX_AC_COEFFICIENT) {
                value = MAX_AC_COEFFICIENT;
            } else if (value < -MAX_AC_COEFFICIENT) {
                value = -MAX_AC_COEFFICIENT;
            }
            if (value == 0) {
                zeroRun++;
                continue;
            }
            while (zeroRun > 15) {
                // 16 个连续零使用 ZRL 符号 0xF0 表示
                acTable.write(writer, 0xF0);
                zeroRun -= 16;
            }
            int acCategory = bitLength(value);
            acTable.write(writer, (zeroRun << 4) | acCategory);
            writeAmplitude(writer, value, acCategory);
            zeroRun = 0;
        }
        if (zeroRun > 0) {
            // 块末尾仍有零系数时写出 EOB 符号 0x00
            acTable.write(writer, 0x00);
        }
    }

    // 计算整数绝对值的二进制位长度, 0 返回 0
    private static int bitLength(int value) {
        int abs = value < 0 ? -value : value;
        int bits = 0;
        while (abs != 0) {
            abs >>>= 1;
            bits++;
        }
        return bits;
    }

    // 写出系数的附加位, 负数按反码规则编码
    private static void writeAmplitude(BitWriter writer, int value, int category) {
        if (category == 0) {
            return;
        }
        int encoded = value >= 0 ? value : value + (1 << category) - 1;
        writer.writeBits(encoded, category);
    }

    // 规范 Huffman 编码表, 按符号查表得到码字与码长
    private static final class HuffmanTable {

        private final int[] codes;
        private final int[] lengths;

        private HuffmanTable(int[] codes, int[] lengths) {
            this.codes = codes;
            this.lengths = lengths;
        }

        // 写出指定符号的 Huffman 码字
        private void write(BitWriter writer, int symbol) {
            int length = lengths[symbol];
            if (length == 0) {
                throw new IllegalStateException("Missing Huffman code for symbol: " + symbol);
            }
            writer.writeBits(codes[symbol], length);
        }
    }

    // 按最高位优先顺序写出比特流, 并对 0xFF 字节做填充
    private static final class BitWriter {

        private final ByteArrayOutputStream out;
        private int bitBuffer;
        private int bitCount;

        private BitWriter(ByteArrayOutputStream out) {
            this.out = out;
        }

        // 写出低 count 位数据 (从高位到低位)
        private void writeBits(int value, int count) {
            for (int i = count - 1; i >= 0; i--) {
                bitBuffer = (bitBuffer << 1) | ((value >>> i) & 1);
                bitCount++;
                if (bitCount == 8) {
                    flushByte();
                }
            }
        }

        // 扫描数据结束时用 1 补齐到字节边界
        private void finish() {
            if (bitCount > 0) {
                int remaining = 8 - bitCount;
                bitBuffer = (bitBuffer << remaining) | ((1 << remaining) - 1);
                bitCount = 8;
                flushByte();
            }
        }

        // 输出一个完整字节, 若为 0xFF 则追加 0x00 以避免被当作标记
        private void flushByte() {
            int value = bitBuffer & 0xFF;
            out.write(value);
            if (value == 0xFF) {
                out.write(0x00);
            }
            bitBuffer = 0;
            bitCount = 0;
        }
    }
}
