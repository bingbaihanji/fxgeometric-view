package com.bingbaihanji.gfv;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;

import com.bingbaihanji.geo.common.main.settings.AbstractSettings;
import com.bingbaihanji.geo.common.main.settings.SettingListener;
import com.bingbaihanji.geo.common.util.lang.Language;

/**
 * 虚拟键盘设置, 对照 GeoGebra desktop 的 KeyboardSettings.
 * <p>
 * 保存键盘语言, 宽高, 透明度与启动时自动显示开关; 数值变更通过 settingChanged
 * 通知监听器, 由 GFV 界面应用并随偏好 XML 持久化.
 */
public final class GfvKeyboardSettings extends AbstractSettings<GfvKeyboardSettings> {

    // 支持的键盘语言代码, 与 GeoGebra desktop 保持一致
    private static final List<String> SUPPORTED_LOCALES = new ArrayList<>();

    static {
        SUPPORTED_LOCALES.add(Language.Arabic.language);
        SUPPORTED_LOCALES.add(Language.Croatian.language);
        SUPPORTED_LOCALES.add(Language.Serbian.language);
        SUPPORTED_LOCALES.add(Language.Slovenian.language);
        SUPPORTED_LOCALES.add(Language.Czech.language);
        SUPPORTED_LOCALES.add(Language.Danish.language);
        SUPPORTED_LOCALES.add("enGB");
        SUPPORTED_LOCALES.add(Language.French.language);
        SUPPORTED_LOCALES.add(Language.German.language);
        SUPPORTED_LOCALES.add(Language.Greek.language);
        SUPPORTED_LOCALES.add(Language.Finnish.language);
        SUPPORTED_LOCALES.add(Language.Hebrew.language);
        SUPPORTED_LOCALES.add(Language.Hindi.language);
        SUPPORTED_LOCALES.add(Language.Hungarian.language);
        SUPPORTED_LOCALES.add(Language.Korean.language);
        SUPPORTED_LOCALES.add(Language.Macedonian.language);
        SUPPORTED_LOCALES.add("no");
        SUPPORTED_LOCALES.add(Language.Persian.language);
        SUPPORTED_LOCALES.add(Language.Russian.language);
        SUPPORTED_LOCALES.add(Language.Slovak.language);
        SUPPORTED_LOCALES.add(Language.Spanish.language);
        SUPPORTED_LOCALES.add(Language.Yiddish.language);
    }

    private double keyboardOpacity = 0.7f;
    private int keyboardWidth = 400;
    private int keyboardHeight = 235;
    private String keyboardLocale;
    private boolean showKeyboardOnStart;

    /**
     * 无监听器构造, 供应用设置重置时创建.
     */
    public GfvKeyboardSettings() {
        super();
    }

    /**
     * 复用监听器列表构造.
     *
     * @param listeners 设置监听器列表
     */
    public GfvKeyboardSettings(LinkedList<SettingListener<GfvKeyboardSettings>> listeners) {
        super(listeners);
    }

    /**
     * 获取键盘透明度.
     *
     * @return 0 到 1 之间的透明度
     */
    public double getKeyboardOpacity() {
        return keyboardOpacity;
    }

    /**
     * 获取键盘宽度.
     *
     * @return 像素宽度
     */
    public int getKeyboardWidth() {
        return keyboardWidth;
    }

    /**
     * 获取键盘高度.
     *
     * @return 像素高度
     */
    public int getKeyboardHeight() {
        return keyboardHeight;
    }

    /**
     * 获取键盘语言代码.
     *
     * @return 语言代码, 使用默认语言时为 null
     */
    public String getKeyboardLocale() {
        return keyboardLocale;
    }

    /**
     * 启动时是否自动显示虚拟键盘.
     *
     * @return 自动显示返回 true
     */
    public boolean isShowKeyboardOnStart() {
        return showKeyboardOnStart;
    }

    /**
     * 设置键盘宽度.
     *
     * @param windowWidth 像素宽度
     */
    public void setKeyboardWidth(int windowWidth) {
        if (keyboardWidth == windowWidth) {
            return;
        }
        keyboardWidth = windowWidth;
        settingChanged();
    }

    /**
     * 设置键盘高度.
     *
     * @param windowHeight 像素高度
     */
    public void setKeyboardHeight(int windowHeight) {
        if (keyboardHeight == windowHeight) {
            return;
        }
        keyboardHeight = windowHeight;
        settingChanged();
    }

    /**
     * 设置启动时自动显示.
     *
     * @param showOnStart 是否自动显示
     */
    public void setShowKeyboardOnStart(boolean showOnStart) {
        if (showKeyboardOnStart == showOnStart) {
            return;
        }
        showKeyboardOnStart = showOnStart;
        settingChanged();
    }

    /**
     * 设置键盘透明度.
     *
     * @param opacity 0 到 1 之间的透明度
     */
    public void setKeyboardOpacity(double opacity) {
        double clamped = Math.max(0.05, Math.min(1.0, opacity));
        if (Double.compare(keyboardOpacity, clamped) == 0) {
            return;
        }
        keyboardOpacity = clamped;
        settingChanged();
    }

    /**
     * 按语言代码设置键盘语言.
     *
     * @param locale 语言代码
     */
    public void setKeyboardLocale(String locale) {
        if (locale == null || !SUPPORTED_LOCALES.contains(locale)) {
            return;
        }
        if (locale.equals(keyboardLocale)) {
            return;
        }
        keyboardLocale = locale;
        settingChanged();
    }

    /**
     * 按下拉索引设置键盘语言.
     *
     * @param index 下拉索引, 0 表示默认
     */
    public void setKeyboardLocale(int index) {
        String locale = index <= 0 ? null : SUPPORTED_LOCALES.get(index - 1);
        if (locale == null ? keyboardLocale == null : locale.equals(keyboardLocale)) {
            return;
        }
        keyboardLocale = locale;
        settingChanged();
    }

    /**
     * 获取支持的键盘语言数量.
     *
     * @return 语言数量
     */
    public static int getLocaleCount() {
        return SUPPORTED_LOCALES.size();
    }

    /**
     * 获取指定索引的语言代码.
     *
     * @param index 语言索引
     * @return 语言代码
     */
    public static String getLocale(int index) {
        return SUPPORTED_LOCALES.get(index);
    }

    /**
     * 查找语言代码对应的索引.
     *
     * @param locale 语言代码
     * @return 索引, 不存在时返回 -1
     */
    public static int indexOfLocale(String locale) {
        return SUPPORTED_LOCALES.indexOf(locale);
    }

    /**
     * 获取键盘语言在界面下拉中显示的名称.
     *
     * @param index 语言索引
     * @return 大写开头的英文语言名称
     */
    public static String getLocaleDisplayName(int index) {
        String localeCode = SUPPORTED_LOCALES.get(index);
        if ("enGB".equals(localeCode)) {
            return Language.English_UK.name;
        }
        Locale locale = new Locale(localeCode);
        String display = locale.getDisplayLanguage(Locale.ENGLISH);
        if (display == null || display.isEmpty()) {
            return localeCode;
        }
        return Character.toUpperCase(display.charAt(0)) + display.substring(1);
    }
}
