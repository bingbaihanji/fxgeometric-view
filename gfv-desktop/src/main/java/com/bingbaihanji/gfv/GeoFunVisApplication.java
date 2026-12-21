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

        if (smokeInput != null) {
            File smokeFile = new File(smokeInput);
            if (System.getProperty(GfvPreferences.DIR_PROPERTY) == null) {
                File prefsDir = new File(smokeFile.getParentFile(), "prefs");
                System.setProperty(GfvPreferences.DIR_PROPERTY, prefsDir.getAbsolutePath());
            }
            GfvPreferences.clearFiles();
        }

        app = new GfvApp();
        app.setHostServices(getHostServices());
        GfvPreferences.load(app);
        frame = new GfvFrame(app, stage);
        frame.show();

        if (smokeInput != null) {
            runSmokeTest(new File(smokeInput));
        }
    }

    @Override
    public void stop() {
        if (app != null) {
            GfvPreferences.save(app);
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
            boolean propsOk = false;
            boolean settingsOk = false;
            boolean inputDialogOk = false;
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

                // 对象属性对话框
                if (geoA != null) {
                    gui.showPropertiesForGeos(java.util.List.of(geoA),
                            com.bingbaihanji.geo.common.main.OptionType.OBJECTS);
                    com.bingbaihanji.gfv.gui.property.GfvPropertiesDialog propsDialog =
                            gui.getLastPropertyDialog();
                    if (propsDialog != null) {
                        propsDialog.getStage().getScene().getRoot().applyCss();
                        propsDialog.getStage().getScene().getRoot().layout();
                        int tabs = propsDialog.getSelector().getTabTitles().size();
                        File propsPng = new File(input.getAbsolutePath() + ".properties.png");
                        saveSceneSnapshot(propsDialog.getStage().getScene(), propsPng);
                        System.out.println("GFV_SMOKE_PROPERTIES_PNG " + propsPng.getAbsolutePath());
                        if (propsDialog.getSelector().getTabTitles().size() > 1) {
                            propsDialog.getSelector().setSelectedTabIndex(1);
                            propsDialog.getStage().getScene().getRoot().applyCss();
                            propsDialog.getStage().getScene().getRoot().layout();
                            File stylePng = new File(input.getAbsolutePath() + ".properties-style.png");
                            saveSceneSnapshot(propsDialog.getStage().getScene(), stylePng);
                            System.out.println("GFV_SMOKE_PROPERTIES_STYLE_PNG " + stylePng.getAbsolutePath());
                        }
                        boolean sameManager = app.getDialogManager() == gui.getGfvDialogManager();
                        propsDialog.close();
                        propsOk = tabs > 0 && sameManager && gui.getOpenPropertyDialogCount() == 0;
                    }
                }

                // 应用设置对话框（Options > Advanced）
                gui.showSettingsDialog(com.bingbaihanji.geo.common.main.OptionType.GLOBAL);
                com.bingbaihanji.gfv.gui.property.GfvPropertiesDialog settingsDialog =
                        gui.getLastPropertyDialog();
                if (settingsDialog != null) {
                    settingsDialog.getStage().getScene().getRoot().applyCss();
                    settingsDialog.getStage().getScene().getRoot().layout();
                    int tabs = settingsDialog.getSelector().getTabTitles().size();
                    File settingsPng = new File(input.getAbsolutePath() + ".settings.png");
                    saveSceneSnapshot(settingsDialog.getStage().getScene(), settingsPng);
                    System.out.println("GFV_SMOKE_SETTINGS_PNG " + settingsPng.getAbsolutePath());
                    settingsDialog.close();
                    settingsOk = tabs >= 2 && gui.getOpenPropertyDialogCount() == 0;
                }

                // 工具数字输入对话框打开与关闭
                gui.getGfvDialogManager().showNumberInputDialog("Test", "Number:", "1", value -> {
                    // 测试仅验证对话框创建与关闭
                });
                inputDialogOk = gui.getGfvDialogManager().getOpenDialogCount() > 0;
                gui.getGfvDialogManager().closeAll();
                inputDialogOk = inputDialogOk
                        && gui.getGfvDialogManager().getOpenDialogCount() == 0;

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
            boolean languageOk = false;
            boolean prefsOk = false;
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

                // 多语言切换与偏好设置往返
                app.setLanguage("zh-CN");
                boolean langToZh = loaded && "文件".equals(app.getLocalization().getMenu("File"))
                        && gui.getGfvMenuBar().getMenus().size() == 7;
                boolean prefsSaved = GfvPreferences.save(app);
                boolean prefsFilesExist = java.nio.file.Files.exists(GfvPreferences.getPreferencesXmlFile())
                        && java.nio.file.Files.exists(GfvPreferences.getPropertiesFile());
                app.setLanguage("en");
                boolean backEn = "File".equals(app.getLocalization().getMenu("File"));
                languageOk = langToZh && backEn;
                boolean prefsLoaded = GfvPreferences.load(app);
                boolean langRestored = app.getLocalization().getLanguageTag().startsWith("zh");
                prefsOk = prefsSaved && prefsFilesExist && prefsLoaded && langRestored;
                app.setLanguage("en");
            } catch (Throwable t) {
                t.printStackTrace();
            }
            System.out.println("GFV_SMOKE loaded=" + loaded + " objects=" + objectCount
                    + " painted=" + painted + " saved=" + saved + " menus=" + menuCount
                    + " tools=" + toolCount + " algebraRows=" + algebraRows
                    + " command=" + commandOk + " undo=" + undoOk + " redo=" + redoOk
                    + " mode=" + modeOk + " popup=" + popupOk
                    + " props=" + propsOk + " settings=" + settingsOk
                    + " inputDialog=" + inputDialogOk + " language=" + languageOk
                    + " prefs=" + prefsOk
                    + " slider=" + sliderOk + " help=" + helpOk
                    + " out=" + out.getAbsolutePath());
            boolean ok = loaded && painted && saved && panelsOk && commandOk && undoOk && redoOk
                    && modeOk && popupOk && propsOk && settingsOk && inputDialogOk
                    && languageOk && prefsOk && sliderOk && helpOk;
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
