package com.bingbaihanji.gfv.plugin.runtime;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.bingbaihanji.gfv.plugin.api.GfvDrawingApi;
import com.bingbaihanji.gfv.plugin.api.GfvHostApi;
import com.bingbaihanji.gfv.plugin.api.GfvMenuBarAccessor;
import com.bingbaihanji.gfv.plugin.api.GfvMenuExtension;
import com.bingbaihanji.gfv.plugin.api.GfvPluginHost;
import com.bingbaihanji.gfv.plugin.api.GfvViewExtension;
import com.bingbaihanji.gfv.plugin.api.GfvViewPresentation;
import com.bingbaihanji.gfv.plugin.spi.GfvViewHost;
import com.bingbaihanji.sunsen.api.PluginLoadError;
import com.bingbaihanji.sunsen.api.PluginManager;
import com.bingbaihanji.sunsen.api.event.builtin.PluginUnloadedEvent;
import com.bingbaihanji.sunsen.core.DefaultPluginManager;

import javafx.scene.Node;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuBar;
import javafx.stage.Window;

/**
 * GFV 插件宿主运行时.
 * <p>
 * 基于 sunsen {@link DefaultPluginManager} 加载 plugins 目录中的插件, 并向插件暴露
 * {@link GfvHostApi}. 同时负责将插件提供的菜单扩展与视图扩展接入 JavaFX 界面.
 */
public final class GfvPluginRuntime implements GfvHostApi, AutoCloseable {

    // 日志记录器
    private static final System.Logger LOGGER = System.getLogger(GfvPluginRuntime.class.getName());

    // 当前活动的运行时实例
    private static volatile GfvPluginRuntime currentInstance;

    // 插件根目录
    private final Path pluginsDir;
    // 绘图构造宿主 API
    private final GfvDrawingApi drawingApi;
    // 视图承载 SPI
    private final GfvViewHost viewHost;
    // sunsen 插件管理器
    private final DefaultPluginManager pluginManager;
    // 最近一次批量加载的失败项
    private final List<PluginLoadError> loadErrors = new ArrayList<>();
    // 插件视图内容节点缓存, key 为视图标识
    private final Map<String, ViewBinding> viewBindings = new LinkedHashMap<>();
    // 是否已启动
    private volatile boolean started;
    // 是否已关闭
    private volatile boolean closed;

    /**
     * 构造插件宿主运行时.
     *
     * @param pluginsDir 插件目录
     * @param drawingApi 绘图宿主 API
     * @param viewHost 视图承载 SPI
     */
    public GfvPluginRuntime(Path pluginsDir, GfvDrawingApi drawingApi, GfvViewHost viewHost) {
        this.pluginsDir = Objects.requireNonNull(pluginsDir, "pluginsDir");
        this.drawingApi = Objects.requireNonNull(drawingApi, "drawingApi");
        this.viewHost = Objects.requireNonNull(viewHost, "viewHost");
        this.pluginManager = new DefaultPluginManager();
    }

    /**
     * 获取当前活动的插件运行时.
     *
     * @return 运行时可选值
     */
    public static Optional<GfvPluginRuntime> current() {
        return Optional.ofNullable(currentInstance);
    }

    /**
     * 启动插件运行时: 创建插件目录, 加载并启动全部插件, 安装宿主 API.
     */
    public synchronized void start() {
        if (started) {
            return;
        }
        if (closed) {
            throw new IllegalStateException("GfvPluginRuntime has already been closed");
        }
        try {
            Files.createDirectories(pluginsDir);
        } catch (IOException e) {
            LOGGER.log(System.Logger.Level.ERROR,
                    () -> "Failed to create plugins directory: " + pluginsDir, e);
        }
        // 先安装宿主 API 与运行时, 确保插件 onInit/onStart 可访问宿主能力
        GfvPluginHost.install(this);
        currentInstance = this;
        pluginManager.setPluginsDir(pluginsDir);
        loadErrors.clear();
        try {
            loadErrors.addAll(pluginManager.loadPluginsWithResult());
        } catch (RuntimeException e) {
            LOGGER.log(System.Logger.Level.ERROR,
                    () -> "Failed to load plugins from " + pluginsDir, e);
        }
        for (PluginLoadError error : loadErrors) {
            LOGGER.log(System.Logger.Level.WARNING,
                    () -> "Plugin load error: " + error.pluginId() + " (" + error.jarPath() + ")",
                    error.cause());
        }
        try {
            pluginManager.startPlugins();
        } catch (RuntimeException e) {
            LOGGER.log(System.Logger.Level.ERROR, () -> "Failed to start plugins", e);
        }
        pluginManager.subscribe(PluginUnloadedEvent.class, this::onPluginUnloaded);
        started = true;
    }

    /**
     * 获取插件管理器, 便于宿主或管理界面进行查询与热重载.
     *
     * @return sunsen 插件管理器
     */
    public PluginManager getPluginManager() {
        return pluginManager;
    }

    /**
     * 获取插件目录.
     *
     * @return 插件目录路径
     */
    public Path getPluginsDir() {
        return pluginsDir;
    }

    /**
     * 获取最近一次批量加载的失败项.
     *
     * @return 不可变失败项列表
     */
    public List<PluginLoadError> getLoadErrors() {
        synchronized (loadErrors) {
            return List.copyOf(loadErrors);
        }
    }

    /**
     * 判断运行时是否已启动.
     *
     * @return 已启动返回 true
     */
    public boolean isStarted() {
        return started && !closed;
    }

    /**
     * 将插件菜单扩展应用到指定菜单栏.
     * <p>
     * 宿主每次重建菜单栏后调用本方法, 每个扩展失败不会影响其他扩展与宿主菜单.
     *
     * @param menuBar 当前菜单栏
     * @param standardMenus 标准菜单标识到菜单的映射, key 使用小写标识
     * @param refreshAction 请求重建菜单栏的回调, 可为 null
     */
    public void applyMenuExtensions(MenuBar menuBar, Map<String, Menu> standardMenus, Runnable refreshAction) {
        Objects.requireNonNull(menuBar, "menuBar");
        Objects.requireNonNull(standardMenus, "standardMenus");
        if (closed) {
            return;
        }
        List<GfvMenuExtension> extensions;
        try {
            extensions = pluginManager.getExtensions(GfvMenuExtension.class);
        } catch (Throwable t) {
            LOGGER.log(System.Logger.Level.ERROR, () -> "Failed to resolve GFV menu extensions", t);
            return;
        }
        GfvMenuBarAccessor accessor = new GfvMenuBarAccessorSupport(menuBar, standardMenus, refreshAction);
        for (GfvMenuExtension extension : extensions) {
            try {
                extension.extendMenus(accessor);
            } catch (Throwable t) {
                LOGGER.log(System.Logger.Level.ERROR,
                        () -> "Plugin menu extension failed: " + extension.getClass().getName(), t);
            }
        }
    }

    @Override
    public GfvDrawingApi drawing() {
        return drawingApi;
    }

    @Override
    public boolean showView(String viewId) {
        if (viewId == null || viewId.isBlank() || closed) {
            return false;
        }
        try {
            return GfvFxThread.call(() -> presentView(viewId));
        } catch (RuntimeException e) {
            LOGGER.log(System.Logger.Level.ERROR, () -> "Failed to show plugin view: " + viewId, e);
            return false;
        }
    }

    @Override
    public void hideView(String viewId) {
        if (viewId == null || viewId.isBlank() || closed) {
            return;
        }
        try {
            GfvFxThread.run(() -> viewHost.hideView(viewId));
        } catch (RuntimeException e) {
            LOGGER.log(System.Logger.Level.ERROR, () -> "Failed to hide plugin view: " + viewId, e);
        }
    }

    @Override
    public boolean isViewShowing(String viewId) {
        if (viewId == null || viewId.isBlank() || closed) {
            return false;
        }
        try {
            return GfvFxThread.call(() -> viewHost.isViewShowing(viewId));
        } catch (RuntimeException e) {
            LOGGER.log(System.Logger.Level.ERROR, () -> "Failed to query plugin view: " + viewId, e);
            return false;
        }
    }

    @Override
    public Window getOwnerWindow() {
        try {
            return GfvFxThread.call(viewHost::getOwnerWindow);
        } catch (RuntimeException e) {
            LOGGER.log(System.Logger.Level.WARNING, () -> "Failed to resolve owner window", e);
            return null;
        }
    }

    /**
     * 在 JavaFX 线程上查找视图扩展并显示视图.
     *
     * @param viewId 视图标识
     * @return 成功显示返回 true
     */
    private boolean presentView(String viewId) {
        GfvViewExtension target = findViewExtension(viewId);
        if (target == null) {
            LOGGER.log(System.Logger.Level.WARNING, () -> "Plugin view not found: " + viewId);
            return false;
        }
        try {
            Node content = resolveViewContent(viewId, target);
            if (content == null) {
                return false;
            }
            String title = target.getViewTitle();
            if (title == null || title.isBlank()) {
                title = viewId;
            }
            GfvViewPresentation presentation = target.getPresentation();
            if (presentation == null) {
                presentation = GfvViewPresentation.EXTRA_TAB;
            }
            viewHost.showView(viewId, title, content, presentation);
            return true;
        } catch (Throwable t) {
            LOGGER.log(System.Logger.Level.ERROR, () -> "Failed to present plugin view: " + viewId, t);
            return false;
        }
    }

    /**
     * 按视图标识查找视图扩展.
     *
     * @param viewId 视图标识
     * @return 匹配的扩展实例, 未找到返回 null
     */
    private GfvViewExtension findViewExtension(String viewId) {
        List<GfvViewExtension> extensions;
        try {
            extensions = pluginManager.getExtensions(GfvViewExtension.class);
        } catch (Throwable t) {
            LOGGER.log(System.Logger.Level.ERROR, () -> "Failed to resolve GFV view extensions", t);
            return null;
        }
        for (GfvViewExtension extension : extensions) {
            try {
                if (viewId.equals(extension.getViewId())) {
                    return extension;
                }
            } catch (Throwable t) {
                LOGGER.log(System.Logger.Level.WARNING,
                        () -> "Failed to read view id from extension: " + extension.getClass().getName(), t);
            }
        }
        return null;
    }

    /**
     * 获取或创建视图内容节点, 同一扩展实例复用缓存节点.
     *
     * @param viewId 视图标识
     * @param extension 视图扩展
     * @return 内容节点, 创建失败返回 null
     */
    private Node resolveViewContent(String viewId, GfvViewExtension extension) {
        synchronized (viewBindings) {
            ViewBinding binding = viewBindings.get(viewId);
            if (binding != null && binding.extension == extension) {
                return binding.node;
            }
        }
        Node node = extension.createView(this);
        if (node == null) {
            LOGGER.log(System.Logger.Level.WARNING,
                    () -> "Plugin view extension returned null content: " + viewId);
            return null;
        }
        synchronized (viewBindings) {
            viewBindings.put(viewId, new ViewBinding(extension, node));
        }
        return node;
    }

    /**
     * 插件卸载时隐藏其提供的视图并清理缓存.
     *
     * @param event 插件卸载事件
     */
    private void onPluginUnloaded(PluginUnloadedEvent event) {
        if (event == null || event.getDescriptor() == null) {
            return;
        }
        List<String> prefixes = event.getDescriptor().packagePrefixes();
        List<String> viewIds = new ArrayList<>();
        synchronized (viewBindings) {
            viewBindings.entrySet().removeIf(entry -> {
                String className = entry.getValue().extension.getClass().getName();
                boolean belongs = prefixes.stream().anyMatch(prefix ->
                        className.equals(prefix) || className.startsWith(prefix + "."));
                if (belongs) {
                    viewIds.add(entry.getKey());
                }
                return belongs;
            });
        }
        if (viewIds.isEmpty()) {
            return;
        }
        try {
            GfvFxThread.run(() -> viewIds.forEach(viewHost::hideView));
        } catch (RuntimeException e) {
            LOGGER.log(System.Logger.Level.WARNING,
                    () -> "Failed to hide views of unloaded plugin: " + event.getDescriptor().id(), e);
        }
    }

    @Override
    public synchronized void close() {
        if (closed) {
            return;
        }
        closed = true;
        try {
            if (started) {
                try {
                    pluginManager.stopPlugins();
                } catch (RuntimeException e) {
                    LOGGER.log(System.Logger.Level.ERROR, () -> "Failed to stop plugins", e);
                }
                try {
                    pluginManager.unloadPlugins();
                } catch (RuntimeException e) {
                    LOGGER.log(System.Logger.Level.ERROR, () -> "Failed to unload plugins", e);
                }
            }
        } finally {
            synchronized (viewBindings) {
                viewBindings.clear();
            }
            try {
                GfvFxThread.run(viewHost::closeAllViews);
            } catch (RuntimeException e) {
                LOGGER.log(System.Logger.Level.WARNING, () -> "Failed to close plugin views", e);
            }
            GfvPluginHost.uninstall(this);
            if (currentInstance == this) {
                currentInstance = null;
            }
            try {
                pluginManager.close();
            } catch (RuntimeException e) {
                LOGGER.log(System.Logger.Level.WARNING, () -> "Failed to close plugin manager", e);
            }
        }
    }

    /**
     * 视图扩展与其内容节点的绑定关系.
     */
    private static final class ViewBinding {

        // 视图扩展实例
        private final GfvViewExtension extension;
        // 缓存的内容节点
        private final Node node;

        /**
         * 构造视图绑定.
         *
         * @param extension 视图扩展
         * @param node 内容节点
         */
        private ViewBinding(GfvViewExtension extension, Node node) {
            this.extension = extension;
            this.node = node;
        }
    }
}
