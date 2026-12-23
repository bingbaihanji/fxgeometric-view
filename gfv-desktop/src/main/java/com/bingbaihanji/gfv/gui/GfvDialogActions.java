package com.bingbaihanji.gfv.gui;

import java.util.ArrayList;
import java.util.List;

import com.bingbaihanji.geo.common.kernel.commands.AlgebraProcessor;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.main.OptionType;
import com.bingbaihanji.geo.common.util.AsyncOperation;
import com.bingbaihanji.geo.common.util.debug.Log;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.gui.dialog.GfvAboutDialog;
import com.bingbaihanji.gfv.gui.dialog.GfvPrintPreviewDialog;
import com.bingbaihanji.gfv.gui.dialog.GfvToolCreationDialog;
import com.bingbaihanji.gfv.gui.dialog.GfvToolManagerDialog;
import com.bingbaihanji.gfv.gui.dialog.GfvToolbarConfigDialog;
import com.bingbaihanji.gfv.gui.property.GfvPropertiesDialog;
import com.bingbaihanji.gfv.i18n.I18nUtil;

import javafx.application.Platform;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.stage.Stage;

/**
 * GFV 对话框动作协作类.
 * <p>
 * 负责对象属性/应用设置对话框的打开与登记, 关于/打印预览/布局/工具对话框入口,
 * 以及提示与错误消息弹窗和恢复默认设置确认.
 */
public class GfvDialogActions {

    private final GfvApp app;
    private final GfvGuiManager gui;
    private final List<GfvPropertiesDialog> propertyDialogs = new ArrayList<>();

    /**
     * 构造对话框动作协作类.
     *
     * @param app 应用
     * @param gui GUI 管理器
     */
    public GfvDialogActions(GfvApp app, GfvGuiManager gui) {
        this.app = app;
        this.gui = gui;
    }

    /**
     * 打开属性对话框, 兼容旧入口名: 有选中对象时显示对象属性, 否则显示绘图区设置.
     */
    public void showPropertiesPlaceholder() {
        showPropertiesForSelection();
    }

    /**
     * 为当前选中对象打开属性对话框, 无选中时打开绘图区设置.
     */
    public void showPropertiesForSelection() {
        List<GeoElement> selected = app.getSelectionManager().getSelectedGeos();
        if (selected != null && !selected.isEmpty()) {
            showPropertiesForGeos(selected, OptionType.OBJECTS);
        } else {
            showSettingsDialog(OptionType.EUCLIDIAN);
        }
    }

    /**
     * 为指定对象打开属性对话框.
     *
     * @param geos 对象列表
     * @param type 选项类型
     * @return 打开的对话框, 非 JavaFX 线程或失败时返回 null
     */
    public GfvPropertiesDialog showPropertiesForGeos(List<GeoElement> geos, OptionType type) {
        if (!Platform.isFxApplicationThread()) {
            List<GeoElement> copy = geos == null ? null : new ArrayList<>(geos);
            Platform.runLater(() -> showPropertiesForGeos(copy, type));
            return null;
        }
        if (geos == null || geos.isEmpty()) {
            return null;
        }
        try {
            GfvPropertiesDialog dialog = getLastPropertyDialog();
            if (dialog != null) {
                dialog.showObjects(geos, type);
            } else {
                dialog = GfvPropertiesDialog.openForObjects(app, gui, geos, type);
            }
            registerPropertyDialog(dialog);
            return dialog;
        } catch (RuntimeException e) {
            Log.debug(e);
            showError(I18nUtil.getString("error.openProperties", e.getMessage()));
            return null;
        } catch (LinkageError e) {
            Log.debug(e);
            showError(I18nUtil.getString("error.openProperties", e.getMessage()));
            return null;
        }
    }

    /**
     * 打开应用设置对话框并定位到给定页签.
     *
     * @param type 选项类型
     * @return 打开的对话框, 非 JavaFX 线程或失败时返回 null
     */
    public GfvPropertiesDialog showSettingsDialog(OptionType type) {
        if (!Platform.isFxApplicationThread()) {
            Platform.runLater(() -> showSettingsDialog(type));
            return null;
        }
        try {
            GfvPropertiesDialog dialog = getLastPropertyDialog();
            if (dialog != null) {
                dialog.showSettings(type);
            } else {
                dialog = GfvPropertiesDialog.openSettings(app, gui, type);
            }
            registerPropertyDialog(dialog);
            return dialog;
        } catch (RuntimeException e) {
            Log.debug(e);
            showError(I18nUtil.getString("error.openSettings", e.getMessage()));
            return null;
        } catch (LinkageError e) {
            Log.debug(e);
            showError(I18nUtil.getString("error.openSettings", e.getMessage()));
            return null;
        }
    }

    /** 关闭统一属性停靠并释放当前选择器监听. */
    public void closeSettings() {
        GfvPropertiesDialog dialog = getLastPropertyDialog();
        if (dialog != null) {
            dialog.close();
        }
        propertyDialogs.removeIf(GfvPropertiesDialog::isClosed);
        gui.closePropertiesViewIfShowing();
    }

    /**
     * 登记统一属性停靠句柄并清理已关闭项.
     *
     * @param dialog 属性停靠句柄
     */
    private void registerPropertyDialog(GfvPropertiesDialog dialog) {
        if (dialog == null) {
            return;
        }
        propertyDialogs.removeIf(GfvPropertiesDialog::isClosed);
        propertyDialogs.remove(dialog);
        propertyDialogs.add(dialog);
    }

    /**
     * 获取当前仍打开的属性对话框数量.
     *
     * @return 打开数量
     */
    public int getOpenPropertyDialogCount() {
        propertyDialogs.removeIf(GfvPropertiesDialog::isClosed);
        return propertyDialogs.size();
    }

    /**
     * 获取最后打开的属性对话框.
     *
     * @return 最后打开的对话框, 无打开项时返回 null
     */
    public GfvPropertiesDialog getLastPropertyDialog() {
        propertyDialogs.removeIf(GfvPropertiesDialog::isClosed);
        return propertyDialogs.isEmpty() ? null : propertyDialogs.get(propertyDialogs.size() - 1);
    }

    /**
     * 关闭全部属性对话框.
     */
    public void closeAllPropertyDialogs() {
        List<GfvPropertiesDialog> copy = new ArrayList<>(propertyDialogs);
        propertyDialogs.clear();
        for (GfvPropertiesDialog dialog : copy) {
            dialog.close();
        }
        if (gui != null) {
            gui.closePropertiesViewIfShowing();
        }
    }

    /**
     * 打开关于对话框, 含作者/邮箱/架构说明.
     *
     * @return 对话框窗口
     */
    public Stage showAbout() {
        return GfvAboutDialog.show(app, gui);
    }

    /**
     * 打开打印预览对话框, 使用 JavaFX PrinterJob 打印.
     *
     * @return 对话框窗口, 非 JavaFX 线程时返回 null
     */
    public Stage showPrintPreview() {
        if (!Platform.isFxApplicationThread()) {
            Platform.runLater(this::showPrintPreview);
            return null;
        }
        return GfvPrintPreviewDialog.show(app, gui);
    }

    /**
     * 在 JavaFX 线程显示信息提示框.
     *
     * @param title 标题
     * @param message 消息
     */
    public void showInfo(String title, String message) {
        Runnable task = () -> {
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle(title == null ? "GeoFunVis" : title);
            alert.setHeaderText(null);
            alert.setContentText(message);
            Stage stage = gui.getStage();
            if (stage != null) {
                alert.initOwner(stage);
            }
            alert.showAndWait();
        };
        if (Platform.isFxApplicationThread()) {
            task.run();
        } else {
            Platform.runLater(task);
        }
    }

    /**
     * 在 JavaFX 线程显示错误提示框.
     *
     * @param message 错误消息
     */
    public void showError(String message) {
        Runnable task = () -> {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("GeoFunVis");
            alert.setHeaderText(null);
            alert.setContentText(message);
            Stage stage = gui.getStage();
            if (stage != null) {
                alert.initOwner(stage);
            }
            alert.showAndWait();
        };
        if (Platform.isFxApplicationThread()) {
            task.run();
        } else {
            Platform.runLater(task);
        }
    }

    /**
     * 确认后恢复默认设置.
     */
    public void confirmRestoreDefaultSettings() {
        Runnable task = () -> {
            Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
            alert.setTitle(app.getLocalization().getMenu("Settings.ResetDefault"));
            alert.setHeaderText(app.getLocalization().getMenu("Settings.ResetDefault"));
            ButtonType ok = new ButtonType(app.getLocalization().getMenu("OK"),
                    ButtonBar.ButtonData.OK_DONE);
            ButtonType cancel = new ButtonType(app.getLocalization().getMenu("Cancel"),
                    ButtonBar.ButtonData.CANCEL_CLOSE);
            alert.getButtonTypes().setAll(ok, cancel);
            Stage stage = gui.getStage();
            if (stage != null) {
                alert.initOwner(stage);
            }
            if (alert.showAndWait().orElse(cancel) == ok) {
                app.restoreSettings();
            }
        };
        if (Platform.isFxApplicationThread()) {
            task.run();
        } else {
            Platform.runLater(task);
        }
    }

    /**
     * 打开布局设置面板, 与 GeoGebra desktop 的 View &gt; Layout... 一致停靠到属性视图.
     */
    public void showLayoutDialog() {
        if (!Platform.isFxApplicationThread()) {
            Platform.runLater(this::showLayoutDialog);
            return;
        }
        showSettingsDialog(OptionType.LAYOUT);
    }

    /**
     * 打开新建工具对话框.
     */
    public void showToolCreationDialog() {
        GfvToolCreationDialog.show(app, gui);
    }

    /**
     * 打开工具管理对话框.
     */
    public void showToolManagerDialog() {
        GfvToolManagerDialog.show(app, gui);
    }

    /**
     * 打开自定义工具栏对话框.
     */
    public void showToolbarConfigDialog() {
        GfvToolbarConfigDialog.show(app, gui);
    }

    /**
     * 询问是否为表达式自动创建滑块.
     *
     * @param s 表达式
     * @param callback 选择结果回调
     * @return 当前实现恒返回 false
     */
    public boolean checkAutoCreateSliders(String s, AsyncOperation<String[]> callback) {
        Runnable task = () -> {
            Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
            alert.setTitle(app.getLocalization().getMenu("CreateSliders"));
            alert.setHeaderText(app.getLocalization().getPlain("CreateSlidersForA", s));
            ButtonType create = new ButtonType(app.getLocalization().getMenu("CreateSliders"),
                    ButtonBar.ButtonData.YES);
            ButtonType cancel = new ButtonType(app.getLocalization().getMenu("Cancel"),
                    ButtonBar.ButtonData.CANCEL_CLOSE);
            alert.getButtonTypes().setAll(create, cancel);
            Stage stage = gui.getStage();
            if (stage != null) {
                alert.initOwner(stage);
            }
            ButtonType result = alert.showAndWait().orElse(cancel);
            if (callback != null) {
                callback.callback(new String[] {result == create
                        ? AlgebraProcessor.CREATE_SLIDER
                        : "0"});
            }
        };
        if (Platform.isFxApplicationThread()) {
            task.run();
        } else {
            Platform.runLater(task);
        }
        return false;
    }
}
