package com.bingbaihanji.gfv.plugin;

import java.util.Optional;

import com.bingbaihanji.gfv.GfvFrame;
import com.bingbaihanji.gfv.plugin.runtime.GfvPluginRuntime;

/**
 * GFV 插件宿主启动与停止入口.
 * <p>
 * 负责创建宿主桥接器与 {@link GfvPluginRuntime}, 在应用启动时加载 plugins 目录插件,
 * 在打开新窗口时绑定窗口, 在应用退出时关闭插件与服务.
 */
public final class GfvPlugins {

    // 日志记录器
    private static final System.Logger LOGGER = System.getLogger(GfvPlugins.class.getName());

    // 宿主桥接器
    private static GfvPluginHostBridge bridge;
    // 插件运行时
    private static GfvPluginRuntime runtime;

    // 工具类禁止实例化
    private GfvPlugins() {
        throw new AssertionError("No instances");
    }

    /**
     * 启动插件宿主并绑定初始窗口.
     *
     * @param initialFrame 初始窗口
     */
    public static synchronized void start(GfvFrame initialFrame) {
        if (runtime != null) {
            attachFrame(initialFrame);
            return;
        }
        GfvPluginHostBridge hostBridge = new GfvPluginHostBridge();
        hostBridge.attachFrame(initialFrame);
        GfvPluginRuntime pluginRuntime;
        try {
            pluginRuntime = new GfvPluginRuntime(GfvPluginPaths.resolvePluginsDir(),
                    hostBridge.drawing(), hostBridge);
            pluginRuntime.start();
        } catch (RuntimeException e) {
            LOGGER.log(System.Logger.Level.ERROR, "Failed to start GFV plugin runtime", e);
            return;
        }
        bridge = hostBridge;
        runtime = pluginRuntime;
    }

    /**
     * 绑定新打开的 GFV 窗口.
     *
     * @param frame GFV 窗口
     */
    public static synchronized void attachFrame(GfvFrame frame) {
        if (bridge != null) {
            bridge.attachFrame(frame);
        }
    }

    /**
     * 关闭插件宿主, 停止并卸载全部插件.
     */
    public static synchronized void stop() {
        GfvPluginRuntime current = runtime;
        runtime = null;
        bridge = null;
        if (current != null) {
            current.close();
        }
    }

    /**
     * 获取当前插件运行时.
     *
     * @return 运行时可选值
     */
    public static synchronized Optional<GfvPluginRuntime> runtime() {
        return Optional.ofNullable(runtime);
    }

    /**
     * 判断插件宿主是否已启动.
     *
     * @return 已启动返回 true
     */
    public static synchronized boolean isStarted() {
        return runtime != null && runtime.isStarted();
    }
}
