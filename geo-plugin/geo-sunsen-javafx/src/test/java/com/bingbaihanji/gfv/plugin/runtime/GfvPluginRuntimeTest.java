package com.bingbaihanji.gfv.plugin.runtime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.jar.JarOutputStream;
import java.util.zip.ZipEntry;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.bingbaihanji.gfv.plugin.api.GfvCommandResult;
import com.bingbaihanji.gfv.plugin.api.GfvDrawingApi;
import com.bingbaihanji.gfv.plugin.api.GfvMenuIds;
import com.bingbaihanji.gfv.plugin.api.GfvObjectInfo;
import com.bingbaihanji.gfv.plugin.api.GfvPluginHost;
import com.bingbaihanji.gfv.plugin.api.GfvViewPresentation;
import com.bingbaihanji.gfv.plugin.fixture.FixtureMenuExtension;
import com.bingbaihanji.gfv.plugin.fixture.FixturePlugin;
import com.bingbaihanji.gfv.plugin.fixture.FixtureViewExtension;
import com.bingbaihanji.gfv.plugin.fixture.FixtureWindowViewExtension;
import com.bingbaihanji.gfv.plugin.spi.GfvViewHost;
import com.bingbaihanji.sunsen.api.PluginState;
import com.bingbaihanji.sunsen.api.SunsenVersion;

import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuBar;
import javafx.scene.control.MenuItem;
import javafx.stage.Window;

/**
 * 测试 GFV 插件运行时的插件加载, 菜单扩展与视图扩展流程.
 */
class GfvPluginRuntimeTest {

    // 测试插件 ID
    private static final String PLUGIN_ID = "com.bingbaihanji.gfv.plugin.fixture";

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
    void loadsFixturePluginAndSupportsMenusAndViews() throws Exception {
        Path pluginsDir = Files.createTempDirectory("gfv-plugin-runtime-test");
        Path jarPath = pluginsDir.resolve("gfv-fixture-plugin.jar");
        packageFixturePlugin(jarPath);

        StubDrawingApi drawingApi = new StubDrawingApi();
        TestViewHost viewHost = new TestViewHost();
        GfvPluginRuntime runtime = new GfvPluginRuntime(pluginsDir, drawingApi, viewHost);
        runtime.start();
        try {
            assertTrue(runtime.isStarted());
            assertTrue(runtime.getLoadErrors().isEmpty(), () -> "插件应无加载错误: " + runtime.getLoadErrors());
            assertEquals(PluginState.ACTIVE, runtime.getPluginManager().getPluginState(PLUGIN_ID));
            assertTrue(GfvPluginRuntime.current().isPresent());
            assertSame(runtime, GfvPluginRuntime.current().orElseThrow());
            assertSame(runtime, GfvPluginHost.api());
            assertSame(drawingApi, runtime.drawing());

            Path workDir = pluginsDir.resolve(PLUGIN_ID);
            assertEquals("initialized", Files.readString(workDir.resolve("initialized.txt"), StandardCharsets.UTF_8));
            assertEquals("started:true", Files.readString(workDir.resolve("started.txt"), StandardCharsets.UTF_8));

            // 测试绘图 API 委托
            GfvCommandResult commandResult = runtime.drawing().evalCommand("A=(1,2)");
            assertTrue(commandResult.success());
            assertEquals(List.of("A"), commandResult.labels());
            assertEquals(List.of("A=(1,2)"), drawingApi.commands);

            // 在 JavaFX 线程应用菜单扩展并触发菜单项打开视图
            onFx(() -> {
                MenuBar menuBar = new MenuBar();
                Menu tools = new Menu("Tools");
                runtime.applyMenuExtensions(menuBar, Map.of(GfvMenuIds.TOOLS, tools), () -> {
                });
                MenuItem action = tools.getItems().stream()
                        .filter(item -> FixtureMenuExtension.TOOLS_ITEM_ID.equals(item.getId()))
                        .findFirst()
                        .orElse(null);
                assertNotNull(action, "菜单扩展应向工具菜单添加菜单项");
                Menu custom = menuBar.getMenus().stream()
                        .filter(menu -> FixtureMenuExtension.CUSTOM_MENU_ID.equals(menu.getId()))
                        .findFirst()
                        .orElse(null);
                assertNotNull(custom, "菜单扩展应能创建顶层自定义菜单");
                assertTrue(custom.getItems().stream()
                        .anyMatch(item -> FixtureMenuExtension.CUSTOM_ITEM_ID.equals(item.getId())));
                action.fire();
                return null;
            });

            assertEquals(1, viewHost.calls.size());
            ViewCall firstCall = viewHost.calls.get(0);
            assertEquals("fixture.view.id", firstCall.viewId());
            assertEquals("Fixture View", firstCall.title());
            assertEquals(GfvViewPresentation.EXTRA_TAB, firstCall.presentation());
            Label label = assertInstanceOf(Label.class, firstCall.content());
            assertEquals("Fixture View Content", label.getText());
            assertTrue(runtime.isViewShowing("fixture.view.id"));

            // 重复打开复用缓存节点
            assertTrue(runtime.showView("fixture.view.id"));
            assertEquals(2, viewHost.calls.size());
            assertSame(firstCall.content(), viewHost.calls.get(1).content());

            // 独立窗口视图呈现方式
            assertTrue(runtime.showView("fixture.window.view.id"));
            assertEquals(3, viewHost.calls.size());
            assertEquals(GfvViewPresentation.WINDOW, viewHost.calls.get(2).presentation());
            assertEquals("Fixture Window", viewHost.calls.get(2).title());

            assertFalse(runtime.showView("missing.view.id"));
            runtime.hideView("fixture.view.id");
            assertFalse(runtime.isViewShowing("fixture.view.id"));
        } finally {
            runtime.close();
        }

        assertTrue(GfvPluginHost.current().isEmpty(), "关闭后应卸载宿主 API");
        assertTrue(GfvPluginRuntime.current().isEmpty(), "关闭后应清空运行时引用");
        assertEquals(1, viewHost.closeAllCount);
        Path workDir = pluginsDir.resolve(PLUGIN_ID);
        assertEquals("stopped", Files.readString(workDir.resolve("stopped.txt"), StandardCharsets.UTF_8));
    }

    /**
     * 打包测试插件类与插件描述文件为 JAR.
     *
     * @param jarPath 目标 JAR 路径
     * @throws IOException 打包失败
     */
    private static void packageFixturePlugin(Path jarPath) throws IOException {
        String pluginJson = "{\n"
                + "  \"id\": \"" + PLUGIN_ID + "\",\n"
                + "  \"name\": \"GFV Fixture Plugin\",\n"
                + "  \"version\": \"1.0.0\",\n"
                + "  \"apiVersion\": \"" + SunsenVersion.API_VERSION + "\",\n"
                + "  \"mainClass\": \"" + FixturePlugin.class.getName() + "\",\n"
                + "  \"packagePrefixes\": [\"com.bingbaihanji.gfv.plugin.fixture\"]\n"
                + "}\n";
        List<Class<?>> classes = List.of(
                FixturePlugin.class,
                FixtureMenuExtension.class,
                FixtureViewExtension.class,
                FixtureWindowViewExtension.class);
        try (JarOutputStream out = new JarOutputStream(Files.newOutputStream(jarPath))) {
            addEntry(out, "META-INF/plugin.json", pluginJson.getBytes(StandardCharsets.UTF_8));
            for (Class<?> type : classes) {
                String path = type.getName().replace('.', '/') + ".class";
                try (InputStream in = type.getClassLoader().getResourceAsStream(path)) {
                    assertNotNull(in, () -> "无法读取测试类资源: " + path);
                    addEntry(out, path, in.readAllBytes());
                }
            }
        }
    }

    /**
     * 向 JAR 写入单个条目.
     *
     * @param out JAR 输出流
     * @param name 条目路径
     * @param bytes 条目内容
     * @throws IOException 写入失败
     */
    private static void addEntry(JarOutputStream out, String name, byte[] bytes) throws IOException {
        ZipEntry entry = new ZipEntry(name);
        out.putNextEntry(entry);
        out.write(bytes);
        out.closeEntry();
    }

    /**
     * 在 JavaFX 线程执行任务并等待结果.
     *
     * @param task 任务
     * @param <T> 返回值类型
     * @return 任务结果
     * @throws Exception 执行或等待失败
     */
    private static <T> T onFx(Callable<T> task) throws Exception {
        FutureTask<T> future = new FutureTask<>(task);
        Platform.runLater(future);
        return future.get(10, TimeUnit.SECONDS);
    }

    /**
     * 测试用绘图 API 桩实现.
     */
    private static final class StubDrawingApi implements GfvDrawingApi {

        // 已执行的命令
        private final List<String> commands = new ArrayList<>();

        @Override
        public GfvCommandResult evalCommand(String command) {
            commands.add(command);
            return GfvCommandResult.ok(List.of("A"));
        }

        @Override
        public List<GfvObjectInfo> listObjects() {
            return List.of();
        }

        @Override
        public boolean deleteObject(String label) {
            return false;
        }

        @Override
        public void clearConstruction() {
            // 测试桩无需处理
        }

        @Override
        public void setCoordSystem(double xmin, double xmax, double ymin, double ymax) {
            // 测试桩无需处理
        }

        @Override
        public void setAxesVisible(boolean xAxisVisible, boolean yAxisVisible) {
            // 测试桩无需处理
        }

        @Override
        public void setGridVisible(boolean visible) {
            // 测试桩无需处理
        }

        @Override
        public String exportPngBase64(double scale) {
            return "";
        }
    }

    /**
     * 测试用视图承载桩实现.
     */
    private static final class TestViewHost implements GfvViewHost {

        // 所有显示调用记录
        private final List<ViewCall> calls = new ArrayList<>();
        // 当前显示中的视图
        private final Map<String, ViewCall> active = new LinkedHashMap<>();
        // closeAllViews 调用次数
        private int closeAllCount;

        @Override
        public void showView(String viewId, String title, Node content, GfvViewPresentation presentation) {
            ViewCall call = new ViewCall(viewId, title, content, presentation);
            calls.add(call);
            active.put(viewId, call);
        }

        @Override
        public void hideView(String viewId) {
            active.remove(viewId);
        }

        @Override
        public boolean isViewShowing(String viewId) {
            return active.containsKey(viewId);
        }

        @Override
        public void closeAllViews() {
            active.clear();
            closeAllCount++;
        }

        @Override
        public Window getOwnerWindow() {
            return null;
        }
    }

    /**
     * 视图显示调用记录.
     *
     * @param viewId 视图标识
     * @param title 标题
     * @param content 内容节点
     * @param presentation 呈现方式
     */
    private record ViewCall(String viewId, String title, Node content, GfvViewPresentation presentation) {
    }
}
