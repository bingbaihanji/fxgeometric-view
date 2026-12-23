package com.bingbaihanji.gfv.gui.property;

import java.util.ArrayList;
import java.util.List;

import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.main.OptionType;
import com.bingbaihanji.geo.common.properties.PropertyView;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.gui.GfvGuiManager;

import javafx.application.Platform;
import javafx.stage.Stage;

/**
 * 统一属性视图的打开句柄.
 * <p>
 * 对象属性, 应用设置与高级设置共用同一个属性面板, 支持停靠主窗口右侧或浮动为独立窗口;
 * 句柄只记录一次打开会话并转发到 {@link GfvPropertiesView}, 关闭状态, 标题与协调器计数
 * 均以实际停靠或浮动显示状态为准.
 */
public final class GfvPropertiesDialog {

    private final GfvGuiManager gui;
    private final GfvPropertiesView view;
    // 当前停靠会话编号与句柄关闭标记.
    private long sessionId;
    private boolean closed;

    private GfvPropertiesDialog(GfvGuiManager gui, GfvPropertiesView view, long sessionId) {
        this.gui = gui;
        this.view = view;
        this.sessionId = sessionId;
    }

    /**
     * 打开统一属性停靠并显示指定对象的属性.
     *
     * @param app 应用
     * @param gui GUI 管理器
     * @param geos 目标对象列表
     * @param initialType 初始页签类型, 可为 null
     * @return 打开的句柄; 无法构造时返回 null
     */
    public static GfvPropertiesDialog openForObjects(GfvApp app, GfvGuiManager gui,
            List<GeoElement> geos, OptionType initialType) {
        if (app == null || gui == null || geos == null || geos.isEmpty()) {
            return null;
        }
        if (!Platform.isFxApplicationThread()) {
            ArrayList<GeoElement> copy = new ArrayList<>(geos);
            Platform.runLater(() -> openForObjects(app, gui, copy, initialType));
            return null;
        }
        GfvPropertiesView view = gui.getPropertiesView();
        if (view == null) {
            return null;
        }
        long session = view.beginSession();
        if (!view.showObjects(geos, initialType) || !view.isShowingAnywhere()) {
            view.releaseSession(session);
            return null;
        }
        return new GfvPropertiesDialog(gui, view, session);
    }

    /**
     * 打开统一属性停靠并显示应用设置.
     *
     * @param app 应用
     * @param gui GUI 管理器
     * @param initialType 初始页签类型, GLOBAL 打开独立高级设置页
     * @return 打开的句柄; 无法构造时返回 null
     */
    public static GfvPropertiesDialog openSettings(GfvApp app, GfvGuiManager gui,
            OptionType initialType) {
        if (app == null || gui == null) {
            return null;
        }
        if (!Platform.isFxApplicationThread()) {
            Platform.runLater(() -> openSettings(app, gui, initialType));
            return null;
        }
        GfvPropertiesView view = gui.getPropertiesView();
        if (view == null) {
            return null;
        }
        long session = view.beginSession();
        view.showSettings(initialType);
        if (!view.isShowingAnywhere()) {
            view.releaseSession(session);
            return null;
        }
        return new GfvPropertiesDialog(gui, view, session);
    }

    /**
     * 在当前停靠中显式切换到设置模式并定位页签.
     *
     * @param type 选项类型
     */
    public void showSettings(OptionType type) {
        if (!Platform.isFxApplicationThread()) {
            Platform.runLater(() -> showSettings(type));
            return;
        }
        ensureSession();
        view.showSettings(type);
    }

    /**
     * 在当前停靠中显式切换到指定对象属性.
     *
     * @param geos 对象列表
     * @param initialType 初始页签类型, 可为 null
     */
    public void showObjects(List<GeoElement> geos, OptionType initialType) {
        if (geos == null || geos.isEmpty()) {
            return;
        }
        if (!Platform.isFxApplicationThread()) {
            ArrayList<GeoElement> copy = new ArrayList<>(geos);
            Platform.runLater(() -> showObjects(copy, initialType));
            return;
        }
        ensureSession();
        if (!view.showObjects(geos, initialType) && !view.isShowingAnywhere()) {
            view.releaseSession(sessionId);
        }
    }

    // 句柄被复用时确保仍持有活动会话.
    private void ensureSession() {
        if (closed || !view.isSessionActive(sessionId)) {
            closed = false;
            sessionId = view.beginSession();
        }
    }

    /**
     * 重新激活当前停靠页签.
     */
    public void show() {
        if (!Platform.isFxApplicationThread()) {
            Platform.runLater(this::show);
            return;
        }
        if (isClosed()) {
            return;
        }
        view.showDockIfPrepared();
    }

    /**
     * 关闭统一属性停靠并释放属性监听.
     */
    public void close() {
        if (!Platform.isFxApplicationThread()) {
            Platform.runLater(this::close);
            return;
        }
        if (closed) {
            return;
        }
        closed = true;
        view.closeDockForSession(sessionId);
    }

    /**
     * 返回当前视图所在的宿主窗口: 浮动时为浮动 Stage, 停靠时为主窗口.
     *
     * @return 宿主窗口 Stage, 未创建窗口时为 null
     */
    public Stage getStage() {
        if (view != null) {
            return view.getHostStage();
        }
        return gui == null ? null : gui.getStage();
    }

    /**
     * 返回当前显示的选择器.
     *
     * @return 设置或对象属性选择器, 高级设置模式为 null
     */
    public PropertyView.TabbedPageSelector getSelector() {
        return view == null ? null : view.getSelector();
    }

    /**
     * 返回视图是否已关闭或已被新的停靠会话替代.
     *
     * @return 已关闭时返回 true
     */
    public boolean isClosed() {
        return closed || view == null || !view.isShowingAnywhere()
                || !view.isSessionActive(sessionId);
    }
}
