package com.bingbaihanji.sunsen.core.test.failing;

import com.bingbaihanji.sunsen.api.Plugin;
import com.bingbaihanji.sunsen.api.PluginContext;

import java.io.IOException;
import java.nio.file.Files;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 测试插件:onInit 可被系统属性强制触发失败,并启动一个可被卸载中断的后台线程.
 */
public class FailingPlugin implements Plugin {

    private static final AtomicBoolean INTERRUPTED = new AtomicBoolean(false);
    private PluginContext context;

    @Override
    public void onInit(PluginContext context) {
        this.context = context;
        Thread worker = context.getThreadFactory().newThread(() -> {
            try {
                Thread.sleep(60_000);
            } catch (InterruptedException e) {
                INTERRUPTED.set(true);
                writeMarker("interrupted.marker");
            }
        });
        worker.start();
        if (Boolean.getBoolean("sunsen.test.failOnInit")) {
            throw new IllegalStateException("forced onInit failure");
        }
    }

    private void writeMarker(String name) {
        try {
            if (context != null) {
                Files.writeString(context.getPluginWorkDir().resolve(name), "1");
            }
        } catch (IOException ignored) {
        }
    }

    @Override
    public void onDestroy() {
        writeMarker("destroyed.marker");
    }
}
