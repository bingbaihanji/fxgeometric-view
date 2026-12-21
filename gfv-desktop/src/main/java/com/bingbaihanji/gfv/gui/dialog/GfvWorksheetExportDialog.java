package com.bingbaihanji.gfv.gui.dialog;

import java.io.File;
import java.io.IOException;
import java.util.Locale;

import com.bingbaihanji.geo.common.kernel.Construction;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.geo.common.util.debug.Log;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.export.GfvWorksheetAppSupport;
import com.bingbaihanji.gfv.export.GfvWorksheetExporter;
import com.bingbaihanji.gfv.gui.GfvGuiManager;
import com.bingbaihanji.gfv.i18n.I18nUtil;

import javafx.application.HostServices;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

/**
 * 动态练习网页导出对话框: 输入标题上方文本与底部文本, 导出 HTML5 applet 页面.
 * <p>
 * 样式与 GfvExportDialog 保持一致, 导出成功后写入状态栏并在可用时打开浏览器.
 */
public final class GfvWorksheetExportDialog {

    /**
     * 构造并显示网页导出对话框.
     *
     * @param app 应用对象
     * @param gui GUI 管理器, 可为 null
     */
    public GfvWorksheetExportDialog(GfvApp app, GfvGuiManager gui) {
        Localization loc = app.getLocalization();
        Stage stage = GfvInputDialogs.createStage(app, gui, loc.getMenu("ExportAsWebpage"));

        TextArea aboveArea = new TextArea();
        aboveArea.setPromptText(loc.getMenu("TextBeforeConstruction"));
        aboveArea.setWrapText(true);
        aboveArea.setPrefColumnCount(40);
        aboveArea.setPrefRowCount(4);
        TextArea belowArea = new TextArea();
        belowArea.setPromptText(loc.getMenu("TextAfterConstruction"));
        belowArea.setWrapText(true);
        belowArea.setPrefColumnCount(40);
        belowArea.setPrefRowCount(3);
        prefillWorksheetText(app, aboveArea, belowArea);

        int defaultWidth = GfvWorksheetAppSupport.resolveExportWidth(app);
        int defaultHeight = GfvWorksheetAppSupport.resolveExportHeight(app);
        TextField widthField = new TextField(Integer.toString(defaultWidth));
        TextField heightField = new TextField(Integer.toString(defaultHeight));
        widthField.setPrefColumnCount(6);
        heightField.setPrefColumnCount(6);

        GridPane grid = new GridPane();
        grid.setHgap(8);
        grid.setVgap(8);
        grid.add(new Label(loc.getMenu("TextBeforeConstruction")), 0, 0);
        grid.add(aboveArea, 1, 0, 3, 1);
        grid.add(new Label(loc.getMenu("TextAfterConstruction")), 0, 1);
        grid.add(belowArea, 1, 1, 3, 1);
        grid.add(new Label(loc.getMenu("Width")), 0, 2);
        grid.add(widthField, 1, 2);
        grid.add(new Label(loc.getMenu("Height")), 2, 2);
        grid.add(heightField, 3, 2);
        GridPane.setHgrow(aboveArea, Priority.ALWAYS);
        GridPane.setHgrow(belowArea, Priority.ALWAYS);

        Label error = GfvInputDialogs.createErrorLabel();
        Button cancel = new Button(loc.getMenu("Cancel"));
        cancel.setCancelButton(true);
        Button export = new Button(loc.getMenu("Export"));
        export.setDefaultButton(true);
        export.setOnAction(e -> {
            int width = parseDimension(widthField.getText(), defaultWidth);
            int height = parseDimension(heightField.getText(), defaultHeight);
            if (width <= 0 || height <= 0) {
                GfvInputDialogs.setErrorLabel(error, I18nUtil.getString("error.exportFailed",
                        loc.getMenu("Width") + "/" + loc.getMenu("Height")));
                return;
            }
            FileChooser chooser = new FileChooser();
            chooser.setTitle(loc.getMenu("ExportAsWebpage"));
            chooser.getExtensionFilters().add(
                    new FileChooser.ExtensionFilter("HTML (*.html)", "*.html"));
            chooser.setInitialFileName("geogebra-worksheet.html");
            Stage owner = gui == null ? null : gui.getStage();
            File file = owner == null ? chooser.showSaveDialog(null)
                    : chooser.showSaveDialog(owner);
            if (file == null) {
                return;
            }
            if (!file.getName().toLowerCase(Locale.ROOT).endsWith(".html")) {
                file = new File(file.getParentFile(), file.getName() + ".html");
            }
            try {
                boolean ok = GfvWorksheetExporter.exportHtml(app, file, aboveArea.getText(),
                        belowArea.getText(), width, height);
                if (ok) {
                    GfvInputDialogs.setErrorLabel(error, "");
                    if (gui != null) {
                        gui.setStatusMessage(loc.getMenu("Export") + ": "
                                + file.getAbsolutePath());
                    }
                    openInBrowser(app, file);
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
        VBox root = new VBox(10, grid, error, buttons);
        root.setPadding(new Insets(14));
        root.getStyleClass().add("gfv-dialog-root");
        stage.setScene(GfvInputDialogs.styledScene(root, 560, 360));
        if (gui != null && gui.getGfvDialogManager() != null) {
            gui.getGfvDialogManager().registerDialog(stage);
        }
        stage.show();
    }

    /**
     * 打开网页导出对话框, 非 JavaFX 线程时自动切换到应用线程.
     *
     * @param app 应用对象
     * @param gui GUI 管理器, 可为 null
     */
    public static void show(GfvApp app, GfvGuiManager gui) {
        if (!Platform.isFxApplicationThread()) {
            Platform.runLater(() -> new GfvWorksheetExportDialog(app, gui));
            return;
        }
        new GfvWorksheetExportDialog(app, gui);
    }

    /**
     * 用构造中已有的练习说明文本预填输入框.
     *
     * @param app 应用对象
     * @param aboveArea 上方文本输入框
     * @param belowArea 底部文本输入框
     */
    private static void prefillWorksheetText(GfvApp app, TextArea aboveArea, TextArea belowArea) {
        Construction construction = app.getKernel() == null
                ? null : app.getKernel().getConstruction();
        if (construction == null) {
            return;
        }
        String above = construction.getWorksheetText(0);
        String below = construction.getWorksheetText(1);
        if (above != null && !above.isEmpty()) {
            aboveArea.setText(above);
        }
        if (below != null && !below.isEmpty()) {
            belowArea.setText(below);
        }
    }

    /**
     * 解析宽高输入, 空白使用默认值, 非法或非正数返回 -1.
     *
     * @param text 输入文本
     * @param fallback 默认值
     * @return 正数尺寸, 非法时返回 -1
     */
    private static int parseDimension(String text, int fallback) {
        if (text == null || text.trim().isEmpty()) {
            return fallback;
        }
        try {
            int value = Integer.parseInt(text.trim());
            return value > 0 ? value : -1;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /**
     * 导出成功后尝试用系统浏览器打开文件, 无 HostServices 时安全跳过.
     *
     * @param app 应用对象
     * @param file 导出的 HTML 文件
     */
    private static void openInBrowser(GfvApp app, File file) {
        HostServices hostServices = app.getHostServices();
        if (hostServices == null) {
            return;
        }
        try {
            hostServices.showDocument(file.toURI().toString());
        } catch (RuntimeException e) {
            // 浏览器打开失败不影响导出结果, 仅记录调试日志
            Log.debug("Failed to open exported worksheet: " + e.getMessage());
        }
    }
}
