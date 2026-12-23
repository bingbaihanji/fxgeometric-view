package com.bingbaihanji.gfv.gui.property;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.bingbaihanji.geo.common.kernel.Kernel;
import com.bingbaihanji.geo.common.kernel.PathRegionHandling;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.geo.common.main.OptionType;
import com.bingbaihanji.geo.common.plugin.EuclidianStyleConstants;
import com.bingbaihanji.geo.common.util.Util;
import com.bingbaihanji.geo.common.util.lang.Language;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.GfvKeyboardSettings;
import com.bingbaihanji.gfv.gui.GfvGuiManager;

import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.scene.Node;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TextField;

/**
 * 统一属性视图高级设置测试: Global 入口显示完整高级页, 设置真实生效并在重开时回显.
 */
class GfvAdvancedSettingsTest {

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
    void globalSettingsShowAdvancedPageAndApplyRealSettings() throws Exception {
        onFx(() -> {
            GfvApp app = new GfvApp();
            GfvGuiManager gui = app.getGfvGuiManager();
            assertNotNull(gui);
            Kernel kernel = app.getKernel();
            kernel.getAlgebraProcessor().processAlgebraCommand("P=(1,1)", false);
            GeoElement point = kernel.lookupLabel("P");
            assertNotNull(point);
            app.setSaved();
            Localization loc = app.getLocalization();

            GfvPropertiesDialog dialog = gui.showSettingsDialog(OptionType.GLOBAL);
            assertNotNull(dialog);
            assertFalse(dialog.isClosed());
            GfvPropertiesView view = gui.getPropertiesView();
            assertNotNull(view);
            assertTrue(view.isAdvancedMode());
            assertEquals(OptionType.GLOBAL, view.getSelectedOptionType());
            assertTrue(view.isDockShowing());
            assertTrue(view.isShowingAnywhere());
            assertFalse(view.isObjectMode());
            assertFalse(view.isLayoutMode());
            assertFalse(view.isDefaultsMode());
            assertNull(view.getSelector());
            assertNull(dialog.getSelector());
            Node advancedNode = view.getAdvancedNode();
            assertNotNull(advancedNode);
            assertSame(advancedNode, view.getAdvancedNode());
            String expectedTitle = loc.getMenu("Settings") + " - " + loc.getMenu("Advanced");
            assertEquals(expectedTitle, view.getDockTitle());
            assertEquals(expectedTitle,
                    gui.getGfvLayout().getExtraViewTitle(GfvApp.VIEW_PROPERTIES));
            assertEquals(1, gui.getGfvLayout().getExtraViewCount());
            assertEquals(1, gui.getOpenPropertyDialogCount());
            assertSame(gui.getStage(), dialog.getStage());

            GfvAdvancedSettingsPanel panel = view.getAdvancedPanel();
            assertNotNull(panel);
            assertSame(advancedNode, panel.getNode());

            // 角度单位
            app.setSaved();
            fireRadio(panel.getAngleRadianRadio());
            assertEquals(Kernel.ANGLE_RADIANT, kernel.getAngleUnit());
            assertFalse(app.isSaved(), "角度单位修改后应标记未保存");
            assertTrue(panel.getAngleRadianRadio().isSelected());

            // 直角符号
            app.setSaved();
            fireRadio(panel.getRightAngleDotRadio());
            assertNotNull(app.getEuclidianView1());
            assertEquals(EuclidianStyleConstants.RIGHT_ANGLE_STYLE_DOT,
                    app.getEuclidianView1().getRightAngleStyle());
            assertFalse(app.isSaved(), "直角样式修改后应标记未保存");
            assertTrue(panel.getRightAngleDotRadio().isSelected());

            // 坐标格式
            app.setSaved();
            fireRadio(panel.getCoordinatesAustrianRadio());
            assertEquals(Kernel.COORD_STYLE_AUSTRIAN, kernel.getCoordStyle());
            assertFalse(app.isSaved(), "坐标样式修改后应标记未保存");

            // 连续性
            boolean continuityBefore = kernel.isContinuous();
            boolean continuityAfter = !continuityBefore;
            app.setSaved();
            fireRadio(continuityAfter ? panel.getContinuityOnRadio() : panel.getContinuityOffRadio());
            assertTrue(kernel.isContinuous() == continuityAfter);
            assertFalse(app.isSaved(), "连续性修改后应标记未保存");

            // 路径与区域参数
            app.setSaved();
            fireRadio(panel.getPathRegionOffRadio());
            assertEquals(PathRegionHandling.OFF, kernel.usePathAndRegionParameters);
            assertFalse(app.isSaved(), "路径与区域参数修改后应标记未保存");

            // 本地化数字与点名称
            boolean digitsBefore = loc.isUsingLocalizedDigits();
            app.setSaved();
            fireCheck(panel.getLocalizedDigitsCheck(), !digitsBefore);
            assertTrue(loc.isUsingLocalizedDigits() == !digitsBefore);
            assertFalse(app.isSaved(), "本地化数字修改后应标记未保存");

            boolean labelsBefore = loc.isUsingLocalizedLabels();
            app.setSaved();
            fireCheck(panel.getLocalizedLabelsCheck(), !labelsBefore);
            assertTrue(loc.isUsingLocalizedLabels() == !labelsBefore);
            assertFalse(app.isSaved(), "本地化点名称修改后应标记未保存");

            // 菜单字号
            int fontSize = Util.menuFontSizes(1);
            int fontSizeIndex = 2;
            app.setSaved();
            selectCombo(panel.getGuiFontSizeCombo(), fontSizeIndex);
            assertEquals(fontSize, app.getSettings().getFontSettings().getGuiFontSize());
            assertFalse(app.isSaved(), "界面字号修改后应标记未保存");

            app.setSaved();
            selectCombo(panel.getGuiFontSizeCombo(), 0);
            assertEquals(-1, app.getSettings().getFontSettings().getGuiFontSize());
            assertFalse(app.isSaved(), "恢复默认界面字号后应标记未保存");

            // 虚拟键盘宽度, 高度, 语言, 自动显示与透明度
            GfvKeyboardSettings keyboard = app.getGfvKeyboardSettings();
            assertNotNull(keyboard);
            TextField widthField = panel.getKeyboardWidthField();
            widthField.setText("500");
            widthField.fireEvent(new ActionEvent());
            assertEquals(500, keyboard.getKeyboardWidth());
            TextField heightField = panel.getKeyboardHeightField();
            heightField.setText("300");
            heightField.fireEvent(new ActionEvent());
            assertEquals(300, keyboard.getKeyboardHeight());
            selectCombo(panel.getKeyboardLanguageCombo(), 1);
            assertEquals(GfvKeyboardSettings.getLocale(0), keyboard.getKeyboardLocale());
            fireCheck(panel.getKeyboardAutoShowCheck(), true);
            assertTrue(keyboard.isShowKeyboardOnStart());
            app.setSaved();
            panel.getKeyboardOpacitySlider().setValue(60);
            assertEquals(0.6, keyboard.getKeyboardOpacity(), 0.001);
            assertTrue(app.isSaved(), "虚拟键盘透明度不应标记文档未保存");

            // 非法键盘尺寸输入应回退为当前设置值
            widthField.setText("abc");
            widthField.fireEvent(new ActionEvent());
            assertEquals("500", widthField.getText());

            // 工具提示语言与超时
            Language[] supported = loc.getSupportedLanguages(false);
            assertTrue(supported.length > 0, "应存在可选提示语言");
            selectCombo(panel.getTooltipLanguageCombo(), 1);
            assertEquals(supported[0], app.getLocalization().getTooltipLanguage());
            selectCombo(panel.getTooltipLanguageCombo(), 0);
            assertNull(app.getLocalization().getTooltipLanguage());
            selectCombo(panel.getTooltipTimeoutCombo(), 3);
            assertEquals(10, app.getTooltipTimeout());
            selectCombo(panel.getTooltipTimeoutCombo(),
                    panel.getTooltipTimeoutCombo().getItems().size() - 1);
            assertEquals(-1, app.getTooltipTimeout());

            // 高级模式下选区变化不应自动切到对象属性
            app.getSelectionManager().setSelectedGeos(List.of(point));
            view.updatePropertiesView();
            view.updateSelection();
            assertTrue(view.isAdvancedMode(), "高级模式遇到选区变化应保持当前页");
            assertFalse(view.isObjectMode());
            assertNull(view.getSelector());
            assertEquals(expectedTitle, view.getDockTitle());

            dialog.close();
            assertTrue(dialog.isClosed());
            assertFalse(view.isAdvancedMode());
            assertFalse(view.isShowingAnywhere());
            assertEquals(0, gui.getOpenPropertyDialogCount());
            assertEquals(0, gui.getGfvLayout().getExtraViewCount());
            assertFalse(gui.showView(GfvApp.VIEW_PROPERTIES));

            // 重新打开高级页应回显刚修改的真实设置值
            GfvPropertiesDialog reopened = gui.showSettingsDialog(OptionType.GLOBAL);
            assertNotNull(reopened);
            assertFalse(reopened.isClosed());
            assertTrue(view.isAdvancedMode());
            assertTrue(gui.showView(GfvApp.VIEW_PROPERTIES));
            GfvAdvancedSettingsPanel reopenedPanel = view.getAdvancedPanel();
            assertNotNull(reopenedPanel);
            assertTrue(reopenedPanel.getAngleRadianRadio().isSelected());
            assertTrue(reopenedPanel.getCoordinatesAustrianRadio().isSelected());
            assertTrue(reopenedPanel.getRightAngleDotRadio().isSelected());
            assertTrue(reopenedPanel.getContinuityOnRadio().isSelected() == continuityAfter);
            assertTrue(reopenedPanel.getPathRegionOffRadio().isSelected());
            assertTrue(reopenedPanel.getLocalizedDigitsCheck().isSelected() == !digitsBefore);
            assertTrue(reopenedPanel.getLocalizedLabelsCheck().isSelected() == !labelsBefore);
            assertEquals(0,
                    reopenedPanel.getGuiFontSizeCombo().getSelectionModel().getSelectedIndex());
            assertEquals("500", reopenedPanel.getKeyboardWidthField().getText());
            assertEquals("300", reopenedPanel.getKeyboardHeightField().getText());
            assertEquals(1, reopenedPanel.getKeyboardLanguageCombo()
                    .getSelectionModel().getSelectedIndex());
            assertTrue(reopenedPanel.getKeyboardAutoShowCheck().isSelected());
            assertEquals(60, Math.round(reopenedPanel.getKeyboardOpacitySlider().getValue()));
            assertEquals(0, reopenedPanel.getTooltipLanguageCombo()
                    .getSelectionModel().getSelectedIndex());
            assertEquals(reopenedPanel.getTooltipTimeoutCombo().getItems().size() - 1,
                    reopenedPanel.getTooltipTimeoutCombo()
                            .getSelectionModel().getSelectedIndex());

            // 显式切换非 GLOBAL 设置页应退出高级模式并恢复页签选择器
            reopened.showSettings(OptionType.EUCLIDIAN);
            assertFalse(view.isAdvancedMode());
            assertNotNull(view.getSelector());
            assertEquals(loc.getMenu("Settings"), view.getSelector().getTitle());
            assertEquals(loc.getMenu("DrawingPad"),
                    view.getSelector().getTabTitles()
                            .get(view.getSelector().getSelectedTabIndex()));
            assertEquals(loc.getMenu("Settings") + " - " + loc.getMenu("DrawingPad"),
                    view.getDockTitle());
            assertNotNull(view.getModeButton(OptionType.EUCLIDIAN));
            assertTrue(view.getModeButton(OptionType.EUCLIDIAN).isSelected());
            assertFalse(view.getModeButton(OptionType.GLOBAL).isSelected());

            reopened.showSettings(OptionType.GLOBAL);
            assertTrue(view.isAdvancedMode());
            assertNull(view.getSelector());
            assertNotNull(view.getAdvancedNode());
            assertTrue(view.getModeButton(OptionType.GLOBAL).isSelected());

            // 显式对象属性入口同样退出高级模式
            reopened.showObjects(List.of(point), OptionType.OBJECTS);
            assertFalse(view.isAdvancedMode());
            assertTrue(view.isObjectMode());
            assertNotNull(view.getSelector());
            assertEquals(loc.getMenu("Point"), view.getSelector().getTitle());
            assertTrue(view.getModeButton(OptionType.OBJECTS).isSelected());
            assertEquals(loc.getPlain("PropertiesOfA",
                    point.getNameDescriptionHTML(false, false)), view.getDockTitle());

            reopened.close();
            assertTrue(reopened.isClosed());
            assertFalse(view.isShowingAnywhere());
            assertEquals(0, gui.getOpenPropertyDialogCount());
            return null;
        });
    }

    // 通过真实单选按钮切换与 ActionEvent 触发面板回调
    private static void fireRadio(RadioButton radio) {
        radio.fire();
    }

    // 通过真实控件选项选择和 ActionEvent 触发面板回调
    private static void selectCombo(ComboBox<String> combo, int index) {
        combo.getSelectionModel().select(index);
        combo.fireEvent(new ActionEvent());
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
