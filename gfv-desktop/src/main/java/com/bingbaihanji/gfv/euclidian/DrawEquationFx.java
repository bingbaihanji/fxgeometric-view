package com.bingbaihanji.gfv.euclidian;

import java.awt.image.BufferedImage;

import com.bingbaihanji.geo.common.awt.AwtFactory;
import com.bingbaihanji.geo.common.awt.GColor;
import com.bingbaihanji.geo.common.awt.GDimension;
import com.bingbaihanji.geo.common.awt.GFont;
import com.bingbaihanji.geo.common.awt.GGraphics2D;
import com.bingbaihanji.geo.common.euclidian.DrawEquation;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoElementND;
import com.bingbaihanji.geo.common.main.App;
import com.bingbaihanji.geo.desktop.awt.AwtFactoryD;
import com.bingbaihanji.geo.javafx.awt.MyImageFx;
import com.himamis.retex.renderer.desktop.FactoryProviderDesktop;
import com.himamis.retex.renderer.desktop.graphics.Graphics2DD;
import com.himamis.retex.renderer.share.TeXConstants;
import com.himamis.retex.renderer.share.TeXIcon;
import com.himamis.retex.renderer.share.cache.JLaTeXMathCache;
import com.himamis.retex.renderer.share.platform.FactoryProvider;
import com.himamis.retex.renderer.share.platform.graphics.HasForegroundColor;
import com.himamis.retex.renderer.share.platform.graphics.Image;

import javafx.scene.image.PixelFormat;
import javafx.scene.image.WritableImage;

/**
 * JavaFX 平台的公式渲染实现（对照 GeoGebra desktop 的 DrawEquationD 移植）。
 * <p>
 * 过渡方案（登记 FB-01）：复用 geo-renderer-desktop 的 AWT 离屏渲染，将结果转为 JavaFX 图像后绘制到
 * {@link com.bingbaihanji.geo.javafx.awt.GGraphics2DFx}；后续替换为原生 JavaFX retex 工厂。
 */
public class DrawEquationFx extends DrawEquation {

    private boolean firstCallDone;

    @Override
    public void checkFirstCall() {
        if (FactoryProvider.getInstance() == null) {
            FactoryProvider.setInstance(new FactoryProviderDesktop());
        }
        if (!firstCallDone) {
            firstCallDone = true;
            checkFirstCallStatic();
            JLaTeXMathCache.setMaxCachedObjects(100);
        }
    }

    @Override
    public GDimension drawEquation(
            App app,
            GeoElementND geo,
            GGraphics2D g2,
            int x,
            int y,
            String text,
            GFont font,
            boolean serif,
            GColor fgColor,
            GColor bgColor,
            boolean useCache,
            boolean updateAgain,
            Runnable callback) {
        checkFirstCall();
        int style = getLaTeXStyle(font, serif);
        TeXIcon icon = createIcon(text, fgColor, font, style, null, null);
        int width = icon.getIconWidth();
        int height = icon.getIconHeight();
        if (width > 0 && height > 0) {
            BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
            java.awt.Graphics2D awtGraphics = image.createGraphics();
            awtGraphics.setRenderingHint(
                    java.awt.RenderingHints.KEY_ANTIALIASING,
                    java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
            awtGraphics.setRenderingHint(
                    java.awt.RenderingHints.KEY_TEXT_ANTIALIASING,
                    java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            Graphics2DD retexGraphics = new Graphics2DD(awtGraphics);
            HasForegroundColor foreground = new HasForegroundColor() {
                @Override
                public GColor getForegroundColor() {
                    return fgColor;
                }
            };
            // retex desktop Graphics2DD 需要 desktop G* 形状, 绘制期间切换 AwtFactory 原型
            AwtFactory previous = AwtFactory.getPrototype();
            try {
                AwtFactory.setPrototype(new AwtFactoryD());
                icon.paintIcon(foreground, retexGraphics, 0, 0);
            } finally {
                AwtFactory.setPrototype(previous);
            }
            awtGraphics.dispose();
            g2.drawImage(new MyImageFx(toFxImage(image)), x, y);
        }
        if (callback != null) {
            callback.run();
        }
        return AwtFactory.getPrototype().newDimension(width, height);
    }

    /**
     * 把 AWT 离屏结果转为 JavaFX 非预乘 ARGB 图像。
     */
    private static WritableImage toFxImage(BufferedImage image) {
        int w = image.getWidth();
        int h = image.getHeight();
        int[] pixels = image.getRGB(0, 0, w, h, null, 0, w);
        WritableImage fxImage = new WritableImage(w, h);
        fxImage.getPixelWriter().setPixels(
                0, 0, w, h, PixelFormat.getIntArgbInstance(), pixels, 0, w);
        return fxImage;
    }

    @Override
    public Image getCachedDimensions(
            String text, GeoElementND geo, GColor fgColor, GFont font, int style, int[] ret) {
        checkFirstCall();
        Object key;
        if (geo == null) {
            key = JLaTeXMathCache.getCachedTeXFormula(
                    text, TeXConstants.STYLE_DISPLAY, style, font.getSize() + 3, 1, fgColor);
        } else {
            key = geo.getLaTeXCache().getCachedLaTeXKey(text, font.getSize() + 3, style, fgColor);
        }
        JLaTeXMathCache.setPixelRatio(getPixelRatio());
        int[] dimensions = JLaTeXMathCache.getCachedTeXFormulaDimensions(key);
        if (dimensions != null) {
            ret[0] = dimensions[0];
            ret[1] = dimensions[1];
        }
        return JLaTeXMathCache.getCachedTeXFormulaImage(key);
    }

    @Override
    public GDimension measureEquation(App app, String text, GFont font, boolean serif) {
        return measureEquationJLaTeXMath(app, text, font, serif, null, null);
    }

    @Override
    public double getPixelRatio() {
        return 1;
    }
}
