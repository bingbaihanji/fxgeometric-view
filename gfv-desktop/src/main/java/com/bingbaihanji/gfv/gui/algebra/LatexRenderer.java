package com.bingbaihanji.gfv.gui.algebra;

import java.util.LinkedHashMap;
import java.util.Map;

import com.bingbaihanji.geo.common.awt.AwtFactory;
import com.bingbaihanji.geo.common.awt.GColor;
import com.bingbaihanji.geo.common.awt.GFont;
import com.bingbaihanji.geo.common.util.debug.Log;
import com.bingbaihanji.geo.javafx.awt.FxAwtFactory;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.euclidian.DrawEquationFx;
import com.himamis.retex.renderer.javafx.FactoryProviderJavaFx;
import com.himamis.retex.renderer.javafx.FxPlatform;
import com.himamis.retex.renderer.javafx.IconHelperFx;
import com.himamis.retex.renderer.javafx.graphics.ImageFx;
import com.himamis.retex.renderer.share.TeXIcon;
import com.himamis.retex.renderer.share.platform.FactoryProvider;

import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.image.WritableImage;

/**
 * 代数区 LaTeX 文本渲染器 (使用 geo-renderer-javafx 渲染并缓存结果).
 * 渲染失败时降级为纯文本 Label.
 */
public final class LatexRenderer {

    // 公式图像缓存上限: 超过后按最近最少使用淘汰, 避免长时间运行内存持续增长
    private static final int MAX_CACHE_ENTRIES = 512;

    // 访问顺序 LRU 缓存 (FX 线程访问, 读写加锁保护)
    private static final Map<String, Image> CACHE =
            new LinkedHashMap<>(64, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, Image> eldest) {
                    return size() > MAX_CACHE_ENTRIES;
                }
            };

    private LatexRenderer() {
    }

    /**
     * 将 LaTeX 字符串渲染为 JavaFX 节点.
     *
     * @param app      应用
     * @param latex    LaTeX 表达式
     * @param fontSize 字号
     * @param color    颜色
     * @param bold     是否加粗
     * @param italic   是否斜体
     * @return ImageView 或纯文本 Label
     */
    public static Node render(GfvApp app, String latex, int fontSize, GColor color,
            boolean bold, boolean italic) {
        if (latex == null || latex.isEmpty()) {
            return new Label("");
        }
        Image fxImage = renderImage(app, latex, fontSize, color, bold, italic);
        if (fxImage == null) {
            return fallback(latex, fontSize);
        }
        ImageView view = new ImageView(fxImage);
        view.setSmooth(true);
        return view;
    }

    /**
     * 将 LaTeX 字符串渲染为 JavaFX 图像 (带缓存, 失败返回 null).
     *
     * @param app 应用
     * @param latex LaTeX 表达式
     * @param fontSize 字号
     * @param color 颜色
     * @param bold 是否加粗
     * @param italic 是否斜体
     * @return JavaFX 图像或 null
     */
    public static Image renderImage(GfvApp app, String latex, int fontSize, GColor color,
            boolean bold, boolean italic) {
        if (latex == null || latex.isEmpty() || color == null) {
            return null;
        }
        String key = latex + "|" + fontSize + "|" + color.getARGB() + "|" + bold + "|" + italic;
        synchronized (CACHE) {
            Image cached = CACHE.get(key);
            if (cached != null) {
                return cached;
            }
        }
        try {
            if (FactoryProvider.getInstance() == null) {
                FactoryProvider.setInstance(new FactoryProviderJavaFx());
            }
            AwtFactory.setPrototypeIfNull(new FxAwtFactory());
            if (app == null || !(app.getDrawEquation() instanceof DrawEquationFx)) {
                return null;
            }
            DrawEquationFx drawEquation = (DrawEquationFx) app.getDrawEquation();
            int fontStyle = GFont.PLAIN;
            if (bold) {
                fontStyle |= GFont.BOLD;
            }
            if (italic) {
                fontStyle |= GFont.ITALIC;
            }
            GFont font = AwtFactory.getPrototype().newFont("SansSerif", fontStyle, fontSize);
            int style = drawEquation.getLaTeXStyle(font, false);
            WritableImage fxImage = FxPlatform.callOnFx(() -> {
                TeXIcon icon = drawEquation.createIcon(latex, color, font, style, null, null);
                int width = Math.max(1, icon.getIconWidth());
                int height = Math.max(1, icon.getIconHeight());
                ImageFx rendered = IconHelperFx.renderIcon(icon, color, width, height);
                return rendered.getWritableImage();
            }, null);
            if (fxImage == null || fxImage.getWidth() <= 0 || fxImage.getHeight() <= 0) {
                Log.debug("JavaFX 公式渲染不可用或超时");
                return null;
            }
            synchronized (CACHE) {
                CACHE.put(key, fxImage);
            }
            return fxImage;
        } catch (Throwable t) {
            Log.debug(t);
            return null;
        }
    }

    private static Node fallback(String latex, int fontSize) {
        String plain = toPlainText(latex);
        Label label = new Label(plain);
        label.setStyle("-fx-font-size: " + fontSize + "px;");
        return label;
    }

    /**
     * 将常见 LaTeX 片段转为可读纯文本 (用于降级显示).
     */
    public static String toPlainText(String latex) {
        if (latex == null) {
            return "";
        }
        String text = latex;
        text = text.replaceAll("\\\\text\\{([^}]*)}", "$1");
        text = text.replaceAll("\\\\mathrm\\{([^}]*)}", "$1");
        text = text.replaceAll("\\\\left|\\\\right", "");
        text = text.replace("\\\\", " ");
        text = text.replace("\\cdot", "·");
        text = text.replace("\\times", "×");
        text = text.replace("\\pi", "π");
        text = text.replace("\\alpha", "α");
        text = text.replace("\\beta", "β");
        text = text.replace("\\gamma", "γ");
        text = text.replace("\\theta", "θ");
        text = text.replace("\\approx", "≈");
        text = text.replace("\\le", "≤");
        text = text.replace("\\ge", "≥");
        text = text.replaceAll("[{}]", "");
        return text;
    }
}
