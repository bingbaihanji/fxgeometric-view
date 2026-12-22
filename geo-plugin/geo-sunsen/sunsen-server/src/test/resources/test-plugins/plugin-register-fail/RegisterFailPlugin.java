package com.bingbaihanji.sunsen.core.test.registerfail;

import com.bingbaihanji.sunsen.api.Plugin;
import com.bingbaihanji.sunsen.api.PluginContext;
import com.bingbaihanji.sunsen.api.annotation.Extension;
import com.bingbaihanji.sunsen.core.test.ext.GreetingExtension;

/**
 * 测试插件:包含两个扩展,用于验证扩展注册中途失败后的清理.
 */
public class RegisterFailPlugin implements Plugin {
    @Override
    public void onInit(PluginContext context) {
    }
}

/**
 * 测试扩展:注册失败场景中的第一个扩展
 */
@Extension(order = 1)
class RegisterFailFirstGreeting implements GreetingExtension {
    @Override
    public String greet() {
        return "first";
    }
}

/**
 * 测试扩展:注册失败场景中的第二个扩展
 */
@Extension(order = 2)
class RegisterFailSecondGreeting implements GreetingExtension {
    @Override
    public String greet() {
        return "second";
    }
}
