package com.bingbaihanji.gfv.gui.dialog;

import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.gui.GfvGuiManager;
import com.bingbaihanji.gfv.gui.GfvLayout;

import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

/**
 * 简化版布局（Layout）对话框：控制经典各面板可见性并支持恢复默认布局。
 */
public final class GfvLayoutDialog {

    private GfvLayoutDialog(GfvApp app, GfvGuiManager gui, GfvDialogManager manager) {
        Localization loc = app.getLocalization();
        Stage stage = GfvInputDialogs.createStage(app, gui, loc.getMenu("Layout"));
        GfvLayout layout = gui.getGfvLayout();

        CheckBox algebra = new CheckBox(loc.getMenu("AlgebraWindow"));
        algebra.setSelected(gui.isAlgebraViewVisible());
        CheckBox graphics = new CheckBox(loc.getMenu("DrawingPad"));
        graphics.setSelected(layout == null || layout.isGraphicsViewVisible());
        CheckBox styleBar = new CheckBox(loc.getMenu("AllowStyleBar"));
        styleBar.setSelected(gui.isStyleBarVisible());
        CheckBox inputBar = new CheckBox(loc.getMenu("InputField"));
        inputBar.setSelected(app.showAlgebraInput());
        CheckBox toolbar = new CheckBox(loc.getMenu("Toolbar"));
        toolbar.setSelected(layout == null || layout.isToolbarVisible());

        Label hint = new Label(loc.getMenu("View") + " / " + loc.getMenu("Layout"));
        hint.getStyleClass().add("gfv-prop-subtitle");

        Button defaults = new Button(loc.getMenu("Settings.ResetDefault"));
        defaults.getStyleClass().add("gfv-prop-button-outlined");
        defaults.setOnAction(e -> {
            algebra.setSelected(true);
            graphics.setSelected(true);
            styleBar.setSelected(true);
            inputBar.setSelected(true);
            toolbar.setSelected(true);
        });

        Button ok = new Button(loc.getMenu("OK"));
        ok.setDefaultButton(true);
        ok.getStyleClass().add("gfv-dialog-ok");
        Button cancel = new Button(loc.getMenu("Cancel"));
        cancel.setCancelButton(true);
        ok.setOnAction(e -> {
            if (layout != null) {
                layout.setAlgebraViewVisible(algebra.isSelected());
                layout.setGraphicsViewVisible(graphics.isSelected());
                layout.setStyleBarVisible(styleBar.isSelected());
                layout.setToolbarVisible(toolbar.isSelected());
            }
            gui.setStyleBarVisible(styleBar.isSelected());
            gui.setInputBarVisible(inputBar.isSelected());
            if (layout != null) {
                layout.updateVisibility();
            }
            gui.updateMenubar();
            stage.close();
        });
        cancel.setOnAction(e -> stage.close());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox buttons = new HBox(8, defaults, spacer, cancel, ok);
        VBox root = new VBox(8, hint, algebra, graphics, styleBar, inputBar, toolbar, buttons);
        root.setPadding(new Insets(14));
        root.getStyleClass().add("gfv-dialog-root");
        stage.setScene(GfvInputDialogs.styledScene(root, 360, 250));
        if (manager != null) {
            manager.registerDialog(stage);
        }
        stage.show();
    }

    public static void show(GfvApp app, GfvGuiManager gui) {
        new GfvLayoutDialog(app, gui, gui.getGfvDialogManager());
    }
}
