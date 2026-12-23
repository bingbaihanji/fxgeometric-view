package com.bingbaihanji.gfv.export;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.List;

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
import com.bingbaihanji.geo.javafx.awt.GAlphaCompositeFx;
import com.bingbaihanji.geo.javafx.awt.GFontFx;
import com.bingbaihanji.geo.javafx.awt.GFontRenderContextFx;
import com.bingbaihanji.geo.javafx.awt.GGeneralPathFx;
import com.bingbaihanji.geo.javafx.awt.GBasicStrokeFx;
import com.bingbaihanji.geo.javafx.awt.MyImageFx;
import com.bingbaihanji.geo.javafx.image.FxPngEncoder;

/**
 * 矢量 SVG 图形上下文: 实现 {@link GGraphics2D}, 把绘图区绘制操作输出为纯矢量 SVG 元素.
 * <p>
 * 支持路径填充与描边, 虚线, 圆角矩形, 变换, 裁剪, 透明度和文字; 图像以 base64 PNG/SVG 内嵌,
 * 内置字体 LaTeX 公式输出为矢量路径, 无法矢量化的公式回退为内嵌图像.
 */
public final class GfvSvgGraphics2D implements GGraphics2D, GfvVectorFormulaTarget {

    private final int width;
    private final int height;
    private final StringBuilder body = new StringBuilder();
    private final StringBuilder defs = new StringBuilder();
    private final double[] transform = GfvVectorPath.identity();
    private final Deque<double[]> transformStack = new ArrayDeque<>();
    private final Deque<List<String>> clipStack = new ArrayDeque<>();
    private List<String> activeClips = new ArrayList<>();
    private final IdentityHashMap<Object, String> imageUriCache = new IdentityHashMap<>();
    private final List<double[]> generalPathLines = new ArrayList<>();
    private int clipSeq;
    private GColor color = GColor.BLACK;
    private GColor background = GColor.WHITE;
    private GComposite composite = new GAlphaCompositeFx(1.0);
    private double globalAlpha = 1.0;
    private GFont font = new GFontFx("SansSerif", GFont.PLAIN, 12);
    private GBasicStroke stroke = new GBasicStrokeFx(1.0);
    private boolean interpolation;

    /**
     * 构造 SVG 图形上下文.
     *
     * @param width 输出宽度 (像素)
     * @param height 输出高度 (像素)
     */
    public GfvSvgGraphics2D(int width, int height) {
        this.width = Math.max(1, width);
        this.height = Math.max(1, height);
    }

    /**
     * 生成完整 SVG 文档文本.
     *
     * @return SVG 文档
     */
    public String toSvg() {
        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        sb.append("<svg xmlns=\"http://www.w3.org/2000/svg\" ")
                .append("xmlns:xlink=\"http://www.w3.org/1999/xlink\" ")
                .append("width=\"").append(width).append("\" height=\"").append(height)
                .append("\" viewBox=\"0 0 ").append(width).append(' ').append(height).append("\">\n");
        if (defs.length() > 0) {
            sb.append("<defs>\n").append(defs).append("</defs>\n");
        }
        sb.append(body);
        sb.append("</svg>\n");
        return sb.toString();
    }

    // ------------------------------------------------------------------
    // 绘制核心
    // ------------------------------------------------------------------

    // SVG 路径构造接收器
    private static final class SvgPath implements GfvVectorPath.Sink {

        // 累计路径指令
        private final StringBuilder sb = new StringBuilder();

        @Override
        public void moveTo(double x, double y) {
            append("M", GfvVectorPath.fmt(x), GfvVectorPath.fmt(y));
        }

        @Override
        public void lineTo(double x, double y) {
            append("L", GfvVectorPath.fmt(x), GfvVectorPath.fmt(y));
        }

        @Override
        public void quadTo(double x1, double y1, double x, double y) {
            append("Q", GfvVectorPath.fmt(x1), GfvVectorPath.fmt(y1),
                    GfvVectorPath.fmt(x), GfvVectorPath.fmt(y));
        }

        @Override
        public void cubicTo(double x1, double y1, double x2, double y2, double x, double y) {
            append("C", GfvVectorPath.fmt(x1), GfvVectorPath.fmt(y1),
                    GfvVectorPath.fmt(x2), GfvVectorPath.fmt(y2),
                    GfvVectorPath.fmt(x), GfvVectorPath.fmt(y));
        }

        @Override
        public void closePath() {
            if (sb.length() > 0) {
                sb.append(" Z");
            }
        }

        // 追加一个路径指令及其坐标
        private void append(String cmd, String... values) {
            if (sb.length() > 0) {
                sb.append(' ');
            }
            sb.append(cmd);
            for (String value : values) {
                sb.append(' ').append(value);
            }
        }

        // 判断路径是否为空
        private boolean isEmpty() {
            return sb.length() == 0;
        }

        @Override
        public String toString() {
            return sb.toString();
        }
    }

    // 生成当前激活裁剪的包裹起始标签
    private String clipOpen() {
        if (activeClips.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (String id : activeClips) {
            sb.append("<g clip-path=\"url(#").append(id).append(")\">");
        }
        return sb.toString();
    }

    // 生成当前激活裁剪的包裹结束标签
    private String clipClose() {
        if (activeClips.isEmpty()) {
            return "";
        }
        return "</g>".repeat(activeClips.size());
    }

    // 把形状输出为路径元素
    private void emitShape(GShape shape, boolean fill, boolean stroke) {
        if (shape == null) {
            return;
        }
        SvgPath path = new SvgPath();
        GfvVectorPath.emit(shape, transform, path);
        if (path.isEmpty()) {
            return;
        }
        int rule = shape.getPathIterator(null).getWindingRule();
        emitPathData(path.toString(), fill, stroke, rule);
    }

    // 输出路径数据及填充/描边样式
    private void emitPathData(String data, boolean fill, boolean stroke, int windingRule) {
        String clipOpen = clipOpen();
        body.append(clipOpen);
        body.append("<path d=\"").append(data).append('"');
        if (fill) {
            body.append(" fill=\"").append(GfvVectorPath.hexColor(color)).append('"');
            if (windingRule == GPathIterator.WIND_EVEN_ODD) {
                body.append(" fill-rule=\"evenodd\"");
            }
            appendOpacityAttr("fill-opacity", GfvVectorPath.opacity(color, globalAlpha));
        } else {
            body.append(" fill=\"none\"");
        }
        if (stroke) {
            appendStrokeAttrs();
            appendOpacityAttr("stroke-opacity", GfvVectorPath.opacity(color, globalAlpha));
        }
        body.append("/>");
        if (!clipOpen.isEmpty()) {
            body.append(clipClose());
        }
        body.append('\n');
    }

    // 追加描边属性
    private void appendStrokeAttrs() {
        double scale = GfvVectorPath.scaleFactor(transform);
        body.append(" stroke=\"").append(GfvVectorPath.hexColor(color)).append('"');
        body.append(" stroke-width=\"").append(GfvVectorPath.fmt(stroke.getLineWidth() * scale))
                .append('"');
        switch (stroke.getEndCap()) {
            case GBasicStroke.CAP_ROUND:
                body.append(" stroke-linecap=\"round\"");
                break;
            case GBasicStroke.CAP_SQUARE:
                body.append(" stroke-linecap=\"square\"");
                break;
            default:
                break;
        }
        switch (stroke.getLineJoin()) {
            case GBasicStroke.JOIN_ROUND:
                body.append(" stroke-linejoin=\"round\"");
                break;
            case GBasicStroke.JOIN_BEVEL:
                body.append(" stroke-linejoin=\"bevel\"");
                break;
            default:
                break;
        }
        double miter = stroke.getMiterLimit();
        if (miter > 0 && Math.abs(miter - 4.0) > 1e-6) {
            body.append(" stroke-miterlimit=\"").append(GfvVectorPath.fmt(miter)).append('"');
        }
        double[] dash = stroke.getDashArray();
        if (dash != null && dash.length > 0) {
            body.append(" stroke-dasharray=\"");
            for (int i = 0; i < dash.length; i++) {
                if (i > 0) {
                    body.append(' ');
                }
                body.append(GfvVectorPath.fmt(dash[i] * scale));
            }
            body.append('"');
        }
    }

    // 追加可选的不透明度属性
    private void appendOpacityAttr(String name, double opacity) {
        if (opacity < 0.999) {
            body.append(' ').append(name).append("=\"").append(GfvVectorPath.fmtOpacity(opacity))
                    .append('"');
        }
    }

    // 把字符串转义为 XML 文本内容
    private static String escapeXml(String s, boolean attribute) {
        if (s == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '&') {
                sb.append("&amp;");
            } else if (c == '<') {
                sb.append("&lt;");
            } else if (c == '>') {
                sb.append("&gt;");
            } else if (c == '"') {
                sb.append("&quot;");
            } else if (c == '\'') {
                sb.append("&apos;");
            } else if (c == '\n' || c == '\r' || c == '\t') {
                sb.append(attribute ? ' ' : c == '\n' ? '\n' : ' ');
            } else if (c < 0x20) {
                // 过滤非法控制字符
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    // 解析 MyImage 对应的 SVG 图像数据 URI
    private String imageUri(MyImage img) {
        if (img == null) {
            return null;
        }
        String cached = imageUriCache.get(img);
        if (cached != null) {
            return cached;
        }
        String svg = null;
        if (img instanceof MyImageFx && ((MyImageFx) img).getSVG() != null) {
            svg = ((MyImageFx) img).getSVG();
        } else if (img.isSVG()) {
            svg = img.getSVG();
        }
        String uri = null;
        if (svg != null) {
            uri = "data:image/svg+xml;base64,"
                    + Base64.getEncoder().encodeToString(svg.getBytes(StandardCharsets.UTF_8));
        } else if (img instanceof MyImageFx && ((MyImageFx) img).getImage() != null) {
            try {
                byte[] png = FxPngEncoder.encode(((MyImageFx) img).getImage());
                uri = "data:image/png;base64," + Base64.getEncoder().encodeToString(png);
            } catch (IOException e) {
                uri = null;
            }
        }
        if (uri != null) {
            imageUriCache.put(img, uri);
        }
        return uri;
    }

    // 输出内嵌图像元素
    private void emitImage(String href, double x, double y, double w, double h) {
        if (href == null || w <= 0 || h <= 0) {
            return;
        }
        String clipOpen = clipOpen();
        body.append(clipOpen);
        body.append("<image x=\"").append(GfvVectorPath.fmt(x))
                .append("\" y=\"").append(GfvVectorPath.fmt(y))
                .append("\" width=\"").append(GfvVectorPath.fmt(w))
                .append("\" height=\"").append(GfvVectorPath.fmt(h))
                .append("\" preserveAspectRatio=\"none\"");
        if (!GfvVectorPath.isIdentity(transform)) {
            body.append(" transform=\"matrix(").append(GfvVectorPath.matrixString(transform))
                    .append(")\"");
        }
        body.append(" xlink:href=\"").append(href).append("\"/>");
        if (!clipOpen.isEmpty()) {
            body.append(clipClose());
        }
        body.append('\n');
    }

    // ------------------------------------------------------------------
    // GGraphics2D
    // ------------------------------------------------------------------

    @Override
    public void draw(GShape s) {
        emitShape(s, false, true);
    }

    @Override
    public void fill(GShape s) {
        emitShape(s, true, false);
    }

    @Override
    public void drawImage(GBufferedImage img, int x, int y) {
        if (img == null) {
            return;
        }
        String base64 = img.getBase64();
        if (base64 == null || base64.isEmpty()) {
            return;
        }
        String href = base64.startsWith("data:") ? base64 : "data:image/png;base64," + base64;
        emitImage(href, x, y, img.getWidth(), img.getHeight());
    }

    @Override
    public void drawImage(MyImage img, int x, int y) {
        String href = imageUri(img);
        if (href == null) {
            return;
        }
        double w = img.getWidth();
        double h = img.getHeight();
        if (img instanceof MyImageFx && ((MyImageFx) img).getImage() != null) {
            w = ((MyImageFx) img).getImage().getWidth();
            h = ((MyImageFx) img).getImage().getHeight();
        }
        emitImage(href, x, y, w, h);
    }

    @Override
    public void drawImage(MyImage img, int dx, int dy, int dw, int dh) {
        emitImage(imageUri(img), dx, dy, dw, dh);
    }

    @Override
    public void drawImage(MyImage img, int sx, int sy, int sw, int sh,
            int dx, int dy, int dw, int dh) {
        // SVG 图像不支持直接裁剪源区域, 按目标矩形完整绘制
        emitImage(imageUri(img), dx, dy, dw, dh);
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
        String clipOpen = clipOpen();
        body.append(clipOpen);
        body.append("<text x=\"").append(GfvVectorPath.fmt(x))
                .append("\" y=\"").append(GfvVectorPath.fmt(y)).append('"');
        if (!GfvVectorPath.isIdentity(transform)) {
            body.append(" transform=\"matrix(").append(GfvVectorPath.matrixString(transform))
                    .append(")\"");
        }
        body.append(" font-family=\"")
                .append(escapeXml(GfvVectorPath.svgFontFamily(font), true)).append('"');
        body.append(" font-size=\"")
                .append(GfvVectorPath.fmt(font.getSize() > 0 ? font.getSize() : 12)).append('"');
        if (font.isBold()) {
            body.append(" font-weight=\"bold\"");
        }
        if (font.isItalic()) {
            body.append(" font-style=\"italic\"");
        }
        body.append(" fill=\"").append(GfvVectorPath.hexColor(color)).append('"');
        appendOpacityAttr("fill-opacity", GfvVectorPath.opacity(color, globalAlpha));
        body.append('>').append(escapeXml(str, false)).append("</text>");
        if (!clipOpen.isEmpty()) {
            body.append(clipClose());
        }
        body.append('\n');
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
        // 矢量输出无渲染提示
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
        SvgPath path = new SvgPath();
        GfvVectorPath.emitRect(x, y, w, h, transform, path);
        emitPathData(path.toString(), true, false, GPathIterator.WIND_NON_ZERO);
    }

    @Override
    public void clearRect(int x, int y, int w, int h) {
        // 透明区域在 SVG 中无需输出
    }

    @Override
    public void drawLine(int x1, int y1, int x2, int y2) {
        SvgPath path = new SvgPath();
        GfvVectorPath.emitLine(x1, y1, x2, y2, transform, path);
        emitPathData(path.toString(), false, true, GPathIterator.WIND_NON_ZERO);
    }

    @Override
    public void setClip(GShape shape) {
        if (shape == null) {
            resetClip();
            return;
        }
        SvgPath path = new SvgPath();
        GfvVectorPath.emit(shape, transform, path);
        if (path.isEmpty()) {
            return;
        }
        String id = "clip" + (++clipSeq);
        int rule = shape.getPathIterator(null).getWindingRule();
        defs.append("<clipPath id=\"").append(id).append("\"><path d=\"")
                .append(path).append('"');
        if (rule == GPathIterator.WIND_EVEN_ODD) {
            defs.append(" clip-rule=\"evenodd\"");
        }
        defs.append("/></clipPath>\n");
        clipStack.push(new ArrayList<>(activeClips));
        activeClips.add(id);
    }

    @Override
    public void resetClip() {
        if (!clipStack.isEmpty()) {
            activeClips = new ArrayList<>(clipStack.pop());
        } else {
            activeClips.clear();
        }
    }

    @Override
    public void drawRect(int x, int y, int width, int height) {
        SvgPath path = new SvgPath();
        GfvVectorPath.emitRect(x, y, width, height, transform, path);
        emitPathData(path.toString(), false, true, GPathIterator.WIND_NON_ZERO);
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
        SvgPath path = new SvgPath();
        GfvVectorPath.emitRoundRect(x, y, width, height, arcWidth, arcHeight, transform, path);
        emitPathData(path.toString(), false, true, GPathIterator.WIND_NON_ZERO);
    }

    @Override
    public void fillRoundRect(int x, int y, int width, int height, int arcWidth, int arcHeight) {
        SvgPath path = new SvgPath();
        GfvVectorPath.emitRoundRect(x, y, width, height, arcWidth, arcHeight, transform, path);
        emitPathData(path.toString(), true, false, GPathIterator.WIND_NON_ZERO);
    }

    @Override
    public void setAntialiasing() {
        // 矢量输出默认抗锯齿
    }

    @Override
    public void setTransparent() {
        // 透明背景由不输出背景矩形实现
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
        // SVG 无画布背景色状态
    }

    @Override
    public void drawStraightLine(double x1, double y1, double x2, double y2) {
        SvgPath path = new SvgPath();
        GfvVectorPath.emitLine(x1, y1, x2, y2, transform, path);
        emitPathData(path.toString(), false, true, GPathIterator.WIND_NON_ZERO);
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
        SvgPath path = new SvgPath();
        double lastX = Double.NaN;
        double lastY = Double.NaN;
        for (double[] line : generalPathLines) {
            double[] start = new double[2];
            GfvVectorPath.transformPoint(transform, line[0], line[1], start);
            double[] end = new double[2];
            GfvVectorPath.transformPoint(transform, line[2], line[3], end);
            if (Double.isNaN(lastX) || Math.abs(start[0] - lastX) > 1e-6
                    || Math.abs(start[1] - lastY) > 1e-6) {
                path.moveTo(start[0], start[1]);
            }
            path.lineTo(end[0], end[1]);
            lastX = end[0];
            lastY = end[1];
        }
        generalPathLines.clear();
        emitPathData(path.toString(), false, true, GPathIterator.WIND_NON_ZERO);
    }

    @Override
    public void setShadowProperties(String color, double shadowOffsetX,
            double shadowOffsetY, double shadowBlur) {
        // SVG 导出不绘制阴影
    }

    @Override
    public void clearShadow() {
        // SVG 导出不绘制阴影
    }
}
