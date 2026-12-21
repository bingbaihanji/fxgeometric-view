package com.bingbaihanji.gfv.gui;

import java.net.URL;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

import com.bingbaihanji.geo.common.euclidian.EuclidianConstants;

import javafx.scene.image.Image;
import javafx.scene.image.ImageView;

/**
 * 加载 geo-common 内置图标资源（继承自 GeoGebra 图标集）的辅助类。
 */
public final class GfvIcon {

    public static final String BASE = "/com/bingbaihanji/geo/common/";

    private static final Map<String, Image> CACHE = new ConcurrentHashMap<>();

    // 工具提示 HTML 清洗正则 (预编译避免重复解析)
    private static final Pattern BR_PATTERN = Pattern.compile("(?i)<br\\s*/?>");
    private static final Pattern P_CLOSE_PATTERN = Pattern.compile("(?i)</p>");
    private static final Pattern TAG_PATTERN = Pattern.compile("<[^>]+>");

    private GfvIcon() {
    }

    /**
     * 按相对路径加载图标（相对 geo-common 资源根目录）。
     *
     * @param relPath 例如 {@code icons_toolbar/p32/mode_point.png}
     * @param size    目标像素尺寸
     * @return 图标，找不到时返回 null
     */
    public static Image load(String relPath, double size) {
        String key = relPath + "@" + size;
        Image cached = CACHE.get(key);
        if (cached != null) {
            return cached;
        }
        URL url = GfvIcon.class.getResource(BASE + relPath);
        if (url == null) {
            return null;
        }
        Image image = new Image(url.toExternalForm(), size, size, true, true);
        Image previous = CACHE.putIfAbsent(key, image);
        return previous != null ? previous : image;
    }

    /**
     * 加载菜单图标（icons_64px/menu-icons/name.png，大小 16）。
     */
    public static Image menu(String name) {
        Image image = load("icons_64px/menu-icons/" + name + ".png", 16);
        if (image == null) {
            image = load("icons/png/" + name + ".png", 16);
        }
        return image;
    }

    /**
     * 加载样式栏图标（icons_64px/stylingbar/name.png，大小 18）。
     */
    public static Image stylingbar(String name) {
        Image image = load("icons_64px/stylingbar/" + name + ".png", 18);
        if (image == null) {
            image = load("icons/png/stylingbar/" + name + ".png", 18);
        }
        return image;
    }

    /**
     * 按 GeoGebra Mode 常量加载工具栏图标。
     */
    public static Image mode(int mode, double size) {
        String modeText = EuclidianConstants.getModeIconName(mode).toLowerCase(Locale.US);
        Image image = load("icons_toolbar/p32/mode_" + modeText + ".png", size);
        if (image == null) {
            image = load("icons_toolbar/p64/mode_" + modeText + ".png", size);
        }
        return image;
    }

    /**
     * 创建图标节点；找不到资源时使用通用工具图标。
     */
    public static ImageView modeView(int mode, double size) {
        Image image = mode(mode, size);
        if (image == null) {
            image = load("icons_toolbar/p32/mode_tool.png", size);
        }
        ImageView view = new ImageView(image);
        view.setFitWidth(size);
        view.setFitHeight(size);
        view.setPreserveRatio(true);
        view.setSmooth(true);
        return view;
    }

    public static ImageView menuView(String name) {
        Image image = menu(name);
        if (image == null) {
            return null;
        }
        ImageView view = new ImageView(image);
        view.setFitWidth(16);
        view.setFitHeight(16);
        view.setPreserveRatio(true);
        return view;
    }

    public static ImageView stylingbarView(String name) {
        Image image = stylingbar(name);
        if (image == null) {
            return null;
        }
        ImageView view = new ImageView(image);
        view.setFitWidth(18);
        view.setFitHeight(18);
        view.setPreserveRatio(true);
        return view;
    }

    /**
     * 将 GeoGebra 工具提示 HTML 转为 JavaFX Tooltip 可显示的纯文本。
     */
    public static String toPlainText(String html) {
        if (html == null) {
            return "";
        }
        String text = TAG_PATTERN.matcher(
                P_CLOSE_PATTERN.matcher(BR_PATTERN.matcher(html).replaceAll("\n"))
                        .replaceAll("\n"))
                .replaceAll("")
                .replace("&nbsp;", " ")
                .replace("&amp;", "&")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&#8594;", "→")
                .replace("&#8592;", "←");
        return text.trim();
    }
}
