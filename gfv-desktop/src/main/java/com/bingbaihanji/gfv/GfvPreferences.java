package com.bingbaihanji.gfv;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

import com.bingbaihanji.gfv.gui.GfvGuiManager;
import com.bingbaihanji.geo.common.util.debug.Log;

/**
 * GFV 偏好设置持久化（对照 GeoGebra desktop 的 GeoGebraPreferencesD）。
 * <p>
 * 保存位置默认为 {@code ~/.geofunvis}，可用系统属性 {@code gfv.prefs.dir} 覆盖
 * （冒烟测试使用独立目录，避免污染真实用户配置）：
 * <ul>
 *   <li>{@code prefs.xml}：{@link GfvApp#getPreferencesXML()} 生成的 GeoGebra 偏好 XML；</li>
 *   <li>{@code prefs.properties}：语言、最近文件、窗口尺寸等轻量偏好。</li>
 * </ul>
 */
public final class GfvPreferences {

    public static final String DIR_PROPERTY = "gfv.prefs.dir";
    private static final String PREFS_XML = "prefs.xml";
    private static final String PREFS_PROPERTIES = "prefs.properties";

    private GfvPreferences() {
    }

    public static Path getPreferencesDir() {
        String override = System.getProperty(DIR_PROPERTY);
        if (override != null && !override.trim().isEmpty()) {
            return Path.of(override.trim());
        }
        String home = System.getProperty("user.home", ".");
        return Path.of(home, ".geofunvis");
    }

    public static Path getPreferencesXmlFile() {
        return getPreferencesDir().resolve(PREFS_XML);
    }

    public static Path getPropertiesFile() {
        return getPreferencesDir().resolve(PREFS_PROPERTIES);
    }

    /**
     * 保存偏好设置。
     *
     * @param app 应用
     * @return 是否至少写入了设置数据
     */
    public static boolean save(GfvApp app) {
        if (app == null) {
            return false;
        }
        boolean ok = false;
        try {
            Path dir = getPreferencesDir();
            Files.createDirectories(dir);

            // 1. 轻量属性：语言 / 最近文件 / 窗口尺寸
            Properties props = new Properties();
            String languageTag = app.getLocalization().getLanguageTag();
            if (languageTag != null && !languageTag.isEmpty()) {
                props.setProperty("language", languageTag);
            }
            GfvGuiManager gui = app.getGfvGuiManager();
            if (gui != null) {
                List<java.io.File> recent = new ArrayList<>(gui.getRecentFiles());
                props.setProperty("recent.count", String.valueOf(recent.size()));
                for (int i = 0; i < recent.size(); i++) {
                    java.io.File file = recent.get(i);
                    if (file != null) {
                        props.setProperty("recent." + (i + 1), file.getAbsolutePath());
                    }
                }
                if (gui.getStage() != null) {
                    double width = gui.getStage().getWidth();
                    double height = gui.getStage().getHeight();
                    if (width > 0 && height > 0) {
                        props.setProperty("window.width", String.valueOf(Math.round(width)));
                        props.setProperty("window.height", String.valueOf(Math.round(height)));
                    }
                }
            }
            Path propsFile = dir.resolve(PREFS_PROPERTIES);
            try (var out = Files.newBufferedWriter(propsFile, StandardCharsets.UTF_8)) {
                props.store(out, "GeoFunVis preferences");
            }
            ok = true;

            // 2. GeoGebra 偏好 XML（布局/绘图区/内核/字体等）
            try {
                String xml = app.getPreferencesXML();
                if (xml != null && !xml.isEmpty()) {
                    Files.writeString(dir.resolve(PREFS_XML), xml, StandardCharsets.UTF_8);
                    ok = true;
                }
            } catch (Throwable t) {
                Log.debug(t);
            }
        } catch (IOException | RuntimeException e) {
            Log.debug(e);
            return false;
        }
        return ok;
    }

    /**
     * 加载偏好设置（应用启动/恢复默认设置后调用）。
     *
     * @param app 应用
     * @return 是否找到并应用了任何偏好文件
     */
    public static boolean load(GfvApp app) {
        if (app == null) {
            return false;
        }
        boolean loaded = false;
        Path dir = getPreferencesDir();
        try {
            Properties props = new Properties();
            Path propsFile = dir.resolve(PREFS_PROPERTIES);
            if (Files.isRegularFile(propsFile)) {
                try (var in = Files.newBufferedReader(propsFile, StandardCharsets.UTF_8)) {
                    props.load(in);
                }
                loaded = true;
            }

            Path xmlFile = dir.resolve(PREFS_XML);
            if (Files.isRegularFile(xmlFile)) {
                try {
                    String xml = Files.readString(xmlFile, StandardCharsets.UTF_8);
                    if (xml != null && !xml.trim().isEmpty()) {
                        app.setXML(xml, false);
                        loaded = true;
                    }
                } catch (Throwable t) {
                    Log.debug(t);
                }
            }

            String language = props.getProperty("language");
            if (language != null && !language.trim().isEmpty()) {
                try {
                    app.setLanguage(language.trim());
                } catch (RuntimeException e) {
                    Log.debug(e);
                }
            }

            GfvGuiManager gui = app.getGfvGuiManager();
            if (gui != null) {
                int count = parseInt(props.getProperty("recent.count"), 0);
                List<java.io.File> recent = new ArrayList<>();
                for (int i = 1; i <= Math.max(count, 8); i++) {
                    String path = props.getProperty("recent." + i);
                    if (path == null || path.isBlank()) {
                        continue;
                    }
                    java.io.File file = new java.io.File(path);
                    if (file.exists() && !recent.contains(file)) {
                        recent.add(file);
                    }
                }
                if (!recent.isEmpty()) {
                    gui.setRecentFilesFromPreferences(recent);
                }
                int width = parseInt(props.getProperty("window.width"), -1);
                int height = parseInt(props.getProperty("window.height"), -1);
                // 旧版本或最大化窗口保存的异常尺寸不应超过默认窗口上限.
                width = Math.min(width, GfvApp.DEFAULT_WINDOW_WIDTH);
                height = Math.min(height, GfvApp.DEFAULT_WINDOW_HEIGHT);
                if (width >= 400 && height >= 300) {
                    gui.setPreferredWindowSize(width, height);
                }
            }
        } catch (IOException | RuntimeException e) {
            Log.debug(e);
        }
        return loaded;
    }

    /**
     * 删除已保存的偏好文件（恢复默认设置时使用）。
     */
    public static void clearFiles() {
        try {
            Path dir = getPreferencesDir();
            Files.deleteIfExists(dir.resolve(PREFS_XML));
            Files.deleteIfExists(dir.resolve(PREFS_PROPERTIES));
        } catch (IOException | RuntimeException e) {
            Log.debug(e);
        }
    }

    private static int parseInt(String text, int fallback) {
        if (text == null) {
            return fallback;
        }
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
