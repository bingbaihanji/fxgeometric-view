package com.bingbaihanji.gfv.euclidian;

import java.util.ArrayDeque;
import java.util.Deque;

import com.bingbaihanji.geo.common.awt.AwtFactory;
import com.bingbaihanji.geo.common.awt.GColor;
import com.bingbaihanji.geo.common.awt.GDimension;
import com.bingbaihanji.geo.common.awt.GFont;
import com.bingbaihanji.geo.common.awt.GGraphics2D;
import com.bingbaihanji.geo.common.euclidian.DrawEquation;
import com.bingbaihanji.geo.common.factories.LaTeXFactory;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoElementND;
import com.bingbaihanji.geo.common.main.App;
import com.bingbaihanji.geo.common.util.LaTeXCache;
import com.bingbaihanji.geo.common.util.debug.Log;
import com.bingbaihanji.geo.javafx.awt.FxAwtFactory;
import com.bingbaihanji.geo.javafx.awt.GDimensionFx;
import com.bingbaihanji.geo.javafx.awt.MyImageFx;
import com.bingbaihanji.gfv.export.GfvFormulaVectorRenderer;
import com.bingbaihanji.gfv.export.GfvVectorFormulaTarget;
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
 * 当目标图形上下文实现 {@link GfvVectorFormulaTarget} (SVG/PDF 导出) 时优先把公式记录并回放为矢量路径,
 * 不支持的字形或操作回退到 geo-renderer-javafx 的 JavaFX Canvas 公式图像, 再绘制到
 * {@link com.bingbaihanji.geo.javafx.awt.GGraphics2DFx}.
 * 所有 JavaFX 访问统一派发到 FX 线程, 工具包不可用, 超时或异常时安全降级且不抛出.
 */
public class DrawEquationFx extends DrawEquation {

    // 全局初始化锁, 保证平台工厂与缓存参数只配置一次
    private static final Object INIT_LOCK = new Object();

    // 首次初始化完成标记, 多实例共享
    private static volatile boolean firstCallDone;

    @Override
    public void checkFirstCall() {
        if (firstCallDone
                && FactoryProvider.getInstance() instanceof FactoryProviderJavaFx
                && AwtFactory.getPrototype() != null
                && LaTeXFactory.getPrototype() != null) {
            return;
        }
        synchronized (INIT_LOCK) {
            // 强制使用 JavaFX 工厂, 避免残留任何桌面 AWT 工厂实例
            FactoryProvider provider = FactoryProvider.getInstance();
            if (!(provider instanceof FactoryProviderJavaFx)) {
                FactoryProvider.setInstance(new FactoryProviderJavaFx());
            }
            AwtFactory.setPrototypeIfNull(new FxAwtFactory());
            if (LaTeXFactory.getPrototype() == null) {
                LaTeXFactory.setPrototypeIfNull(new LaTeXFactory() {
                    @Override
                    public LaTeXCache newLaTeXCache() {
                        return new FxLaTeXCache();
                    }
                });
            }
            if (!firstCallDone) {
                checkFirstCallStatic();
                JLaTeXMathCache.setMaxCachedObjects(100);
                firstCallDone = true;
            }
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
        if (text == null || font == null) {
            Log.debug("公式渲染参数为空, 返回降级尺寸");
            runCallbackSafely(callback);
            return newDimension(0, 0);
        }
        try {
            checkFirstCall();
        } catch (Throwable error) {
            logDebugError(error);
            runCallbackSafely(callback);
            return newDimension(0, 0);
        }
        int style;
        try {
            style = getLaTeXStyle(font, serif);
        } catch (Throwable error) {
            logDebugError(error);
            runCallbackSafely(callback);
            return newDimension(0, 0);
        }
        GColor safeColor = fgColor == null ? GColor.BLACK : fgColor;
        RenderOutcome outcome = FxPlatform.callOnFx(() -> {
            TeXIcon icon = createIcon(text, safeColor, font, style, null, null);
            int width = icon.getIconWidth();
            int height = icon.getIconHeight();
            if (width <= 0 || height <= 0) {
                return new RenderOutcome(0, 0, false);
            }
            if (g2 instanceof GfvVectorFormulaTarget vectorTarget) {
                try {
                    if (GfvFormulaVectorRenderer.render(icon, safeColor, vectorTarget, x, y)) {
                        return new RenderOutcome(width, height, true);
                    }
                    Log.debug("公式矢量导出不可用, 回退为公式图像渲染");
                } catch (Throwable error) {
                    logDebugError(error);
                }
            }
            ImageFx rendered = IconHelperFx.renderIcon(icon, safeColor, width, height);
            WritableImage writable = rendered.getWritableImage();
            if (writable == null) {
                return new RenderOutcome(width, height, false);
            }
            boolean drawn = true;
            if (g2 != null) {
                try {
                    g2.drawImage(new MyImageFx(writable), x, y);
                } catch (Throwable error) {
                    logDebugError(error);
                    drawn = false;
                }
            }
            return new RenderOutcome(width, height, drawn);
        }, null);
        int width = 0;
        int height = 0;
        if (outcome != null) {
            width = outcome.width;
            height = outcome.height;
            if (!outcome.drawn) {
                Log.debug("JavaFX 公式图像未能绘制到目标图形上下文");
            }
        } else {
            // JavaFX 工具包未启动, 调度超时或渲染异常时降级为 0 尺寸空结果
            Log.debug("JavaFX 公式渲染不可用或超时, 降级为空结果");
        }
        runCallbackSafely(callback);
        return newDimension(width, height);
    }

    @Override
    public Image getCachedDimensions(
            String text, GeoElementND geo, GColor fgColor, GFont font, int style, int[] ret) {
        if (text == null || font == null) {
            Log.debug("公式缓存渲染参数为空, 返回降级空图");
            resetDimensions(ret);
            return new ImageFx(1, 1, Image.TYPE_INT_ARGB);
        }
        try {
            checkFirstCall();
        } catch (Throwable error) {
            logDebugError(error);
            resetDimensions(ret);
            return new ImageFx(1, 1, Image.TYPE_INT_ARGB);
        }
        Image image = FxPlatform.callOnFx(
                () -> computeCachedDimensions(text, geo, fgColor, font, style, ret), null);
        if (image == null) {
            Log.debug("JavaFX 公式缓存渲染不可用或超时, 返回降级空图");
            resetDimensions(ret);
            return new ImageFx(1, 1, Image.TYPE_INT_ARGB);
        }
        return image;
    }

    private Image computeCachedDimensions(
            String text, GeoElementND geo, GColor fgColor, GFont font, int style, int[] ret) {
        GColor safeColor = fgColor == null ? GColor.BLACK : fgColor;
        // 像素比必须在获取缓存键之前设置, 否则首次生成图像会沿用旧像素比
        JLaTeXMathCache.setPixelRatio(getPixelRatio());
        Object key = null;
        if (geo != null) {
            try {
                key = geo.getLaTeXCache().getCachedLaTeXKey(
                        text, font.getSize() + 3, style, safeColor);
            } catch (Throwable error) {
                logDebugError(error);
                key = null;
            }
        }
        if (key != null) {
            int[] dimensions = JLaTeXMathCache.getCachedTeXFormulaDimensions(key);
            Image image = JLaTeXMathCache.getCachedTeXFormulaImage(key);
            if (image != null) {
                applyDimensions(dimensions, ret);
                return image;
            }
        }
        // 外部 LaTeXCache 键不兼容或不可用时回退到全局 JLaTeXMathCache 键
        Object fallbackKey = JLaTeXMathCache.getCachedTeXFormula(
                text, TeXConstants.STYLE_DISPLAY, style, font.getSize() + 3, 1, safeColor);
        int[] dimensions = JLaTeXMathCache.getCachedTeXFormulaDimensions(fallbackKey);
        Image image = JLaTeXMathCache.getCachedTeXFormulaImage(fallbackKey);
        applyDimensions(dimensions, ret);
        return image;
    }

    @Override
    public GDimension measureEquation(App app, String text, GFont font, boolean serif) {
        if (text == null || font == null) {
            Log.debug("公式尺寸测量参数为空, 返回降级尺寸");
            return newDimension(0, 0);
        }
        try {
            checkFirstCall();
            GDimension dimension = FxPlatform.callOnFx(
                    () -> measureEquationJLaTeXMath(app, text, font, serif, null, null), null);
            if (dimension != null) {
                return dimension;
            }
            Log.debug("JavaFX 公式尺寸测量不可用或超时, 返回降级尺寸");
            return newDimension(0, 0);
        } catch (Throwable error) {
            logDebugError(error);
            return newDimension(0, 0);
        }
    }

    @Override
    public double getPixelRatio() {
        return 1;
    }

    private static void applyDimensions(int[] dimensions, int[] ret) {
        if (dimensions != null && ret != null && ret.length >= 2) {
            ret[0] = dimensions[0];
            ret[1] = dimensions[1];
        }
    }

    private static void resetDimensions(int[] ret) {
        if (ret != null && ret.length >= 2) {
            ret[0] = 0;
            ret[1] = 0;
        }
    }

    private static void logDebugError(Throwable error) {
        // 避免把 RuntimeException 原样交给可能将其视为断言失败的日志实现
        if (error instanceof RuntimeException) {
            Log.debug("公式渲染异常: " + error);
        } else {
            Log.debug(error);
        }
    }

    private static void runCallbackSafely(Runnable callback) {
        if (callback == null) {
            return;
        }
        try {
            callback.run();
        } catch (Throwable error) {
            logDebugError(error);
        }
    }

    private static GDimension newDimension(int width, int height) {
        AwtFactory prototype = AwtFactory.getPrototype();
        if (prototype != null) {
            return prototype.newDimension(width, height);
        }
        return new GDimensionFx(width, height);
    }

    /**
     * 渲染结果: 公式逻辑尺寸与目标图形绘制状态.
     */
    private static final class RenderOutcome {

        private final int width;
        private final int height;
        private final boolean drawn;

        RenderOutcome(int width, int height, boolean drawn) {
            this.width = width;
            this.height = height;
            this.drawn = drawn;
        }
    }

    /**
     * JavaFX 公式缓存键提供器: 使用 JLaTeXMathCache 键作为每个 GeoElement 的缓存键.
     * 键涵盖公式文本, 样式, 字号与颜色, 避免不同渲染参数互相污染.
     */
    private static final class FxLaTeXCache implements LaTeXCache {

        // 单个 GeoElement 最多跟踪的缓存键数量, 避免动态文本导致无限增长
        private static final int MAX_TRACKED_KEYS = 32;
        private final Deque<Object> keys = new ArrayDeque<>();

        @Override
        public synchronized void remove() {
            for (Object key : keys) {
                try {
                    JLaTeXMathCache.removeCachedTeXFormula(key);
                } catch (Throwable error) {
                    logDebugError(error);
                }
            }
            keys.clear();
        }

        @Override
        public synchronized Object getCachedLaTeXKey(
                String content, double fontSize, int fontStyle, GColor color) {
            GColor safeColor = color == null ? GColor.BLACK : color;
            try {
                Object key = JLaTeXMathCache.getCachedTeXFormula(
                        content, TeXConstants.STYLE_DISPLAY, fontStyle, fontSize, 1, safeColor);
                keys.addLast(key);
                while (keys.size() > MAX_TRACKED_KEYS) {
                    keys.removeFirst();
                }
                return key;
            } catch (Throwable error) {
                logDebugError(error);
                return null;
            }
        }
    }
}
