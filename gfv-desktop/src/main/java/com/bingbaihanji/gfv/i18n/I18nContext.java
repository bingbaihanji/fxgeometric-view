package com.bingbaihanji.gfv.i18n;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.MissingResourceException;
import java.util.Objects;
import java.util.PropertyResourceBundle;
import java.util.ResourceBundle;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;

import com.bingbaihanji.geo.common.util.debug.Log;

/**
 * GFV 国际化上下文, 参照原 FXGeometricView 的 I18nContext 实现.
 * <p>
 * 负责维护当前语言环境, 资源包加载与语言切换通知. 加载优先级为外部文件优先于 classpath,
 * 语言回退链为精确语言环境 -> 语言 -> 根资源. GFV 自有文案使用独立的资源基名
 * {@value #DEFAULT_BASE_NAME}, GeoGebra 内置菜单/命令仍由 GeoGebra 自身的 Localization 提供.
 */
public final class I18nContext {

    /** 默认资源基名. */
    public static final String DEFAULT_BASE_NAME = "gfv/i18n/gfv";

    /** 系统属性: 覆盖默认资源基名. */
    public static final String SYS_PROP_BASE_NAME = "gfv.i18n.base.name";

    /** 系统属性: 外部资源目录. */
    public static final String SYS_PROP_DIR = "gfv.i18n.dir";

    /** GFV 默认语言环境. */
    public static final Locale DEFAULT_LOCALE = Locale.SIMPLIFIED_CHINESE;

    private static volatile I18nContext instance;

    // 资源基名
    private final String baseName;

    // 当前语言环境
    private volatile Locale currentLocale;

    // 当前资源包
    private volatile ResourceBundle resourceBundle;

    // 语言变化监听器
    private final Set<Runnable> localeChangeListeners = new CopyOnWriteArraySet<>();

    // 注册的可刷新组件
    private final Set<I18nRefreshable> refreshables = new CopyOnWriteArraySet<>();

    private I18nContext(String baseName, Locale locale) {
        this.baseName = Objects.requireNonNull(baseName, "baseName");
        Locale resolved = normalizeLocale(Objects.requireNonNull(locale, "locale"));
        this.currentLocale = resolved;
        this.resourceBundle = loadResourceBundle(baseName, resolved);
    }

    /**
     * 获取全局单例, 默认语言为简体中文.
     *
     * @return 全局 I18nContext
     */
    public static I18nContext getInstance() {
        if (instance == null) {
            synchronized (I18nContext.class) {
                if (instance == null) {
                    String base = System.getProperty(SYS_PROP_BASE_NAME, DEFAULT_BASE_NAME);
                    instance = new I18nContext(base, DEFAULT_LOCALE);
                }
            }
        }
        return instance;
    }

    /**
     * 使用默认基名创建独立上下文, 不受全局语言切换影响.
     *
     * @param locale 目标语言环境
     * @return 独立 I18nContext
     */
    public static I18nContext of(Locale locale) {
        return new I18nContext(DEFAULT_BASE_NAME, locale);
    }

    /**
     * 使用自定义基名创建独立上下文.
     *
     * @param baseName 资源基名
     * @param locale   目标语言环境
     * @return 独立 I18nContext
     */
    public static I18nContext of(String baseName, Locale locale) {
        return new I18nContext(baseName, locale);
    }

    /**
     * 规范化语言环境: 所有中文统一映射到简体中文, 所有英文统一映射到美式英文.
     *
     * @param locale 原始语言环境
     * @return 规范化后的语言环境
     */
    private static Locale normalizeLocale(Locale locale) {
        String language = locale.getLanguage();
        if ("zh".equalsIgnoreCase(language)) {
            return Locale.SIMPLIFIED_CHINESE;
        }
        if ("en".equalsIgnoreCase(language)) {
            return Locale.US;
        }
        return locale;
    }

    /**
     * 获取当前资源包.
     *
     * @return 资源包
     */
    public ResourceBundle getBundle() {
        return resourceBundle;
    }

    /**
     * 获取资源基名.
     *
     * @return 资源基名
     */
    public String getBaseName() {
        return baseName;
    }

    /**
     * 获取当前语言环境.
     *
     * @return 当前 Locale
     */
    public Locale getCurrentLocale() {
        return currentLocale;
    }

    /**
     * 获取当前资源包中的文本, key 不存在时返回 key 本身.
     *
     * @param key 资源 key
     * @return 本地化文本
     */
    public String getString(String key) {
        Objects.requireNonNull(key, "key");
        try {
            return resourceBundle.getString(key);
        } catch (MissingResourceException e) {
            return key;
        }
    }

    /**
     * 判断当前资源包是否包含指定 key.
     *
     * @param key 资源 key
     * @return true 表示存在
     */
    public boolean containsKey(String key) {
        Objects.requireNonNull(key, "key");
        return resourceBundle.containsKey(key);
    }

    /**
     * 切换语言环境并通知监听器.
     *
     * @param locale 目标语言环境
     */
    public void switchLocale(Locale locale) {
        Objects.requireNonNull(locale, "locale");
        Locale resolved = normalizeLocale(locale);
        ResourceBundle newBundle = loadResourceBundle(baseName, resolved);
        synchronized (this) {
            currentLocale = resolved;
            resourceBundle = newBundle;
        }
        notifyListeners();
    }

    /**
     * 注册语言变化监听器.
     *
     * @param listener 监听器
     */
    public void addLocaleChangeListener(Runnable listener) {
        localeChangeListeners.add(Objects.requireNonNull(listener, "listener"));
    }

    /**
     * 移除语言变化监听器.
     *
     * @param listener 监听器
     */
    public void removeLocaleChangeListener(Runnable listener) {
        localeChangeListeners.remove(listener);
    }

    /**
     * 注册语言切换后需要刷新的组件.
     *
     * @param refreshable 可刷新组件
     */
    public void addRefreshable(I18nRefreshable refreshable) {
        refreshables.add(Objects.requireNonNull(refreshable, "refreshable"));
    }

    /**
     * 取消注册可刷新组件.
     *
     * @param refreshable 可刷新组件
     */
    public void removeRefreshable(I18nRefreshable refreshable) {
        refreshables.remove(refreshable);
    }

    /**
     * 检查指定语言是否有可用资源文件.
     *
     * @param locale 目标语言环境
     * @return true 表示可用
     */
    public boolean isLocaleAvailable(Locale locale) {
        Objects.requireNonNull(locale, "locale");
        for (Locale candidate : candidateLocales(locale)) {
            String resourceName = toResourceName(baseName, candidate);
            if (externalFileFor(resourceName) != null || classpathResourceExists(resourceName)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 加载资源包, 依次尝试精确语言环境, 语言与根资源.
     *
     * @param bundleBase 资源基名
     * @param locale     目标语言环境
     * @return 资源包
     * @throws MissingResourceException 所有候选资源均不存在时抛出
     */
    private ResourceBundle loadResourceBundle(String bundleBase, Locale locale) {
        for (Locale candidate : candidateLocales(locale)) {
            String resourceName = toResourceName(bundleBase, candidate);
            ResourceBundle bundle = loadFromExternalFile(resourceName);
            if (bundle != null) {
                return bundle;
            }
            bundle = loadFromClasspath(resourceName);
            if (bundle != null) {
                return bundle;
            }
        }
        throw new MissingResourceException(
                "Cannot find GFV resource bundle: baseName=" + bundleBase + ", locale=" + locale,
                I18nContext.class.getName(), bundleBase);
    }

    /**
     * 生成候选语言列表: 规范化语言 -> 纯语言 -> 根资源.
     *
     * @param locale 原始语言环境
     * @return 候选语言列表
     */
    private static List<Locale> candidateLocales(Locale locale) {
        Locale normalized = normalizeLocale(locale);
        List<Locale> candidates = new ArrayList<>(3);
        candidates.add(normalized);
        if (!normalized.getCountry().isEmpty()) {
            Locale languageOnly = new Locale(normalized.getLanguage());
            if (!candidates.contains(languageOnly)) {
                candidates.add(languageOnly);
            }
        }
        if (!Locale.ROOT.equals(normalized) && !candidates.contains(Locale.ROOT)) {
            candidates.add(Locale.ROOT);
        }
        return candidates;
    }

    /**
     * 拼接资源文件路径, 例如 gfv/i18n/gfv_zh_CN.properties.
     *
     * @param bundleBase 资源基名
     * @param locale     候选语言
     * @return 资源文件路径
     */
    private static String toResourceName(String bundleBase, Locale locale) {
        StringBuilder sb = new StringBuilder(bundleBase);
        if (locale != null && !Locale.ROOT.equals(locale) && !locale.getLanguage().isEmpty()) {
            sb.append('_').append(locale.getLanguage());
            if (!locale.getCountry().isEmpty()) {
                sb.append('_').append(locale.getCountry());
            }
        }
        return sb.append(".properties").toString();
    }

    /**
     * 从外部文件加载资源, 外部目录优先于 classpath.
     *
     * @param resourceName 资源路径
     * @return 资源包, 文件不存在或读取失败时返回 null
     */
    private ResourceBundle loadFromExternalFile(String resourceName) {
        File file = externalFileFor(resourceName);
        if (file == null || !file.isFile()) {
            return null;
        }
        try (InputStream in = new FileInputStream(file);
                InputStreamReader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            return new PropertyResourceBundle(reader);
        } catch (IOException e) {
            Log.debug(e);
            return null;
        }
    }

    /**
     * 查找外部资源文件: 先查系统属性指定目录, 再查代码所在目录.
     *
     * @param resourceName 资源路径
     * @return 外部文件, 不存在时返回 null
     */
    private File externalFileFor(String resourceName) {
        String overrideDir = System.getProperty(SYS_PROP_DIR);
        if (overrideDir != null && !overrideDir.trim().isEmpty()) {
            File file = new File(overrideDir.trim(), resourceName);
            if (file.isFile()) {
                return file;
            }
        }
        File codeDir = getCodeLocationDirectory();
        if (codeDir != null) {
            File file = new File(codeDir, resourceName);
            if (file.isFile()) {
                return file;
            }
        }
        return null;
    }

    /**
     * 获取当前类所在的 class 目录或 JAR 所在目录.
     *
     * @return 目录, 无法解析时返回 null
     */
    private static File getCodeLocationDirectory() {
        try {
            String path = I18nContext.class.getProtectionDomain()
                    .getCodeSource().getLocation().toURI().getPath();
            if (File.separatorChar == '\\' && path.length() > 2
                    && path.startsWith("/") && path.charAt(2) == ':') {
                path = path.substring(1);
            }
            File file = new File(path);
            return file.isDirectory() ? file : file.getParentFile();
        } catch (URISyntaxException | SecurityException e) {
            Log.debug(e);
            return null;
        }
    }

    /**
     * 从 classpath 加载 UTF-8 资源文件.
     *
     * @param resourceName 资源路径
     * @return 资源包, 不存在或读取失败时返回 null
     */
    private ResourceBundle loadFromClasspath(String resourceName) {
        try (InputStream in = I18nContext.class.getResourceAsStream("/" + resourceName)) {
            if (in != null) {
                try (InputStreamReader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                    return new PropertyResourceBundle(reader);
                }
            }
        } catch (IOException e) {
            Log.debug(e);
        }
        return null;
    }

    /**
     * 判断 classpath 中是否存在指定资源.
     *
     * @param resourceName 资源路径
     * @return true 表示存在
     */
    private boolean classpathResourceExists(String resourceName) {
        return I18nContext.class.getResource("/" + resourceName) != null;
    }

    /**
     * 通知语言变化监听器与可刷新组件.
     */
    private void notifyListeners() {
        for (Runnable listener : localeChangeListeners) {
            try {
                listener.run();
            } catch (RuntimeException e) {
                Log.debug(e);
            }
        }
        for (I18nRefreshable refreshable : refreshables) {
            try {
                refreshable.refreshI18n();
            } catch (RuntimeException e) {
                Log.debug(e);
            }
        }
    }
}
