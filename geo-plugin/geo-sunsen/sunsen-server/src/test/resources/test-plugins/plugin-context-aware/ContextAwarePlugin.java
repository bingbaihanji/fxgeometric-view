package com.bingbaihanji.sunsen.core.test.contextaware;

import com.bingbaihanji.sunsen.api.Plugin;
import com.bingbaihanji.sunsen.api.PluginContext;
import com.bingbaihanji.sunsen.api.PluginContextAware;
import com.bingbaihanji.sunsen.api.annotation.Extension;
import com.bingbaihanji.sunsen.core.test.ext.ContextAwareExtension;

/**
 * 测试插件:验证默认扩展工厂向 PluginContextAware 扩展注入上下文.
 */
public class ContextAwarePlugin implements Plugin {
    @Override
    public void onInit(PluginContext context) {
    }
}

/**
 * 测试扩展:能通过注入的上下文读取插件描述符与 mappings 配置
 */
@Extension
class ContextAwareGreeting implements ContextAwareExtension, PluginContextAware {

    private PluginContext context;

    @Override
    public void setPluginContext(PluginContext pluginContext) {
        this.context = pluginContext;
    }

    @Override
    public String contextInfo() {
        if (context == null) {
            return "NO_CONTEXT";
        }
        return context.getDescriptor().id() + "|" + context.getProperty("greeting.suffix");
    }
}

/**
 * 测试非单例扩展:每次获取都应通过工厂创建并注入上下文
 */
@Extension(order = 2, singleton = false)
class PrototypeContextAwareGreeting implements ContextAwareExtension, PluginContextAware {

    private PluginContext context;

    @Override
    public void setPluginContext(PluginContext pluginContext) {
        this.context = pluginContext;
    }

    @Override
    public String contextInfo() {
        if (context == null) {
            return "NO_CONTEXT";
        }
        return "proto:" + context.getDescriptor().id() + "|" + context.getProperty("greeting.suffix");
    }
}
