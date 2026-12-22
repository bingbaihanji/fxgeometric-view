package com.bingbaihanji.sunsen.core.test.ext;

import com.bingbaihanji.sunsen.api.annotation.ExtensionPoint;

/**
 * 测试用上下文感知扩展点
 */
@ExtensionPoint(id = "context-aware", description = "上下文感知扩展点")
public interface ContextAwareExtension {
    /**
     * 返回扩展上下文信息
     */
    String contextInfo();
}
