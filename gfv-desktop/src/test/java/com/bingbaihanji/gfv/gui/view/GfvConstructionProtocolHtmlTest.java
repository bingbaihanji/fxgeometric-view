package com.bingbaihanji.gfv.gui.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.bingbaihanji.geo.common.gui.SetLabels;
import com.bingbaihanji.geo.common.gui.view.consprotocol.ConstructionProtocolView;
import com.bingbaihanji.geo.common.gui.view.consprotocol.ConstructionProtocolView.Columns;
import com.bingbaihanji.geo.common.gui.view.consprotocol.ConstructionProtocolView.ConstructionTableData;
import com.bingbaihanji.geo.common.gui.view.consprotocol.ConstructionProtocolView.RowData;
import com.bingbaihanji.geo.common.jre.headless.AppCommon;
import com.bingbaihanji.geo.common.jre.headless.LocalizationCommon;
import com.bingbaihanji.geo.common.jre.headless.Utf8Control;
import com.bingbaihanji.geo.common.kernel.Kernel;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.main.settings.config.AppConfigDefault;
import com.bingbaihanji.geo.ggbjdk.factories.GgbjdkAwtFactory;

/**
 * 构图协议 HTML 导出与断点/拖拽重排辅助逻辑单元测试.
 */
class GfvConstructionProtocolHtmlTest {

    private static AppCommon newApp() {
        LocalizationCommon localization = new LocalizationCommon(2);
        localization.setResourceBundleControl(new Utf8Control());
        return new AppCommon(localization, new GgbjdkAwtFactory(), new AppConfigDefault());
    }

    @Test
    void getHtmlContainsTableBreakpointColumnAndOptionalBase64Image() {
        AppCommon app = newApp();
        Kernel kernel = app.getKernel();
        kernel.getAlgebraProcessor().processAlgebraCommand("A=(1,2)", false);
        kernel.getAlgebraProcessor().processAlgebraCommand("B=(3,4)", false);
        GeoElement pointA = kernel.lookupLabel("A");
        assertNotNull(pointA);
        pointA.setConsProtocolBreakpoint(true);

        ArrayList<Columns> columns = new ArrayList<>(
                Arrays.asList(Columns.NUMBER, Columns.NAME, Columns.BREAKPOINT));
        String plainHtml = ConstructionProtocolView.getHTML(null, app.getLocalization(), kernel,
                columns, false);
        assertNotNull(plainHtml);
        assertTrue(plainHtml.contains("<table"));
        assertTrue(plainHtml.contains("<th>" + app.getLocalization().getMenu("Breakpoint") + "</th>"));
        assertTrue(plainHtml.contains("<td>true</td>"));
        assertTrue(plainHtml.contains("<td>false</td>"));
        assertFalse(plainHtml.contains("data:image/png;base64,"));

        String base64 = "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNkYPhfDwAChwGA60e6kgAAAABJRU5ErkJggg==";
        String htmlWithImage = ConstructionProtocolView.getHTML(base64, app.getLocalization(),
                kernel, columns, true);
        assertTrue(htmlWithImage.contains("<img"));
        assertTrue(htmlWithImage.contains("data:image/png;base64," + base64));
    }

    @Test
    void toggleBreakpointUpdatesGeoAndRemovesRowWhenShowingOnlyBreakpoints() {
        AppCommon app = newApp();
        Kernel kernel = app.getKernel();
        kernel.getAlgebraProcessor().processAlgebraCommand("A=(1,2)", false);
        kernel.getAlgebraProcessor().processAlgebraCommand("B=(3,4)", false);
        HeadlessProtocolView view = new HeadlessProtocolView(app);
        ConstructionTableData tableData = view.getData();
        tableData.attachView();
        try {
            assertEquals(2, tableData.getRowCount());
            GeoElement pointA = kernel.lookupLabel("A");
            GeoElement pointB = kernel.lookupLabel("B");
            RowData rowA = findRow(tableData, pointA);
            RowData rowB = findRow(tableData, pointB);
            assertNotNull(rowA);
            assertNotNull(rowB);
            assertFalse(pointA.isConsProtocolBreakpoint());
            assertFalse(rowA.getCPVisible());

            assertTrue(GfvConstructionProtocolView.toggleBreakpoint(tableData, kernel, rowA));
            assertTrue(pointA.isConsProtocolBreakpoint());
            assertTrue(rowA.getCPVisible());
            assertFalse(GfvConstructionProtocolView.toggleBreakpoint(tableData, kernel, rowA));
            assertFalse(pointA.isConsProtocolBreakpoint());
            assertFalse(rowA.getCPVisible());

            kernel.getConstruction().setShowOnlyBreakpoints(true);
            assertTrue(GfvConstructionProtocolView.toggleBreakpoint(tableData, kernel, rowB));
            assertEquals(2, tableData.getRowCount());
            assertFalse(GfvConstructionProtocolView.toggleBreakpoint(tableData, kernel, rowB));
            assertEquals(1, tableData.getRowCount());
            assertNull(findRow(tableData, pointB));
        } finally {
            tableData.detachView();
        }
    }

    @Test
    void showOnlyBreakpointsActionTogglesKernelFlagAndRebuildsRows() {
        AppCommon app = newApp();
        Kernel kernel = app.getKernel();
        kernel.getAlgebraProcessor().processAlgebraCommand("A=(1,2)", false);
        kernel.getAlgebraProcessor().processAlgebraCommand("B=(3,4)", false);
        HeadlessProtocolView view = new HeadlessProtocolView(app);
        ConstructionTableData tableData = view.getData();
        tableData.attachView();
        try {
            kernel.lookupLabel("A").setConsProtocolBreakpoint(true);
            assertFalse(kernel.getConstruction().showOnlyBreakpoints());
            view.showOnlyBreakpointsAction();
            assertTrue(kernel.getConstruction().showOnlyBreakpoints());
            assertEquals(1, tableData.getRowCount());
            assertEquals(kernel.lookupLabel("A"), tableData.getRow(0).getGeo());

            view.showOnlyBreakpointsAction();
            assertFalse(kernel.getConstruction().showOnlyBreakpoints());
            assertEquals(2, tableData.getRowCount());
        } finally {
            tableData.detachView();
        }
    }

    @Test
    void moveRowReordersConstructionAndKeepsOrderOnFailure() {
        AppCommon app = newApp();
        Kernel kernel = app.getKernel();
        kernel.getAlgebraProcessor().processAlgebraCommand("A=(1,2)", false);
        kernel.getAlgebraProcessor().processAlgebraCommand("B=(3,4)", false);
        kernel.getAlgebraProcessor().processAlgebraCommand("s=Segment(A,B)", false);
        GeoElement pointA = kernel.lookupLabel("A");
        GeoElement pointB = kernel.lookupLabel("B");
        GeoElement segment = kernel.lookupLabel("s");
        assertNotNull(pointA);
        assertNotNull(pointB);
        assertNotNull(segment);

        HeadlessProtocolView view = new HeadlessProtocolView(app);
        ConstructionTableData tableData = view.getData();
        tableData.attachView();
        try {
            assertEquals(3, tableData.getRowCount());
            assertEquals(pointA, tableData.getRow(0).getGeo());
            assertEquals(pointB, tableData.getRow(1).getGeo());
            assertEquals(segment, tableData.getRow(2).getGeo());

            // 将 B 拖到 A 之前, 构造顺序与表格行顺序同步重排
            assertTrue(GfvConstructionProtocolView.moveRowInProtocol(tableData, kernel, 1, 0));
            assertEquals(pointB, tableData.getRow(0).getGeo());
            assertEquals(pointA, tableData.getRow(1).getGeo());
            assertEquals(segment, tableData.getRow(2).getGeo());
            assertTrue(pointB.getConstructionIndex() < pointA.getConstructionIndex());

            // 将 A 拖到依赖 A 的线段之后应被构造约束拒绝, 行顺序保持不变
            int aRow = rowIndexOf(tableData, pointA);
            int segmentRow = rowIndexOf(tableData, segment);
            assertFalse(GfvConstructionProtocolView.moveRowInProtocol(tableData, kernel, aRow, segmentRow));
            assertEquals(pointB, tableData.getRow(0).getGeo());
            assertEquals(pointA, tableData.getRow(1).getGeo());
            assertEquals(segment, tableData.getRow(2).getGeo());

            // 同行, 越界与空参数移动不改变顺序
            assertFalse(GfvConstructionProtocolView.moveRowInProtocol(tableData, kernel, 0, 0));
            assertFalse(GfvConstructionProtocolView.moveRowInProtocol(tableData, kernel, -1, 1));
            assertFalse(GfvConstructionProtocolView.moveRowInProtocol(tableData, kernel, 0, 99));
            assertFalse(GfvConstructionProtocolView.moveRowInProtocol(null, kernel, 0, 1));
            assertFalse(GfvConstructionProtocolView.moveRowInProtocol(tableData, null, 0, 1));
            assertEquals(pointB, tableData.getRow(0).getGeo());
            assertEquals(pointA, tableData.getRow(1).getGeo());
            assertEquals(segment, tableData.getRow(2).getGeo());
        } finally {
            tableData.detachView();
        }
    }

    @Test
    void imageBase64FallsBackWhenViewIsMissing() {
        assertNull(GfvConstructionProtocolExportDialog.buildImageBase64(null));
    }

    private static RowData findRow(ConstructionTableData tableData, GeoElement geo) {
        for (RowData row : tableData.getrowList()) {
            if (row.getGeo() == geo) {
                return row;
            }
        }
        return null;
    }

    private static int rowIndexOf(ConstructionTableData tableData, GeoElement geo) {
        List<RowData> rows = tableData.getrowList();
        for (int i = 0; i < rows.size(); i++) {
            if (rows.get(i).getGeo() == geo) {
                return i;
            }
        }
        return -1;
    }

    /**
     * 用于单元测试的无头构图协议视图.
     */
    private static final class HeadlessProtocolView extends ConstructionProtocolView
            implements SetLabels {

        HeadlessProtocolView(AppCommon app) {
            super(app);
            data = new ConstructionTableData(this);
        }

        @Override
        public void setLabels() {
            // 无头测试视图无需更新界面标签
        }
    }
}
