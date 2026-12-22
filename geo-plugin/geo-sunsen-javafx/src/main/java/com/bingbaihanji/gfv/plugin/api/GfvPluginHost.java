package com.bingbaihanji.gfv.plugin.api;

import java.util.Objects;
import java.util.Optional;

/**
 * GFV 插件宿主 API 静态访问入口.
 * <p>
 * 插件主类与扩展实例可通过 {@link #api()} 获取当前宿主能力; 宿主运行时在启动时安装,
 * 关闭时卸载. 该方法仅由宿主运行时调用, 插件不应调用 install 与 uninstall.
 */
public final class GfvPluginHost {

    // 当前宿主 API 实例
    private static volatile GfvHostApi hostApi;

    // 工具类禁止实例化
    private GfvPluginHost() {
        throw new AssertionError("No instances");
    }

    /**
     * 获取宿主 API, 未初始化时抛出 IllegalStateException.
     *
     * @return 宿主 API
     */
    public static GfvHostApi api() {
        GfvHostApi current = hostApi;
        if (current == null) {
            throw new IllegalStateException("GFV plugin host is not initialized");
        }
        return current;
    }

    /**
     * 获取宿主 API, 未初始化时返回 Optional.empty().
     *
     * @return 宿主 API 可选值
     */
    public static Optional<GfvHostApi> current() {
        return Optional.ofNullable(hostApi);
    }

    /**
     * 安装宿主 API, 供宿主运行时启动时调用.
     *
     * @param host 宿主 API 实例
     */
    public static void install(GfvHostApi host) {
        hostApi = Objects.requireNonNull(host, "host");
    }

    /**
     * 卸载宿主 API, 仅当传入实例与当前实例一致时清空, 供宿主运行时关闭时调用.
     *
     * @param host 宿主 API 实例
     */
    public static void uninstall(GfvHostApi host) {
        if (hostApi == host) {
            hostApi = null;
        }
    }
}
