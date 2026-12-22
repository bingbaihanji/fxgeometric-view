package com.bingbaihanji.sunsen.core.test.ext;

import com.bingbaihanji.sunsen.api.annotation.ExtensionPoint;

/**
 * 测试用注入扩展点
 */
@ExtensionPoint(id = "injected", description = "注入扩展点")
public interface InjectedExtension {
    /**
     * 返回注入的值
     */
    String value();
}
