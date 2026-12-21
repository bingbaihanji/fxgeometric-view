package com.bingbaihanji.gfv.gui.dialog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.bingbaihanji.geo.common.euclidian.EuclidianConstants;
import com.bingbaihanji.geo.common.gui.dialog.ToolCreationDialogModel;
import com.bingbaihanji.geo.common.gui.dialog.ToolManagerDialogModel;
import com.bingbaihanji.geo.common.jre.headless.AppCommon;
import com.bingbaihanji.geo.common.jre.headless.LocalizationCommon;
import com.bingbaihanji.geo.common.jre.headless.Utf8Control;
import com.bingbaihanji.geo.common.kernel.Kernel;
import com.bingbaihanji.geo.common.kernel.Macro;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.main.settings.config.AppConfigDefault;
import com.bingbaihanji.geo.ggbjdk.factories.GgbjdkAwtFactory;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.gui.GfvGuiManager;

import javafx.application.Platform;

/**
 * 新建/管理工具模型流程与三个工具对话框的构造/关闭测试.
 */
class GfvToolDialogTest {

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

    private static AppCommon newApp() {
        LocalizationCommon localization = new LocalizationCommon(2);
        localization.setResourceBundleControl(new Utf8Control());
        return new AppCommon(localization, new GgbjdkAwtFactory(), new AppConfigDefault());
    }

    @Test
    void toolCreationModelCreatesMacroAndSupportsListOrdering() {
        AppCommon app = newApp();
        Kernel kernel = app.getKernel();
        kernel.getAlgebraProcessor().processAlgebraCommand("A=(1,2)", false);
        kernel.getAlgebraProcessor().processAlgebraCommand("B=(3,4)", false);
        kernel.getAlgebraProcessor().processAlgebraCommand("s=Segment(A,B)", false);

        ToolCreationDialogModel model = new ToolCreationDialogModel(app, () -> {
            // 列表变更通知无需额外处理
        });
        model.initAddLists();
        assertTrue(model.getInputAddList().length >= 2, "输入候选应包含自由父对象");
        assertTrue(model.getOutputAddList().length >= 1, "输出候选应包含依赖对象");

        GeoElement pointA = kernel.lookupLabel("A");
        GeoElement pointB = kernel.lookupLabel("B");
        GeoElement segment = kernel.lookupLabel("s");
        assertNotNull(pointA);
        assertNotNull(pointB);
        assertNotNull(segment);

        model.addToInput(pointA);
        model.addToInput(pointB);
        model.addToOutput(segment);
        assertEquals(2, model.getInputList().length);
        assertEquals(1, model.getOutputList().length);

        ArrayList<Integer> indices = new ArrayList<>();
        indices.add(0);
        model.moveDown(indices, false);
        assertEquals(1, indices.get(0).intValue(), "下移后选中索引应同步到新位置");
        assertEquals(pointB, model.getInputList()[0]);
        model.moveUp(indices, false);
        assertEquals(0, indices.get(0).intValue(), "上移后选中索引应同步到新位置");
        assertEquals(pointA, model.getInputList()[0]);

        assertTrue(model.createTool(), "有效输入输出应能创建 Macro");
        assertTrue(model.finish(app, "MySegmentTool", "My Segment Tool", "Help text", false, ""));
        Macro macro = kernel.getMacro("MySegmentTool");
        assertNotNull(macro, "创建完成后内核应包含新宏");
        assertEquals("My Segment Tool", macro.getToolName());
        assertEquals("Help text", macro.getToolHelp());
        assertFalse(macro.isShowInToolBar());
        assertEquals(1, kernel.getMacroNumber());
    }

    @Test
    void finishReturnsFalseForIncompatibleOverwrite() {
        AppCommon app = newApp();
        Kernel kernel = app.getKernel();
        kernel.getAlgebraProcessor().processAlgebraCommand("A=(1,2)", false);
        kernel.getAlgebraProcessor().processAlgebraCommand("B=(3,4)", false);
        kernel.getAlgebraProcessor().processAlgebraCommand("s=Segment(A,B)", false);
        kernel.getAlgebraProcessor().processAlgebraCommand("m=Midpoint(A,B)", false);

        GeoElement pointA = kernel.lookupLabel("A");
        GeoElement pointB = kernel.lookupLabel("B");
        GeoElement segment = kernel.lookupLabel("s");
        GeoElement midpoint = kernel.lookupLabel("m");

        ToolCreationDialogModel first = new ToolCreationDialogModel(app, () -> {
            // 无需处理列表通知
        });
        first.addToInput(pointA);
        first.addToInput(pointB);
        first.addToOutput(segment);
        assertTrue(first.createTool());
        assertTrue(first.finish(app, "SameNameTool", "Original", "", false, ""));

        ToolCreationDialogModel second = new ToolCreationDialogModel(app, () -> {
            // 无需处理列表通知
        });
        second.addToInput(pointA);
        second.addToInput(pointB);
        second.addToOutput(midpoint);
        assertTrue(second.createTool());
        assertFalse(second.finish(app, "SameNameTool", "Replacement", "", false, ""),
                "输出类型不兼容时应拒绝覆盖");
        Macro original = kernel.getMacro("SameNameTool");
        assertNotNull(original);
        assertEquals("Original", original.getToolName());
    }

    @Test
    void toolManagerModelDeletesUnusedMacrosAndNotifiesToolbar() {
        AppCommon app = newApp();
        Kernel kernel = app.getKernel();
        Macro first = new Macro(kernel, "FirstTool");
        first.setToolName("First Tool");
        first.setShowInToolBar(true);
        kernel.addMacro(first);
        Macro second = new Macro(kernel, "SecondTool");
        second.setToolName("Second Tool");
        second.setShowInToolBar(false);
        kernel.addMacro(second);

        List<String> events = new ArrayList<>();
        ToolManagerDialogModel model = new ToolManagerDialogModel(app,
                new ToolManagerDialogModel.ToolManagerDialogListener() {
                    @Override
                    public void removeMacroFromToolbar(int mode) {
                        events.add("remove:" + mode);
                    }

                    @Override
                    public void refreshCustomToolsInToolBar() {
                        events.add("refresh");
                    }
                });

        List<Macro> selection = new ArrayList<>(Arrays.asList(first, second));
        boolean changed = model.deleteTools(selection);
        assertTrue(changed, "包含工具栏显示工具时应返回工具栏变更");
        assertEquals(2, model.getDeletedMacros().size());
        assertNull(kernel.getMacro("FirstTool"));
        assertNull(kernel.getMacro("SecondTool"));
        assertEquals(0, kernel.getMacroNumber());
        assertTrue(events.contains("remove:" + EuclidianConstants.MACRO_MODE_ID_OFFSET),
                "删除时应对应回调移除工具编号");
        assertEquals(2, events.stream().filter("refresh"::equals).count(),
                "每次删除后应通知刷新自定义工具");
        assertFalse(model.deleteTools(new ArrayList<>()), "空选择不应触发删除");
    }

    @Test
    void dialogsConstructAndCloseOnFxThread() throws Exception {
        onFx(() -> {
            GfvApp app = new GfvApp();
            GfvGuiManager gui = app.getGfvGuiManager();
            assertNotNull(gui, "GfvApp 应初始化 GUI 管理器");
            app.getKernel().getAlgebraProcessor().processAlgebraCommand("A=(1,2)", false);
            app.getKernel().getAlgebraProcessor().processAlgebraCommand("B=(3,4)", false);
            app.getKernel().getAlgebraProcessor().processAlgebraCommand("s=Segment(A,B)", false);

            GfvToolCreationDialog creation = new GfvToolCreationDialog(app, gui);
            assertTrue(creation.getStage().isShowing(), "新建工具对话框应显示");
            creation.getStage().close();
            assertFalse(creation.getStage().isShowing());

            GfvToolManagerDialog manager = new GfvToolManagerDialog(app, gui);
            assertTrue(manager.getStage().isShowing(), "管理工具对话框应显示");
            manager.getStage().close();

            GfvToolbarConfigDialog config = new GfvToolbarConfigDialog(app, gui);
            assertTrue(config.getStage().isShowing(), "自定义工具栏对话框应显示");
            config.getStage().close();

            GfvToolbarConfigDialog.show(app, gui);
            assertTrue(gui.getGfvDialogManager().getOpenDialogCount() >= 1,
                    "静态 show 入口应登记打开的对话框");
            gui.getGfvDialogManager().closeAll();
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
