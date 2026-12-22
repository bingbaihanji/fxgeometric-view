package com.bingbaihanji.sunsen.core.test.customfactory;

import com.bingbaihanji.sunsen.api.Plugin;
import com.bingbaihanji.sunsen.api.PluginContext;
import com.bingbaihanji.sunsen.api.annotation.Extension;
import com.bingbaihanji.sunsen.core.test.ext.InjectedExtension;

/**
 * 测试插件:验证宿主自定义 ExtensionFactory 构造扩展实例.
 */
public class CustomFactoryPlugin implements Plugin {
    @Override
    public void onInit(PluginContext context) {
    }
}

/**
 * 测试扩展:没有无参构造器,必须通过自定义工厂创建
 */
@Extension
class InjectedGreeting implements InjectedExtension {

    private final String value;

    InjectedGreeting(String value) {
        this.value = value;
    }

    @Override
    public String value() {
        return value;
    }
}
