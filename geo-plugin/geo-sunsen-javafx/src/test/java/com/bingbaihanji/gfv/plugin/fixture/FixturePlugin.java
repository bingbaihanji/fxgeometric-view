package com.bingbaihanji.gfv.plugin.fixture;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import com.bingbaihanji.gfv.plugin.api.GfvPluginHost;
import com.bingbaihanji.sunsen.api.annotation.Plugin;
import com.bingbaihanji.sunsen.api.support.AbstractPlugin;

/**
 * 测试用插件主类, 在生命周期回调中写入标记文件.
 */
@Plugin(
        id = "com.bingbaihanji.gfv.plugin.fixture",
        name = "GFV Fixture Plugin",
        description = "GFV 插件宿主测试夹具",
        version = "1.0.0",
        packagePrefixes = "com.bingbaihanji.gfv.plugin.fixture")
public class FixturePlugin extends AbstractPlugin {

    @Override
    protected void onInitialized() {
        // 写入初始化标记, 便于宿主测试确认插件已完成 onInit
        writeMarker("initialized.txt", "initialized");
    }

    @Override
    public void onStart() {
        // 标记启动并在 onStart 阶段检查宿主 API 已可访问
        writeMarker("started.txt", "started:" + GfvPluginHost.current().isPresent());
    }

    @Override
    public void onStop() {
        // 写入停止标记, 验证关闭流程执行了 onStop
        writeMarker("stopped.txt", "stopped");
    }

    /**
     * 向插件工作目录写入标记文件.
     *
     * @param name 文件名
     * @param content 文件内容
     */
    private void writeMarker(String name, String content) {
        try {
            Files.writeString(workDir().resolve(name), content, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to write fixture marker: " + name, e);
        }
    }
}
