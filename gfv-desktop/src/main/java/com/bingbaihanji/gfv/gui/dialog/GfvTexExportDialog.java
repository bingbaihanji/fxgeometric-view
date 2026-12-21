package com.bingbaihanji.gfv.gui.dialog;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Locale;

import com.bingbaihanji.geo.common.euclidian.EuclidianView;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.export.GfvTexExportService;
import com.bingbaihanji.gfv.export.GfvTexExportSettings;
import com.bingbaihanji.gfv.gui.GfvGuiManager;
import com.bingbaihanji.gfv.i18n.I18nUtil;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

/**
 * PSTricks / PGF/TikZ 代码导出对话框 (JavaFX 移植 desktop 的 PstricksFrame/PgfFrame).
 */
public final class GfvTexExportDialog {

    // 所属应用
    private final GfvApp app;
    // 所属 GUI 管理器
    private final GfvGuiManager gui;
    // 是否 PGF 导出
    private final boolean pgf;
    // 本地化对象
    private final Localization loc;
    // 对话框舞台
    private final Stage stage;
    // 错误提示标签
    private final Label errorLabel = GfvInputDialogs.createErrorLabel();
    // 代码预览
    private final TextArea preview = new TextArea();

    /**
     * 构造并显示 Tex 导出对话框.
     *
     * @param app 应用
     * @param gui GUI 管理器
     * @param pgf 是否 PGF 导出
     */
    private GfvTexExportDialog(GfvApp app, GfvGuiManager gui, boolean pgf) {
        this.app = app;
        this.gui = gui;
        this.pgf = pgf;
        this.loc = app.getLocalization();
        String titleKey = pgf ? "TitleExportPgf" : "TitleExportPstricks";
        this.stage = GfvInputDialogs.createStage(app, gui, loc.getMenu(titleKey));

        ComboBox<String> formatBox = new ComboBox<>();
        if (pgf) {
            formatBox.getItems().addAll("LaTeX (article class)", "Plain TeX", "ConTeXt",
                    "LaTeX (beamer class)");
        } else {
            formatBox.getItems().addAll("LaTeX (article class)", "LaTeX (beamer class)");
        }
        formatBox.getSelectionModel().selectFirst();
        ComboBox<String> fontSizeBox = new ComboBox<>();
        fontSizeBox.getItems().addAll("10 pt", "11 pt", "12 pt");
        fontSizeBox.getSelectionModel().selectFirst();
        ComboBox<String> fillBox = new ComboBox<>();
        fillBox.getItems().addAll(loc.getMenu("None"), loc.getMenu("OnlyOpaqueFills"),
                loc.getMenu("WithOpacityPen"), loc.getMenu("ByLayering"));
        fillBox.getSelectionModel().selectFirst();

        EuclidianView view = app.getEuclidianView1();
        double xMin = view == null ? -5 : view.getXmin();
        double xMax = view == null ? 5 : view.getXmax();
        double yMin = view == null ? -5 : view.getYmin();
        double yMax = view == null ? 5 : view.getYmax();
        TextField xUnitField = new TextField("1");
        TextField yUnitField = new TextField("1");
        TextField xMinField = new TextField(Double.toString(xMin));
        TextField xMaxField = new TextField(Double.toString(xMax));
        TextField yMinField = new TextField(Double.toString(yMin));
        TextField yMaxField = new TextField(Double.toString(yMax));

        GridPane grid = new GridPane();
        grid.setHgap(8);
        grid.setVgap(6);
        int row = 0;
        grid.add(new Label(loc.getMenu("Format")), 0, row);
        grid.add(formatBox, 1, row);
        grid.add(new Label(loc.getMenu("LatexFontSize")), 2, row);
        grid.add(fontSizeBox, 3, row);
        row++;
        grid.add(new Label(loc.getMenu("FillType")), 0, row);
        grid.add(fillBox, 1, row);
        grid.add(new Label(loc.getMenu("XUnits")), 2, row);
        grid.add(xUnitField, 3, row);
        row++;
        grid.add(new Label(loc.getMenu("YUnits")), 0, row);
        grid.add(yUnitField, 1, row);
        grid.add(new Label(loc.getMenu("xmin")), 2, row);
        grid.add(xMinField, 3, row);
        row++;
        grid.add(new Label(loc.getMenu("xmax")), 0, row);
        grid.add(xMaxField, 1, row);
        grid.add(new Label(loc.getMenu("ymin")), 2, row);
        grid.add(yMinField, 3, row);
        row++;
        grid.add(new Label(loc.getMenu("ymax")), 0, row);
        grid.add(yMaxField, 1, row);

        CheckBox showAxesBox = new CheckBox(loc.getMenu("ShowAxesGrid"));
        showAxesBox.setSelected(true);
        CheckBox pointSymbolBox = new CheckBox(loc.getMenu("DisplayPointSymbol"));
        pointSymbolBox.setSelected(true);
        CheckBox grayscaleBox = new CheckBox(loc.getMenu("PGFExport.Grayscale"));
        CheckBox keepDotColorsBox = new CheckBox(loc.getMenu("KeepDotColors"));
        CheckBox pairNamesBox = new CheckBox(loc.getMenu("UsePairNames"));
        FlowPane checks = new FlowPane(12, 6, showAxesBox, pointSymbolBox, grayscaleBox,
                keepDotColorsBox, pairNamesBox);
        CheckBox gnuplotBox = null;
        if (pgf) {
            gnuplotBox = new CheckBox(loc.getMenu("ForceGnuplotPgf"));
            checks.getChildren().add(gnuplotBox);
        }

        preview.setEditable(false);
        preview.setWrapText(false);
        preview.setPrefRowCount(14);
        preview.setStyle("-fx-font-family: monospace;");
        VBox.setVgrow(preview, Priority.ALWAYS);

        CheckBox finalGnuplotBox = gnuplotBox;
        Button generateButton = new Button(loc.getMenu(pgf ? "GeneratePgf" : "GeneratePstricks"));
        generateButton.setOnAction(e -> generate(formatBox, fontSizeBox, fillBox, xUnitField,
                yUnitField, xMinField, xMaxField, yMinField, yMaxField, showAxesBox,
                pointSymbolBox, grayscaleBox, keepDotColorsBox, pairNamesBox, finalGnuplotBox));
        Button saveButton = new Button(loc.getMenu("SaveAs"));
        saveButton.setOnAction(e -> {
            if (preview.getText() == null || preview.getText().isEmpty()) {
                generate(formatBox, fontSizeBox, fillBox, xUnitField, yUnitField, xMinField,
                        xMaxField, yMinField, yMaxField, showAxesBox, pointSymbolBox,
                        grayscaleBox, keepDotColorsBox, pairNamesBox, finalGnuplotBox);
            }
            saveToFile();
        });
        Button copyButton = new Button(loc.getMenu("CopyToClipboard"));
        copyButton.setOnAction(e -> {
            ClipboardContent content = new ClipboardContent();
            content.putString(preview.getText());
            Clipboard.getSystemClipboard().setContent(content);
        });
        Button closeButton = new Button(loc.getMenu("Close"));
        closeButton.setCancelButton(true);
        closeButton.setOnAction(e -> stage.close());

        HBox buttonRow = new HBox(8, generateButton, saveButton, copyButton, closeButton);
        buttonRow.setAlignment(Pos.CENTER_RIGHT);
        VBox root = new VBox(10, grid, checks, preview, errorLabel, buttonRow);
        root.setPadding(new Insets(14));
        root.getStyleClass().add("gfv-dialog-root");
        stage.setScene(GfvInputDialogs.styledScene(root, 760, 620));
        if (gui != null && gui.getGfvDialogManager() != null) {
            gui.getGfvDialogManager().registerDialog(stage);
        }
        stage.show();
    }

    /**
     * 收集界面设置并生成导出代码.
     *
     * @param formatBox 格式下拉框
     * @param fontSizeBox 字号下拉框
     * @param fillBox 填充下拉框
     * @param xUnitField x 单位输入
     * @param yUnitField y 单位输入
     * @param xMinField x 下界输入
     * @param xMaxField x 上界输入
     * @param yMinField y 下界输入
     * @param yMaxField y 上界输入
     * @param showAxesBox 坐标轴复选框
     * @param pointSymbolBox 点符号复选框
     * @param grayscaleBox 灰度复选框
     * @param keepDotColorsBox 点颜色复选框
     * @param pairNamesBox 成对名称复选框
     * @param gnuplotBox Gnuplot 复选框
     */
    private void generate(ComboBox<String> formatBox, ComboBox<String> fontSizeBox,
            ComboBox<String> fillBox, TextField xUnitField, TextField yUnitField,
            TextField xMinField, TextField xMaxField, TextField yMinField, TextField yMaxField,
            CheckBox showAxesBox, CheckBox pointSymbolBox, CheckBox grayscaleBox,
            CheckBox keepDotColorsBox, CheckBox pairNamesBox, CheckBox gnuplotBox) {
        try {
            GfvTexExportSettings settings = buildSettings(formatBox, fontSizeBox, fillBox,
                    xUnitField, yUnitField, xMinField, xMaxField, yMinField, yMaxField,
                    showAxesBox, pointSymbolBox, grayscaleBox, keepDotColorsBox, pairNamesBox,
                    gnuplotBox);
            String code = pgf ? GfvTexExportService.generatePgf(app, settings)
                    : GfvTexExportService.generatePstricks(app, settings);
            preview.setText(code);
            GfvInputDialogs.setErrorLabel(errorLabel, "");
        } catch (RuntimeException ex) {
            GfvInputDialogs.setErrorLabel(errorLabel, ex.getMessage() == null
                    ? ex.toString() : ex.getMessage());
        }
    }

    /**
     * 从界面读取导出设置.
     *
     * @return 导出设置
     */
    private GfvTexExportSettings buildSettings(ComboBox<String> formatBox,
            ComboBox<String> fontSizeBox, ComboBox<String> fillBox, TextField xUnitField,
            TextField yUnitField, TextField xMinField, TextField xMaxField, TextField yMinField,
            TextField yMaxField, CheckBox showAxesBox, CheckBox pointSymbolBox,
            CheckBox grayscaleBox, CheckBox keepDotColorsBox, CheckBox pairNamesBox,
            CheckBox gnuplotBox) {
        double xMin = parseNumber(xMinField.getText(), -5);
        double xMax = parseNumber(xMaxField.getText(), 5);
        double yMin = parseNumber(yMinField.getText(), -5);
        double yMax = parseNumber(yMaxField.getText(), 5);
        if (xMax <= xMin || yMax <= yMin) {
            throw new IllegalArgumentException(I18nUtil.getString("error.exportFailed", "bounds"));
        }
        GfvTexExportSettings settings = new GfvTexExportSettings(pgf, xMin, xMax, yMin, yMax);
        settings.setFormat(Math.max(0, formatBox.getSelectionModel().getSelectedIndex()));
        int fontIndex = fontSizeBox.getSelectionModel().getSelectedIndex();
        settings.setFontSize(fontIndex == 1 ? 11 : fontIndex == 2 ? 12 : 10);
        settings.setFillType(Math.max(0, fillBox.getSelectionModel().getSelectedIndex()));
        settings.setXUnit(parsePositive(xUnitField.getText(), 1.0));
        settings.setYUnit(parsePositive(yUnitField.getText(), 1.0));
        settings.setShowAxes(showAxesBox.isSelected());
        settings.setExportPointSymbol(pointSymbolBox.isSelected());
        settings.setGrayscale(grayscaleBox.isSelected());
        settings.setKeepDotColors(keepDotColorsBox.isSelected());
        settings.setUsePairNames(pairNamesBox.isSelected());
        settings.setGnuplot(gnuplotBox != null && gnuplotBox.isSelected());
        return settings;
    }

    /**
     * 解析数值, 失败时返回默认值.
     *
     * @param text 输入文本
     * @param fallback 默认值
     * @return 数值
     */
    private static double parseNumber(String text, double fallback) {
        try {
            double value = Double.parseDouble(text.trim().replace(',', '.'));
            return Double.isFinite(value) ? value : fallback;
        } catch (RuntimeException e) {
            return fallback;
        }
    }

    /**
     * 解析正数单位, 非正数时返回默认值.
     *
     * @param text 输入文本
     * @param fallback 默认值
     * @return 正数
     */
    private static double parsePositive(String text, double fallback) {
        double value = parseNumber(text, fallback);
        return value > 0 ? value : fallback;
    }

    /**
     * 把当前预览文本保存为 .tex 文件.
     */
    private void saveToFile() {
        String code = preview.getText();
        if (code == null || code.isEmpty()) {
            GfvInputDialogs.setErrorLabel(errorLabel,
                    I18nUtil.getString("error.exportFailed", "empty code"));
            return;
        }
        FileChooser chooser = new FileChooser();
        chooser.setTitle(loc.getMenu("SaveAs"));
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("TeX (*.tex)", "*.tex"));
        chooser.setInitialFileName(pgf ? "geogebra-export-pgf.tex" : "geogebra-export-pstricks.tex");
        Stage owner = gui == null ? null : gui.getStage();
        File file = owner == null ? chooser.showSaveDialog(null) : chooser.showSaveDialog(owner);
        if (file == null) {
            return;
        }
        if (!file.getName().toLowerCase(Locale.ROOT).endsWith(".tex")) {
            file = new File(file.getParentFile(), file.getName() + ".tex");
        }
        try {
            Files.writeString(file.toPath(), GfvTexExportService.prepareTextForFile(code),
                    StandardCharsets.UTF_8);
            if (gui != null && gui.getGfvLayout() != null) {
                gui.getGfvLayout().setStatusMessage(loc.getMenu("Export") + ": "
                        + file.getAbsolutePath());
            }
            GfvInputDialogs.setErrorLabel(errorLabel, "");
        } catch (IOException | RuntimeException ex) {
            GfvInputDialogs.setErrorLabel(errorLabel,
                    I18nUtil.getString("error.exportFailed", file.getAbsolutePath()));
        }
    }

    /**
     * 打开 PSTricks 或 PGF/TikZ 导出对话框.
     *
     * @param app 应用
     * @param gui GUI 管理器
     * @param pgf 是否 PGF 导出
     */
    public static void show(GfvApp app, GfvGuiManager gui, boolean pgf) {
        new GfvTexExportDialog(app, gui, pgf);
    }
}
