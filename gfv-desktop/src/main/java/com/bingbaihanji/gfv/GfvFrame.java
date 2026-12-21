package com.bingbaihanji.gfv;

import java.io.File;

import com.bingbaihanji.geo.common.euclidian.EuclidianConstants;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.gfv.euclidian.EuclidianViewFx;

import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuBar;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.ToolBar;
import javafx.scene.input.KeyCombination;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

/**
 * GFV 主窗口（M1 最小版本：菜单栏 + 简易工具栏 + 2D 绘图区 + 状态栏）。
 * <p>
 * 对照 GeoGebra desktop 的 GeoGebraFrame 移植；完整菜单/工具栏/代数区/输入栏在后续阶段补齐。
 */
public class GfvFrame {

    private final GfvApp app;
    private final Stage stage;
    private final BorderPane root;
    private final EuclidianViewFx view;
    private final Label statusLabel;
    private final ToggleGroup modeGroup = new ToggleGroup();
    private File lastDirectory;

    public GfvFrame(GfvApp app, Stage stage) {
        this.app = app;
        this.stage = stage;
        this.view = (EuclidianViewFx) app.getEuclidianView1();
        this.root = new BorderPane();
        this.statusLabel = new Label();

        root.setTop(new VBox(createMenuBar(), createToolBar()));
        root.setCenter(view.getContainer());
        statusLabel.setPadding(new javafx.geometry.Insets(2, 8, 2, 8));
        statusLabel.setText("就绪");
        root.setBottom(statusLabel);
    }

    /**
     * 显示主窗口。
     */
    public void show() {
        Scene scene = new Scene(root, 1000, 700);
        stage.setScene(scene);
        stage.setTitle("GeoFunVis");
        stage.show();
        // 阶段显示后触发首次重绘
        view.repaint();
    }

    public BorderPane getRoot() {
        return root;
    }

    public Stage getStage() {
        return stage;
    }

    private Localization loc() {
        return app.getLocalization();
    }

    private MenuBar createMenuBar() {
        Localization l = loc();
        Menu fileMenu = new Menu(l.getMenu("File"));

        MenuItem openItem = new MenuItem(l.getMenu("Open"));
        openItem.setAccelerator(KeyCombination.keyCombination("Shortcut+O"));
        openItem.setOnAction(e -> openFile());

        MenuItem saveItem = new MenuItem(l.getMenu("Save"));
        saveItem.setAccelerator(KeyCombination.keyCombination("Shortcut+S"));
        saveItem.setOnAction(e -> save());

        MenuItem saveAsItem = new MenuItem(l.getMenu("SaveAs"));
        saveAsItem.setAccelerator(KeyCombination.keyCombination("Shortcut+Shift+S"));
        saveAsItem.setOnAction(e -> saveAs());

        MenuItem exitItem = new MenuItem(l.getMenu("Exit"));
        exitItem.setOnAction(e -> stage.close());

        fileMenu.getItems().addAll(openItem, saveItem, saveAsItem, new SeparatorMenuItem(), exitItem);
        return new MenuBar(fileMenu);
    }

    private ToolBar createToolBar() {
        ToolBar toolBar = new ToolBar();
        toolBar.getItems().addAll(
                modeButton("移动", EuclidianConstants.MODE_MOVE, true),
                modeButton("点", EuclidianConstants.MODE_POINT, false),
                modeButton("直线", EuclidianConstants.MODE_JOIN, false),
                modeButton("线段", EuclidianConstants.MODE_SEGMENT, false),
                modeButton("多边形", EuclidianConstants.MODE_POLYGON, false),
                modeButton("圆", EuclidianConstants.MODE_CIRCLE_POINT_RADIUS, false));
        return toolBar;
    }

    private ToggleButton modeButton(String text, int mode, boolean selected) {
        ToggleButton button = new ToggleButton(text);
        button.setToggleGroup(modeGroup);
        button.setUserData(mode);
        button.setSelected(selected);
        button.setFocusTraversable(false);
        button.setOnAction(e -> {
            if (button.isSelected()) {
                app.setMode(mode);
                view.repaint();
            } else {
                // 不允许取消当前工具选择
                button.setSelected(true);
            }
        });
        return button;
    }

    // ------------------------------------------------------------------
    // 文件操作
    // ------------------------------------------------------------------

    private void openFile() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle(loc().getMenu("Open"));
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("GeoGebra 文件 (*.ggb, *.ggt)", "*.ggb", "*.ggt"));
        if (lastDirectory != null && lastDirectory.isDirectory()) {
            chooser.setInitialDirectory(lastDirectory);
        }
        File file = chooser.showOpenDialog(stage);
        if (file != null) {
            openFile(file);
        }
    }

    /**
     * 加载指定 .ggb 文件并刷新界面。
     *
     * @param file 文件
     * @return 是否成功
     */
    public boolean openFile(File file) {
        boolean ok = app.loadFile(file);
        if (ok) {
            lastDirectory = file.getParentFile();
            updateTitle();
            view.repaint();
            statusLabel.setText("已打开: " + file.getAbsolutePath());
        } else {
            showError("打开失败", "无法打开文件: " + file.getAbsolutePath());
        }
        return ok;
    }

    private void save() {
        File current = app.getCurrentFile();
        if (current == null) {
            saveAs();
        } else {
            saveTo(current);
        }
    }

    private void saveAs() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle(loc().getMenu("SaveAs"));
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("GeoGebra 文件 (*.ggb)", "*.ggb"));
        if (app.getCurrentFile() != null) {
            chooser.setInitialFileName(app.getCurrentFile().getName());
            chooser.setInitialDirectory(app.getCurrentFile().getParentFile());
        }
        File file = chooser.showSaveDialog(stage);
        if (file != null) {
            if (!file.getName().toLowerCase().endsWith(".ggb")) {
                file = new File(file.getParentFile(), file.getName() + ".ggb");
            }
            saveTo(file);
        }
    }

    /**
     * 保存到指定 .ggb 文件。
     *
     * @param file 目标文件
     * @return 是否成功
     */
    public boolean saveTo(File file) {
        boolean ok = app.saveFile(file);
        if (ok) {
            lastDirectory = file.getParentFile();
            updateTitle();
            statusLabel.setText("已保存: " + file.getAbsolutePath());
        } else {
            showError("保存失败", "无法保存文件: " + file.getAbsolutePath());
        }
        return ok;
    }

    private void updateTitle() {
        File current = app.getCurrentFile();
        stage.setTitle(current == null ? "GeoFunVis" : "GeoFunVis - " + current.getName());
    }

    private void showError(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
