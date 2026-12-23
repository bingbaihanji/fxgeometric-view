package com.bingbaihanji.gfv.gui.dialog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.bingbaihanji.geo.common.euclidian.EuclidianConstants;
import com.bingbaihanji.geo.common.kernel.ModeSetter;
import com.bingbaihanji.geo.common.main.App.InputPosition;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.gui.GfvGuiManager;
import com.bingbaihanji.gfv.gui.GfvLayout;
import com.bingbaihanji.gfv.gui.GfvToolbar;

import javafx.application.Platform;
import javafx.geometry.Orientation;
import javafx.scene.Node;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;

/**
 * 布局对话框表单状态真实应用测试: 面板可见性, 输入栏/工具栏显示, 位置与帮助开关.
 */
class GfvLayoutDialogTest {

    /**
     * 启动 JavaFX 工具包并保持存活, 供同 JVM 后续测试复用.
     *
     * @throws InterruptedException 等待工具包启动时中断
     */
    @BeforeAll
    static void startJavaFxToolkit() throws InterruptedException {
        try {
            CountDownLatch latch = new CountDownLatch(1);
            Platform.startup(latch::countDown);
            latch.await(10, TimeUnit.SECONDS);
        } catch (IllegalStateException alreadyStarted) {
            // 工具包已初始化, 无需重复启动
        }
        Platform.setImplicitExit(false);
    }

    @Test
    void applyStateDrivesInputBarToolbarPositionAndHelp() throws Exception {
        onFx(() -> {
            GfvApp app = new GfvApp();
            GfvGuiManager gui = app.getGfvGuiManager();
            GfvLayout layout = gui.getGfvLayout();
            assertNotNull(layout);
            BorderPane root = layout.getRoot();
            GfvToolbar toolbar = gui.getGfvToolbar();
            Node inputBar = gui.getAlgebraInput();
            assertNotNull(toolbar);
            assertNotNull(inputBar);

            app.setMode(EuclidianConstants.MODE_POINT, ModeSetter.TOOLBAR);
            GfvLayoutDialog.LayoutState state = GfvLayoutDialog.defaultState();
            state.inputBarVisible = true;
            state.inputOnTop = true;
            state.inputHelpToggle = false;
            state.toolbarVisible = true;
            state.toolbarHelpVisible = true;
            state.toolbarPosition = GfvApp.TOOLBAR_POSITION_WEST;
            GfvLayoutDialog.applyState(app, gui, state);

            assertTrue(app.showAlgebraInput());
            assertEquals(InputPosition.top, app.getInputPosition());
            assertFalse(app.showInputHelpToggle());
            assertFalse(gui.getAlgebraInput().getHelpToggle().isVisible());
            assertTrue(topBox(root).getChildren().contains(inputBar));
            assertFalse(bottomBox(root).getChildren().contains(inputBar));
            assertTrue(app.showToolBar());
            assertTrue(app.isShowToolBarHelp());
            assertEquals(GfvApp.TOOLBAR_POSITION_WEST, app.getToolbarPosition());
            assertSame(toolbar, root.getLeft());
            assertSame(null, root.getRight());
            assertTrue(toolbar.isVertical());
            assertEquals(Orientation.VERTICAL, toolbar.getOrientation());
            assertTrue(toolbar.isToolHelpVisible());
            assertTrue(toolbar.getToolHelpLabel().isVisible());
            assertEquals(app.getToolHelp(EuclidianConstants.MODE_POINT),
                    toolbar.getToolHelpLabel().getText());

            // 工具栏 East
            state.toolbarPosition = GfvApp.TOOLBAR_POSITION_EAST;
            GfvLayoutDialog.applyState(app, gui, state);
            assertSame(toolbar, root.getRight());
            assertSame(null, root.getLeft());
            assertTrue(toolbar.isVertical());
            assertEquals(Orientation.VERTICAL, toolbar.getOrientation());

            // 工具栏 South 与输入栏 Bottom
            state.toolbarPosition = GfvApp.TOOLBAR_POSITION_SOUTH;
            state.inputOnTop = false;
            state.inputHelpToggle = true;
            GfvLayoutDialog.applyState(app, gui, state);
            assertSame(null, root.getLeft());
            assertSame(null, root.getRight());
            assertTrue(bottomBox(root).getChildren().contains(toolbar));
            assertTrue(bottomBox(root).getChildren().contains(inputBar));
            assertFalse(topBox(root).getChildren().contains(inputBar));
            assertFalse(toolbar.isVertical());
            assertEquals(Orientation.HORIZONTAL, toolbar.getOrientation());
            assertEquals(InputPosition.bottom, app.getInputPosition());
            assertTrue(app.showInputHelpToggle());
            assertTrue(gui.getAlgebraInput().getHelpToggle().isVisible());

            // 工具栏 North, 关闭帮助后隐藏
            state.toolbarPosition = GfvApp.TOOLBAR_POSITION_NORTH;
            state.toolbarHelpVisible = false;
            GfvLayoutDialog.applyState(app, gui, state);
            assertTrue(topBox(root).getChildren().contains(toolbar));
            assertFalse(bottomBox(root).getChildren().contains(toolbar));
            assertFalse(app.isShowToolBarHelp());
            assertFalse(toolbar.isToolHelpVisible());
            assertFalse(toolbar.getToolHelpLabel().isVisible());

            // 隐藏输入栏与工具栏
            state.inputBarVisible = false;
            state.toolbarVisible = false;
            GfvLayoutDialog.applyState(app, gui, state);
            assertFalse(app.showAlgebraInput());
            assertFalse(app.showToolBar());
            assertFalse(topBox(root).getChildren().contains(inputBar));
            assertFalse(bottomBox(root).getChildren().contains(inputBar));
            assertFalse(topBox(root).getChildren().contains(toolbar));
            assertFalse(bottomBox(root).getChildren().contains(toolbar));
            assertSame(null, root.getLeft());
            assertSame(null, root.getRight());
            assertNotNull(root.getBottom());

            // 非法工具栏位置被忽略
            int positionBefore = app.getToolbarPosition();
            app.setToolbarPosition(2, false);
            assertEquals(positionBefore, app.getToolbarPosition());
            return null;
        });
    }

    @Test
    void applyStateDrivesPanelVisibilityAndDefaultReset() throws Exception {
        onFx(() -> {
            GfvApp app = new GfvApp();
            GfvGuiManager gui = app.getGfvGuiManager();
            GfvLayout layout = gui.getGfvLayout();
            assertNotNull(layout);
            BorderPane root = layout.getRoot();
            GfvToolbar toolbar = gui.getGfvToolbar();

            GfvLayoutDialog.LayoutState custom = new GfvLayoutDialog.LayoutState();
            custom.algebraVisible = false;
            custom.graphicsVisible = false;
            custom.graphics2Visible = true;
            custom.styleBarVisible = false;
            custom.inputBarVisible = false;
            custom.inputOnTop = true;
            custom.inputHelpToggle = false;
            custom.toolbarVisible = false;
            custom.toolbarHelpVisible = true;
            custom.toolbarPosition = GfvApp.TOOLBAR_POSITION_EAST;
            GfvLayoutDialog.applyState(app, gui, custom);

            assertFalse(layout.isAlgebraViewVisible());
            assertFalse(layout.isGraphicsViewVisible());
            assertTrue(layout.isGraphicsView2Visible());
            assertFalse(layout.isStyleBarVisible());
            assertFalse(app.showAlgebraInput());
            assertFalse(app.showInputHelpToggle());
            assertFalse(app.showToolBar());
            assertTrue(app.isShowToolBarHelp());
            assertEquals(GfvApp.TOOLBAR_POSITION_EAST, app.getToolbarPosition());
            assertSame(null, root.getRight());
            assertSame(null, root.getLeft());

            GfvLayoutDialog.LayoutState read = GfvLayoutDialog.readState(app, gui);
            assertFalse(read.algebraVisible);
            assertFalse(read.graphicsVisible);
            assertTrue(read.graphics2Visible);
            assertFalse(read.styleBarVisible);
            assertFalse(read.inputBarVisible);
            assertTrue(read.inputOnTop);
            assertFalse(read.inputHelpToggle);
            assertFalse(read.toolbarVisible);
            assertTrue(read.toolbarHelpVisible);

            GfvLayoutDialog.applyState(app, gui, GfvLayoutDialog.defaultState());
            GfvLayoutDialog.LayoutState defaults = GfvLayoutDialog.readState(app, gui);
            assertTrue(defaults.algebraVisible);
            assertTrue(defaults.graphicsVisible);
            assertFalse(defaults.graphics2Visible);
            assertTrue(defaults.styleBarVisible);
            assertTrue(defaults.inputBarVisible);
            assertFalse(defaults.inputOnTop);
            assertTrue(defaults.inputHelpToggle);
            assertTrue(defaults.toolbarVisible);
            assertFalse(defaults.toolbarHelpVisible);
            assertEquals(GfvApp.TOOLBAR_POSITION_NORTH, defaults.toolbarPosition);

            assertTrue(layout.isAlgebraViewVisible());
            assertTrue(layout.isGraphicsViewVisible());
            assertFalse(layout.isGraphicsView2Visible());
            assertTrue(layout.isStyleBarVisible());
            assertTrue(app.showAlgebraInput());
            assertEquals(InputPosition.bottom, app.getInputPosition());
            assertTrue(app.showInputHelpToggle());
            assertTrue(app.showToolBar());
            assertFalse(app.isShowToolBarHelp());
            assertTrue(topBox(root).getChildren().contains(toolbar));
            assertTrue(bottomBox(root).getChildren().contains(gui.getAlgebraInput()));
            assertSame(null, root.getLeft());
            assertSame(null, root.getRight());
            return null;
        });
    }

    private static VBox topBox(BorderPane root) {
        return (VBox) root.getTop();
    }

    private static VBox bottomBox(BorderPane root) {
        return (VBox) root.getBottom();
    }

    private static <T> T onFx(Callable<T> task) throws Exception {
        FutureTask<T> future = new FutureTask<>(task);
        Platform.runLater(future);
        return future.get(30, TimeUnit.SECONDS);
    }
}
