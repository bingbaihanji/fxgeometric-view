package com.bingbaihanji.gfv.gui.property;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.bingbaihanji.geo.common.gui.view.properties.PropertiesView;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.geo.common.main.OptionType;
import com.bingbaihanji.geo.common.properties.PropertyView;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.GfvFrame;
import com.bingbaihanji.gfv.gui.GfvGuiManager;

import javafx.application.Platform;
import javafx.stage.Stage;

/**
 * 统一属性停靠视图测试: 设置与对象属性共用停靠, 跟随选区切换并保持对外 API 语义.
 */
class GfvPropertiesDockTest {

    // 启动 JavaFX 工具包并保持存活, 供同 JVM 后续测试类复用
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
    void settingsDockOpensClosesAndUpdatesTitleAndPackageTab() throws Exception {
        onFx(() -> {
            GfvApp app = new GfvApp();
            GfvGuiManager gui = app.getGfvGuiManager();
            assertNotNull(gui);
            assertTrue(gui.hasPropertiesView(), "初始化后属性停靠视图应可用");
            GfvPropertiesView view = gui.getPropertiesView();
            assertNotNull(view);
            assertTrue(view instanceof PropertiesView);

            GfvPropertiesDialog dialog = gui.showSettingsDialog(OptionType.EUCLIDIAN);
            assertNotNull(dialog);
            assertFalse(dialog.isClosed());
            assertTrue(gui.showView(GfvApp.VIEW_PROPERTIES));
            assertTrue(view.isDockShowing());
            assertFalse(view.isObjectMode());
            assertEquals(1, gui.getOpenPropertyDialogCount());
            assertSame(dialog, gui.getLastPropertyDialog());
            assertSame(view.getSelector(), dialog.getSelector());
            assertSame(gui.getStage(), dialog.getStage());

            Localization loc = app.getLocalization();
            PropertyView.TabbedPageSelector selector = dialog.getSelector();
            assertNotNull(selector);
            assertTrue(selector.getTabTitles().size() >= 2);
            assertEquals(loc.getMenu("Settings"), selector.getTitle());
            assertEquals(loc.getMenu("DrawingPad"),
                    selector.getTabTitles().get(selector.getSelectedTabIndex()));
            assertEquals(1, gui.getGfvLayout().getExtraViewCount());
            assertEquals(selector.getTitle() + " - " + loc.getMenu("DrawingPad"),
                    gui.getGfvLayout().getExtraViewTitle(GfvApp.VIEW_PROPERTIES));

            int secondIndex = selector.getTabTitles().size() > 1 ? 1 : 0;
            selector.setSelectedTabIndex(secondIndex);
            String secondTitle = selector.getTabTitles().get(secondIndex);
            assertEquals(selector.getTitle() + " - " + secondTitle,
                    gui.getGfvLayout().getExtraViewTitle(GfvApp.VIEW_PROPERTIES));
            assertEquals(secondTitle, selector.getTabTitles().get(selector.getSelectedTabIndex()));

            dialog.close();
            assertTrue(dialog.isClosed());
            assertFalse(gui.showView(GfvApp.VIEW_PROPERTIES));
            assertEquals(0, gui.getOpenPropertyDialogCount());
            assertNull(gui.getLastPropertyDialog());
            assertEquals(0, gui.getGfvLayout().getExtraViewCount());

            // 隐藏状态下的属性钩子调用应安全
            gui.updatePropertiesView();
            gui.updatePropertiesViewStylebar();
            gui.mousePressedForPropertiesView();
            gui.mouseReleasedForPropertiesView(false);
            view.updatePropertiesView();
            assertFalse(gui.showView(GfvApp.VIEW_PROPERTIES));

            // 重新打开无重复页签并定位到指定页
            GfvPropertiesDialog reopened = gui.showSettingsDialog(OptionType.ALGEBRA);
            assertNotNull(reopened);
            assertNotSame(dialog, reopened);
            assertFalse(reopened.isClosed());
            assertEquals(1, gui.getOpenPropertyDialogCount());
            assertEquals(1, gui.getGfvLayout().getExtraViewCount());
            assertEquals(loc.getMenu("Algebra"),
                    reopened.getSelector().getTabTitles()
                            .get(reopened.getSelector().getSelectedTabIndex()));
            reopened.close();
            assertEquals(0, gui.getOpenPropertyDialogCount());
            assertFalse(gui.showView(GfvApp.VIEW_PROPERTIES));

            // 页签 X 回调与程序关闭共用 view.closeDock 路径
            GfvPropertiesDialog direct = gui.showSettingsDialog(OptionType.EUCLIDIAN);
            assertNotNull(direct);
            assertFalse(direct.isClosed());
            view.closeDock();
            assertTrue(direct.isClosed());
            assertEquals(0, gui.getOpenPropertyDialogCount());
            assertFalse(gui.showView(GfvApp.VIEW_PROPERTIES));
            return null;
        });
    }

    @Test
    void selectionSwitchesBetweenSettingsAndObjectsWithoutRebuildingSameSelection() throws Exception {
        GfvApp[] appHolder = new GfvApp[1];
        GfvGuiManager[] guiHolder = new GfvGuiManager[1];
        GfvPropertiesDialog[] dialogHolder = new GfvPropertiesDialog[1];
        GeoElement[] geoA = new GeoElement[1];
        GeoElement[] geoB = new GeoElement[1];
        PropertyView.TabbedPageSelector[] selectorA = new PropertyView.TabbedPageSelector[1];

        onFx(() -> {
            GfvApp app = new GfvApp();
            GfvGuiManager gui = app.getGfvGuiManager();
            app.getKernel().getAlgebraProcessor().processAlgebraCommand("A=(1,2)", false);
            app.getKernel().getAlgebraProcessor().processAlgebraCommand("B=(3,4)", false);
            geoA[0] = app.getKernel().lookupLabel("A");
            geoB[0] = app.getKernel().lookupLabel("B");
            assertNotNull(geoA[0]);
            assertNotNull(geoB[0]);
            appHolder[0] = app;
            guiHolder[0] = gui;
            dialogHolder[0] = gui.showSettingsDialog(OptionType.EUCLIDIAN);
            app.getSelectionManager().setSelectedGeos(List.of(geoA[0]));
            return null;
        });

        onFx(() -> {
            GfvApp app = appHolder[0];
            GfvGuiManager gui = guiHolder[0];
            GfvPropertiesDialog dialog = dialogHolder[0];
            GfvPropertiesView view = gui.getPropertiesView();
            assertTrue(view.isObjectMode(), "选中可显示对象后应自动切到对象属性模式");
            PropertyView.TabbedPageSelector selector = view.getSelector();
            assertNotNull(selector);
            assertSame(selector, dialog.getSelector());
            assertEquals(app.getLocalization().getMenu("Point"), selector.getTitle());
            assertEquals(OptionType.OBJECTS, view.getSelectedOptionType());
            assertEquals(1, gui.getOpenPropertyDialogCount());
            assertTrue(dialog.getSelector().getTabTitles().size() > 0);
            assertEquals(app.getLocalization().getPlain("PropertiesOfA",
                    geoA[0].getNameDescriptionHTML(false, false)),
                    gui.getGfvLayout().getExtraViewTitle(GfvApp.VIEW_PROPERTIES));
            selectorA[0] = selector;

            // 相同选区重复通知不应重建选择器
            view.updateSelection();
            app.getSelectionManager().updateSelection();
            return null;
        });

        onFx(() -> {
            GfvGuiManager gui = guiHolder[0];
            GfvPropertiesView view = gui.getPropertiesView();
            assertTrue(view.isObjectMode());
            assertSame(selectorA[0], view.getSelector(), "相同选区不应重建选择器");
            assertSame(selectorA[0], dialogHolder[0].getSelector());

            // 切换到另一个对象应重建对象属性选择器
            appHolder[0].getSelectionManager().setSelectedGeos(List.of(geoB[0]));
            return null;
        });

        onFx(() -> {
            GfvApp app = appHolder[0];
            GfvGuiManager gui = guiHolder[0];
            GfvPropertiesDialog dialog = dialogHolder[0];
            GfvPropertiesView view = gui.getPropertiesView();
            assertTrue(view.isObjectMode());
            PropertyView.TabbedPageSelector selectorB = view.getSelector();
            assertNotNull(selectorB);
            assertNotSame(selectorA[0], selectorB);
            assertSame(selectorB, dialog.getSelector());
            assertEquals(app.getLocalization().getMenu("Point"), selectorB.getTitle());

            // 清空选区应切回上次的设置页签
            app.getSelectionManager().setSelectedGeos(new ArrayList<>());
            return null;
        });

        onFx(() -> {
            GfvApp app = appHolder[0];
            GfvGuiManager gui = guiHolder[0];
            GfvPropertiesDialog dialog = dialogHolder[0];
            GfvPropertiesView view = gui.getPropertiesView();
            assertFalse(view.isObjectMode(), "清空选区后应切回设置模式");
            assertTrue(view.isDockShowing());
            PropertyView.TabbedPageSelector selector = view.getSelector();
            assertNotNull(selector);
            assertSame(selector, dialog.getSelector());
            assertEquals(app.getLocalization().getMenu("Settings"), selector.getTitle());
            assertEquals(app.getLocalization().getMenu("DrawingPad"),
                    selector.getTabTitles().get(selector.getSelectedTabIndex()));
            assertEquals(selector.getTitle() + " - " + app.getLocalization().getMenu("DrawingPad"),
                    gui.getGfvLayout().getExtraViewTitle(GfvApp.VIEW_PROPERTIES));
            assertEquals(1, gui.getOpenPropertyDialogCount());
            assertFalse(dialog.isClosed());

            dialog.close();
            assertEquals(0, gui.getOpenPropertyDialogCount());
            assertFalse(gui.showView(GfvApp.VIEW_PROPERTIES));
            return null;
        });
    }

    @Test
    void explicitSettingsAndObjectEntriesKeepPriorityUntilSelectionChanges() throws Exception {
        GfvApp[] appHolder = new GfvApp[1];
        GfvGuiManager[] guiHolder = new GfvGuiManager[1];
        GfvPropertiesDialog[] dialogHolder = new GfvPropertiesDialog[1];
        GeoElement[] geoA = new GeoElement[1];
        GeoElement[] geoB = new GeoElement[1];

        onFx(() -> {
            GfvApp app = new GfvApp();
            GfvGuiManager gui = app.getGfvGuiManager();
            app.getKernel().getAlgebraProcessor().processAlgebraCommand("A=(1,2)", false);
            app.getKernel().getAlgebraProcessor().processAlgebraCommand("B=(3,4)", false);
            geoA[0] = app.getKernel().lookupLabel("A");
            geoB[0] = app.getKernel().lookupLabel("B");
            assertNotNull(geoA[0]);
            assertNotNull(geoB[0]);
            appHolder[0] = app;
            guiHolder[0] = gui;

            GfvPropertiesDialog dialog = gui.showPropertiesForGeos(List.of(geoA[0]),
                    OptionType.OBJECTS);
            assertNotNull(dialog);
            dialogHolder[0] = dialog;
            GfvPropertiesView view = gui.getPropertiesView();
            assertTrue(view.isObjectMode());
            assertEquals(1, gui.getOpenPropertyDialogCount());

            // 显式设置入口即便已有选中对象也应先显示设置页
            GfvPropertiesDialog settingsDialog = gui.showSettingsDialog(OptionType.EUCLIDIAN);
            assertNotNull(settingsDialog);
            assertSame(dialog, settingsDialog, "统一停靠应复用同一句柄");
            assertFalse(view.isObjectMode());
            assertEquals(app.getLocalization().getMenu("Settings"),
                    view.getSelector().getTitle());
            assertEquals(app.getLocalization().getMenu("DrawingPad"),
                    view.getSelector().getTabTitles()
                            .get(view.getSelector().getSelectedTabIndex()));
            assertEquals(1, gui.getOpenPropertyDialogCount());

            // 同一选区的刷新不应立刻覆盖显式设置模式
            view.updateSelection();
            app.getSelectionManager().updateSelection();
            return null;
        });

        onFx(() -> {
            GfvGuiManager gui = guiHolder[0];
            GfvPropertiesView view = gui.getPropertiesView();
            assertFalse(view.isObjectMode(), "显式设置模式不应被未变化的选区覆盖");
            assertEquals(guiHolder[0].getGfvApp().getLocalization().getMenu("Settings"),
                    view.getSelector().getTitle());

            // 显式对象属性入口应切回对象模式
            GfvPropertiesDialog objectDialog = gui.showPropertiesForGeos(List.of(geoB[0]),
                    OptionType.OBJECTS);
            assertNotNull(objectDialog);
            assertTrue(view.isObjectMode());
            assertFalse(objectDialog.isClosed());
            assertEquals(guiHolder[0].getGfvApp().getLocalization().getMenu("Point"),
                    objectDialog.getSelector().getTitle());
            assertEquals(1, gui.getOpenPropertyDialogCount());

            // 选区实际变化后按自动规则切换
            appHolder[0].getSelectionManager().setSelectedGeos(List.of(geoA[0]));
            return null;
        });

        onFx(() -> {
            GfvApp app = appHolder[0];
            GfvGuiManager gui = guiHolder[0];
            GfvPropertiesView view = gui.getPropertiesView();
            assertTrue(view.isObjectMode(), "选区变化后应显示新选中的对象属性");
            assertEquals(app.getLocalization().getMenu("Point"), view.getSelector().getTitle());
            assertEquals(1, gui.getOpenPropertyDialogCount());
            assertFalse(dialogHolder[0].isClosed());

            // 选区清空后 showPropertiesForSelection 应显示设置
            app.getSelectionManager().setSelectedGeos(new ArrayList<>());
            gui.showPropertiesForSelection();
            assertFalse(view.isObjectMode());
            assertEquals(app.getLocalization().getMenu("Settings"),
                    view.getSelector().getTitle());
            assertTrue(gui.showView(GfvApp.VIEW_PROPERTIES));
            dialogHolder[0].close();
            assertEquals(0, gui.getOpenPropertyDialogCount());
            assertFalse(gui.showView(GfvApp.VIEW_PROPERTIES));
            return null;
        });
    }

    @Test
    void mainStageLayoutAndViewHooksWorkForDockedMode() throws Exception {
        onFx(() -> {
            GfvApp app = new GfvApp();
            Stage stage = new Stage();
            GfvFrame frame = new GfvFrame(app, stage);
            GfvGuiManager gui = app.getGfvGuiManager();
            app.getKernel().getAlgebraProcessor().processAlgebraCommand("A=(1,2)", false);
            GeoElement point = app.getKernel().lookupLabel("A");
            assertNotNull(point);

            GfvPropertiesDialog dialog = gui.showSettingsDialog(OptionType.EUCLIDIAN);
            assertNotNull(dialog);
            assertSame(stage, gui.getStage());
            assertSame(stage, dialog.getStage());
            dialog.close();
            assertFalse(gui.showView(GfvApp.VIEW_PROPERTIES));

            // setShowView(true) 与 DialogManager 语义一致: 无选区设置, 有选区对象属性
            gui.setShowView(true, GfvApp.VIEW_PROPERTIES);
            assertTrue(gui.showView(GfvApp.VIEW_PROPERTIES));
            assertFalse(gui.getPropertiesView().isObjectMode());
            assertEquals(1, gui.getOpenPropertyDialogCount());
            gui.setShowView(false, GfvApp.VIEW_PROPERTIES);
            assertFalse(gui.showView(GfvApp.VIEW_PROPERTIES));
            assertEquals(0, gui.getOpenPropertyDialogCount());

            app.getSelectionManager().setSelectedGeos(List.of(point));
            gui.setShowView(true, GfvApp.VIEW_PROPERTIES);
            assertTrue(gui.showView(GfvApp.VIEW_PROPERTIES));
            assertTrue(gui.getPropertiesView().isObjectMode());
            assertEquals(1, gui.getOpenPropertyDialogCount());

            // attach/detach 生命周期复用同一停靠视图
            gui.detachPropertiesView();
            assertFalse(gui.showView(GfvApp.VIEW_PROPERTIES));
            assertEquals(0, gui.getOpenPropertyDialogCount());
            assertNotNull(gui.getPropertiesView());

            gui.attachPropertiesView();
            assertTrue(gui.showView(GfvApp.VIEW_PROPERTIES));
            assertTrue(gui.getPropertiesView().isObjectMode());
            assertNotNull(frame.getStage());
            gui.detachPropertiesView();
            assertFalse(gui.showView(GfvApp.VIEW_PROPERTIES));
            stage.close();
            return null;
        });
    }

    // 在 JavaFX 线程执行任务并将异常传回测试线程
    private static <T> T onFx(Supplier<T> supplier) throws Exception {
        if (Platform.isFxApplicationThread()) {
            return supplier.get();
        }
        AtomicReference<T> result = new AtomicReference<>();
        AtomicReference<Throwable> failure = new AtomicReference<>();
        CountDownLatch latch = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                result.set(supplier.get());
            } catch (Throwable error) {
                failure.set(error);
            } finally {
                latch.countDown();
            }
        });
        assertTrue(latch.await(30, TimeUnit.SECONDS), "等待 JavaFX 线程执行超时");
        Throwable error = failure.get();
        if (error != null) {
            throw new AssertionError("JavaFX 线程执行失败", error);
        }
        return result.get();
    }
}
