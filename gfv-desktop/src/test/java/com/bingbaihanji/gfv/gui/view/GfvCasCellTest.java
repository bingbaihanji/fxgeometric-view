package com.bingbaihanji.gfv.gui.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import com.bingbaihanji.geo.common.jre.headless.AppCommon;
import com.bingbaihanji.geo.common.jre.headless.LocalizationCommon;
import com.bingbaihanji.geo.common.jre.headless.Utf8Control;
import com.bingbaihanji.geo.common.kernel.Construction;
import com.bingbaihanji.geo.common.kernel.Kernel;
import com.bingbaihanji.geo.common.kernel.StringTemplate;
import com.bingbaihanji.geo.common.kernel.geos.GeoCasCell;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.main.settings.config.AppConfigDefault;
import com.bingbaihanji.geo.ggbjdk.factories.GgbjdkAwtFactory;
import com.bingbaihanji.gfv.cas.GfvCASFactory;

/**
 * GfvCasView 与 GeoCasCell 联动单元测试: 覆盖真实 CAS 单元格创建, 赋值依赖, 行引用, 删除重编号,
 * twin geo 显隐切换与错误行继续编辑.
 */
class GfvCasCellTest {

    private static AppCommon newApp() {
        LocalizationCommon localization = new LocalizationCommon(2);
        localization.setResourceBundleControl(new Utf8Control());
        AppCommon app = new AppCommon(localization, new GgbjdkAwtFactory(), new AppConfigDefault());
        app.setCASFactory(new GfvCASFactory());
        return app;
    }

    private static GfvCasView.CasController newController(AppCommon app) {
        return new GfvCasView.CasController(app);
    }

    @Test
    void createsRealCasCellAndEvaluatesDependentRow() {
        AppCommon app = newApp();
        GfvCasView.CasController view = newController(app);
        try {
            Kernel kernel = app.getKernel();
            Construction cons = kernel.getConstruction();
            GfvCasTable table = view.getConsoleTable();
            assertEquals(1, view.getRowCount(), "初始应包含一行空占位行");
            assertTrue(view.isRowEmpty(0));

            String firstOutput = view.evaluateInput("a=1");
            assertNotNull(firstOutput);
            assertFalse(firstOutput.trim().isEmpty());
            assertEquals(2, view.getRowCount(), "计算结果行后应自动补足末尾空行");
            GeoCasCell firstCell = cons.getCasCell(0);
            assertNotNull(firstCell, "行数据应来自构造中的真实 GeoCasCell");
            assertSame(firstCell, table.getGeoCasCell(0));
            assertEquals(0, firstCell.getRowNumber());
            assertEquals("a", firstCell.getAssignmentVariable());
            assertTrue(firstCell.hasTwinGeo(), "赋值单元格应创建 twin geo");
            assertNotNull(firstCell.getTwinGeo());
            assertSame(firstCell, firstCell.getTwinGeo().getCorrespondingCasCell());

            String dependentOutput = view.evaluateInput("a+1");
            assertEquals("2", dependentOutput.trim());
            GeoCasCell secondCell = cons.getCasCell(1);
            assertNotNull(secondCell);
            assertSame(secondCell, table.getGeoCasCell(1));
            assertEquals(1, secondCell.getRowNumber());
            assertEquals("2", secondCell.getOutput(StringTemplate.defaultTemplate).trim());

            String rowReferenceOutput = view.evaluateInput("$1+1");
            assertEquals("2", rowReferenceOutput.trim());
            assertEquals(2, table.getGeoCasCell(2).getRowNumber());
        } finally {
            view.dispose();
        }
    }

    @Test
    void previousRowAndStaticReferencesResolve() {
        AppCommon app = newApp();
        GfvCasView.CasController view = newController(app);
        try {
            assertEquals("5", view.evaluateInput("2+3").trim());
            assertEquals("6", view.evaluateInput("$+1").trim());
            assertEquals("7", view.evaluateInput("#2+1").trim());
            Construction cons = app.getKernel().getConstruction();
            assertEquals(1, cons.getCasCell(1).getRowNumber());
            assertEquals("7", cons.getCasCell(2).getOutput(StringTemplate.defaultTemplate).trim());

            String factorOutput = view.evaluateInput("Factor[x^2-1]");
            assertNotNull(factorOutput);
            assertFalse(factorOutput.startsWith("Error"));
            assertFalse("undefined".equalsIgnoreCase(factorOutput.trim()));
        } finally {
            view.dispose();
        }
    }

    @Test
    void deletesSelectedRowsAndRenumbersRemainingCells() {
        AppCommon app = newApp();
        GfvCasView.CasController view = newController(app);
        try {
            view.evaluateInput("a:=1");
            view.evaluateInput("b:=2");
            view.evaluateInput("c:=3");
            Construction cons = app.getKernel().getConstruction();
            GfvCasTable table = view.getConsoleTable();
            assertEquals(0, cons.getCasCell(0).getRowNumber());
            assertEquals(1, cons.getCasCell(1).getRowNumber());
            assertEquals(2, cons.getCasCell(2).getRowNumber());

            table.selectRows(1);
            assertTrue(view.deleteSelectedRows());
            assertEquals(3, view.getRowCount(), "删除一行后应保留两行结果与一行空行");
            GeoCasCell first = cons.getCasCell(0);
            GeoCasCell third = cons.getCasCell(1);
            assertNotNull(first);
            assertNotNull(third);
            assertEquals(0, first.getRowNumber());
            assertEquals(1, third.getRowNumber());
            assertEquals("c:=3", third.getInternalInput());
            assertSame(first, table.getGeoCasCell(0));
            assertSame(third, table.getGeoCasCell(1));
            assertNull(cons.getCasCell(2));

            table.selectRows(0, 1);
            assertTrue(view.deleteSelectedRows());
            assertEquals(1, view.getRowCount(), "删除多行后仅保留一行空行");
            assertNull(cons.getCasCell(0));
            assertTrue(table.getGeoCasCell(0).isEmpty());
        } finally {
            view.dispose();
        }
    }

    @Test
    void togglesTwinGeoVisibilityAndKeepsAlgebraVisible() {
        AppCommon app = newApp();
        GfvCasView.CasController view = newController(app);
        try {
            view.evaluateInput("P:=(1,2)");
            GeoCasCell cell = app.getKernel().getConstruction().getCasCell(0);
            assertNotNull(cell);
            GeoElement twin = cell.getTwinGeo();
            assertNotNull(twin);
            assertSame(cell, twin.getCorrespondingCasCell());
            assertTrue(twin.isEuclidianShowable());
            assertTrue(twin.isAlgebraVisible());
            boolean initialVisible = twin.isEuclidianVisible();
            GfvCasTable table = view.getConsoleTable();

            boolean firstToggle = table.toggleTwinGeoVisible(0);
            assertEquals(!initialVisible, twin.isEuclidianVisible());
            assertEquals(!initialVisible, firstToggle);
            assertTrue(twin.isAlgebraVisible(), "切换绘图区可见性不应隐藏代数区的 twin geo");

            boolean secondToggle = table.toggleTwinGeoVisible(0);
            assertEquals(initialVisible, twin.isEuclidianVisible());
            assertEquals(initialVisible, secondToggle);
            assertEquals(initialVisible, table.isTwinGeoVisible(0));
        } finally {
            view.dispose();
        }
    }

    @Test
    void errorInputReturnsMessageAndRowCanBeEditedAgain() {
        AppCommon app = newApp();
        GfvCasView.CasController view = newController(app);
        try {
            String error = view.evaluateInput("2+");
            assertNotNull(error);
            assertFalse(error.trim().isEmpty());
            assertFalse("?".equals(error.trim()));
            GfvCasTable table = view.getConsoleTable();
            assertTrue(table.isEditing(), "出错后当前行应保持编辑状态");
            GeoCasCell cell = app.getKernel().getConstruction().getCasCell(0);
            assertNotNull(cell);
            assertTrue(cell.isError());

            table.getEditor().setInput("2+3");
            view.processInput("Evaluate", true);
            assertFalse(cell.isError());
            assertEquals("5", cell.getOutput(StringTemplate.defaultTemplate).trim());
            assertFalse(table.isEditing() && table.getSelectedRow() == 0,
                    "修正输入成功后编辑位置应下移到下一行");
        } finally {
            view.dispose();
        }
    }

    @Test
    void clearRemovesCasCellsAndTwinGeos() {
        AppCommon app = newApp();
        GfvCasView.CasController view = newController(app);
        try {
            view.evaluateInput("a:=1");
            assertNotNull(app.getKernel().getConstruction().getCasCell(0));
            view.clearAll();
            assertEquals(1, view.getRowCount());
            assertNull(app.getKernel().getConstruction().getCasCell(0));
            assertNull(app.getKernel().lookupLabel("a"));
            assertEquals("", view.getLastOutput());
        } finally {
            view.dispose();
        }
    }
}
