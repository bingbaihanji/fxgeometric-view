package com.bingbaihanji.gfv.euclidian;

import com.bingbaihanji.geo.common.awt.AwtFactory;
import com.bingbaihanji.geo.common.awt.GColor;
import com.bingbaihanji.geo.common.awt.GDimension;
import com.bingbaihanji.geo.common.awt.GFont;
import com.bingbaihanji.geo.common.awt.GGraphics2D;
import com.bingbaihanji.geo.common.euclidian.DrawEquation;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoElementND;
import com.bingbaihanji.geo.common.main.App;
import com.bingbaihanji.geo.common.util.debug.Log;
import com.bingbaihanji.geo.javafx.awt.FxAwtFactory;
import com.bingbaihanji.geo.javafx.awt.GDimensionFx;
import com.bingbaihanji.geo.javafx.awt.MyImageFx;
import com.himamis.retex.renderer.javafx.FactoryProviderJavaFx;
import com.himamis.retex.renderer.javafx.FxPlatform;
import com.himamis.retex.renderer.javafx.IconHelperFx;
import com.himamis.retex.renderer.javafx.graphics.ImageFx;
import com.himamis.retex.renderer.share.TeXConstants;
import com.himamis.retex.renderer.share.TeXIcon;
import com.himamis.retex.renderer.share.cache.JLaTeXMathCache;
import com.himamis.retex.renderer.share.platform.FactoryProvider;
import com.himamis.retex.renderer.share.platform.graphics.Image;

import javafx.scene.image.WritableImage;

/**
 * JavaFX 平台的公式渲染实现 (对照 GeoGebra desktop 的 DrawEquationD 移植).
 * <p>
 * 通过 geo-renderer-javafx 的 JavaFX Canvas 渲染路径生成公式图像, 再绘制到
 * {@link com.bingbaihanji.geo.javafx.awt.GGraphics2DFx}.
 */
public class DrawEquationFx extends DrawEquation {

    private boolean firstCallDone;

    @Override
    public void checkFirstCall() {
        if (FactoryProvider.getInstance() == null) {
            FactoryProvider.setInstance(new FactoryProviderJavaFx());
        }
        AwtFactory.setPrototypeIfNull(new FxAwtFactory());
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
        RenderOutcome outcome = FxPlatform.callOnFx(() -> {
            TeXIcon icon = createIcon(text, fgColor, font, style, null, null);
            int width = icon.getIconWidth();
            int height = icon.getIconHeight();
            if (width <= 0 || height <= 0) {
                return new RenderOutcome(null, width, height);
            }
            ImageFx rendered = IconHelperFx.renderIcon(icon, fgColor, width, height);
            return new RenderOutcome(rendered, width, height);
        }, null);
        int width = 0;
        int height = 0;
        if (outcome != null) {
            width = outcome.width;
            height = outcome.height;
            if (outcome.image != null && g2 != null) {
                WritableImage writable = outcome.image.getWritableImage();
                if (writable != null) {
                    g2.drawImage(new MyImageFx(writable), x, y);
                }
            }
        } else {
            // JavaFX 工具包未启动或调度超时, 记录日志并降级为仅返回公式尺寸
            Log.debug("JavaFX 公式渲染不可用或超时, 降级为仅尺寸返回");
            width = 0;
            height = 0;
            try {
                TeXIcon icon = createIcon(text, fgColor, font, style, null, null);
                width = Math.max(0, icon.getIconWidth());
                height = Math.max(0, icon.getIconHeight());
            } catch (Throwable error) {
                Log.debug(error);
            }
        }
        if (callback != null) {
            callback.run();
        }
        return newDimension(width, height);
    }

    @Override
    public Image getCachedDimensions(
            String text, GeoElementND geo, GColor fgColor, GFont font, int style, int[] ret) {
        checkFirstCall();
        Image image = FxPlatform.callOnFx(
                () -> computeCachedDimensions(text, geo, fgColor, font, style, ret), null);
        if (image == null) {
            Log.debug("JavaFX 公式缓存渲染不可用或超时");
        }
        return image;
    }

    private Image computeCachedDimensions(
            String text, GeoElementND geo, GColor fgColor, GFont font, int style, int[] ret) {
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
        try {
            GDimension dimension = FxPlatform.callOnFx(
                    () -> measureEquationJLaTeXMath(app, text, font, serif, null, null), null);
            if (dimension != null) {
                return dimension;
            }
            Log.debug("JavaFX 公式尺寸测量不可用或超时, 返回降级尺寸");
            return newDimension(0, 0);
        } catch (Throwable error) {
            Log.debug(error);
            return newDimension(0, 0);
        }
    }

    @Override
    public double getPixelRatio() {
        return 1;
    }

    private static GDimension newDimension(int width, int height) {
        AwtFactory prototype = AwtFactory.getPrototype();
        if (prototype != null) {
            return prototype.newDimension(width, height);
        }
        return new GDimensionFx(width, height);
    }

    /**
     * 渲染结果: 图像与公式逻辑尺寸.
     */
    private static final class RenderOutcome {

        private final ImageFx image;
        private final int width;
        private final int height;

        RenderOutcome(ImageFx image, int width, int height) {
            this.image = image;
            this.width = width;
            this.height = height;
        }
    }
}
