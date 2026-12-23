package com.bingbaihanji.gfv.gui.property;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.bingbaihanji.geo.common.awt.GColor;
import com.bingbaihanji.geo.common.kernel.ConstructionDefaults;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.main.App.InputPosition;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.geo.common.main.OptionType;
import com.bingbaihanji.geo.common.properties.PropertyView;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.gui.GfvGuiManager;
import com.bingbaihanji.gfv.gui.GfvLayout;

import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ToggleButton;
import javafx.scene.image.ImageView;

/**
 * 统一属性视图模式图标条与布局/预设/代数区面板测试.
 */
class GfvPropertiesPanelsTest {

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
    void styleBarSwitchesPanelsAndLayoutDefaultsApplyRealSettings() throws Exception {
        onFx(() -> {
            GfvApp app = new GfvApp();
            GfvGuiManager gui = app.getGfvGuiManager();
            assertNotNull(gui);
            Localization loc = app.getLocalization();
            app.getKernel().getAlgebraProcessor().processAlgebraCommand("A=(1,2)", false);
            GeoElement point = app.getKernel().lookupLabel("A");
            assertNotNull(point);

            GfvPropertiesDialog dialog = gui.showSettingsDialog(OptionType.LAYOUT);
            assertNotNull(dialog);
            GfvPropertiesView view = gui.getPropertiesView();
            assertTrue(view.isDockShowing());
            assertTrue(view.isLayoutMode());
            assertFalse(view.isAdvancedMode());
            assertFalse(view.isDefaultsMode());
            assertFalse(view.isObjectMode());
            assertEquals(OptionType.LAYOUT, view.getSelectedOptionType());
            assertNull(view.getSelector());
            assertNull(dialog.getSelector());
            assertNotNull(view.getLayoutNode());
            String layoutTitle = loc.getMenu("Settings") + " - " + loc.getMenu("Layout");
            assertEquals(layoutTitle, view.getDockTitle());
            assertEquals(layoutTitle,
                    gui.getGfvLayout().getExtraViewTitle(GfvApp.VIEW_PROPERTIES));

            // 顶部图标条包含 GeoGebra desktop 的六个默认模式, 图标均可加载
            for (OptionType type : new OptionType[] {OptionType.OBJECTS, OptionType.EUCLIDIAN,
                    OptionType.LAYOUT, OptionType.DEFAULTS, OptionType.ALGEBRA,
                    OptionType.GLOBAL}) {
                ToggleButton button = view.getModeButton(type);
                assertNotNull(button, "缺少模式按钮: " + type);
                assertTrue(button.isVisible(), "默认应显示模式按钮: " + type);
                assertTrue(button.isManaged(), "默认应管理模式按钮: " + type);
                assertTrue(button.getGraphic() instanceof ImageView,
                        "模式按钮应包含图标: " + type);
                ImageView icon = (ImageView) button.getGraphic();
                assertNotNull(icon.getImage());
                assertFalse(icon.getImage().isError());
                assertNotNull(button.getTooltip());
            }
            assertTrue(view.getModeButton(OptionType.LAYOUT).isSelected());
            assertFalse(view.getModeButton(OptionType.GLOBAL).isSelected());
            // 未显示的视图对应按钮隐藏
            assertFalse(view.getModeButton(OptionType.SPREADSHEET).isVisible());
            assertFalse(view.getModeButton(OptionType.CAS).isVisible());
            assertFalse(view.getModeButton(OptionType.EUCLIDIAN2).isVisible());

            GfvLayoutSettingsPanel layoutPanel = view.getLayoutPanel();
            assertNotNull(layoutPanel);
            assertEquals(view.getLayoutNode(), layoutPanel.getNode());
            GfvLayout layout = gui.getGfvLayout();
            assertTrue(layoutPanel.getShowInputBarCheck().isSelected());
            assertTrue(layoutPanel.getInputBarBottomToggle().isSelected());
            assertTrue(layoutPanel.getShowInputHelpCheck().isSelected());
            assertTrue(layoutPanel.getShowToolbarCheck().isSelected());
            assertTrue(layoutPanel.getToolbarNorthToggle().isSelected());
            assertFalse(layoutPanel.getShowToolbarHelpCheck().isSelected());
            assertTrue(layoutPanel.getShowTitleBarCheck().isSelected());
            assertTrue(layoutPanel.getAllowStyleBarCheck().isSelected());

            // 指令栏显示与上下位置
            fireCheck(layoutPanel.getShowInputBarCheck(), false);
            assertFalse(app.showAlgebraInput());
            assertFalse(layoutPanel.getShowInputBarCheck().isSelected());
            assertTrue(layoutPanel.getInputBarTopToggle().isDisabled());
            assertTrue(layoutPanel.getInputBarBottomToggle().isDisabled());
            fireCheck(layoutPanel.getShowInputBarCheck(), true);
            assertTrue(app.showAlgebraInput());
            layoutPanel.getInputBarTopToggle().fire();
            assertTrue(layoutPanel.getInputBarTopToggle().isSelected());
            assertEquals(InputPosition.top, app.getInputPosition());
            layoutPanel.getInputBarBottomToggle().fire();
            assertEquals(InputPosition.bottom, app.getInputPosition());
            fireCheck(layoutPanel.getShowInputHelpCheck(), false);
            assertFalse(app.showInputHelpToggle());
            fireCheck(layoutPanel.getShowInputHelpCheck(), true);
            assertTrue(app.showInputHelpToggle());

            // 工具栏显示, 帮助与四方向停靠
            fireCheck(layoutPanel.getShowToolbarHelpCheck(), true);
            assertTrue(app.isShowToolBarHelp());
            layoutPanel.getToolbarWestToggle().fire();
            assertEquals(GfvApp.TOOLBAR_POSITION_WEST, app.getToolbarPosition());
            assertTrue(layoutPanel.getToolbarWestToggle().isSelected());
            assertFalse(layoutPanel.getToolbarNorthToggle().isSelected());
            layoutPanel.getToolbarSouthToggle().fire();
            assertEquals(GfvApp.TOOLBAR_POSITION_SOUTH, app.getToolbarPosition());
            layoutPanel.getToolbarNorthToggle().fire();
            assertEquals(GfvApp.TOOLBAR_POSITION_NORTH, app.getToolbarPosition());
            fireCheck(layoutPanel.getShowToolbarCheck(), false);
            assertFalse(app.showToolBar());
            assertFalse(layout.isToolbarVisible());
            assertTrue(layoutPanel.getToolbarNorthToggle().isDisabled());
            assertTrue(layoutPanel.getToolbarEastToggle().isDisabled());
            fireCheck(layoutPanel.getShowToolbarCheck(), true);
            assertTrue(app.showToolBar());
            assertTrue(layout.isToolbarVisible());

            // 标题栏与样式栏
            fireCheck(layoutPanel.getShowTitleBarCheck(), false);
            assertFalse(app.getSettings().getLayout().showTitleBar());
            fireCheck(layoutPanel.getShowTitleBarCheck(), true);
            assertTrue(app.getSettings().getLayout().showTitleBar());
            fireCheck(layoutPanel.getAllowStyleBarCheck(), false);
            assertFalse(layout.isStyleBarVisible());
            assertFalse(app.getSettings().getLayout().isAllowingStyleBar());
            fireCheck(layoutPanel.getAllowStyleBarCheck(), true);
            assertTrue(layout.isStyleBarVisible());
            assertTrue(app.getSettings().getLayout().isAllowingStyleBar());

            // 布局模式下选区变化不应自动切走
            app.getSelectionManager().setSelectedGeos(List.of(point));
            view.updatePropertiesView();
            view.updateSelection();
            assertTrue(view.isLayoutMode(), "布局模式遇到选区变化应保持当前页");
            assertFalse(view.isObjectMode());

            // 通过图标条切换到预设面板
            view.getModeButton(OptionType.DEFAULTS).fire();
            assertTrue(view.isDefaultsMode());
            assertFalse(view.isLayoutMode());
            assertEquals(OptionType.DEFAULTS, view.getSelectedOptionType());
            assertNull(view.getSelector());
            assertNotNull(view.getDefaultsNode());
            assertTrue(view.getModeButton(OptionType.DEFAULTS).isSelected());
            assertFalse(view.getModeButton(OptionType.LAYOUT).isSelected());
            String defaultsTitle = loc.getMenu("Settings") + " - " + loc.getMenu("Defaults");
            assertEquals(defaultsTitle, view.getDockTitle());
            assertEquals(defaultsTitle,
                    gui.getGfvLayout().getExtraViewTitle(GfvApp.VIEW_PROPERTIES));

            GfvDefaultsSettingsPanel defaultsPanel = view.getDefaultsPanel();
            assertNotNull(defaultsPanel);
            assertEquals(view.getDefaultsNode(), defaultsPanel.getNode());
            assertEquals(20, defaultsPanel.getTree().getRoot().getChildren().size());
            assertEquals(loc.getMenu("ApplyToSelectedObjects"),
                    defaultsPanel.getApplyButton().getText());
            PropertyView.TabbedPageSelector defaultsSelector = defaultsPanel.getCurrentSelector();
            assertNotNull(defaultsSelector, "预设面板应显示默认对象属性");
            assertFalse(defaultsSelector.getTabTitles().isEmpty());
            for (String title : defaultsSelector.getTabTitles()) {
                assertFalse(title == null || title.isEmpty());
            }
            // 预设树中每个对象类别都应能生成默认对象属性面板
            for (javafx.scene.control.TreeItem<String> category : defaultsPanel.getTree()
                    .getRoot().getChildren()) {
                defaultsPanel.getTree().getSelectionModel().select(category);
                assertNotNull(defaultsPanel.getCurrentSelector(),
                        "预设节点应生成属性面板: " + category.getValue());
                for (javafx.scene.control.TreeItem<String> child : category.getChildren()) {
                    defaultsPanel.getTree().getSelectionModel().select(child);
                    assertNotNull(defaultsPanel.getCurrentSelector(),
                            "预设子节点应生成属性面板: " + child.getValue());
                }
            }
            // 恢复自由点节点供后续应用默认样式检查
            for (javafx.scene.control.TreeItem<String> category : defaultsPanel.getTree()
                    .getRoot().getChildren()) {
                if (loc.getMenu("Point").equals(category.getValue())) {
                    defaultsPanel.getTree().getSelectionModel().select(category.getChildren().get(0));
                    break;
                }
            }

            // 预设模式下选区变化同样保持当前页
            app.getSelectionManager().setSelectedGeos(List.of(point));
            view.updatePropertiesView();
            assertTrue(view.isDefaultsMode());

            // 应用于所选对象: 修改后的点颜色应恢复为默认自由点颜色
            point.setObjColor(GColor.newColor(255, 0, 0));
            assertFalse(point.getObjectColor()
                    .equals(app.getKernel().getConstruction().getConstructionDefaults()
                            .getDefaultGeo(ConstructionDefaults.DEFAULT_POINT_FREE).getObjectColor()));
            defaultsPanel.getApplyButton().fire();
            assertTrue(point.getObjectColor()
                    .equals(app.getKernel().getConstruction().getConstructionDefaults()
                            .getDefaultGeo(ConstructionDefaults.DEFAULT_POINT_FREE).getObjectColor()));

            // 通过图标条切换到代数区面板
            view.getModeButton(OptionType.ALGEBRA).fire();
            assertFalse(view.isDefaultsMode());
            assertFalse(view.isAdvancedMode());
            assertEquals(OptionType.ALGEBRA, view.getSelectedOptionType());
            PropertyView.TabbedPageSelector algebraSelector = view.getSelector();
            assertNotNull(algebraSelector);
            assertEquals(loc.getMenu("Algebra"), algebraSelector.getTabTitles()
                    .get(algebraSelector.getSelectedTabIndex()));
            assertEquals(loc.getMenu("Settings") + " - " + loc.getMenu("Algebra"),
                    view.getDockTitle());
            assertTrue(view.getModeButton(OptionType.ALGEBRA).isSelected());

            // 代数区设置页应包含辅助对象/排序方式/代数描述控件
            assertNotNull(view.getSelector());
            assertEquals(OptionType.ALGEBRA, view.getSelectedOptionType());

            // 通过图标条切换到高级面板与绘图区面板
            view.getModeButton(OptionType.GLOBAL).fire();
            assertTrue(view.isAdvancedMode());
            assertNull(view.getSelector());
            assertTrue(view.getModeButton(OptionType.GLOBAL).isSelected());
            view.getModeButton(OptionType.EUCLIDIAN).fire();
            assertFalse(view.isAdvancedMode());
            assertEquals(OptionType.EUCLIDIAN, view.getSelectedOptionType());
            PropertyView.TabbedPageSelector drawSelector = view.getSelector();
            assertNotNull(drawSelector);
            assertEquals(loc.getMenu("DrawingPad"), drawSelector.getTabTitles()
                    .get(drawSelector.getSelectedTabIndex()));
            assertEquals(loc.getMenu("Settings") + " - " + loc.getMenu("DrawingPad"),
                    view.getDockTitle());

            // 显示第二绘图区后对应图标按钮与设置页可用
            gui.setShowView(true, GfvApp.VIEW_EUCLIDIAN2);
            dialog.showSettings(OptionType.EUCLIDIAN2);
            assertTrue(view.getModeButton(OptionType.EUCLIDIAN2).isVisible());
            assertTrue(view.getModeButton(OptionType.EUCLIDIAN2).isSelected());
            PropertyView.TabbedPageSelector ev2Selector = view.getSelector();
            assertNotNull(ev2Selector);
            assertEquals(loc.getMenu("DrawingPad2"), ev2Selector.getTabTitles()
                    .get(ev2Selector.getSelectedTabIndex()));
            assertEquals(loc.getMenu("Settings") + " - " + loc.getMenu("DrawingPad2"),
                    view.getDockTitle());
            gui.setShowView(false, GfvApp.VIEW_EUCLIDIAN2);

            // 点击属性图标切回对象属性
            view.getModeButton(OptionType.OBJECTS).fire();
            assertTrue(view.isObjectMode());
            assertTrue(view.getModeButton(OptionType.OBJECTS).isSelected());
            assertEquals(loc.getPlain("PropertiesOfA",
                    point.getNameDescriptionHTML(false, false)), view.getDockTitle());

            dialog.close();
            assertTrue(dialog.isClosed());
            assertFalse(view.isShowingAnywhere());
            assertEquals(0, gui.getOpenPropertyDialogCount());
            return null;
        });
    }

    // 通过复选框状态变更和 ActionEvent 触发面板回调
    private static void fireCheck(CheckBox check, boolean selected) {
        check.setSelected(selected);
        check.fireEvent(new ActionEvent());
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
