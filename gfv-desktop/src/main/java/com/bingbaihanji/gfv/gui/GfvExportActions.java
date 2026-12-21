package com.bingbaihanji.gfv.gui;

import java.io.File;
import java.io.IOException;
import java.util.Locale;

import com.bingbaihanji.geo.common.main.App;
import com.bingbaihanji.geo.common.util.debug.Log;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.euclidian.EuclidianViewFx;
import com.bingbaihanji.gfv.euclidian3d.Gfv3DSceneSnapshot;
import com.bingbaihanji.gfv.euclidian3d.GfvEuclidian3DView;
import com.bingbaihanji.gfv.export.GfvColladaExporter;
import com.bingbaihanji.gfv.export.GfvExportService;
import com.bingbaihanji.gfv.export.GfvStlExporter;
import com.bingbaihanji.gfv.gui.dialog.GfvExportDialog;
import com.bingbaihanji.gfv.gui.dialog.GfvTexExportDialog;
import com.bingbaihanji.gfv.gui.dialog.GfvWorksheetExportDialog;
import com.bingbaihanji.gfv.i18n.I18nUtil;

import javafx.application.Platform;
import javafx.scene.image.WritableImage;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

/**
 * GFV 导出动作协作类.
 * <p>
 * 负责图形导出, 3D 场景 STL/COLLADA 导出, PSTricks/PGF 与网页导出对话框,
 * 以及把 2D 绘图区快照复制到系统剪贴板.
 */
public class GfvExportActions {

    private final GfvApp app;
    private final GfvGuiManager gui;
    private final GfvFileWorkflow fileWorkflow;

    /**
     * 构造导出动作协作类.
     *
     * @param app 应用
     * @param gui GUI 管理器
     * @param fileWorkflow 文件流程协作类, 用于共享最近目录
     */
    public GfvExportActions(GfvApp app, GfvGuiManager gui, GfvFileWorkflow fileWorkflow) {
        this.app = app;
        this.gui = gui;
        this.fileWorkflow = fileWorkflow;
    }

    /**
     * 打开图形导出对话框.
     */
    public void showGraphicExport() {
        if (!Platform.isFxApplicationThread()) {
            Platform.runLater(() -> GfvExportDialog.show(app, gui));
            return;
        }
        GfvExportDialog.show(app, gui);
    }

    /**
     * 导出当前 3D 绘图区场景为 ASCII STL 文件.
     */
    public void show3DStlExport() {
        export3DScene("Download.3DPrint", "STL (*.stl)", ".stl", "geogebra-export.stl",
                (snapshot, file) -> GfvStlExporter.export(snapshot, file, 1.0));
    }

    /**
     * 导出当前 3D 场景为 COLLADA (.dae) 文件.
     */
    public void show3DColladaExport() {
        export3DScene("Download.ColladaDae", "COLLADA (*.dae)", ".dae", "geogebra-export.dae",
                (snapshot, file) -> GfvColladaExporter.export(snapshot, file, 1.0));
    }

    /**
     * 在 JavaFX 线程弹出保存对话框并导出 3D 场景快照.
     *
     * @param titleKey 对话框标题的本地化键
     * @param filterDescription 扩展名过滤描述
     * @param extension 目标文件扩展名, 以点开头
     * @param defaultFileName 默认文件名
     * @param exporter 场景导出回调
     */
    private void export3DScene(String titleKey, String filterDescription, String extension,
            String defaultFileName, SceneExporter exporter) {
        if (!Platform.isFxApplicationThread()) {
            Platform.runLater(() -> export3DScene(titleKey, filterDescription, extension,
                    defaultFileName, exporter));
            return;
        }
        GfvEuclidian3DView view3D = gui.getGfvEuclidian3DView();
        if (view3D == null) {
            gui.showError(I18nUtil.getString("error.exportFailed", "3D view"));
            return;
        }
        view3D.rebuildNow();
        Gfv3DSceneSnapshot snapshot = view3D.getCurrentSnapshot();
        FileChooser chooser = new FileChooser();
        chooser.setTitle(app.getLocalization().getMenu(titleKey));
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter(filterDescription, "*" + extension));
        chooser.setInitialFileName(defaultFileName);
        File lastDirectory = fileWorkflow.getLastDirectory();
        if (lastDirectory != null && lastDirectory.isDirectory()) {
            chooser.setInitialDirectory(lastDirectory);
        }
        Stage stage = gui.getStage();
        File file = stage == null ? chooser.showSaveDialog(null) : chooser.showSaveDialog(stage);
        if (file == null) {
            return;
        }
        if (!file.getName().toLowerCase(Locale.ROOT).endsWith(extension)) {
            file = new File(file.getParentFile(), file.getName() + extension);
        }
        try {
            boolean ok = exporter.export(snapshot, file);
            if (ok) {
                fileWorkflow.setLastDirectory(file.getParentFile());
                gui.setStatusMessage(app.getLocalization().getMenu("Export") + ": "
                        + file.getAbsolutePath());
            } else {
                gui.showError(I18nUtil.getString("error.exportFailed", file.getAbsolutePath()));
            }
        } catch (IOException | RuntimeException e) {
            Log.debug(e);
            gui.showError(I18nUtil.getString("error.exportFailed", file.getAbsolutePath()));
        }
    }

    /**
     * 3D 场景导出函数接口, 将场景快照写入目标文件.
     */
    @FunctionalInterface
    private interface SceneExporter {

        /**
         * 执行导出.
         *
         * @param snapshot 3D 场景快照
         * @param file 目标文件
         * @return 导出成功返回 true
         * @throws IOException 写入文件失败
         */
        boolean export(Gfv3DSceneSnapshot snapshot, File file) throws IOException;
    }

    /**
     * 把当前 2D 绘图区快照复制到系统剪贴板.
     */
    public void copyGraphicsViewToClipboard() {
        Runnable task = () -> {
            if (!(app.getEuclidianView1() instanceof EuclidianViewFx view)) {
                return;
            }
            double scale = App.getMaxScaleForClipBoard(view);
            WritableImage image = GfvExportService.snapshot(view, scale);
            if (image == null) {
                return;
            }
            ClipboardContent content = new ClipboardContent();
            content.putImage(image);
            Clipboard.getSystemClipboard().setContent(content);
            gui.setStatusMessage(app.getLocalization().getMenu("DrawingPadToClipboard"));
        };
        if (Platform.isFxApplicationThread()) {
            task.run();
        } else {
            Platform.runLater(task);
        }
    }

    /**
     * 打开 PSTricks 代码导出对话框.
     */
    public void showPSTricksExport() {
        if (!Platform.isFxApplicationThread()) {
            Platform.runLater(this::showPSTricksExport);
            return;
        }
        GfvTexExportDialog.show(app, gui, false);
    }

    /**
     * 打开 PGF/TikZ 代码导出对话框.
     */
    public void showPGFExport() {
        if (!Platform.isFxApplicationThread()) {
            Platform.runLater(this::showPGFExport);
            return;
        }
        GfvTexExportDialog.show(app, gui, true);
    }

    /**
     * 打开网页导出对话框.
     */
    public void showWebpageExport() {
        GfvWorksheetExportDialog.show(app, gui);
    }
}
