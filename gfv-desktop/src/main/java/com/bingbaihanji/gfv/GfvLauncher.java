package com.bingbaihanji.gfv;

import javafx.application.Application;

/**
 * GeoFunVis 独立 JAR 启动入口: 通过非 Application 子类调用 launch, 便于从 classpath 或 fat JAR 启动 JavaFX.
 */
public final class GfvLauncher {

    // 工具类禁止实例化
    private GfvLauncher() {
        throw new AssertionError("No instances");
    }

    /**
     * 启动 GeoFunVis 桌面应用.
     *
     * @param args 命令行参数
     */
    public static void main(String[] args) {
        Application.launch(GeoFunVisApplication.class, args);
    }
}
