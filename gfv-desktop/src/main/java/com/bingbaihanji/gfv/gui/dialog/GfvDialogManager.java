package com.bingbaihanji.gfv.gui.dialog;

import java.util.ArrayList;
import java.util.List;

import com.bingbaihanji.geo.common.awt.GPoint;
import com.bingbaihanji.geo.common.euclidian.EuclidianController;
import com.bingbaihanji.geo.common.euclidian.EuclidianView;
import com.bingbaihanji.geo.common.gui.InputHandler;
import com.bingbaihanji.geo.common.gui.dialog.TextInputDialog;
import com.bingbaihanji.geo.common.gui.dialog.handler.NumberChangeSignInputHandler;
import com.bingbaihanji.geo.common.gui.dialog.handler.NumberInputHandler;
import com.bingbaihanji.geo.common.gui.dialog.handler.RedefineInputHandler;
import com.bingbaihanji.geo.common.gui.dialog.handler.SegmentHandler;
import com.bingbaihanji.geo.common.jre.headless.DialogManagerNoGui;
import com.bingbaihanji.geo.common.kernel.geos.GeoBoolean;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.GeoFunction;
import com.bingbaihanji.geo.common.kernel.geos.GeoNumberValue;
import com.bingbaihanji.geo.common.kernel.geos.GeoPolygon;
import com.bingbaihanji.geo.common.kernel.geos.GeoText;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoCoordSys2D;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoPointND;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoSegmentND;
import com.bingbaihanji.geo.common.main.DialogManager;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.geo.common.main.MyError;
import com.bingbaihanji.geo.common.main.OptionType;
import com.bingbaihanji.geo.common.util.AsyncOperation;
import com.bingbaihanji.geo.common.util.debug.Log;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.gui.GfvGuiManager;
import com.bingbaihanji.gfv.gui.GfvIcon;

import javafx.application.Platform;
import javafx.stage.Stage;

/**
 * GFV 对话框管理器（对照 GeoGebra desktop 的 DialogManagerD）：
 * 提供 JavaFX 版对象属性/应用设置对话框、工具输入/创建对话框、重命名/重定义与文本编辑对话框。
 */
public class GfvDialogManager extends DialogManagerNoGui {

    private final GfvApp app;
    private final GfvGuiManager gui;
    private final Localization loc;
    private final List<Stage> openDialogs = new ArrayList<>();

    public GfvDialogManager(GfvApp app, GfvGuiManager gui) {
        super(app, new String[0]);
        this.app = app;
        this.gui = gui;
        this.loc = app == null ? null : app.getLocalization();
    }

    /**
     * 登记由本管理器打开的非模态工具对话框，便于 closeAll 统一关闭。
     */
    public void registerDialog(Stage stage) {
        if (stage == null) {
            return;
        }
        openDialogs.removeIf(s -> !s.isShowing());
        openDialogs.add(stage);
    }

    public int getOpenDialogCount() {
        openDialogs.removeIf(s -> !s.isShowing());
        return openDialogs.size();
    }

    @Override
    public void closeAll() {
        if (gui != null) {
            gui.closePopups();
            gui.closeAllPropertyDialogs();
        }
        List<Stage> copy = new ArrayList<>(openDialogs);
        openDialogs.clear();
        for (Stage stage : copy) {
            if (stage != null && stage.isShowing()) {
                stage.close();
            }
        }
    }

    // ------------------------------------------------------------------
    // 属性 / 设置
    // ------------------------------------------------------------------

    @Override
    public void showPropertiesDialog(ArrayList<GeoElement> geos) {
        if (geos == null || geos.isEmpty()) {
            if (gui != null) {
                gui.showPropertiesForSelection();
            }
        } else if (gui != null) {
            gui.showPropertiesForGeos(geos, OptionType.OBJECTS);
        }
    }

    @Override
    public void showPropertiesDialog(OptionType type, ArrayList<GeoElement> geos) {
        if (gui == null) {
            return;
        }
        if (type == null || type == OptionType.OBJECTS) {
            if (geos == null || geos.isEmpty()) {
                gui.showPropertiesForSelection();
            } else {
                gui.showPropertiesForGeos(geos, OptionType.OBJECTS);
            }
        } else {
            gui.showSettingsDialog(type);
        }
    }

    // ------------------------------------------------------------------
    // 重命名 / 重定义 / 文本
    // ------------------------------------------------------------------

    @Override
    public void showRenameDialog(GeoElement geo, boolean storeUndo, String label, boolean selectText) {
        if (geo == null) {
            return;
        }
        Runnable task = () -> {
            javafx.scene.control.TextInputDialog dialog = new javafx.scene.control.TextInputDialog(
                    label == null ? geo.getLabelSimple() : label);
            dialog.setTitle(loc.getMenu("Rename"));
            String header = geo.getLongDescriptionHTML(false, false);
            dialog.setHeaderText(header == null ? loc.getMenu("Rename") : GfvIcon.toPlainText(header));
            dialog.setContentText(loc.getMenu("Name"));
            if (gui != null && gui.getStage() != null) {
                dialog.initOwner(gui.getStage());
            }
            dialog.showAndWait().ifPresent(newLabel -> {
                if (newLabel == null || newLabel.trim().isEmpty()
                        || newLabel.trim().equals(geo.getLabelSimple())) {
                    return;
                }
                try {
                    if (geo.rename(newLabel.trim())) {
                        if (storeUndo) {
                            app.storeUndoInfo();
                        }
                        app.getKernel().notifyRepaint();
                        if (gui != null) {
                            gui.updateMenubar();
                            gui.updateStyleBar();
                            if (gui.getAlgebraView() != null) {
                                gui.getAlgebraView().refreshRows();
                            }
                        }
                    }
                } catch (MyError err) {
                    showError(err.getLocalizedMessage());
                }
            });
        };
        if (Platform.isFxApplicationThread()) {
            task.run();
        } else {
            Platform.runLater(task);
        }
    }

    @Override
    protected void createRedefineDialog(GeoElement geo, String str, InputHandler handler) {
        String message = geo == null ? loc.getMenu("Redefine")
                : GfvIcon.toPlainText(geo.getNameDescriptionTextOrHTML());
        GfvInputDialogs.showWithHandler(app, gui, this, loc.getMenu("Redefine"), message, str, handler);
    }

    @Override
    public TextInputDialog createTextDialog(GeoText text, GeoPointND startPoint, boolean rw) {
        GfvTextInputDialog dialog = new GfvTextInputDialog(app, gui, this);
        dialog.reInitEditor(text, startPoint, rw);
        return dialog;
    }

    // ------------------------------------------------------------------
    // 通用数字 / 角度输入
    // ------------------------------------------------------------------

    @Override
    public void showNumberInputDialog(String title, String message, String initText,
            AsyncOperation<GeoNumberValue> callback) {
        GfvInputDialogs.showNumberInputDialog(app, gui, this, title, message, initText, callback);
    }

    @Override
    public void showNumberInputDialog(String title, String message, String initText,
            boolean changingSign, String checkBoxText, AsyncOperation<GeoNumberValue> callback) {
        NumberChangeSignInputHandler handler = new NumberChangeSignInputHandler(
                app.getKernel().getAlgebraProcessor(), callback, app);
        GfvInputDialogs.showInputDialog(app, gui, this, title, message, initText, true,
                checkBoxText, (input, sign, eh, cb) -> handler.processInput(input, sign, eh, cb));
    }

    @Override
    public void showAngleInputDialog(String title, String message, String initText,
            AsyncOperation<GeoNumberValue> callback) {
        NumberInputHandler handler = new NumberInputHandler(
                app.getKernel().getAlgebraProcessor(), callback, app);
        GfvInputDialogs.showInputDialog(app, gui, this, title, message, initText, false, null,
                (input, sign, eh, cb) -> handler.processInput(input, eh, cb));
    }

    // ------------------------------------------------------------------
    // 几何工具输入对话框
    // ------------------------------------------------------------------

    @Override
    public void showNumberInputDialogSegmentFixed(String title, GeoPointND startPoint) {
        GfvInputDialogs.showInputDialog(app, gui, this, title, loc.getMenu("Length"), "", false, null,
                (input, sign, eh, cb) -> new SegmentHandler(startPoint, app.getKernel())
                        .doSegmentFixedAsync(input, new NumberInputHandler(
                                app.getKernel().getAlgebraProcessor()), eh, cb));
    }

    @Override
    public void showNumberInputDialogAngleFixed(String menu, GeoSegmentND[] selectedSegments,
            GeoPointND[] selectedPoints, GeoElement[] selGeos, EuclidianController ec) {
        GfvInputDialogs.showInputDialog(app, gui, this, menu, loc.getMenu("Angle"), "", false, null,
                (input, sign, eh, cb) -> DialogManager.createAngleFixed(app.getKernel(), input, true,
                        eh, selectedSegments, selectedPoints, cb, ec));
    }

    @Override
    public boolean showSliderCreationDialog(int x, int y) {
        return GfvSliderDialog.show(app, gui, this, x, y);
    }

    @Override
    public void showNumberInputDialogRotate(String title, GeoPolygon[] selectedPolygons,
            GeoPointND[] selectedPoints, GeoElement[] selGeos, EuclidianController ec) {
        GfvInputDialogs.showInputDialog(app, gui, this, title, loc.getMenu("Angle"), "45°",
                false, null, (input, sign, eh, cb) -> DialogManager.rotateObject(app, input, true,
                        selectedPolygons, new DialogManager.CreateGeoForRotatePoint(selectedPoints[0]),
                        selGeos, ec, eh, result -> cb.callback(result != null)));
    }

    @Override
    public void showNumberInputDialogDilate(String title, GeoPolygon[] selectedPolygons,
            GeoPointND[] selectedPoints, GeoElement[] selGeos, EuclidianController ec) {
        GfvInputDialogs.showInputDialog(app, gui, this, title, loc.getMenu("Dilate.Factor"), "",
                false, null, (input, sign, eh, cb) -> {
                    NumberInputHandler handler = new NumberInputHandler(
                            app.getKernel().getAlgebraProcessor());
                    handler.processInput(input, eh, ok -> {
                        if (Boolean.TRUE.equals(ok)) {
                            DialogManager.doDilate(app.getKernel(), handler.getNum(),
                                    selectedPoints, selGeos, ec);
                        }
                        cb.callback(ok);
                    });
                });
    }

    @Override
    public void showNumberInputDialogRegularPolygon(String menu, EuclidianController ec,
            GeoPointND geoPoint1, GeoPointND geoPoint2, GeoCoordSys2D direction) {
        GfvInputDialogs.showInputDialog(app, gui, this, menu, loc.getMenu("Points"), "4", false, null,
                (input, sign, eh, cb) -> DialogManager.makeRegularPolygon(app, ec, input,
                        geoPoint1, geoPoint2, direction, eh, cb));
    }

    @Override
    public void showBooleanCheckboxCreationDialog(GPoint corner, GeoBoolean bool) {
        GfvCheckboxCreationDialog.show(app, gui, this, corner, bool);
    }

    @Override
    public void showNumberInputDialogCirclePointRadius(String title, GeoPointND geoPointND,
            EuclidianView view) {
        GfvInputDialogs.showInputDialog(app, gui, this, title, loc.getMenu("Radius"), "", false, null,
                (input, sign, eh, cb) -> {
                    NumberInputHandler handler = new NumberInputHandler(
                            app.getKernel().getAlgebraProcessor());
                    handler.processInput(input, eh, ok -> {
                        if (Boolean.TRUE.equals(ok)) {
                            app.getKernel().getAlgoDispatcher().circle(null, geoPointND, handler.getNum());
                            app.storeUndoInfo();
                            app.getKernel().notifyRepaint();
                        }
                        cb.callback(ok);
                    });
                });
    }

    @Override
    public boolean showButtonCreationDialog(int x, int y, boolean textfield) {
        return GfvButtonDialog.show(app, gui, this, x, y, textfield);
    }

    // ------------------------------------------------------------------
    // 其他
    // ------------------------------------------------------------------

    @Override
    public boolean showFunctionInspector(GeoFunction geoFunction) {
        return false;
    }

    @Override
    public void showDataSourceDialog(int mode, boolean doAutoLoadSelectedGeos) {
        if (gui != null) {
            gui.setShowView(true, GfvApp.VIEW_DATA_ANALYSIS);
        }
    }

    @Override
    public void showError(String msg) {
        if (gui != null) {
            gui.showError(msg);
        } else {
            Log.debug("Error: " + msg);
        }
    }

    @Override
    public void showCommandError(String command, String message) {
        showError(message == null ? loc.getInvalidInputError() : message);
    }

    @Override
    public String getCurrentCommand() {
        return null;
    }

    @Override
    public boolean onUndefinedVariables(String string, AsyncOperation<String[]> callback) {
        return false;
    }

    @Override
    public void resetError() {
        // 对话框内错误由各自的 ErrorHandler 维护
    }
}
