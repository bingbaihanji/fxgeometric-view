package com.bingbaihanji.gfv.gui.dialog;

import java.util.ArrayList;

import com.bingbaihanji.geo.common.jre.headless.DialogManagerNoGui;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.GeoText;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoPointND;
import com.bingbaihanji.geo.common.main.MyError;
import com.bingbaihanji.geo.common.main.OptionType;
import com.bingbaihanji.geo.common.gui.dialog.TextInputDialog;
import com.bingbaihanji.geo.common.util.AsyncOperation;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.gui.GfvGuiManager;

import javafx.application.Platform;

/**
 * GFV 对话框管理器：继承无界面实现，提供 JavaFX 版重命名对话框与属性对话框占位。
 * 完整对象属性/选项对话框在 M3 实现。
 */
public class GfvDialogManager extends DialogManagerNoGui {

    private final GfvApp app;
    private final GfvGuiManager gui;

    public GfvDialogManager(GfvApp app, GfvGuiManager gui) {
        super(app, new String[0]);
        this.app = app;
        this.gui = gui;
    }

    @Override
    public void closeAll() {
        gui.closePopups();
    }

    @Override
    public void showRenameDialog(GeoElement geo, boolean storeUndo, String label, boolean selectText) {
        if (geo == null) {
            return;
        }
        Runnable task = () -> {
            javafx.scene.control.TextInputDialog dialog = new javafx.scene.control.TextInputDialog(
                    label == null ? geo.getLabelSimple() : label);
            dialog.setTitle(app.getLocalization().getMenu("Rename"));
            dialog.setHeaderText(geo.getLongDescriptionHTML(false, false) == null
                    ? app.getLocalization().getMenu("Rename")
                    : com.bingbaihanji.gfv.gui.GfvIcon.toPlainText(geo.getLongDescriptionHTML(false, false)));
            dialog.setContentText(app.getLocalization().getMenu("Name"));
            if (gui.getStage() != null) {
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
                        gui.updateMenubar();
                    }
                } catch (MyError err) {
                    gui.showError(err.getLocalizedMessage());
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
    public void showPropertiesDialog(ArrayList<GeoElement> geos) {
        gui.showPropertiesPlaceholder();
    }

    @Override
    public void showPropertiesDialog(OptionType type, ArrayList<GeoElement> geos) {
        gui.showPropertiesPlaceholder();
    }

    @Override
    public TextInputDialog createTextDialog(GeoText text, GeoPointND startPoint, boolean rw) {
        return null;
    }

    @Override
    public void showError(String msg) {
        gui.showError(msg);
    }

    @Override
    public void showCommandError(String command, String message) {
        gui.showError(message == null ? app.getLocalization().getInvalidInputError() : message);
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
        // 无状态
    }
}
