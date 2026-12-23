package com.bingbaihanji.gfv.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.plugin.api.GfvMenuIds;

import javafx.application.Platform;
import javafx.event.Event;
import javafx.scene.control.CheckMenuItem;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;

/**
 * 测试 GFV 菜单栏图标, 结构顺序与 GeoGebra 语义对齐.
 */
class GfvMenuBarTest {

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

    /**
     * 校验各菜单项图标, 省略号, 快捷键与 GeoGebra 菜单顺序一致.
     *
     * @throws Exception 执行超时或失败
     */
    @Test
    void menuIconsAndStructureAlignWithGeoGebra() throws Exception {
        onFx(() -> {
            GfvApp app = new GfvApp();
            GfvGuiManager gui = app.getGfvGuiManager();
            GfvMenuBar bar = gui.getGfvMenuBar();
            assertNotNull(bar);
            Localization loc = app.getLocalization();

            // 最近文件条目使用 GeoGebra 文件图标
            gui.setRecentFilesFromPreferences(List.of(new File("sample.ggb")));
            List<Menu> menus = bar.getMenus();
            assertEquals(7, menus.size());
            assertEquals(GfvMenuIds.FILE, menus.get(0).getId());
            assertEquals(GfvMenuIds.EDIT, menus.get(1).getId());
            assertEquals(GfvMenuIds.VIEW, menus.get(2).getId());
            assertEquals(GfvMenuIds.OPTIONS, menus.get(3).getId());
            assertEquals(GfvMenuIds.TOOLS, menus.get(4).getId());
            assertEquals(GfvMenuIds.WINDOW, menus.get(5).getId());
            assertEquals(GfvMenuIds.HELP, menus.get(6).getId());

            // File: 新建窗口与新建区分图标, 打开/另存为/属性类菜单带省略号
            Menu file = menus.get(0);
            assertIcon(findItem(file, loc.getMenu("NewWindow")));
            assertNull(findItem(file, loc.getMenu("New")).getGraphic());
            Menu recent = findSubMenu(file, loc.getMenu("Recent"));
            assertEquals(1, recent.getItems().size());
            assertIcon(recent.getItems().get(0));
            assertIcon(findItem(file, loc.getMenu("Load") + "..."));
            assertIcon(findItem(file, loc.getMenu("Save")));
            assertEquals(loc.getMenu("SaveAs") + "...", findItem(file, loc.getMenu("SaveAs") + "...").getText());
            Menu export = findSubMenu(file, loc.getMenu("Export"));
            assertIcon(export);
            assertIcon(findItem(export, loc.getMenu("DrawingPadAsPicture") + " (PNG, SVG, PDF)..."));
            assertIcon(findItem(export, loc.getMenu("DrawingPadToClipboard")));
            assertIcon(findItem(file, loc.getMenu("PrintPreview")));
            MenuItem close = findItem(file, loc.getMenu("Close"));
            assertIcon(close);
            assertNull(findItem(file, loc.getMenu("Exit")), "File 菜单不应再使用退出文案");
            if (GfvMenuBar.isMacPlatform()) {
                assertEquals(new KeyCodeCombination(KeyCode.W, KeyCombination.SHORTCUT_DOWN),
                        close.getAccelerator());
            } else {
                assertEquals(new KeyCodeCombination(KeyCode.F4, KeyCombination.ALT_DOWN),
                        close.getAccelerator());
            }
            MenuItem closeAll = findItem(file, loc.getMenu("CloseAll"));
            assertNotNull(closeAll);
            assertNull(closeAll.getGraphic(), "全部关闭菜单项不应带图标");
            assertFalse(closeAll.isVisible(), "单窗口时不应显示全部关闭");
            assertNotNull(file.getOnShowing());
            file.getOnShowing().handle(new Event(Menu.ON_SHOWING));
            assertFalse(closeAll.isVisible());
            assertEquals(file.getItems().indexOf(close) + 1, file.getItems().indexOf(closeAll),
                    "全部关闭应紧跟在关闭之后");
            assertFalse(GfvMenuBar.shouldShowCloseAll(0));
            assertFalse(GfvMenuBar.shouldShowCloseAll(1));
            assertTrue(GfvMenuBar.shouldShowCloseAll(2));

            // Edit: 属性图标不再误用显示/隐藏眼睛图标, 未选中时隐藏选区相关项
            Menu edit = menus.get(1);
            assertIcon(findItem(edit, loc.getMenu("Undo")));
            assertIcon(findItem(edit, loc.getMenu("Redo")));
            assertIcon(findItem(edit, loc.getMenu("Cut")));
            assertIcon(findItem(edit, loc.getMenu("Copy")));
            assertIcon(findItem(edit, loc.getMenu("Paste")));
            assertIcon(findItem(edit, loc.getMenu("DrawingPadToClipboard")));
            MenuItem properties = findItem(edit, loc.getMenu("Properties") + "...");
            assertIcon(properties);
            assertIcon(findItem(edit, loc.getMenu("SelectAll")));
            MenuItem delete = findItem(edit, loc.getMenu("Delete"));
            assertIcon(delete);
            assertFalse(delete.isVisible());
            assertFalse(findItem(edit, loc.getMenu("ShowHide")).isVisible());
            assertFalse(findItem(edit, loc.getMenu("ShowHideLabels")).isVisible());
            assertFalse(findItem(edit, loc.getMenu("InvertSelection")).isVisible());
            assertFalse(findItem(edit, loc.getMenu("SelectAncestors")).isVisible());
            assertFalse(findItem(edit, loc.getMenu("SelectDescendants")).isVisible());
            assertTrue(properties.isDisable());

            // View: 视图开关带 GeoGebra 视图图标与快捷键, 并补上绘图区开关
            Menu view = menus.get(2);
            assertIcon(findItem(view, loc.getMenu("AlgebraWindow")));
            CheckMenuItem graphics = (CheckMenuItem) findItem(view, loc.getMenu("DrawingPad"));
            assertIcon(graphics);
            assertEquals(KeyCombination.keyCombination("Shortcut+Shift+1"), graphics.getAccelerator());
            CheckMenuItem spreadsheet = (CheckMenuItem) findItem(view, loc.getMenu("Spreadsheet"));
            assertIcon(spreadsheet);
            assertEquals(KeyCombination.keyCombination("Shortcut+Shift+S"), spreadsheet.getAccelerator());
            CheckMenuItem cas = (CheckMenuItem) findItem(view, loc.getMenu("CAS"));
            assertIcon(cas);
            assertEquals(KeyCombination.keyCombination("Shortcut+Shift+K"), cas.getAccelerator());
            CheckMenuItem view3d = (CheckMenuItem) findItem(view, loc.getMenu("GraphicsView3D"));
            assertIcon(view3d);
            assertEquals(KeyCombination.keyCombination("Shortcut+Shift+3"), view3d.getAccelerator());
            CheckMenuItem protocol = (CheckMenuItem) findItem(view, loc.getMenu("ConstructionProtocol"));
            assertIcon(protocol);
            assertEquals(KeyCombination.keyCombination("Shortcut+Shift+L"), protocol.getAccelerator());
            CheckMenuItem probability = (CheckMenuItem) findItem(view, loc.getMenu("ProbabilityCalculator"));
            assertIcon(probability);
            assertEquals(KeyCombination.keyCombination("Shortcut+Shift+P"), probability.getAccelerator());
            CheckMenuItem keyboard = (CheckMenuItem) findItem(view, loc.getMenu("Keyboard"));
            assertIcon(keyboard);
            CheckMenuItem inputBar = (CheckMenuItem) findItem(view, loc.getMenu("InputField"));
            assertIcon(inputBar);
            MenuItem layout = findItem(view, loc.getMenu("Layout") + "...");
            assertIcon(layout);
            assertIcon(findItem(view, loc.getMenu("Refresh")));
            List<String> viewTexts = view.getItems().stream()
                    .map(MenuItem::getText)
                    .toList();
            assertTrue(viewTexts.indexOf(loc.getMenu("Layout") + "...")
                    < viewTexts.indexOf(loc.getMenu("Refresh")),
                    "Layout 应位于刷新视图之前, 与 GeoGebra 一致");

            // View: 绘图区开关可切换布局可见性
            graphics.setSelected(false);
            graphics.fire();
            assertFalse(gui.showView(GfvApp.VIEW_EUCLIDIAN));
            CheckMenuItem restored = (CheckMenuItem) findItem(bar.getMenus().get(2), loc.getMenu("DrawingPad"));
            restored.setSelected(true);
            restored.fire();
            assertTrue(gui.showView(GfvApp.VIEW_EUCLIDIAN));

            // Options: 标签/字号/语言/高级/保存设置图标对齐
            Menu options = menus.get(3);
            assertNull(findSubMenu(options, loc.getMenu("Rounding")).getGraphic());
            assertIcon(findSubMenu(options, loc.getMenu("Labeling")));
            assertIcon(findSubMenu(options, loc.getMenu("FontSize")));
            assertIcon(findSubMenu(options, loc.getMenu("Language")));
            assertIcon(findItem(options, loc.getMenu("Advanced") + "..."));
            assertIcon(findItem(options, loc.getMenu("Settings.Save")));

            // Tools: 与 GeoGebra 一致在定制工具栏后分隔
            Menu tools = menus.get(4);
            assertIcon(findItem(tools, loc.getMenu("Toolbar.Customize") + "..."));
            assertIcon(findItem(tools, loc.getMenu("Tool.CreateNew") + "..."));
            assertIcon(findItem(tools, loc.getMenu("Tool.Manage") + "..."));
            assertEquals(4, tools.getItems().size());
            assertTrue(tools.getItems().get(1) instanceof SeparatorMenuItem);

            // Window: 新建窗口图标对齐
            Menu window = menus.get(5);
            assertIcon(findItem(window, loc.getMenu("NewWindow")));

            // Help: 保留单一关于项并带图标
            Menu help = menus.get(6);
            assertEquals(1, help.getItems().size());
            assertEquals(loc.getMenu("About"), help.getItems().get(0).getText());
            assertIcon(help.getItems().get(0));

            // Edit: 选中对象后恢复选区相关项
            app.getKernel().getAlgebraProcessor().processAlgebraCommand("A=(1,2)", false);
            GeoElement point = app.getKernel().lookupLabel("A");
            assertNotNull(point);
            app.getSelectionManager().addSelectedGeo(point);
            bar.updateSelection();
            Menu editWithSelection = bar.getMenus().get(1);
            MenuItem showHide = findItem(editWithSelection, loc.getMenu("ShowHide"));
            MenuItem deleteWithSelection = findItem(editWithSelection, loc.getMenu("Delete"));
            MenuItem ancestors = findItem(editWithSelection, loc.getMenu("SelectAncestors"));
            MenuItem descendants = findItem(editWithSelection, loc.getMenu("SelectDescendants"));
            MenuItem invert = findItem(editWithSelection, loc.getMenu("InvertSelection"));
            assertTrue(showHide.isVisible());
            assertFalse(showHide.isDisable());
            assertTrue(deleteWithSelection.isVisible());
            assertFalse(deleteWithSelection.isDisable());
            assertTrue(ancestors.isVisible());
            assertTrue(descendants.isVisible());
            assertTrue(invert.isVisible());
            assertFalse(invert.isDisable());
            return null;
        });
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
        return future.get(30, TimeUnit.SECONDS);
    }

    /**
     * 断言菜单项带有已成功加载的图标.
     *
     * @param item 菜单项
     */
    private static void assertIcon(MenuItem item) {
        assertNotNull(item, "菜单项不存在");
        assertNotNull(item.getGraphic(), () -> "缺少图标: " + item.getText());
        assertTrue(item.getGraphic() instanceof ImageView, () -> "图标类型错误: " + item.getText());
        ImageView view = (ImageView) item.getGraphic();
        assertNotNull(view.getImage(), () -> "图标加载失败: " + item.getText());
        assertFalse(view.getImage().isError(), () -> "图标资源异常: " + item.getText());
        assertTrue(view.getImage().getWidth() > 0, () -> "图标尺寸无效: " + item.getText());
    }

    /**
     * 在菜单及其子菜单中查找指定文案的菜单项.
     *
     * @param menu 父菜单
     * @param text 菜单文案
     * @return 找到的菜单项, 不存在时返回 null
     */
    private static MenuItem findItem(Menu menu, String text) {
        for (MenuItem item : menu.getItems()) {
            if (text.equals(item.getText())) {
                return item;
            }
            if (item instanceof Menu submenu) {
                MenuItem found = findItem(submenu, text);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    /**
     * 在菜单及其子菜单中查找指定文案的子菜单.
     *
     * @param menu 父菜单
     * @param text 子菜单文案
     * @return 找到的子菜单
     */
    private static Menu findSubMenu(Menu menu, String text) {
        MenuItem item = findItem(menu, text);
        assertNotNull(item, () -> "子菜单不存在: " + text);
        assertTrue(item instanceof Menu, () -> "不是子菜单: " + text);
        return (Menu) item;
    }
}
