package com.bingbaihanji.gfv;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.io.File;

import javax.imageio.ImageIO;

import com.bingbaihanji.gfv.euclidian.EuclidianViewFx;
import com.bingbaihanji.gfv.gui.GfvGuiManager;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;
import javafx.stage.Stage;

/**
 * GeoFunVis（GFV）桌面版 JavaFX 启动入口。
 * <p>
 * 支持参数：{@code --smokeTest=<input.ggb>} 用于无人工干预的冒烟验证（加载、绘制、面板校验、
 * 输入命令、撤销重做、另存并退出）。
 */
public class GeoFunVisApplication extends Application {

    private static final String SMOKE_ARG = "--smokeTest=";

    private GfvApp app;
    private GfvFrame frame;

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage stage) {
        String smokeInput = null;
        for (String arg : getParameters().getRaw()) {
            if (arg.startsWith(SMOKE_ARG)) {
                smokeInput = arg.substring(SMOKE_ARG.length());
            }
        }

        app = new GfvApp();
        app.setHostServices(getHostServices());
        frame = new GfvFrame(app, stage);
        frame.show();

        if (smokeInput != null) {
            runSmokeTest(new File(smokeInput));
        }
    }

    private void runSmokeTest(File input) {
        Platform.runLater(() -> {
            boolean loaded = app.loadFile(input);
            GfvGuiManager gui = app.getGfvGuiManager();
            gui.updateGUIafterLoadFile(loaded, false);

            int objectCount = app.getKernel().getConstruction().getGeoSetLabelOrder() == null
                    ? 0
                    : app.getKernel().getConstruction().getGeoSetLabelOrder().size();

            boolean painted = false;
            boolean panelsOk = false;
            boolean commandOk = false;
            boolean undoOk = false;
            boolean redoOk = false;
            boolean modeOk = false;
            boolean popupOk = false;
            int menuCount = 0;
            int toolCount = 0;
            int algebraRows = 0;
            try {
                frame.getRoot().applyCss();
                frame.getRoot().layout();
                EuclidianViewFx view = (EuclidianViewFx) app.getEuclidianView1();
                view.paintNow();
                painted = true;

                File png = new File(input.getAbsolutePath() + ".smoke.png");
                saveSnapshot(view.getCanvas(), png);
                System.out.println("GFV_SMOKE_PNG " + png.getAbsolutePath());

                File windowPng = new File(input.getAbsolutePath() + ".window.png");
                if (frame.getScene() != null) {
                    saveSceneSnapshot(frame.getScene(), windowPng);
                    System.out.println("GFV_SMOKE_WINDOW_PNG " + windowPng.getAbsolutePath());
                }

                menuCount = gui.getGfvMenuBar().getMenus().size();
                toolCount = (int) gui.getGfvToolbar().getChildren().stream()
                        .filter(n -> n instanceof javafx.scene.control.ToggleButton).count();
                algebraRows = gui.getAlgebraView().getRowCount();
                panelsOk = menuCount == 7 && toolCount > 0 && algebraRows > 0;

                // 工具栏模式切换
                app.setMode(com.bingbaihanji.geo.common.euclidian.EuclidianConstants.MODE_POINT,
                        com.bingbaihanji.geo.common.kernel.ModeSetter.TOOLBAR);
                modeOk = app.getMode() == com.bingbaihanji.geo.common.euclidian.EuclidianConstants.MODE_POINT
                        && gui.getGfvToolbar().getSelectedMode()
                                == com.bingbaihanji.geo.common.euclidian.EuclidianConstants.MODE_POINT;
                app.setMoveMode();

                // 右键菜单构建与关闭
                com.bingbaihanji.geo.common.kernel.geos.GeoElement geoA =
                        app.getKernel().lookupLabel("A");
                if (geoA != null) {
                    ArrayList<com.bingbaihanji.geo.common.kernel.geos.GeoElement> sel =
                            new ArrayList<>();
                    sel.add(geoA);
                    app.getSelectionManager().clearSelectedGeos(false);
                    app.getSelectionManager().addSelectedGeo(geoA);
                    gui.showPopupMenu(sel, view, new com.bingbaihanji.geo.common.awt.GPoint(60, 60));
                    gui.closePopups();
                    gui.showDrawingPadPopup(view, new com.bingbaihanji.geo.common.awt.GPoint(60, 60));
                    gui.closePopups();
                    app.getSelectionManager().clearSelectedGeos(false);
                    popupOk = gui.noMenusOpen();
                }

                // 输入栏命令 + 撤销/重做
                if (loaded) {
                    int before = objectCount;
                    gui.getAlgebraInput().getField().setText("Z=(5,6)");
                    gui.getAlgebraInput().submit();
                    frame.getRoot().applyCss();
                    frame.getRoot().layout();
                    view.paintNow();
                    boolean created = app.getKernel().lookupLabel("Z") != null;
                    int afterCreate = app.getKernel().getConstruction().getGeoSetLabelOrder().size();
                    commandOk = created && afterCreate == before + 1;

                    gui.undo();
                    frame.getRoot().applyCss();
                    frame.getRoot().layout();
                    view.paintNow();
                    int afterUndo = app.getKernel().getConstruction().getGeoSetLabelOrder().size();
                    undoOk = app.getKernel().lookupLabel("Z") == null && afterUndo == before;

                    gui.redo();
                    frame.getRoot().applyCss();
                    frame.getRoot().layout();
                    view.paintNow();
                    int afterRedo = app.getKernel().getConstruction().getGeoSetLabelOrder().size();
                    redoOk = app.getKernel().lookupLabel("Z") != null && afterRedo == before + 1;

                    // 撤销恢复原始构造后再保存往返文件
                    gui.undo();
                }
            } catch (Throwable t) {
                t.printStackTrace();
            }

            File out = new File(input.getAbsolutePath() + ".roundtrip.ggb");
            boolean saved = app.saveFile(out);
            boolean sliderOk = false;
            boolean helpOk = false;
            try {
                // 数值对象（代数区滑块/数值行）与输入帮助面板
                gui.getAlgebraInput().getField().setText("s=2");
                gui.getAlgebraInput().submit();
                frame.getRoot().applyCss();
                frame.getRoot().layout();
                app.getEuclidianView1().repaint();
                sliderOk = loaded && app.getKernel().lookupLabel("s") != null;
                gui.setInputHelpVisible(true);
                frame.getRoot().applyCss();
                frame.getRoot().layout();
                helpOk = gui.isInputHelpVisible()
                        && gui.getInputHelpPanel().getCategoryCount() > 0;
                gui.setInputHelpVisible(false);
            } catch (Throwable t) {
                t.printStackTrace();
            }
            System.out.println("GFV_SMOKE loaded=" + loaded + " objects=" + objectCount
                    + " painted=" + painted + " saved=" + saved + " menus=" + menuCount
                    + " tools=" + toolCount + " algebraRows=" + algebraRows
                    + " command=" + commandOk + " undo=" + undoOk + " redo=" + redoOk
                    + " mode=" + modeOk + " popup=" + popupOk
                    + " slider=" + sliderOk + " help=" + helpOk
                    + " out=" + out.getAbsolutePath());
            boolean ok = loaded && painted && saved && panelsOk && commandOk && undoOk && redoOk
                    && modeOk && popupOk && sliderOk && helpOk;
            System.out.println(ok ? "GFV_SMOKE_OK" : "GFV_SMOKE_FAIL");
            Platform.exit();
        });
    }

    private static void saveSnapshot(Canvas canvas, File out) throws Exception {
        int w = (int) Math.round(canvas.getWidth());
        int h = (int) Math.round(canvas.getHeight());
        if (w <= 0 || h <= 0) {
            return;
        }
        WritableImage fxImage = new WritableImage(w, h);
        canvas.snapshot(null, fxImage);
        writePng(fxImage, out);
    }

    private static void saveSceneSnapshot(Scene scene, File out) throws Exception {
        int w = (int) Math.round(scene.getWidth());
        int h = (int) Math.round(scene.getHeight());
        if (w <= 0 || h <= 0) {
            return;
        }
        WritableImage fxImage = scene.snapshot(null);
        writePng(fxImage, out);
    }

    private static void writePng(WritableImage fxImage, File out) throws Exception {
        int w = (int) Math.round(fxImage.getWidth());
        int h = (int) Math.round(fxImage.getHeight());
        BufferedImage awtImage = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        PixelReader reader = fxImage.getPixelReader();
        int[] pixels = new int[w * h];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                pixels[y * w + x] = reader.getArgb(x, y);
            }
        }
        awtImage.setRGB(0, 0, w, h, pixels, 0, w);
        ImageIO.write(awtImage, "png", out);
    }
}
