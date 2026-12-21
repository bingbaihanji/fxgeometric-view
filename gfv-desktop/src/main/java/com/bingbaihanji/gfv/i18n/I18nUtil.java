package com.bingbaihanji.gfv.i18n;

import java.text.MessageFormat;
import java.util.Locale;
import java.util.Objects;

/**
 * GFV 国际化工具类, 参照原 FXGeometricView 的 I18nUtil.
 * <p>
 * 对 {@link I18nContext} 的静态便捷封装, 提供文本取值, 参数格式化, 语言切换以及监听器注册.
 */
public final class I18nUtil {

    private I18nUtil() {
        throw new AssertionError("Utility class");
    }

    /**
     * 获取当前语言环境下的国际化文本.
     *
     * @param key 资源 key
     * @return 本地化文本, key 不存在时返回 key 本身
     */
    public static String getString(String key) {
        Objects.requireNonNull(key, "key");
        return I18nContext.getInstance().getString(key);
    }

    /**
     * 获取带参数格式化的国际化文本, 参数占位符使用 MessageFormat 语法 {0}, {1}.
     *
     * @param key    资源 key
     * @param params 格式化参数
     * @return 格式化后的文本
     */
    public static String getString(String key, Object... params) {
        Objects.requireNonNull(key, "key");
        String pattern = getString(key);
        if (params == null || params.length == 0) {
            return pattern;
        }
        try {
            return MessageFormat.format(pattern, params);
        } catch (IllegalArgumentException e) {
            return pattern;
        }
    }

    /**
     * 获取当前资源包是否包含指定 key.
     *
     * @param key 资源 key
     * @return true 表示存在
     */
    public static boolean containsKey(String key) {
        Objects.requireNonNull(key, "key");
        return I18nContext.getInstance().containsKey(key);
    }

    /**
     * 切换全局语言环境.
     *
     * @param locale 目标语言环境
     */
    public static void switchLocale(Locale locale) {
        I18nContext.getInstance().switchLocale(locale);
    }

    /**
     * 获取当前全局语言环境.
     *
     * @return 当前 Locale
     */
    public static Locale getCurrentLocale() {
        return I18nContext.getInstance().getCurrentLocale();
    }

    /**
     * 添加语言变化监听器.
     *
     * @param listener 监听器
     */
    public static void addLocaleChangeListener(Runnable listener) {
        I18nContext.getInstance().addLocaleChangeListener(listener);
    }

    /**
     * 移除语言变化监听器.
     *
     * @param listener 监听器
     */
    public static void removeLocaleChangeListener(Runnable listener) {
        I18nContext.getInstance().removeLocaleChangeListener(listener);
    }

    /**
     * 注册语言切换后需要刷新的组件.
     *
     * @param refreshable 可刷新组件
     */
    public static void addRefreshable(I18nRefreshable refreshable) {
        I18nContext.getInstance().addRefreshable(refreshable);
    }

    /**
     * 取消注册可刷新组件.
     *
     * @param refreshable 可刷新组件
     */
    public static void removeRefreshable(I18nRefreshable refreshable) {
        I18nContext.getInstance().removeRefreshable(refreshable);
    }
}
