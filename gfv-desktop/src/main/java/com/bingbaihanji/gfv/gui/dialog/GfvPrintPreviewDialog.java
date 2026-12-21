package com.bingbaihanji.gfv.gui.dialog;

import com.bingbaihanji.geo.common.util.debug.Log;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.GfvInfo;
import com.bingbaihanji.gfv.euclidian.EuclidianViewFx;
import com.bingbaihanji.gfv.export.GfvExportService;
import com.bingbaihanji.gfv.gui.GfvGuiManager;
import com.bingbaihanji.gfv.i18n.I18nUtil;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.print.PageLayout;
import javafx.print.PrinterJob;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

/**
 * 打印预览对话框 (JavaFX 实现): 预览当前 2D 绘图区并通过 javafx.print.PrinterJob 打印, 替代 AWT Printable (FB-05).
 */
public final class GfvPrintPreviewDialog {

    // 工具类禁止实例化
    private GfvPrintPreviewDialog() {
    }

    /**
     * 显示打印预览对话框.
     *
     * @param app 应用
     * @param gui GUI 管理器
     * @return 对话框窗口, 绘图区为空时返回 null
     */
    public static Stage show(GfvApp app, GfvGuiManager gui) {
        if (!(app.getEuclidianView1() instanceof EuclidianViewFx view)) {
            return null;
        }
        WritableImage preview = GfvExportService.snapshot(view, 1.0);
        if (preview == null) {
            gui.showError(I18nUtil.getString("error.printFailed"));
            return null;
        }
        Stage stage = new Stage();
        GfvInfo.applyIcon(stage);
        stage.setTitle(app.getLocalization().getMenu("PrintPreview"));
        Stage owner = gui.getStage();
        if (owner != null) {
            stage.initOwner(owner);
        }
        stage.initModality(Modality.APPLICATION_MODAL);
        stage.setResizable(false);

        ImageView previewView = new ImageView(preview);
        previewView.setPreserveRatio(true);
        previewView.setSmooth(true);
        double maxW = 560;
        double maxH = 420;
        double ratio = Math.min(maxW / preview.getWidth(), maxH / preview.getHeight());
        double fitW = Math.max(1, preview.getWidth() * Math.min(1.0, ratio));
        double fitH = Math.max(1, fitW * preview.getHeight() / preview.getWidth());
        previewView.setFitWidth(fitW);
        previewView.setFitHeight(fitH);

        Label error = GfvInputDialogs.createErrorLabel();
        Button cancel = new Button(app.getLocalization().getMenu("Cancel"));
        cancel.setCancelButton(true);
        Button print = new Button(I18nUtil.getString("print.button"));
        print.setDefaultButton(true);
        cancel.setOnAction(e -> stage.close());
        print.setOnAction(e -> doPrint(gui, stage, preview, error));
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox buttons = new HBox(8, spacer, cancel, print);
        buttons.setAlignment(Pos.CENTER_RIGHT);

        VBox root = new VBox(10, previewView, error, buttons);
        root.setAlignment(Pos.TOP_CENTER);
        root.setPadding(new Insets(14));
        root.getStyleClass().add("gfv-dialog-root");
        double sceneW = Math.max(360, fitW + 40);
        double sceneH = Math.max(220, fitH + 110);
        stage.setScene(GfvInputDialogs.styledScene(root, sceneW, sceneH));
        if (gui.getGfvDialogManager() != null) {
            gui.getGfvDialogManager().registerDialog(stage);
        }
        stage.show();
        return stage;
    }

    // 调出系统打印对话框并打印当前预览图像
    private static void doPrint(GfvGuiManager gui, Stage dialog, WritableImage image,
            Label error) {
        GfvInputDialogs.setErrorLabel(error, null);
        PrinterJob job = PrinterJob.createPrinterJob();
        if (job == null) {
            GfvInputDialogs.setErrorLabel(error, I18nUtil.getString("error.printFailed"));
            return;
        }
        if (!job.showPrintDialog(dialog)) {
            job.cancelJob();
            return;
        }
        try {
            PageLayout layout = job.getJobSettings().getPageLayout();
            double printableWidth = layout.getPrintableWidth();
            double printableHeight = layout.getPrintableHeight();
            double scale = Math.min(printableWidth / image.getWidth(),
                    printableHeight / image.getHeight());
            ImageView printNode = new ImageView(image);
            printNode.setPreserveRatio(true);
            printNode.setFitWidth(Math.max(1, image.getWidth() * scale));
            printNode.setFitHeight(Math.max(1, image.getHeight() * scale));
            boolean ok = job.printPage(printNode);
            if (ok) {
                job.endJob();
                if (gui != null && gui.getGfvLayout() != null) {
                    gui.getGfvLayout().setStatusMessage(I18nUtil.getString("print.done"));
                }
                dialog.close();
            } else {
                job.cancelJob();
                GfvInputDialogs.setErrorLabel(error, I18nUtil.getString("error.printFailed"));
            }
        } catch (RuntimeException e) {
            Log.debug(e);
            job.cancelJob();
            GfvInputDialogs.setErrorLabel(error, I18nUtil.getString("error.printFailed"));
        }
    }
}
