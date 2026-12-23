package com.bingbaihanji.gfv.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.bingbaihanji.geo.common.main.OptionType;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.gui.property.GfvPropertiesDialog;
import com.bingbaihanji.gfv.i18n.I18nUtil;

import javafx.application.Platform;

/**
 * GfvGuiManager 拆分后的协作类构造与核心委派测试.
 */
class GfvGuiManagerSplitTest {

    // 启动 JavaFX 工具包并保持线程存活, 供同 JVM 后续测试类复用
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
    void fileWorkflowDelegatesRecentFilesAndWindowPreferences() throws Exception {
        onFx(() -> {
            GfvApp app = new GfvApp();
            GfvGuiManager gui = app.getGfvGuiManager();
            assertNotNull(gui);

            File f1 = new File("recent-1.ggb");
            File f2 = new File("recent-2.ggb");
            File f3 = new File("recent-3.ggb");
            File f4 = new File("recent-4.ggb");
            File f5 = new File("recent-5.ggb");
            File f6 = new File("recent-6.ggb");
            File f7 = new File("recent-7.ggb");
            File f8 = new File("recent-8.ggb");
            File f9 = new File("recent-9.ggb");
            List<File> files = new ArrayList<>(Arrays.asList(
                    null, f1, f2, f1, f3, f4, f5, f6, f7, f8, f9));
            gui.setRecentFilesFromPreferences(files);
            List<File> recent = gui.getRecentFiles();
            assertEquals(8, recent.size(), "最近文件应截断到上限 8");
            assertEquals(Arrays.asList(f1, f2, f3, f4, f5, f6, f7, f8), recent,
                    "最近文件应去重并保持原有顺序");

            assertEquals(1260, gui.getPreferredWindowWidth());
            assertEquals(920, gui.getPreferredWindowHeight());
            gui.setPreferredWindowSize(399, 299);
            assertEquals(1260, gui.getPreferredWindowWidth(), "低于下限的宽度应被忽略");
            assertEquals(920, gui.getPreferredWindowHeight(), "低于下限的高度应被忽略");
            gui.setPreferredWindowSize(400, 300);
            assertEquals(400, gui.getPreferredWindowWidth());
            assertEquals(300, gui.getPreferredWindowHeight());
            gui.setPreferredWindowSize(1280, 800);
            assertEquals(1280, gui.getPreferredWindowWidth());
            assertEquals(800, gui.getPreferredWindowHeight());

            GfvViewCoordinator coordinator = new GfvViewCoordinator(app, gui);
            GfvFileWorkflow workflow = new GfvFileWorkflow(app, gui, coordinator);
            assertTrue(workflow.getRecentFiles().isEmpty(), "新协作者应持有独立最近文件列表");
            assertEquals(1260, workflow.getPreferredWindowWidth());
            assertEquals(920, workflow.getPreferredWindowHeight());
            File directory = new File("recent-dir");
            workflow.setLastDirectory(directory);
            assertEquals(directory, workflow.getLastDirectory());
            assertNotNull(new GfvExportActions(app, gui, workflow));
            assertNotNull(new GfvImageActions(app, gui, workflow));
            return null;
        });
    }

    @Test
    void viewCoordinatorDelegatesVisibilityQueriesAndTitles() throws Exception {
        onFx(() -> {
            GfvApp app = new GfvApp();
            GfvGuiManager gui = app.getGfvGuiManager();
            assertNotNull(gui);

            assertTrue(gui.showView(GfvApp.VIEW_ALGEBRA), "默认应显示代数区");
            assertTrue(gui.showView(GfvApp.VIEW_EUCLIDIAN), "默认应显示绘图区");
            assertFalse(gui.showView(GfvApp.VIEW_SPREADSHEET));
            assertFalse(gui.showView(GfvApp.VIEW_CAS));
            assertFalse(gui.showView(GfvApp.VIEW_CONSTRUCTION_PROTOCOL));
            assertFalse(gui.showView(GfvApp.VIEW_PROBABILITY_CALCULATOR));
            assertFalse(gui.showView(GfvApp.VIEW_DATA_ANALYSIS));
            assertFalse(gui.showView(GfvApp.VIEW_EUCLIDIAN3D));
            assertFalse(gui.showView(987654), "未知视图编号应返回 false");

            assertTrue(gui.isAlgebraViewVisible());
            assertTrue(gui.hasAlgebraView());
            assertTrue(gui.isStyleBarVisible());
            gui.setStyleBarVisible(false);
            assertFalse(gui.isStyleBarVisible());
            gui.setStyleBarVisible(true);
            assertTrue(gui.isStyleBarVisible());

            assertFalse(gui.isInputHelpVisible());
            gui.setInputHelpVisible(true);
            assertTrue(gui.isInputHelpVisible());
            gui.setInputHelpVisible(false);
            assertFalse(gui.isInputHelpVisible());

            gui.setShowView(false, GfvApp.VIEW_ALGEBRA);
            assertFalse(gui.showView(GfvApp.VIEW_ALGEBRA));
            assertFalse(gui.isAlgebraViewVisible());
            gui.setAlgebraViewVisible(true);
            assertTrue(gui.showView(GfvApp.VIEW_ALGEBRA));
            assertTrue(gui.isAlgebraViewVisible());
            gui.detachAlgebraView();
            gui.attachAlgebraView();

            assertNull(gui.getSpreadsheetView());
            assertNull(gui.getGfvCasView());
            assertNull(gui.getGfvConstructionProtocolView());
            assertNull(gui.getGfvProbabilityView());
            assertNull(gui.getGfvDataAnalysisView());
            assertNull(gui.getGfvEuclidian3DView());
            assertFalse(gui.hasSpreadsheetView());
            assertFalse(gui.hasCasView());
            assertFalse(gui.hasProbabilityCalculator());
            assertFalse(gui.hasDataAnalysisView());
            assertFalse(gui.isUsingConstructionProtocol());
            assertNull(gui.getCasView());
            assertNull(gui.getProbabilityCalculator());
            assertNull(gui.getDataAnalysisView());
            assertNull(gui.getConstructionProtocolView());

            gui.updateApplicationLayout();
            gui.applyAlgebraViewSettings();
            gui.updateSpreadsheetColumnWidths();
            gui.scrollSpreadsheetToCell(null, null);
            gui.updateConstructionProtocol();

            GfvViewCoordinator coordinator = new GfvViewCoordinator(app, gui);
            assertEquals(app.getLocalization().getMenu("Spreadsheet"),
                    coordinator.extraViewTitle(GfvApp.VIEW_SPREADSHEET));
            assertEquals(app.getLocalization().getMenu("CAS"),
                    coordinator.extraViewTitle(GfvApp.VIEW_CAS));
            assertEquals(app.getLocalization().getMenu("GraphicsView3D"),
                    coordinator.extraViewTitle(GfvApp.VIEW_EUCLIDIAN3D));
            assertEquals("", coordinator.extraViewTitle(GfvApp.VIEW_EUCLIDIAN),
                    "非扩展视图编号应返回空标题");
            assertFalse(coordinator.containsVisible3DGeo());
            assertFalse(coordinator.showView(GfvApp.VIEW_EUCLIDIAN3D));
            return null;
        });
    }

    @Test
    void dialogAndUiRefreshDelegatesWorkOnFxThread() throws Exception {
        onFx(() -> {
            GfvApp app = new GfvApp();
            GfvGuiManager gui = app.getGfvGuiManager();
            assertNotNull(gui);

            assertEquals(0, gui.getOpenPropertyDialogCount());
            assertNull(gui.getLastPropertyDialog());
            gui.closeAllPropertyDialogs();
            gui.closeAllDialogs();
            assertTrue(gui.noMenusOpen());

            GfvPropertiesDialog settingsDialog = gui.showSettingsDialog(OptionType.EUCLIDIAN);
            assertNotNull(settingsDialog, "设置对话框应在 JavaFX 线程打开");
            assertEquals(1, gui.getOpenPropertyDialogCount());
            assertEquals(settingsDialog, gui.getLastPropertyDialog());
            assertTrue(gui.hasPropertiesView(), "属性停靠视图应已创建");
            assertNotNull(gui.getPropertiesView());
            assertFalse(gui.getPropertiesView().isObjectMode());
            assertNotNull(settingsDialog.getSelector());
            assertTrue(gui.showView(GfvApp.VIEW_PROPERTIES), "设置停靠页签应显示");
            settingsDialog.close();
            assertTrue(settingsDialog.isClosed());
            assertFalse(gui.showView(GfvApp.VIEW_PROPERTIES));
            assertEquals(0, gui.getOpenPropertyDialogCount());
            assertNull(gui.getLastPropertyDialog());

            // 隐藏状态下的属性视图钩子应安全无副作用
            gui.updatePropertiesView();
            gui.updatePropertiesViewStylebar();
            gui.mousePressedForPropertiesView();
            gui.mouseReleasedForPropertiesView(false);
            gui.getPropertiesView().updatePropertiesView();
            assertFalse(gui.showView(GfvApp.VIEW_PROPERTIES));

            gui.notifySettingsSaved(true);
            assertEquals(app.getLocalization().getMenu("Settings.Save") + " ✓",
                    gui.getGfvLayout().getStatusLabel().getText());
            gui.notifySettingsSaved(false);
            assertEquals(app.getLocalization().getMenu("Error") + " ✗",
                    gui.getGfvLayout().getStatusLabel().getText());

            gui.updateFonts();
            gui.onLanguageChanged();
            assertEquals(I18nUtil.getString("status.ready"),
                    gui.getGfvLayout().getStatusLabel().getText());

            GfvViewCoordinator coordinator = new GfvViewCoordinator(app, gui);
            GfvDialogActions dialogActions = new GfvDialogActions(app, gui);
            GfvUiRefreshCoordinator refresh = new GfvUiRefreshCoordinator(app, gui, coordinator);
            assertNotNull(dialogActions);
            assertNotNull(refresh);
            assertEquals(0, dialogActions.getOpenPropertyDialogCount());
            refresh.updateFonts();
            refresh.notifySettingsSaved(true);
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
