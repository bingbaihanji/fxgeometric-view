package com.bingbaihanji.gfv;

import java.io.File;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

import com.bingbaihanji.geo.common.util.debug.Log;
import com.bingbaihanji.gfv.gui.GfvGuiManager;
import com.bingbaihanji.gfv.plugin.GfvPlugins;

import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.scene.layout.BorderPane;
import javafx.stage.Screen;
import javafx.stage.Stage;

/**
 * GFV 主窗口（对照 GeoGebra desktop 的 GeoGebraFrame 移植）。
 * <p>
 * 窗口内容由 {@link GfvGuiManager} / GfvLayout 组织（菜单栏、工具栏、代数区、绘图区、输入栏、样式栏），
 * 本类负责 Scene、标题、关闭确认与快捷键安装。
 */
public class GfvFrame {

    // 当前进程内已显示的窗口列表, 供 Window 菜单列出可切换窗口
    private static final List<GfvFrame> OPEN_FRAMES = new ArrayList<>();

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
        double[] size = fitWindowSize(gui.getPreferredWindowWidth(), gui.getPreferredWindowHeight());
        int windowWidth = (int) Math.round(size[0]);
        int windowHeight = (int) Math.round(size[1]);
        scene = new Scene(root, windowWidth, windowHeight);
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
        stage.setOnHidden(e -> unregisterOpenFrame(this));
        stage.setWidth(windowWidth);
        stage.setHeight(windowHeight);
        stage.centerOnScreen();
        stage.show();
        registerOpenFrame(this);
        gui.getGfvLayout().updateVisibility();
        GfvKeyboardSettings keyboardSettings = app.getGfvKeyboardSettings();
        if (keyboardSettings != null && keyboardSettings.isShowKeyboardOnStart()
                && !gui.isVirtualKeyboardVisible()) {
            gui.setVirtualKeyboardVisible(true);
        }
        app.getEuclidianView1().repaint();
    }

    // 按默认尺寸打开窗口, 屏幕较小时收缩到可用工作区并保留少量边距.
    private static double[] fitWindowSize(int preferredWidth, int preferredHeight) {
        double width = Math.max(400, preferredWidth);
        double height = Math.max(300, preferredHeight);
        try {
            Screen screen = Screen.getPrimary();
            if (screen != null) {
                Rectangle2D bounds = screen.getVisualBounds();
                double margin = 24.0;
                double maxWidth = bounds.getWidth() - margin;
                double maxHeight = bounds.getHeight() - margin;
                if (maxWidth >= 400) {
                    width = Math.min(width, maxWidth);
                }
                if (maxHeight >= 300) {
                    height = Math.min(height, maxHeight);
                }
            }
        } catch (RuntimeException e) {
            Log.debug(e);
        }
        return new double[] {width, height};
    }

    /**
     * 获取当前已显示窗口的只读快照, 并清理已隐藏窗口.
     *
     * @return 已显示窗口列表
     */
    public static List<GfvFrame> getOpenFrames() {
        synchronized (OPEN_FRAMES) {
            OPEN_FRAMES.removeIf(frame -> !frame.stage.isShowing());
            return new ArrayList<>(OPEN_FRAMES);
        }
    }

    // 登记当前窗口为已打开窗口
    private static void registerOpenFrame(GfvFrame frame) {
        synchronized (OPEN_FRAMES) {
            if (!OPEN_FRAMES.contains(frame)) {
                OPEN_FRAMES.add(frame);
            }
        }
    }

    // 移除已关闭窗口
    private static void unregisterOpenFrame(GfvFrame frame) {
        synchronized (OPEN_FRAMES) {
            OPEN_FRAMES.remove(frame);
        }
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
