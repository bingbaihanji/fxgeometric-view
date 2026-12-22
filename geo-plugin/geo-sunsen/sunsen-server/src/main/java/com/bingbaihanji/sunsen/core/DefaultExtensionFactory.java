package com.bingbaihanji.sunsen.core;

import com.bingbaihanji.sunsen.api.ExtensionFactory;
import com.bingbaihanji.sunsen.api.PluginContext;
import com.bingbaihanji.sunsen.api.PluginContextAware;

import java.lang.reflect.Constructor;

/**
 * 默认扩展实例工厂:通过无参构造器创建扩展实例,
 * 并在扩展实现 {@link PluginContextAware} 且存在插件上下文时注入上下文.
 *
 * @author 冰白寒祭
 * @date 2025
 */
public final class DefaultExtensionFactory implements ExtensionFactory {

    @Override
    public Object create(Class<?> extensionClass, PluginContext pluginContext) throws Exception {
        Constructor<?> constructor;
        try {
            constructor = extensionClass.getDeclaredConstructor();
        } catch (NoSuchMethodException e) {
            throw new IllegalArgumentException("扩展类缺少无参构造器: " + extensionClass.getName(), e);
        }
        constructor.setAccessible(true);
        Object instance = constructor.newInstance();
        if (pluginContext != null && instance instanceof PluginContextAware aware) {
            aware.setPluginContext(pluginContext);
        }
        return instance;
    }
}
