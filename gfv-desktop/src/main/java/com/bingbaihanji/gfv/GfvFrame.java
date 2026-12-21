package com.bingbaihanji.gfv;

import java.io.File;
import java.net.URL;

import com.bingbaihanji.gfv.gui.GfvGuiManager;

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
        stage.setTitle("GeoFunVis");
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
        stage.setTitle(current == null ? "GeoFunVis" : "GeoFunVis - " + current.getName());
    }
}
