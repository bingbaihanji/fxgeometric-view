package com.bingbaihanji.gfv.gui.dialog;

import java.io.File;
import java.io.IOException;

import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.euclidian.EuclidianViewFx;
import com.bingbaihanji.gfv.export.GfvExportService;
import com.bingbaihanji.gfv.gui.GfvGuiManager;
import com.bingbaihanji.gfv.i18n.I18nUtil;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

/**
 * 图形导出对话框（PNG/SVG/PDF + 缩放倍率），对照 desktop GraphicExportDialog 的 JavaFX 简化实现。
 */
public final class GfvExportDialog {

    private GfvExportDialog(GfvApp app, GfvGuiManager gui) {
        Localization loc = app.getLocalization();
        Stage stage = GfvInputDialogs.createStage(app, gui, loc.getMenu("ExportAsPicture"));
        ComboBox<String> formatBox = new ComboBox<>();
        formatBox.getItems().addAll("PNG", "SVG", "PDF");
        formatBox.getSelectionModel().selectFirst();
        ComboBox<Integer> scaleBox = new ComboBox<>();
        scaleBox.getItems().addAll(1, 2, 3);
        scaleBox.getSelectionModel().selectFirst();
        Label error = GfvInputDialogs.createErrorLabel();

        HBox formatRow = new HBox(8, new Label(I18nUtil.getString("export.format")), formatBox,
                new Label(I18nUtil.getString("export.scale")), scaleBox);
        formatRow.setAlignment(Pos.CENTER_LEFT);
        Button cancel = new Button(loc.getMenu("Cancel"));
        cancel.setCancelButton(true);
        Button export = new Button(loc.getMenu("Export"));
        export.setDefaultButton(true);
        export.setOnAction(e -> {
            String format = formatBox.getValue();
            int scale = scaleBox.getValue() == null ? 1 : scaleBox.getValue();
            FileChooser chooser = new FileChooser();
            chooser.setTitle(loc.getMenu("ExportAsPicture"));
            String ext = format.toLowerCase(java.util.Locale.ROOT);
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter(
                    format + " (*." + ext + ")", "*." + ext));
            chooser.setInitialFileName("geogebra-export." + ext);
            Stage owner = gui == null ? null : gui.getStage();
            File file = owner == null ? chooser.showSaveDialog(null) : chooser.showSaveDialog(owner);
            if (file == null) {
                return;
            }
            if (!file.getName().toLowerCase(java.util.Locale.ROOT).endsWith("." + ext)) {
                file = new File(file.getParentFile(), file.getName() + "." + ext);
            }
            try {
                EuclidianViewFx view = (EuclidianViewFx) app.getEuclidianView1();
                boolean ok;
                switch (format) {
                    case "SVG" -> ok = GfvExportService.exportSvg(file, view, scale);
                    case "PDF" -> ok = GfvExportService.exportPdf(file, view, scale);
                    default -> ok = GfvExportService.exportPng(file, view, scale);
                }
                if (ok) {
                    if (gui != null) {
                        gui.getGfvLayout().setStatusMessage(loc.getMenu("Export") + ": "
                                + file.getAbsolutePath());
                    }
                    stage.close();
                } else {
                    GfvInputDialogs.setErrorLabel(error,
                            I18nUtil.getString("error.exportFailed", file.getAbsolutePath()));
                }
            } catch (IOException | RuntimeException ex) {
                GfvInputDialogs.setErrorLabel(error, ex.getMessage() == null
                        ? ex.toString() : ex.getMessage());
            }
        });
        cancel.setOnAction(e -> stage.close());
        HBox buttons = new HBox(8);
        buttons.setAlignment(Pos.CENTER_RIGHT);
        buttons.getChildren().addAll(cancel, export);
        VBox root = new VBox(10, formatRow, error, buttons);
        root.setPadding(new Insets(14));
        root.getStyleClass().add("gfv-dialog-root");
        stage.setScene(GfvInputDialogs.styledScene(root, 360, 160));
        if (gui != null && gui.getGfvDialogManager() != null) {
            gui.getGfvDialogManager().registerDialog(stage);
        }
        stage.show();
    }

    public static void show(GfvApp app, GfvGuiManager gui) {
        new GfvExportDialog(app, gui);
    }
}
