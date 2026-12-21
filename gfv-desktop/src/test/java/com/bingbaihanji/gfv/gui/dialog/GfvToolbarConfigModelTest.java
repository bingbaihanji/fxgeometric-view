package com.bingbaihanji.gfv.gui.dialog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.bingbaihanji.geo.common.gui.toolbar.ToolBar;
import com.bingbaihanji.geo.common.jre.headless.AppCommon;
import com.bingbaihanji.geo.common.jre.headless.LocalizationCommon;
import com.bingbaihanji.geo.common.jre.headless.Utf8Control;
import com.bingbaihanji.geo.common.kernel.Macro;
import com.bingbaihanji.geo.common.main.settings.config.AppConfigDefault;
import com.bingbaihanji.geo.ggbjdk.factories.GgbjdkAwtFactory;

/**
 * 自定义工具栏定义校验/规范化/移除与默认定义单元测试.
 */
class GfvToolbarConfigModelTest {

    private static AppCommon newApp() {
        LocalizationCommon localization = new LocalizationCommon(2);
        localization.setResourceBundleControl(new Utf8Control());
        return new AppCommon(localization, new GgbjdkAwtFactory(), new AppConfigDefault());
    }

    @Test
    void rejectsEmptyAndInvalidCharacters() {
        assertEquals(GfvToolbarConfigModel.ERROR_EMPTY,
                GfvToolbarConfigModel.validate(null, null));
        assertEquals(GfvToolbarConfigModel.ERROR_EMPTY,
                GfvToolbarConfigModel.validate("   ", null));
        assertEquals(GfvToolbarConfigModel.ERROR_INVALID_CHARACTER,
                GfvToolbarConfigModel.validate("0 a 1", null));
        assertEquals(GfvToolbarConfigModel.ERROR_INVALID_CHARACTER,
                GfvToolbarConfigModel.validate("0 -1", null));
        assertFalse(GfvToolbarConfigModel.isValidDefinition("0;1"));
    }

    @Test
    void validatesSeparatorsAndNormalizesDefinition() {
        assertNull(GfvToolbarConfigModel.validate("0 1 | 2 3 || 4 , 5", null));
        assertEquals("0 1 | 2 3 || 4 , 5",
                GfvToolbarConfigModel.normalize("  0   1 |2 3||4,5 ", null));
        assertEquals("0 || 1", GfvToolbarConfigModel.normalize("0 | | 1", null));

        assertEquals(GfvToolbarConfigModel.ERROR_INVALID_SEPARATOR,
                GfvToolbarConfigModel.validate("| 0", null));
        assertEquals(GfvToolbarConfigModel.ERROR_INVALID_SEPARATOR,
                GfvToolbarConfigModel.validate("0 |", null));
        assertEquals(GfvToolbarConfigModel.ERROR_INVALID_SEPARATOR,
                GfvToolbarConfigModel.validate("0 ||| 1", null));
        assertNull(GfvToolbarConfigModel.validate("0 , 1", null), "含逗号的定义应合法");
        assertEquals("0 , 1", GfvToolbarConfigModel.normalize("0,1", null));
        assertEquals(GfvToolbarConfigModel.ERROR_INVALID_SEPARATOR,
                GfvToolbarConfigModel.validate("0 ,, 1", null));
        assertEquals(GfvToolbarConfigModel.ERROR_INVALID_SEPARATOR,
                GfvToolbarConfigModel.validate("0 ,", null));

        assertThrows(IllegalArgumentException.class,
                () -> GfvToolbarConfigModel.normalize("bad", null));
    }

    @Test
    void validatesToolNumbersAndMacroIds() {
        assertTrue(GfvToolbarConfigModel.isValidDefinition("0 1 2"));
        assertEquals(GfvToolbarConfigModel.ERROR_INVALID_TOOL,
                GfvToolbarConfigModel.validate("99999", null));
        assertEquals(GfvToolbarConfigModel.ERROR_INVALID_TOOL,
                GfvToolbarConfigModel.validate("999999999999999999999", null));

        // 无应用时仅接受宏编号格式, 带应用时需核对内核实际宏数量
        assertTrue(GfvToolbarConfigModel.isValidDefinition("100001"));
        AppCommon app = newApp();
        assertFalse(GfvToolbarConfigModel.isValidDefinition("100001", app));

        Macro macro = new Macro(app.getKernel(), "MyTool");
        app.getKernel().addMacro(macro);
        assertTrue(GfvToolbarConfigModel.isValidDefinition("100001", app));
        assertFalse(GfvToolbarConfigModel.isValidDefinition("100002", app));
        assertEquals("0 || 100001", GfvToolbarConfigModel.normalize("0||100001", app));
    }

    @Test
    void defaultDefinitionMatchesAllToolsAndIsValid() {
        AppCommon app = newApp();
        String definition = GfvToolbarConfigModel.defaultDefinition(app);
        assertNotNull(definition);
        assertFalse(definition.trim().isEmpty());
        assertEquals(ToolBar.getAllTools(app), definition);
        assertTrue(GfvToolbarConfigModel.isValidDefinition(definition, app));
        String normalized = GfvToolbarConfigModel.normalize(definition, app);
        assertFalse(normalized.isEmpty());
        assertEquals(GfvToolbarConfigModel.extractModes(definition),
                GfvToolbarConfigModel.extractModes(normalized));
        assertEquals("", GfvToolbarConfigModel.defaultDefinition(null));
    }

    @Test
    void removesExactModeTokensAndCleansSeparators() {
        String definition = "0 1 10 11 | 100001 100002";
        assertEquals("0 10 11 | 100001 100002",
                GfvToolbarConfigModel.removeMode(definition, 1));
        assertEquals("0 1 10 11 | 100002",
                GfvToolbarConfigModel.removeMode(definition, 100001));
        assertEquals("0 1 10 11 | 100001",
                GfvToolbarConfigModel.removeMode(definition, 100002));
        assertEquals("0 1 10 11",
                GfvToolbarConfigModel.removeMode("0 1 10 11 | 100001", 100001));
        assertEquals("0 || 100002",
                GfvToolbarConfigModel.removeMode("0 || 100001 100002", 100001));
        assertEquals("0", GfvToolbarConfigModel.removeMode("0 || 100001", 100001));
        assertEquals("", GfvToolbarConfigModel.removeMode("   ", 100001));
    }

    @Test
    void extractsUniqueModesInOrder() {
        List<Integer> modes = GfvToolbarConfigModel.extractModes("0 , 1 | 2 2");
        assertEquals(Arrays.asList(0, 1, 2), modes);
        assertTrue(GfvToolbarConfigModel.extractModes("abc").isEmpty());
        assertTrue(GfvToolbarConfigModel.extractModes(null).isEmpty());
    }
}
