package com.bingbaihanji.gfv.export;

import java.util.Locale;

import com.bingbaihanji.geo.common.awt.GColor;
import com.bingbaihanji.geo.common.awt.GFont;
import com.bingbaihanji.geo.common.awt.GPathIterator;
import com.bingbaihanji.geo.common.awt.GShape;

/**
 * 矢量导出共用的路径遍历、坐标变换、字体映射与数值格式化工具.
 */
final class GfvVectorPath {

    // 三次贝塞尔曲线逼近四分之一圆时的控制点比例
    private static final double ARC_KAPPA = 0.5522847498307936;

    // 工具类禁止实例化
    private GfvVectorPath() {
    }

    /**
     * 矢量路径接收器: 回调坐标均已应用当前变换并转换到输出空间.
     */
    interface Sink {

        // 移动到指定点
        void moveTo(double x, double y);

        // 连接到指定点
        void lineTo(double x, double y);

        // 二次贝塞尔曲线, (x1, y1) 为控制点, (x, y) 为终点
        void quadTo(double x1, double y1, double x, double y);

        // 三次贝塞尔曲线, (x1, y1) (x2, y2) 为控制点, (x, y) 为终点
        void cubicTo(double x1, double y1, double x2, double y2, double x, double y);

        // 闭合当前子路径
        void closePath();
    }

    /**
     * 创建单位变换矩阵, 按 [m00, m10, m01, m11, m02, m12] 顺序存放.
     *
     * @return 新的单位矩阵
     */
    static double[] identity() {
        return new double[] {1, 0, 0, 1, 0, 0};
    }

    /**
     * 复制变换矩阵.
     *
     * @param m 源矩阵
     * @return 矩阵副本
     */
    static double[] copy(double[] m) {
        return new double[] {m[0], m[1], m[2], m[3], m[4], m[5]};
    }

    /**
     * 把矩阵 m 右乘变换 T, 等价于先应用 T 再应用 m.
     *
     * @param m 被修改的矩阵
     * @param a T 的 m00
     * @param b T 的 m10
     * @param c T 的 m01
     * @param d T 的 m11
     * @param e T 的 m02
     * @param f T 的 m12
     */
    static void concat(double[] m, double a, double b, double c, double d, double e, double f) {
        double m00 = m[0];
        double m10 = m[1];
        double m01 = m[2];
        double m11 = m[3];
        double m02 = m[4];
        double m12 = m[5];
        // 计算 m × T 的六个矩阵分量
        m[0] = m00 * a + m01 * b;
        m[1] = m10 * a + m11 * b;
        m[2] = m00 * c + m01 * d;
        m[3] = m10 * c + m11 * d;
        m[4] = m00 * e + m01 * f + m02;
        m[5] = m10 * e + m11 * f + m12;
    }

    /**
     * 判断矩阵是否为恒等变换.
     *
     * @param m 变换矩阵
     * @return 是否接近单位矩阵
     */
    static boolean isIdentity(double[] m) {
        return Math.abs(m[0] - 1.0) < 1e-9 && Math.abs(m[1]) < 1e-9
                && Math.abs(m[2]) < 1e-9 && Math.abs(m[3] - 1.0) < 1e-9
                && Math.abs(m[4]) < 1e-9 && Math.abs(m[5]) < 1e-9;
    }

    /**
     * 计算变换矩阵的均匀缩放因子, 用于按比例缩放线宽与虚线间隔.
     *
     * @param m 变换矩阵
     * @return 缩放因子, 退化矩阵返回 1
     */
    static double scaleFactor(double[] m) {
        double det = Math.abs(m[0] * m[3] - m[2] * m[1]);
        double scale = Math.sqrt(det);
        return scale > 1e-12 ? scale : 1.0;
    }

    /**
     * 用变换矩阵映射点 (x, y) 并把结果写入 out.
     *
     * @param m 变换矩阵
     * @param x 输入 x 坐标
     * @param y 输入 y 坐标
     * @param out 长度为 2 的输出数组
     */
    static void transformPoint(double[] m, double x, double y, double[] out) {
        out[0] = m[0] * x + m[2] * y + m[4];
        out[1] = m[1] * x + m[3] * y + m[5];
    }

    /**
     * 把矩阵格式化为 SVG matrix(a b c d e f) 参数串.
     *
     * @param m 变换矩阵
     * @return 矩阵参数字符串
     */
    static String matrixString(double[] m) {
        return fmt(m[0]) + " " + fmt(m[1]) + " " + fmt(m[2]) + " "
                + fmt(m[3]) + " " + fmt(m[4]) + " " + fmt(m[5]);
    }

    /**
     * 遍历任意 GShape 的路径段并按变换矩阵映射后写入接收器.
     *
     * @param shape 源形状
     * @param m 当前变换矩阵
     * @param sink 目标接收器
     */
    static void emit(GShape shape, double[] m, Sink sink) {
        if (shape == null) {
            return;
        }
        GPathIterator it = shape.getPathIterator(null);
        double[] coords = new double[6];
        double[] p1 = new double[2];
        double[] p2 = new double[2];
        double[] p3 = new double[2];
        while (!it.isDone()) {
            int type = it.currentSegment(coords);
            switch (type) {
                case GPathIterator.SEG_MOVETO:
                    transformPoint(m, coords[0], coords[1], p1);
                    sink.moveTo(p1[0], p1[1]);
                    break;
                case GPathIterator.SEG_LINETO:
                    transformPoint(m, coords[0], coords[1], p1);
                    sink.lineTo(p1[0], p1[1]);
                    break;
                case GPathIterator.SEG_QUADTO:
                    transformPoint(m, coords[0], coords[1], p1);
                    transformPoint(m, coords[2], coords[3], p2);
                    sink.quadTo(p1[0], p1[1], p2[0], p2[1]);
                    break;
                case GPathIterator.SEG_CUBICTO:
                    transformPoint(m, coords[0], coords[1], p1);
                    transformPoint(m, coords[2], coords[3], p2);
                    transformPoint(m, coords[4], coords[5], p3);
                    sink.cubicTo(p1[0], p1[1], p2[0], p2[1], p3[0], p3[1]);
                    break;
                case GPathIterator.SEG_CLOSE:
                    sink.closePath();
                    break;
                default:
                    break;
            }
            it.next();
        }
    }

    /**
     * 发出一个矩形路径.
     *
     * @param x 左上角 x
     * @param y 左上角 y
     * @param width 宽度
     * @param height 高度
     * @param m 变换矩阵
     * @param sink 目标接收器
     */
    static void emitRect(double x, double y, double width, double height, double[] m, Sink sink) {
        double[] p = new double[2];
        transformPoint(m, x, y, p);
        sink.moveTo(p[0], p[1]);
        transformPoint(m, x + width, y, p);
        sink.lineTo(p[0], p[1]);
        transformPoint(m, x + width, y + height, p);
        sink.lineTo(p[0], p[1]);
        transformPoint(m, x, y + height, p);
        sink.lineTo(p[0], p[1]);
        sink.closePath();
    }

    /**
     * 发出一段直线路径.
     *
     * @param x1 起点 x
     * @param y1 起点 y
     * @param x2 终点 x
     * @param y2 终点 y
     * @param m 变换矩阵
     * @param sink 目标接收器
     */
    static void emitLine(double x1, double y1, double x2, double y2, double[] m, Sink sink) {
        double[] p = new double[2];
        transformPoint(m, x1, y1, p);
        sink.moveTo(p[0], p[1]);
        transformPoint(m, x2, y2, p);
        sink.lineTo(p[0], p[1]);
    }

    /**
     * 发出一个圆角矩形路径.
     *
     * @param x 左上角 x
     * @param y 左上角 y
     * @param width 宽度
     * @param height 高度
     * @param arcWidth 圆角水平直径
     * @param arcHeight 圆角垂直直径
     * @param m 变换矩阵
     * @param sink 目标接收器
     */
    static void emitRoundRect(double x, double y, double width, double height,
            double arcWidth, double arcHeight, double[] m, Sink sink) {
        double w = Math.max(0, width);
        double h = Math.max(0, height);
        double rx = Math.min(Math.max(0, arcWidth) / 2.0, w / 2.0);
        double ry = Math.min(Math.max(0, arcHeight) / 2.0, h / 2.0);
        double kx = rx * ARC_KAPPA;
        double ky = ry * ARC_KAPPA;
        double[] p = new double[2];
        // 左上角起点并沿上边移动到右上角
        transformPoint(m, x + rx, y, p);
        sink.moveTo(p[0], p[1]);
        transformPoint(m, x + w - rx, y, p);
        sink.lineTo(p[0], p[1]);
        // 右上圆角
        emitCubic(m, sink, x + w - rx + kx, y, x + w, y + ry - ky, x + w, y + ry);
        // 右边
        transformPoint(m, x + w, y + h - ry, p);
        sink.lineTo(p[0], p[1]);
        // 右下圆角
        emitCubic(m, sink, x + w, y + h - ry + ky, x + w - rx + kx, y + h, x + w - rx, y + h);
        // 下边
        transformPoint(m, x + rx, y + h, p);
        sink.lineTo(p[0], p[1]);
        // 左下圆角
        emitCubic(m, sink, x + rx - kx, y + h, x, y + h - ry + ky, x, y + h - ry);
        // 左边
        transformPoint(m, x, y + ry, p);
        sink.lineTo(p[0], p[1]);
        // 左上圆角
        emitCubic(m, sink, x, y + ry - ky, x + rx - kx, y, x + rx, y);
        sink.closePath();
    }

    // 发出三次贝塞尔曲线并应用变换矩阵
    private static void emitCubic(double[] m, Sink sink, double x1, double y1,
            double x2, double y2, double x3, double y3) {
        double[] p1 = new double[2];
        double[] p2 = new double[2];
        double[] p3 = new double[2];
        transformPoint(m, x1, y1, p1);
        transformPoint(m, x2, y2, p2);
        transformPoint(m, x3, y3, p3);
        sink.cubicTo(p1[0], p1[1], p2[0], p2[1], p3[0], p3[1]);
    }

    /**
     * 格式化坐标数值: 固定小数位后去除末尾零.
     *
     * @param value 数值
     * @param digits 小数位数
     * @return 格式化字符串
     */
    static String fmtFixed(double value, int digits) {
        if (Double.isNaN(value) || Double.isInfinite(value) || Math.abs(value) < 1e-9) {
            return "0";
        }
        String s = String.format(Locale.ROOT, "%." + digits + "f", value);
        if (s.indexOf('.') >= 0) {
            int end = s.length();
            while (end > 0 && s.charAt(end - 1) == '0') {
                end--;
            }
            if (end > 0 && s.charAt(end - 1) == '.') {
                end--;
            }
            s = s.substring(0, end);
        }
        return "-0".equals(s) || s.isEmpty() ? "0" : s;
    }

    /**
     * 格式化坐标数值, 最多保留 4 位小数.
     *
     * @param value 数值
     * @return 格式化字符串
     */
    static String fmt(double value) {
        return fmtFixed(value, 4);
    }

    /**
     * 格式化 0 到 1 的不透明度数值, 保留 3 位小数.
     *
     * @param opacity 不透明度
     * @return 格式化字符串
     */
    static String fmtOpacity(double opacity) {
        return fmtFixed(Math.max(0.0, Math.min(1.0, opacity)), 3);
    }

    /**
     * 把颜色转换为 SVG / CSS 十六进制 RGB 字符串.
     *
     * @param color 跨平台颜色
     * @return #rrggbb 字符串
     */
    static String hexColor(GColor color) {
        GColor c = color == null ? GColor.BLACK : color;
        return String.format(Locale.ROOT, "#%02x%02x%02x",
                c.getRed(), c.getGreen(), c.getBlue());
    }

    /**
     * 计算颜色透明度与全局透明度的复合不透明度.
     *
     * @param color 颜色
     * @param globalAlpha 全局透明度
     * @return 0 到 1 的不透明度
     */
    static double opacity(GColor color, double globalAlpha) {
        double base = color == null ? 1.0 : color.getAlpha() / 255.0;
        return Math.max(0.0, Math.min(1.0, base * globalAlpha));
    }

    /**
     * 把跨平台字体映射为 SVG 通用字体族名.
     *
     * @param font 字体
     * @return SVG font-family 值
     */
    static String svgFontFamily(GFont font) {
        String raw = font == null ? null : font.getFontName();
        String name = raw == null ? "" : raw.trim().toLowerCase(Locale.ROOT);
        if (isMonospace(name)) {
            return "monospace";
        }
        if (isSerif(name)) {
            return "serif";
        }
        if (name.equals("sans") || name.equals("sansserif") || name.equals("sans-serif")
                || name.contains("sans") || name.equals("dialog")) {
            return "sans-serif";
        }
        return raw == null || raw.trim().isEmpty() ? "sans-serif" : raw.trim();
    }

    // 判断字体族名是否表示等宽字体
    static boolean isMonospace(String name) {
        return name.equals("mono") || name.equals("monospaced") || name.equals("dialoginput")
                || name.contains("courier") || name.contains("monospace");
    }

    // 判断字体族名是否表示衬线字体
    static boolean isSerif(String name) {
        return name.equals("serif") || name.contains("times") || name.contains("roman")
                || (name.contains("serif") && !name.contains("sans"));
    }
}
