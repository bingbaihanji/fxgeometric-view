package com.bingbaihanji.gfv;

import java.io.File;
import java.net.URL;

import com.bingbaihanji.gfv.gui.GfvGuiManager;
import com.bingbaihanji.gfv.plugin.GfvPlugins;

import javafx.scene.Scene;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;

/**
 * GFV 主窗口（对照 GeoGebra desktop 的 GeoGebraFrame 移植）。
 * <p>
 * 窗口内容由 {@link GfvGuiManager} / GfvLayout 组织（菜单栏、工具栏、代数区、绘图区、输入栏、样式栏），
 * 本类负责 Scene、标题、关闭确认与快捷键安装。
 */
public class GfvFrame {

    private final GfvApp app;
    private final GfvGuiManager gui;
    private final Stage stage;
    private final BorderPane root;
    private boolean closing;
    private Scene scene;

    public GfvFrame(GfvApp app, Stage stage) {
        this.app = app;
        this.gui = app.getGfvGuiManager();
        this.stage = stage;
        this.root = gui.getGfvLayout().getRoot();
        gui.setFrame(this);
        // 复用 FXGeometricView 图标作为窗口图标
        GfvInfo.applyIcon(stage);
        updateTitle();
    }

    /**
     * 显示主窗口。
     */
    public void show() {
        scene = new Scene(root, gui.getPreferredWindowWidth(), gui.getPreferredWindowHeight());
        URL css = GfvFrame.class.getResource("/gfv/gfv.css");
        if (css != null) {
            scene.getStylesheets().add(css.toExternalForm());
        }
        stage.setScene(scene);
        stage.setTitle(GfvInfo.APP_NAME);
        updateTitle();
        app.getGfvKeyDispatcher().install(scene);
        stage.setOnCloseRequest(e -> {
            if (!closing && !app.isSaved()) {
                if (!gui.saveCurrentFile()) {
                    e.consume();
                    return;
                }
            }
            closing = true;
        });
        stage.show();
        gui.getGfvLayout().updateVisibility();
        app.getEuclidianView1().repaint();
    }

    /**
     * 获取所属应用对象.
     *
     * @return 应用对象
     */
    public GfvApp getApp() {
        return app;
    }

    /**
     * 获取 GUI 管理器.
     *
     * @return GUI 管理器
     */
    public GfvGuiManager getGui() {
        return gui;
    }

    public BorderPane getRoot() {
        return root;
    }

    public Stage getStage() {
        return stage;
    }

    public Scene getScene() {
        return scene;
    }

    public void markClosing() {
        closing = true;
    }

    public void updateTitle() {
        File current = app.getCurrentFile();
        stage.setTitle(current == null ? GfvInfo.APP_NAME : GfvInfo.APP_NAME + " - " + current.getName());
    }

    /**
     * 打开一个新的 GeoFunVis 窗口 (对照 GeoGebra 的 File -> New Window).
     *
     * @return 新窗口对象
     */
    public GfvFrame openNewWindow() {
        GfvApp newApp = new GfvApp();
        newApp.setHostServices(app.getHostServices());
        GfvPreferences.load(newApp);
        String languageTag = app.getLocalization().getLanguageTag();
        if (languageTag != null && !languageTag.isEmpty()) {
            newApp.setLanguage(languageTag);
        }
        GfvFrame newFrame = new GfvFrame(newApp, new Stage());
        GfvPlugins.attachFrame(newFrame);
        newFrame.show();
        return newFrame;
    }
}
