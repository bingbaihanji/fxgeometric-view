package com.bingbaihanji.gfv.export;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * GfvTexExportSettings 与 Tex 导出文本准备逻辑单元测试.
 */
class GfvTexExportServiceTest {

    @Test
    void settingsExposeBoundsUnitsAndDocumentSize() {
        GfvTexExportSettings settings = new GfvTexExportSettings(true, -2, 6, -1, 3);
        assertEquals(-2, settings.getXMin(), 1e-9);
        assertEquals(6, settings.getXMax(), 1e-9);
        assertEquals(-1, settings.getYMin(), 1e-9);
        assertEquals(3, settings.getYMax(), 1e-9);
        assertEquals(8.0, settings.getLatexWidth(), 1e-9);
        assertEquals(4.0, settings.getLatexHeight(), 1e-9);
        settings.setXUnit(0.5);
        settings.setYUnit(2.0);
        assertEquals(4.0, settings.getLatexWidth(), 1e-9);
        assertEquals(8.0, settings.getLatexHeight(), 1e-9);
        settings.setFormat(3);
        assertTrue(settings.isBeamer());
        settings.setFormat(0);
        assertFalse(settings.isBeamer());
    }

    @Test
    void pstricksBeamerFormatIsIndexOne() {
        GfvTexExportSettings settings = new GfvTexExportSettings(false, 0, 1, 0, 1);
        settings.setFormat(1);
        assertTrue(settings.isBeamer());
        settings.setFormat(0);
        assertFalse(settings.isBeamer());
    }

    @Test
    void writeCallbackStoresGeneratedCode() {
        GfvTexExportSettings settings = new GfvTexExportSettings(false, 0, 1, 0, 1);
        settings.write(new StringBuilder("\\documentclass{article}"));
        assertEquals("\\documentclass{article}", settings.getCode());
    }

    @Test
    void prepareTextInsertsUtf8InputEncodingForLatex() {
        String result = GfvTexExportService.prepareTextForFile(
                "\\documentclass{article}\n\\usepackage{amsmath}\n");
        assertTrue(result.contains("\\usepackage[utf8]{inputenc}\n\\usepackage{amsmath}"));
    }

    @Test
    void prepareTextInsertsContextUtfRegimeWhenNoLatexPackages() {
        String result = GfvTexExportService.prepareTextForFile(
                "\\setupbodyfont[10pt]\n\\usemodule[tikz]\n");
        assertTrue(result.contains("\\setupbodyfont[10pt]\n\\enableregime[utf]\n\\usemodule[tikz]"));
    }

    @Test
    void prepareTextHandlesNullAndPlainText() {
        assertEquals("", GfvTexExportService.prepareTextForFile(null));
        assertEquals("\\input plain\n", GfvTexExportService.prepareTextForFile("\\input plain\n"));
    }
}
