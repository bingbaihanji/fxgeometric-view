package com.bingbaihanji.sunsen.api;

/**
 * 扩展组件可实现的上下文感知接口.
 * <p>
 * 当使用默认的 {@code DefaultExtensionFactory} 创建扩展实例,且扩展实现了本接口时,
 * 框架会在实例创建完成后调用 {@link #setPluginContext(PluginContext)} 注入所属插件的上下文,
 * 便于扩展读取配置、访问工作目录或发布事件.
 *
 * @author 冰白寒祭
 * @date 2025
 */
public interface PluginContextAware {

    /**
     * 注入扩展所属插件的运行时上下文.
     *
     * @param pluginContext 插件运行时上下文
     */
    void setPluginContext(PluginContext pluginContext);
}
