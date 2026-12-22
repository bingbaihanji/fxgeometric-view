package com.bingbaihanji.sunsen.api;

/**
 * 扩展实例工厂,允许宿主自定义扩展对象的创建方式(构造器注入、依赖注入等).
 * <p>
 * 默认实现使用扩展类的无参构造器创建实例;可通过
 * {@link PluginManager#setExtensionFactory(ExtensionFactory)} 替换为自定义工厂.
 *
 * @author 冰白寒祭
 * @date 2025
 */
@FunctionalInterface
public interface ExtensionFactory {

    /**
     * 创建扩展实例.
     *
     * @param extensionClass 扩展实现类全限定名对应的 Class 对象
     * @param pluginContext  扩展所属插件的运行时上下文;直接使用注册表 API 注册且未提供上下文时为 null
     * @return 创建完成的扩展实例
     * @throws Exception 创建失败时抛出,框架会包装为运行时异常
     */
    Object create(Class<?> extensionClass, PluginContext pluginContext) throws Exception;
}
