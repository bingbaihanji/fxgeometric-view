package com.bingbaihanji.gfv.export;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.Charset;
import java.nio.charset.CharsetEncoder;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Deque;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.bingbaihanji.geo.common.awt.GAffineTransform;
import com.bingbaihanji.geo.common.awt.GBasicStroke;
import com.bingbaihanji.geo.common.awt.GBufferedImage;
import com.bingbaihanji.geo.common.awt.GColor;
import com.bingbaihanji.geo.common.awt.GComposite;
import com.bingbaihanji.geo.common.awt.GFont;
import com.bingbaihanji.geo.common.awt.GFontRenderContext;
import com.bingbaihanji.geo.common.awt.GGraphics2D;
import com.bingbaihanji.geo.common.awt.GPaint;
import com.bingbaihanji.geo.common.awt.GPathIterator;
import com.bingbaihanji.geo.common.awt.GShape;
import com.bingbaihanji.geo.common.awt.MyImage;
import com.bingbaihanji.geo.common.util.debug.Log;
import com.bingbaihanji.geo.javafx.awt.FxColorUtil;
import com.bingbaihanji.geo.javafx.awt.GAlphaCompositeFx;
import com.bingbaihanji.geo.javafx.awt.GBasicStrokeFx;
import com.bingbaihanji.geo.javafx.awt.GFontFx;
import com.bingbaihanji.geo.javafx.awt.GFontRenderContextFx;
import com.bingbaihanji.geo.javafx.awt.GGeneralPathFx;
import com.bingbaihanji.geo.javafx.awt.MyImageFx;
import com.bingbaihanji.geo.javafx.image.FxPngEncoder;

import com.itextpdf.text.Document;
import com.itextpdf.text.DocumentException;
import com.itextpdf.text.Rectangle;
import com.itextpdf.text.pdf.BaseFont;
import com.itextpdf.text.pdf.PdfContentByte;
import com.itextpdf.text.pdf.PdfGState;
import com.itextpdf.text.pdf.PdfWriter;

import javafx.application.Platform;
import javafx.geometry.Bounds;
import javafx.geometry.VPos;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.WritableImage;
import javafx.scene.text.Text;
import javafx.scene.text.TextAlignment;
import javafx.scene.text.TextBoundsType;

/**
 * 矢量 PDF 图形上下文: 实现 {@link GGraphics2D}, 通过 iText 5 底层接口输出矢量路径、文字与内嵌图像.
 * <p>
 * 文字使用 Base-14 字体与 WinAnsi 编码; 含非 WinAnsi 字符时在 JavaFX 线程上栅格化为图像嵌入.
 * 内置字体 LaTeX 公式输出为矢量路径, 无法矢量化的公式与普通图像以 PNG 形式内嵌;
 * 渐变等非纯色画笔退化为当前纯色.
 */
public final class GfvPdfGraphics2D implements GGraphics2D, GfvVectorFormulaTarget {

    // iText WinAnsi 编码对应的字符集
    private static final Charset WIN_ANSI = Charset.forName("windows-1252");

    private final int width;
    private final int height;
    private final Document document;
    private final PdfContentByte cb;
    private final double[] transform = GfvVectorPath.identity();
    private final Deque<double[]> transformStack = new ArrayDeque<>();
    private final List<double[]> generalPathLines = new ArrayList<>();
    private final Map<String, BaseFont> baseFonts = new HashMap<>();
    private final Map<Integer, PdfGState> gStates = new HashMap<>();
    private final IdentityHashMap<Object, byte[]> imageBytesCache = new IdentityHashMap<>();
    private GColor color = GColor.BLACK;
    private GColor background = GColor.WHITE;
    private GComposite composite = new GAlphaCompositeFx(1.0);
    private double globalAlpha = 1.0;
    private GFont font = new GFontFx("SansSerif", GFont.PLAIN, 12);
    private GBasicStroke stroke = new GBasicStrokeFx(1.0);
    private double currentOpacity = 1.0;
    private int clipDepth;
    private boolean interpolation;
    private boolean finished;

    /**
     * 构造 PDF 图形上下文, 创建单页文档并准备绘制.
     *
     * @param width 页面宽度 (像素)
     * @param height 页面高度 (像素)
     * @param out PDF 输出流
     * @throws IOException 尺寸无效或 PDF 文档创建失败
     */
    public GfvPdfGraphics2D(int width, int height, OutputStream out) throws IOException {
        if (out == null) {
            throw new IOException("PDF output stream is null");
        }
        if (width <= 0 || height <= 0) {
            throw new IOException("Invalid PDF size: " + width + "x" + height);
        }
        this.width = width;
        this.height = height;
        Document doc;
        PdfWriter pdfWriter;
        PdfContentByte content;
        try {
            doc = new Document(new Rectangle(width, height), 0, 0, 0, 0);
            pdfWriter = PdfWriter.getInstance(doc, out);
            doc.addCreator("GeoFunVis");
            doc.addTitle("GeoFunVis Export");
            doc.open();
            content = pdfWriter.getDirectContent();
        } catch (DocumentException e) {
            throw new IOException(e);
        }
        this.document = doc;
        this.cb = content;
        // 翻转 Y 轴, 使 PDF 用户空间与屏幕坐标系一致 (原点左上, y 向下)
        cb.concatCTM(1, 0, 0, -1, 0, height);
    }

    /**
     * 结束绘制并写出 PDF 文档.
     */
    public void finish() {
        if (!finished) {
            finished = true;
            document.close();
        }
    }

    /**
     * 获取页面宽度.
     *
     * @return 宽度 (像素)
     */
    public int getWidth() {
        return width;
    }

    /**
     * 获取页面高度.
     *
     * @return 高度 (像素)
     */
    public int getHeight() {
        return height;
    }

    // ------------------------------------------------------------------
    // 绘制核心
    // ------------------------------------------------------------------

    // PDF 路径接收器: 二次曲线转为三次曲线后写入 PdfContentByte
    private static final class PdfPathSink implements GfvVectorPath.Sink {

        // 目标内容流
        private final PdfContentByte cb;
        // 当前路径点
        private double currentX;
        private double currentY;
        // 是否存在当前点
        private boolean hasCurrent;
        // 是否写入过路径段
        private boolean hasSegments;

        // 构造路径接收器
        private PdfPathSink(PdfContentByte cb) {
            this.cb = cb;
        }

        @Override
        public void moveTo(double x, double y) {
            cb.moveTo(x, y);
            currentX = x;
            currentY = y;
            hasCurrent = true;
            hasSegments = true;
        }

        @Override
        public void lineTo(double x, double y) {
            if (!hasCurrent) {
                moveTo(x, y);
                return;
            }
            cb.lineTo(x, y);
            currentX = x;
            currentY = y;
            hasSegments = true;
        }

        @Override
        public void quadTo(double x1, double y1, double x, double y) {
            if (!hasCurrent) {
                moveTo(x, y);
                return;
            }
            // 二次贝塞尔等价三次控制点
            double c1x = currentX + 2.0 / 3.0 * (x1 - currentX);
            double c1y = currentY + 2.0 / 3.0 * (y1 - currentY);
            double c2x = x + 2.0 / 3.0 * (x1 - x);
            double c2y = y + 2.0 / 3.0 * (y1 - y);
            cb.curveTo(c1x, c1y, c2x, c2y, x, y);
            currentX = x;
            currentY = y;
            hasSegments = true;
        }

        @Override
        public void cubicTo(double x1, double y1, double x2, double y2, double x, double y) {
            if (!hasCurrent) {
                moveTo(x, y);
                return;
            }
            cb.curveTo(x1, y1, x2, y2, x, y);
            currentX = x;
            currentY = y;
            hasSegments = true;
        }

        @Override
        public void closePath() {
            cb.closePath();
        }

        // 判断路径是否包含有效段
        private boolean hasSegments() {
            return hasSegments;
        }
    }

    // 应用填充颜色与不透明度
    private void applyFillColor() {
        applyOpacity(GfvVectorPath.opacity(color, globalAlpha));
        cb.setRGBColorFill(color.getRed(), color.getGreen(), color.getBlue());
    }

    // 应用描边颜色、线宽、端点、连接、虚线并重置虚线
    private void applyStroke() {
        double scale = GfvVectorPath.scaleFactor(transform);
        applyOpacity(GfvVectorPath.opacity(color, globalAlpha));
        cb.setRGBColorStroke(color.getRed(), color.getGreen(), color.getBlue());
        cb.setLineWidth(stroke.getLineWidth() * scale);
        cb.setLineCap(stroke.getEndCap());
        cb.setLineJoin(stroke.getLineJoin());
        double miter = stroke.getMiterLimit();
        if (miter > 0) {
            cb.setMiterLimit(miter);
        }
        double[] dash = stroke.getDashArray();
        if (dash != null && dash.length > 0) {
            double[] scaled = new double[dash.length];
            for (int i = 0; i < dash.length; i++) {
                scaled[i] = dash[i] * scale;
            }
            cb.setLineDash(scaled, 0);
        } else {
            cb.setLineDash(0);
        }
    }

    // 按需应用图形状态透明度
    private void applyOpacity(double opacity) {
        double op = Math.max(0.0, Math.min(1.0, opacity));
        if (currentOpacity >= 0 && Math.abs(op - currentOpacity) < 0.001) {
            return;
        }
        int key = (int) Math.round(op * 1000);
        PdfGState state = gStates.get(key);
        if (state == null) {
            state = new PdfGState();
            float alpha = key / 1000f;
            state.setFillOpacity(alpha);
            state.setStrokeOpacity(alpha);
            gStates.put(key, state);
        }
        cb.setGState(state);
        currentOpacity = op;
    }

    // 填充形状
    private void fillShape(GShape shape) {
        if (shape == null) {
            return;
        }
        applyFillColor();
        PdfPathSink sink = new PdfPathSink(cb);
        GfvVectorPath.emit(shape, transform, sink);
        if (!sink.hasSegments()) {
            return;
        }
        int rule = shape.getPathIterator(null).getWindingRule();
        if (rule == GPathIterator.WIND_EVEN_ODD) {
            cb.eoFill();
        } else {
            cb.fill();
        }
    }

    // 描边形状
    private void strokeShape(GShape shape) {
        if (shape == null) {
            return;
        }
        applyStroke();
        PdfPathSink sink = new PdfPathSink(cb);
        GfvVectorPath.emit(shape, transform, sink);
        if (sink.hasSegments()) {
            cb.stroke();
        }
    }

    // 解码 base64 图像数据, 支持 data URI 前缀
    private static byte[] decodeBase64Image(String base64) {
        if (base64 == null || base64.isEmpty()) {
            return null;
        }
        String data = base64;
        if (data.startsWith("data:")) {
            int comma = data.indexOf(',');
            if (comma < 0) {
                return null;
            }
            data = data.substring(comma + 1);
        }
        try {
            return Base64.getDecoder().decode(data);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    // 解析 MyImage 的 PNG 字节
    private byte[] imageBytes(MyImage img) {
        if (img == null) {
            return null;
        }
        byte[] cached = imageBytesCache.get(img);
        if (cached != null) {
            return cached;
        }
        byte[] bytes = null;
        if (img instanceof MyImageFx && ((MyImageFx) img).getImage() != null) {
            try {
                bytes = FxPngEncoder.encode(((MyImageFx) img).getImage());
            } catch (IOException e) {
                Log.debug(e);
                bytes = null;
            }
        }
        if (bytes != null) {
            imageBytesCache.put(img, bytes);
        }
        return bytes;
    }

    // 解析 GBufferedImage 的 PNG 字节
    private byte[] bufferedImageBytes(GBufferedImage img) {
        if (img == null) {
            return null;
        }
        byte[] cached = imageBytesCache.get(img);
        if (cached != null) {
            return cached;
        }
        byte[] bytes = decodeBase64Image(img.getBase64());
        if (bytes != null) {
            imageBytesCache.put(img, bytes);
        }
        return bytes;
    }

    // 把 PNG 字节按当前变换内嵌到 PDF 页面
    private void emitImageBytes(byte[] png, double x, double y, double w, double h) {
        if (png == null || png.length == 0 || w <= 0 || h <= 0) {
            return;
        }
        try {
            com.itextpdf.text.Image pdfImage = com.itextpdf.text.Image.getInstance(png);
            double m00 = transform[0];
            double m10 = transform[1];
            double m01 = transform[2];
            double m11 = transform[3];
            double m02 = transform[4];
            double m12 = transform[5];
            // 图像单元正方形 (u, v) 映射到局部区域后经当前变换写入 PDF 用户空间
            double a = m00 * w;
            double b = m10 * w;
            double c = -m01 * h;
            double d = -m11 * h;
            double e = m00 * x + m01 * (y + h) + m02;
            double f = m10 * x + m11 * (y + h) + m12;
            cb.addImage(pdfImage, a, b, c, d, e, f);
        } catch (IOException | DocumentException ex) {
            throw new IllegalStateException("Failed to embed PDF image", ex);
        }
    }

    // 选择与 GFont 对应的 Base-14 字体名
    private static String baseFontName(GFont f) {
        String raw = f.getFontName();
        String name = raw == null ? "" : raw.trim().toLowerCase(Locale.ROOT);
        boolean bold = f.isBold();
        boolean italic = f.isItalic();
        if (GfvVectorPath.isMonospace(name)) {
            if (bold && italic) {
                return BaseFont.COURIER_BOLDOBLIQUE;
            }
            if (bold) {
                return BaseFont.COURIER_BOLD;
            }
            if (italic) {
                return BaseFont.COURIER_OBLIQUE;
            }
            return BaseFont.COURIER;
        }
        if (GfvVectorPath.isSerif(name)) {
            if (bold && italic) {
                return BaseFont.TIMES_BOLDITALIC;
            }
            if (bold) {
                return BaseFont.TIMES_BOLD;
            }
            if (italic) {
                return BaseFont.TIMES_ITALIC;
            }
            return BaseFont.TIMES_ROMAN;
        }
        if (bold && italic) {
            return BaseFont.HELVETICA_BOLDOBLIQUE;
        }
        if (bold) {
            return BaseFont.HELVETICA_BOLD;
        }
        if (italic) {
            return BaseFont.HELVETICA_OBLIQUE;
        }
        return BaseFont.HELVETICA;
    }

    // 获取并缓存 BaseFont
    private BaseFont baseFont(GFont f) {
        String name = baseFontName(f);
        BaseFont bf = baseFonts.get(name);
        if (bf == null) {
            try {
                bf = BaseFont.createFont(name, BaseFont.WINANSI, BaseFont.NOT_EMBEDDED);
            } catch (IOException | DocumentException e) {
                throw new IllegalStateException("Failed to load PDF base font: " + name, e);
            }
            baseFonts.put(name, bf);
        }
        return bf;
    }

    // 判断文本是否可全部用 WinAnsi 编码
    private static boolean isWinAnsiText(String str) {
        return WIN_ANSI.newEncoder().canEncode(str);
    }

    // 过滤掉 WinAnsi 无法编码的字符
    private static String filterWinAnsi(String str) {
        CharsetEncoder encoder = WIN_ANSI.newEncoder();
        StringBuilder sb = new StringBuilder(str.length());
        for (int i = 0; i < str.length(); i++) {
            char c = str.charAt(i);
            if (encoder.canEncode(String.valueOf(c))) {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    // 在 JavaFX 线程上把包含非 WinAnsi 字符的文本栅格化为图像后嵌入
    private void drawTextAsImage(String text, double x, double y) {
        javafx.scene.text.Font fxFont = GFontFx.toFxFont(font);
        Text measure = new Text(text);
        measure.setFont(fxFont);
        measure.setBoundsType(TextBoundsType.LOGICAL);
        Bounds bounds = measure.getLayoutBounds();
        int w = Math.max(1, (int) Math.ceil(bounds.getWidth())) + 2;
        int h = Math.max(1, (int) Math.ceil(bounds.getHeight())) + 2;
        double ascent = measure.getBaselineOffset();
        Canvas canvas = new Canvas(w, h);
        GraphicsContext gc = canvas.getGraphicsContext2D();
        gc.setFont(fxFont);
        gc.setFill(FxColorUtil.toFxColor(GColor.newColor(
                color.getRed(), color.getGreen(), color.getBlue(), 255)));
        gc.setGlobalAlpha(GfvVectorPath.opacity(color, globalAlpha));
        gc.setTextAlign(TextAlignment.LEFT);
        gc.setTextBaseline(VPos.BASELINE);
        gc.fillText(text, 1, 1 + ascent);
        WritableImage image = canvas.snapshot(null, null);
        try {
            byte[] png = FxPngEncoder.encode(image);
            emitImageBytes(png, x - 1, y - ascent - 1, w, h);
        } catch (IOException e) {
            Log.debug(e);
        }
    }

    // ------------------------------------------------------------------
    // GGraphics2D
    // ------------------------------------------------------------------

    @Override
    public void draw(GShape s) {
        strokeShape(s);
    }

    @Override
    public void fill(GShape s) {
        fillShape(s);
    }

    @Override
    public void drawImage(GBufferedImage img, int x, int y) {
        byte[] bytes = bufferedImageBytes(img);
        if (bytes != null) {
            emitImageBytes(bytes, x, y, img.getWidth(), img.getHeight());
        }
    }

    @Override
    public void drawImage(MyImage img, int x, int y) {
        byte[] bytes = imageBytes(img);
        if (bytes == null) {
            return;
        }
        double w = img.getWidth();
        double h = img.getHeight();
        if (img instanceof MyImageFx && ((MyImageFx) img).getImage() != null) {
            w = ((MyImageFx) img).getImage().getWidth();
            h = ((MyImageFx) img).getImage().getHeight();
        }
        emitImageBytes(bytes, x, y, w, h);
    }

    @Override
    public void drawImage(MyImage img, int dx, int dy, int dw, int dh) {
        emitImageBytes(imageBytes(img), dx, dy, dw, dh);
    }

    @Override
    public void drawImage(MyImage img, int sx, int sy, int sw, int sh,
            int dx, int dy, int dw, int dh) {
        // PDF 图像不支持直接裁剪源区域, 按目标矩形完整绘制
        emitImageBytes(imageBytes(img), dx, dy, dw, dh);
    }

    @Override
    public void drawString(String str, int x, int y) {
        drawString(str, (double) x, (double) y);
    }

    @Override
    public void drawString(String str, double x, double y) {
        if (str == null || str.isEmpty()) {
            return;
        }
        String text = str;
        if (!isWinAnsiText(text)) {
            if (Platform.isFxApplicationThread()) {
                drawTextAsImage(text, x, y);
                return;
            }
            text = filterWinAnsi(text);
            if (text.isEmpty()) {
                return;
            }
        }
        BaseFont bf = baseFont(font);
        double size = font.getSize() > 0 ? font.getSize() : 12;
        // 把文本空间经当前变换映射到 y 向下的 PDF 用户空间
        double ta = transform[0];
        double tb = transform[1];
        double tc = -transform[2];
        double td = -transform[3];
        double te = transform[0] * x + transform[2] * y + transform[4];
        double tf = transform[1] * x + transform[3] * y + transform[5];
        applyFillColor();
        cb.beginText();
        cb.setFontAndSize(bf, (float) size);
        cb.setTextMatrix((float) ta, (float) tb, (float) tc, (float) td, (float) te, (float) tf);
        cb.showText(text);
        cb.endText();
    }

    @Override
    public void setComposite(GComposite comp) {
        if (comp != null) {
            composite = comp;
            if (comp instanceof GAlphaCompositeFx) {
                globalAlpha = ((GAlphaCompositeFx) comp).getAlpha();
            }
        }
    }

    @Override
    public void setPaint(GPaint paint) {
        if (paint instanceof GColor) {
            color = (GColor) paint;
        }
    }

    @Override
    public void setStroke(GBasicStroke s) {
        if (s != null) {
            stroke = s;
        }
    }

    @Override
    public GBasicStroke getStroke() {
        return stroke;
    }

    @Override
    public void setRenderingHint(int hintKey, int hintValue) {
        // PDF 矢量输出无渲染提示
    }

    @Override
    public void translate(double tx, double ty) {
        GfvVectorPath.concat(transform, 1, 0, 0, 1, tx, ty);
    }

    @Override
    public void scale(double sx, double sy) {
        GfvVectorPath.concat(transform, sx, 0, 0, sy, 0, 0);
    }

    @Override
    public void transform(GAffineTransform tx) {
        if (tx == null) {
            return;
        }
        GfvVectorPath.concat(transform, tx.getScaleX(), tx.getShearY(), tx.getShearX(),
                tx.getScaleY(), tx.getTranslateX(), tx.getTranslateY());
    }

    @Override
    public GComposite getComposite() {
        return composite;
    }

    @Override
    public GColor getBackground() {
        return background;
    }

    @Override
    public GFontRenderContext getFontRenderContext() {
        return GFontRenderContextFx.INSTANCE;
    }

    @Override
    public GColor getColor() {
        return color;
    }

    @Override
    public GFont getFont() {
        return font;
    }

    @Override
    public void setFont(GFont font) {
        if (font != null) {
            this.font = font;
        }
    }

    @Override
    public void setColor(GColor color) {
        if (color != null) {
            this.color = color;
        }
    }

    @Override
    public void fillRect(int x, int y, int w, int h) {
        applyFillColor();
        PdfPathSink sink = new PdfPathSink(cb);
        GfvVectorPath.emitRect(x, y, w, h, transform, sink);
        if (sink.hasSegments()) {
            cb.fill();
        }
    }

    @Override
    public void clearRect(int x, int y, int w, int h) {
        // PDF 页面空白区域即透明
    }

    @Override
    public void drawLine(int x1, int y1, int x2, int y2) {
        applyStroke();
        PdfPathSink sink = new PdfPathSink(cb);
        GfvVectorPath.emitLine(x1, y1, x2, y2, transform, sink);
        if (sink.hasSegments()) {
            cb.stroke();
        }
    }

    @Override
    public void setClip(GShape shape) {
        if (shape == null) {
            resetClip();
            return;
        }
        cb.saveState();
        PdfPathSink sink = new PdfPathSink(cb);
        GfvVectorPath.emit(shape, transform, sink);
        if (sink.hasSegments()) {
            int rule = shape.getPathIterator(null).getWindingRule();
            if (rule == GPathIterator.WIND_EVEN_ODD) {
                cb.eoClip();
            } else {
                cb.clip();
            }
            cb.newPath();
            clipDepth++;
        } else {
            cb.restoreState();
        }
    }

    @Override
    public void resetClip() {
        if (clipDepth > 0) {
            cb.restoreState();
            clipDepth--;
            currentOpacity = -1;
        }
    }

    @Override
    public void drawRect(int x, int y, int width, int height) {
        applyStroke();
        PdfPathSink sink = new PdfPathSink(cb);
        GfvVectorPath.emitRect(x, y, width, height, transform, sink);
        if (sink.hasSegments()) {
            cb.stroke();
        }
    }

    @Override
    public void setClip(double x, double y, double width, double height) {
        setClip(x, y, width, height, true);
    }

    @Override
    public void setClip(double x, double y, double width, double height, boolean saveContext) {
        GGeneralPathFx path = new GGeneralPathFx(GPathIterator.WIND_NON_ZERO);
        path.moveTo(x, y);
        path.lineTo(x + width, y);
        path.lineTo(x + width, y + height);
        path.lineTo(x, y + height);
        path.closePath();
        setClip(path);
    }

    @Override
    public void drawRoundRect(int x, int y, int width, int height, int arcWidth, int arcHeight) {
        applyStroke();
        PdfPathSink sink = new PdfPathSink(cb);
        GfvVectorPath.emitRoundRect(x, y, width, height, arcWidth, arcHeight, transform, sink);
        if (sink.hasSegments()) {
            cb.stroke();
        }
    }

    @Override
    public void fillRoundRect(int x, int y, int width, int height, int arcWidth, int arcHeight) {
        applyFillColor();
        PdfPathSink sink = new PdfPathSink(cb);
        GfvVectorPath.emitRoundRect(x, y, width, height, arcWidth, arcHeight, transform, sink);
        if (sink.hasSegments()) {
            cb.fill();
        }
    }

    @Override
    public void setAntialiasing() {
        // PDF 矢量路径由阅读器抗锯齿渲染
    }

    @Override
    public void setTransparent() {
        // PDF 默认白色页面背景
    }

    @Override
    public Object setInterpolationHint(boolean needsInterpolationRenderingHint) {
        Object old = interpolation;
        interpolation = needsInterpolationRenderingHint;
        return old;
    }

    @Override
    public void resetInterpolationHint(Object oldInterpolationHint) {
        interpolation = oldInterpolationHint instanceof Boolean && (Boolean) oldInterpolationHint;
    }

    @Override
    public void updateCanvasColor() {
        // PDF 无画布背景色状态
    }

    @Override
    public void drawStraightLine(double x1, double y1, double x2, double y2) {
        drawLine((int) Math.round(x1), (int) Math.round(y1),
                (int) Math.round(x2), (int) Math.round(y2));
    }

    @Override
    public void saveTransform() {
        transformStack.push(GfvVectorPath.copy(transform));
    }

    @Override
    public void restoreTransform() {
        if (!transformStack.isEmpty()) {
            double[] saved = transformStack.pop();
            System.arraycopy(saved, 0, transform, 0, saved.length);
        }
    }

    @Override
    public void startGeneralPath() {
        generalPathLines.clear();
    }

    @Override
    public void addStraightLineToGeneralPath(double x1, double y1, double x2, double y2) {
        generalPathLines.add(new double[] {x1, y1, x2, y2});
    }

    @Override
    public void endAndDrawGeneralPath() {
        if (generalPathLines.isEmpty()) {
            return;
        }
        applyStroke();
        double lastX = Double.NaN;
        double lastY = Double.NaN;
        boolean any = false;
        for (double[] line : generalPathLines) {
            double[] start = new double[2];
            double[] end = new double[2];
            GfvVectorPath.transformPoint(transform, line[0], line[1], start);
            GfvVectorPath.transformPoint(transform, line[2], line[3], end);
            if (Double.isNaN(lastX) || Math.abs(start[0] - lastX) > 1e-6
                    || Math.abs(start[1] - lastY) > 1e-6) {
                cb.moveTo(start[0], start[1]);
            }
            cb.lineTo(end[0], end[1]);
            lastX = end[0];
            lastY = end[1];
            any = true;
        }
        generalPathLines.clear();
        if (any) {
            cb.stroke();
        }
    }

    @Override
    public void setShadowProperties(String color, double shadowOffsetX,
            double shadowOffsetY, double shadowBlur) {
        // PDF 导出不绘制阴影
    }

    @Override
    public void clearShadow() {
        // PDF 导出不绘制阴影
    }
}
