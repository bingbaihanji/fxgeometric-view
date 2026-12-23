package com.himamis.retex.renderer.javafx.font;

import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.himamis.retex.renderer.share.exception.ResourceParseException;
import com.himamis.retex.renderer.share.platform.font.Font;
import com.himamis.retex.renderer.share.platform.font.FontLoader;

import javafx.scene.text.FontPosture;
import javafx.scene.text.FontWeight;

/**
 * JavaFX 字体加载器: 优先用 Font.loadFont 加载模块内置 TTF, 资源缺失时映射到系统 Serif/SansSerif 字体.
 */
public class FontLoaderFx implements FontLoader {

    private static final Logger LOGGER = Logger.getLogger(FontLoaderFx.class.getName());
    private static final String RESOURCE_ROOT = "/com/himamis/retex/renderer/javafx/";
    private final ConcurrentMap<String, FontFx> cache = new ConcurrentHashMap<>();

    @Override
    public synchronized Font loadFont(String name) throws ResourceParseException {
        String key = name == null ? "" : name;
        FontFx cached = cache.get(key);
        if (cached != null) {
            return cached;
        }
        FontFx loaded = loadFromResource(key);
        if (loaded == null) {
            loaded = createFallbackFont(key);
        }
        FontFx existing = cache.putIfAbsent(key, loaded);
        return existing != null ? existing : loaded;
    }

    private FontFx loadFromResource(String name) {
        if (name.isEmpty()) {
            return null;
        }
        try (InputStream input = FontLoaderFx.class.getResourceAsStream(RESOURCE_ROOT + name)) {
            if (input == null) {
                LOGGER.fine("未找到内置 retex 字体资源, 将使用系统字体降级: " + name);
                return null;
            }
            javafx.scene.text.Font loaded =
                    javafx.scene.text.Font.loadFont(input, PIXELS_PER_POINT * FONT_SCALE_FACTOR);
            if (loaded != null) {
                return new FontFx(loaded, name);
            }
            LOGGER.warning("JavaFX 无法解析内置字体, 将使用系统字体降级: " + name);
            return null;
        } catch (IOException error) {
            LOGGER.log(Level.FINE, "读取内置 retex 字体失败, 将使用系统字体降级: " + name, error);
            return null;
        } catch (RuntimeException | LinkageError error) {
            LOGGER.log(Level.FINE, "加载内置 retex 字体失败, 将使用系统字体降级: " + name, error);
            return null;
        }
    }

    private FontFx createFallbackFont(String name) {
        String lower = name.toLowerCase(Locale.ROOT);
        String family = lower.contains("ss") || lower.contains("sans") || lower.contains("tt")
                ? "SansSerif"
                : "Serif";
        FontWeight weight = lower.contains("bx") || lower.contains("bi") || lower.contains("bold")
                || lower.contains("msbm")
                ? FontWeight.BOLD
                : FontWeight.NORMAL;
        FontPosture posture = lower.contains("ti") || lower.contains("italic")
                || lower.contains("jlmi") || lower.contains("jlmsi") || lower.contains("cmmi")
                || lower.contains("eufm")
                ? FontPosture.ITALIC
                : FontPosture.REGULAR;
        javafx.scene.text.Font fallback = javafx.scene.text.Font.font(
                family, weight, posture, PIXELS_PER_POINT * FONT_SCALE_FACTOR);
        return new FontFx(fallback);
    }
}
