package com.bingbaihanji.gfv.plugin;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.GfvFrame;
import com.bingbaihanji.gfv.gui.GfvGuiManager;
import com.bingbaihanji.gfv.gui.GfvLayout;
import com.bingbaihanji.gfv.plugin.api.GfvDrawingApi;
import com.bingbaihanji.gfv.plugin.api.GfvViewPresentation;
import com.bingbaihanji.gfv.plugin.spi.GfvViewHost;

import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.stage.WindowEvent;

/**
 * GFV 插件宿主桥接器: 维护活动窗口, 绘图 API 与插件视图承载.
 * <p>
 * 视图相关方法在 JavaFX 线程上调用, 由 GfvPluginRuntime 统一调度.
 */
public final class GfvPluginHostBridge implements GfvViewHost {

    // 已绑定到插件宿主的窗口列表
    private final List<GfvFrame> frames = new ArrayList<>();
    // 主窗口引用
    private volatile GfvFrame primaryFrame;
    // 当前活动窗口引用
    private volatile GfvFrame activeFrame;
    // 插件视图条目, key 为视图标识
    private final Map<String, PluginViewEntry> pluginViews = new ConcurrentHashMap<>();
    // 绘图宿主 API
    private final GfvDrawingHost drawingHost;

    /**
     * 构造宿主桥接器.
     */
    public GfvPluginHostBridge() {
        this.drawingHost = new GfvDrawingHost(this::activeApp);
    }

    /**
     * 获取绘图宿主 API.
     *
     * @return 绘图 API
     */
    public GfvDrawingApi drawing() {
        return drawingHost;
    }

    /**
     * 绑定一个 GFV 窗口, 新窗口自动成为活动窗口并监听焦点切换.
     *
     * @param frame GFV 窗口
     */
    public void attachFrame(GfvFrame frame) {
        if (frame == null) {
            return;
        }
        if (!Platform.isFxApplicationThread()) {
            Platform.runLater(() -> attachFrame(frame));
            return;
        }
        if (frames.contains(frame)) {
            activeFrame = frame;
            return;
        }
        frames.add(frame);
        if (primaryFrame == null) {
            primaryFrame = frame;
        }
        activeFrame = frame;
        Stage stage = frame.getStage();
        if (stage != null) {
            stage.focusedProperty().addListener((observable, oldValue, newValue) -> {
                if (Boolean.TRUE.equals(newValue)) {
                    activeFrame = frame;
                }
            });
            stage.addEventHandler(WindowEvent.WINDOW_HIDDEN, event -> onFrameHidden(frame));
        }
    }

    @Override
    public void showView(String viewId, String title, Node content, GfvViewPresentation presentation) {
        Objects.requireNonNull(viewId, "viewId");
        Objects.requireNonNull(content, "content");
        if (!Platform.isFxApplicationThread()) {
            Platform.runLater(() -> showView(viewId, title, content, presentation));
            return;
        }
        GfvFrame frame = resolveFrame();
        if (frame == null) {
            throw new IllegalStateException("No active GeoFunVis window");
        }
        GfvViewPresentation mode = presentation == null ? GfvViewPresentation.EXTRA_TAB : presentation;
        PluginViewEntry existing = pluginViews.get(viewId);
        if (existing != null && (existing.frame != frame || existing.presentation != mode)) {
            removeViewEntry(viewId, existing);
            existing = null;
        }
        String resolvedTitle = title == null || title.isBlank() ? viewId : title;
        if (mode == GfvViewPresentation.WINDOW) {
            Stage stage = existing == null ? null : existing.stage;
            if (stage == null) {
                stage = createWindowStage(frame, resolvedTitle, content);
                pluginViews.put(viewId, new PluginViewEntry(frame, mode, stage));
            } else {
                stage.setTitle(resolvedTitle);
            }
            stage.show();
            stage.toFront();
            return;
        }
        GfvGuiManager gui = frame.getGui();
        GfvLayout layout = gui == null ? null : gui.getGfvLayout();
        if (layout == null) {
            throw new IllegalStateException("GFV layout is unavailable");
        }
        layout.showPluginView(viewId, resolvedTitle, content);
        if (existing == null) {
            pluginViews.put(viewId, new PluginViewEntry(frame, mode, null));
        }
    }

    @Override
    public void hideView(String viewId) {
        if (viewId == null) {
            return;
        }
        if (!Platform.isFxApplicationThread()) {
            Platform.runLater(() -> hideView(viewId));
            return;
        }
        PluginViewEntry entry = pluginViews.get(viewId);
        if (entry == null) {
            return;
        }
        if (entry.presentation == GfvViewPresentation.WINDOW) {
            if (entry.stage != null) {
                entry.stage.hide();
            }
            return;
        }
        GfvGuiManager gui = entry.frame.getGui();
        GfvLayout layout = gui == null ? null : gui.getGfvLayout();
        if (layout != null) {
            layout.hidePluginView(viewId);
        }
    }

    @Override
    public boolean isViewShowing(String viewId) {
        if (viewId == null || !Platform.isFxApplicationThread()) {
            return false;
        }
        PluginViewEntry entry = pluginViews.get(viewId);
        if (entry == null) {
            return false;
        }
        if (entry.presentation == GfvViewPresentation.WINDOW) {
            return entry.stage != null && entry.stage.isShowing();
        }
        GfvGuiManager gui = entry.frame.getGui();
        GfvLayout layout = gui == null ? null : gui.getGfvLayout();
        return layout != null && layout.isPluginViewShowing(viewId);
    }

    @Override
    public void closeAllViews() {
        if (!Platform.isFxApplicationThread()) {
            Platform.runLater(this::closeAllViews);
            return;
        }
        for (String viewId : new ArrayList<>(pluginViews.keySet())) {
            PluginViewEntry entry = pluginViews.get(viewId);
            if (entry != null) {
                removeViewEntry(viewId, entry);
            }
        }
    }

    @Override
    public Window getOwnerWindow() {
        GfvFrame frame = resolveFrame();
        return frame == null ? null : frame.getStage();
    }

    /**
     * 获取当前活动应用.
     *
     * @return 活动应用, 无活动窗口返回 null
     */
    private GfvApp activeApp() {
        GfvFrame frame = resolveFrame();
        return frame == null ? null : frame.getApp();
    }

    /**
     * 解析当前活动窗口, 活动窗口失效时回退到主窗口或最后绑定的窗口.
     *
     * @return 窗口实例, 无窗口返回 null
     */
    private GfvFrame resolveFrame() {
        GfvFrame current = activeFrame;
        if (current != null && frames.contains(current)) {
            return current;
        }
        GfvFrame primary = primaryFrame;
        if (primary != null && frames.contains(primary)) {
            return primary;
        }
        return frames.isEmpty() ? null : frames.get(frames.size() - 1);
    }

    /**
     * 窗口隐藏时解除绑定并清理其插件视图.
     *
     * @param frame 被隐藏的窗口
     */
    private void onFrameHidden(GfvFrame frame) {
        frames.remove(frame);
        for (String viewId : new ArrayList<>(pluginViews.keySet())) {
            PluginViewEntry entry = pluginViews.get(viewId);
            if (entry != null && entry.frame == frame) {
                removeViewEntry(viewId, entry);
            }
        }
        if (activeFrame == frame) {
            GfvFrame primary = primaryFrame;
            if (primary != null && frames.contains(primary)) {
                activeFrame = primary;
            } else {
                activeFrame = frames.isEmpty() ? null : frames.get(frames.size() - 1);
            }
        }
        if (primaryFrame == frame) {
            primaryFrame = activeFrame;
        }
    }

    /**
     * 创建插件独立视图窗口.
     *
     * @param frame 所属窗口
     * @param title 标题
     * @param content 内容节点
     * @return 已配置但未显示的 Stage
     */
    private Stage createWindowStage(GfvFrame frame, String title, Node content) {
        Stage stage = new Stage();
        if (frame.getStage() != null) {
            stage.initOwner(frame.getStage());
        }
        BorderPane root = new BorderPane(content);
        root.getStyleClass().add("gfv-root");
        Scene scene = new Scene(root, 920, 680);
        Scene ownerScene = frame.getScene();
        if (ownerScene != null) {
            scene.getStylesheets().setAll(ownerScene.getStylesheets());
        }
        stage.setScene(scene);
        stage.setTitle(title);
        stage.setOnCloseRequest(event -> {
            event.consume();
            stage.hide();
        });
        return stage;
    }

    /**
     * 移除插件视图条目并释放其承载资源.
     *
     * @param viewId 视图标识
     * @param entry 视图条目
     */
    private void removeViewEntry(String viewId, PluginViewEntry entry) {
        pluginViews.remove(viewId);
        if (entry.presentation == GfvViewPresentation.WINDOW) {
            Stage stage = entry.stage;
            if (stage != null) {
                if (stage.getScene() != null && stage.getScene().getRoot() instanceof BorderPane root) {
                    root.setCenter(null);
                }
                stage.hide();
            }
            return;
        }
        GfvGuiManager gui = entry.frame.getGui();
        GfvLayout layout = gui == null ? null : gui.getGfvLayout();
        if (layout != null) {
            layout.hidePluginView(viewId);
        }
    }

    /**
     * 插件视图承载条目.
     */
    private static final class PluginViewEntry {

        // 所属 GFV 窗口
        private final GfvFrame frame;
        // 呈现方式
        private final GfvViewPresentation presentation;
        // 独立窗口实例, 仅 WINDOW 模式存在
        private final Stage stage;

        /**
         * 构造视图条目.
         *
         * @param frame 所属窗口
         * @param presentation 呈现方式
         * @param stage 独立窗口
         */
        private PluginViewEntry(GfvFrame frame, GfvViewPresentation presentation, Stage stage) {
            this.frame = frame;
            this.presentation = presentation;
            this.stage = stage;
        }
    }
}
