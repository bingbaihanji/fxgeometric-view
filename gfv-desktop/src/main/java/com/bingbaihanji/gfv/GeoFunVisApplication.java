package com.bingbaihanji.gfv;

import java.io.File;

import com.bingbaihanji.gfv.plugin.GfvPlugins;
import com.bingbaihanji.gfv.smoke.GfvSmokeRunner;

import javafx.application.Application;
import javafx.stage.Stage;

/**
 * GeoFunVis（GFV）桌面版 JavaFX 启动入口。
 * <p>
 * 支持参数：{@code --smokeTest=<input.ggb>} 用于无人工干预的冒烟验证（加载、绘制、面板校验、
 * 输入命令、撤销重做、另存并退出）。冒烟逻辑位于 {@link GfvSmokeRunner}。
 */
public class GeoFunVisApplication extends Application {

    private static final String SMOKE_ARG = "--smokeTest=";

    private GfvApp app;
    private GfvFrame frame;

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage stage) {
        String smokeInput = null;
        for (String arg : getParameters().getRaw()) {
            if (arg.startsWith(SMOKE_ARG)) {
                smokeInput = arg.substring(SMOKE_ARG.length());
            }
        }

        if (smokeInput != null) {
            File smokeFile = new File(smokeInput);
            if (System.getProperty(GfvPreferences.DIR_PROPERTY) == null) {
                File prefsDir = new File(smokeFile.getParentFile(), "prefs");
                System.setProperty(GfvPreferences.DIR_PROPERTY, prefsDir.getAbsolutePath());
            }
            GfvPreferences.clearFiles();
        }

        app = new GfvApp();
        app.setHostServices(getHostServices());
        GfvPreferences.load(app);
        frame = new GfvFrame(app, stage);
        GfvPlugins.start(frame);
        app.updateMenubar();
        frame.show();

        if (smokeInput != null) {
            new GfvSmokeRunner(app, frame, new File(smokeInput)).run();
        }
    }

    @Override
    public void stop() {
        if (app != null) {
            GfvPreferences.save(app);
        }
        GfvPlugins.stop();
    }
}
