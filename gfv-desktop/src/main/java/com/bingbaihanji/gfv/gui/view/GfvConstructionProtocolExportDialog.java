package com.bingbaihanji.gfv.gui.view;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Locale;

import com.bingbaihanji.geo.common.gui.view.consprotocol.ConstructionProtocolView;
import com.bingbaihanji.geo.common.gui.view.consprotocol.ConstructionProtocolView.Columns;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.geo.common.util.debug.Log;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.euclidian.EuclidianViewFx;
import com.bingbaihanji.gfv.export.GfvExportService;
import com.bingbaihanji.gfv.gui.GfvGuiManager;
import com.bingbaihanji.gfv.gui.dialog.GfvInputDialogs;
import com.bingbaihanji.gfv.i18n.I18nUtil;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

/**
 * 构图协议 HTML 导出对话框 (JavaFX 移植 desktop 的 ConstructionProtocolExportDialogD).
 * <p>
 * 支持可选插入绘图区 PNG 图片与彩色构造协议, 可保存为 UTF-8 编码的 .html 文件或复制 HTML 到剪贴板.
 */
public final class GfvConstructionProtocolExportDialog {

    // 所属应用
    private final GfvApp app;
    // 所属 GUI 管理器
    private final GfvGuiManager gui;
    // 本地化对象
    private final Localization loc;
    // 导出列
    private final ArrayList<Columns> columns;
    // 对话框舞台
    private final Stage stage;
    // 错误提示标签
    private final Label errorLabel = GfvInputDialogs.createErrorLabel();
    // 是否插入绘图区图片
    private final CheckBox includePictureBox;
    // 是否使用彩色构造协议
    private final CheckBox useColorsBox;

    /**
     * 构造并显示 HTML 导出对话框.
     *
     * @param app 应用
     * @param columns 导出列
     */
    private GfvConstructionProtocolExportDialog(GfvApp app, ArrayList<Columns> columns) {
        this.app = app;
        this.gui = app.getGfvGuiManager();
        this.loc = app.getLocalization();
        this.columns = columns == null ? new ArrayList<>() : new ArrayList<>(columns);
        String title = loc.getMenu("Export") + ": " + loc.getMenu("ConstructionProtocol")
                + " (HTML)";
        this.stage = GfvInputDialogs.createStage(app, gui, title);

        includePictureBox = new CheckBox(loc.getMenu("InsertPictureOfConstruction"));
        includePictureBox.setSelected(true);
        useColorsBox = new CheckBox(loc.getMenu("ColorfulConstructionProtocol"));
        useColorsBox.setSelected(false);

        Button exportButton = new Button(loc.getMenu("Export"));
        exportButton.setDefaultButton(true);
        exportButton.setOnAction(e -> exportToFile());
        Button copyButton = new Button(loc.getMenu("CopyToClipboard"));
        copyButton.setOnAction(e -> copyToClipboard());
        Button cancelButton = new Button(loc.getMenu("Cancel"));
        cancelButton.setCancelButton(true);
        cancelButton.setOnAction(e -> stage.close());

        HBox buttonRow = new HBox(8, exportButton, copyButton, cancelButton);
        buttonRow.setAlignment(Pos.CENTER_RIGHT);
        VBox root = new VBox(10, includePictureBox, useColorsBox, errorLabel, buttonRow);
        root.setPadding(new Insets(14));
        root.getStyleClass().add("gfv-dialog-root");
        stage.setScene(GfvInputDialogs.styledScene(root, 420, 190));
        if (gui != null && gui.getGfvDialogManager() != null) {
            gui.getGfvDialogManager().registerDialog(stage);
        }
        stage.show();
    }

    /**
     * 打开构图协议 HTML 导出对话框.
     *
     * @param app 应用
     * @param protocol 构图协议视图
     */
    public static void show(GfvApp app, GfvConstructionProtocolView protocol) {
        if (app == null || protocol == null) {
            return;
        }
        if (!Platform.isFxApplicationThread()) {
            Platform.runLater(() -> show(app, protocol));
            return;
        }
        new GfvConstructionProtocolExportDialog(app, protocol.getColumns());
    }

    /**
     * 生成 HTML 文本, 图片生成失败时自动降级为无图导出.
     *
     * @return HTML 文本
     */
    private String generateHtml() {
        ArrayList<Columns> exportColumns = resolveColumns();
        String imageBase64 = includePictureBox.isSelected()
                ? buildImageBase64(resolveEuclidianView())
                : null;
        return ConstructionProtocolView.getHTML(imageBase64, loc, app.getKernel(),
                exportColumns, useColorsBox.isSelected());
    }

    /**
     * 解析用于导出的可见列.
     *
     * @return 导出列
     */
    private ArrayList<Columns> resolveColumns() {
        if (!columns.isEmpty()) {
            return new ArrayList<>(columns);
        }
        if (gui != null && gui.getGfvConstructionProtocolView() != null) {
            return gui.getGfvConstructionProtocolView().getColumns();
        }
        return new ArrayList<>();
    }

    /**
     * 解析 2D 绘图区.
     *
     * @return 2D 绘图区, 不可用时返回 null
     */
    private EuclidianViewFx resolveEuclidianView() {
        if (app.getEuclidianView1() instanceof EuclidianViewFx view) {
            return view;
        }
        return null;
    }

    /**
     * 生成当前绘图区 PNG 的 Base64 字符串, 失败时返回 null 以降级为无图导出.
     *
     * @param view 2D 绘图区
     * @return PNG Base64 字符串或 null
     */
    static String buildImageBase64(EuclidianViewFx view) {
        if (view == null) {
            return null;
        }
        try {
            String base64 = GfvExportService.pngBase64(view, 1.0, false);
            return base64 == null || base64.isEmpty() ? null : base64;
        } catch (IOException | RuntimeException ex) {
            // 图片生成失败时降级为无图导出, 不阻断 HTML 生成
            Log.debug("构造协议导出: 绘图区图片生成失败, 已降级为无图导出: " + ex);
            return null;
        }
    }

    /**
     * 选择 HTML 保存路径, 取消时返回 null.
     *
     * @return 目标文件或 null
     */
    private File chooseHtmlFile() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle(loc.getMenu("Export"));
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("HTML (*.html)", "*.html"));
        chooser.setInitialFileName("construction-protocol.html");
        Stage owner = gui == null ? null : gui.getStage();
        File file = owner == null ? chooser.showSaveDialog(null) : chooser.showSaveDialog(owner);
        if (file == null) {
            return null;
        }
        if (!file.getName().toLowerCase(Locale.ROOT).endsWith(".html")) {
            File parent = file.getParentFile();
            file = parent == null ? new File(file.getPath() + ".html")
                    : new File(parent, file.getName() + ".html");
        }
        return file;
    }

    /**
     * 导出 HTML 到 UTF-8 .html 文件.
     */
    private void exportToFile() {
        GfvInputDialogs.setErrorLabel(errorLabel, "");
        File file = chooseHtmlFile();
        if (file == null) {
            return;
        }
        String html;
        try {
            html = generateHtml();
        } catch (RuntimeException ex) {
            GfvInputDialogs.setErrorLabel(errorLabel,
                    I18nUtil.getString("error.exportFailed", errorMessage(ex)));
            return;
        }
        if (html == null || html.trim().isEmpty()) {
            GfvInputDialogs.setErrorLabel(errorLabel,
                    I18nUtil.getString("error.exportFailed", "empty HTML"));
            return;
        }
        try {
            Files.writeString(file.toPath(), html, StandardCharsets.UTF_8);
            updateStatus(loc.getMenu("Export") + ": " + file.getAbsolutePath());
            stage.close();
        } catch (IOException | RuntimeException ex) {
            GfvInputDialogs.setErrorLabel(errorLabel,
                    I18nUtil.getString("error.exportFailed", file.getAbsolutePath()));
        }
    }

    /**
     * 生成 HTML 并写入 JavaFX 系统剪贴板.
     */
    private void copyToClipboard() {
        GfvInputDialogs.setErrorLabel(errorLabel, "");
        try {
            String html = generateHtml();
            if (html == null || html.trim().isEmpty()) {
                GfvInputDialogs.setErrorLabel(errorLabel,
                        I18nUtil.getString("error.exportFailed", "empty HTML"));
                return;
            }
            ClipboardContent content = new ClipboardContent();
            content.putString(html);
            Clipboard.getSystemClipboard().setContent(content);
            updateStatus(loc.getMenu("CopyToClipboard"));
        } catch (RuntimeException ex) {
            GfvInputDialogs.setErrorLabel(errorLabel,
                    I18nUtil.getString("error.exportFailed", errorMessage(ex)));
        }
    }

    /**
     * 更新状态栏消息.
     *
     * @param message 消息文本
     */
    private void updateStatus(String message) {
        if (gui != null && gui.getGfvLayout() != null) {
            gui.getGfvLayout().setStatusMessage(message);
        }
    }

    /**
     * 提取异常的可读消息.
     *
     * @param ex 异常
     * @return 消息文本
     */
    private static String errorMessage(RuntimeException ex) {
        if (ex == null) {
            return "";
        }
        return ex.getMessage() == null ? ex.toString() : ex.getMessage();
    }
}
