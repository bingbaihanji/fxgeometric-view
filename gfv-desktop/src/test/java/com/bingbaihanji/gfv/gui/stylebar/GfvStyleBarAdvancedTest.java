package com.bingbaihanji.gfv.gui.stylebar;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.bingbaihanji.geo.common.euclidian.EuclidianStyleBarStatic;
import com.bingbaihanji.geo.common.euclidian.EuclidianView;
import com.bingbaihanji.geo.common.jre.headless.AppCommon;
import com.bingbaihanji.geo.common.jre.headless.LocalizationCommon;
import com.bingbaihanji.geo.common.jre.headless.Utf8Control;
import com.bingbaihanji.geo.common.kernel.algos.AlgoTableText;
import com.bingbaihanji.geo.common.kernel.geos.AngleProperties;
import com.bingbaihanji.geo.common.kernel.geos.GeoAngle;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.GeoText;
import com.bingbaihanji.geo.common.main.settings.EuclidianSettings;
import com.bingbaihanji.geo.common.main.settings.config.AppConfigDefault;
import com.bingbaihanji.geo.common.plugin.EuclidianStyleConstants;
import com.bingbaihanji.geo.ggbjdk.factories.GgbjdkAwtFactory;

/**
 * 样式栏高级选项单元测试: 覆盖点捕捉模式, 文本对齐, 角度间隔与表格文字格式辅助逻辑.
 */
class GfvStyleBarAdvancedTest {

    private static AppCommon newApp() {
        LocalizationCommon localization = new LocalizationCommon(2);
        localization.setResourceBundleControl(new Utf8Control());
        return new AppCommon(localization, new GgbjdkAwtFactory(), new AppConfigDefault());
    }

    @Test
    void setPointCapturingUpdatesViewAndSettings() {
        AppCommon app = newApp();
        EuclidianView view = app.getEuclidianView1();
        EuclidianSettings settings = app.getSettings().getEuclidian(1);
        assertNotNull(view);
        assertNotNull(settings);
        int[] modes = {
            EuclidianStyleConstants.POINT_CAPTURING_AUTOMATIC,
            EuclidianStyleConstants.POINT_CAPTURING_ON,
            EuclidianStyleConstants.POINT_CAPTURING_ON_GRID,
            EuclidianStyleConstants.POINT_CAPTURING_OFF
        };
        for (int mode : modes) {
            view.setPointCapturing(mode);
            assertEquals(mode, view.getPointCapturingMode(), "视图应读取更新后的点捕捉模式");
            assertEquals(mode, settings.getPointCapturingMode(), "设置应同步保存点捕捉模式");
        }
    }

    @Test
    void pointCaptureMenuIndexMappingMatchesDesktopOrder() {
        assertEquals(0, GfvEuclidianStyleBar.modeToPointCaptureIndex(
                EuclidianStyleConstants.POINT_CAPTURING_AUTOMATIC));
        assertEquals(1, GfvEuclidianStyleBar.modeToPointCaptureIndex(
                EuclidianStyleConstants.POINT_CAPTURING_ON));
        assertEquals(2, GfvEuclidianStyleBar.modeToPointCaptureIndex(
                EuclidianStyleConstants.POINT_CAPTURING_ON_GRID));
        assertEquals(3, GfvEuclidianStyleBar.modeToPointCaptureIndex(
                EuclidianStyleConstants.POINT_CAPTURING_OFF));
        assertEquals(EuclidianStyleConstants.POINT_CAPTURING_AUTOMATIC,
                GfvEuclidianStyleBar.pointCaptureIndexToMode(0));
        assertEquals(EuclidianStyleConstants.POINT_CAPTURING_ON,
                GfvEuclidianStyleBar.pointCaptureIndexToMode(1));
        assertEquals(EuclidianStyleConstants.POINT_CAPTURING_ON_GRID,
                GfvEuclidianStyleBar.pointCaptureIndexToMode(2));
        assertEquals(EuclidianStyleConstants.POINT_CAPTURING_OFF,
                GfvEuclidianStyleBar.pointCaptureIndexToMode(3));
    }

    @Test
    void applyHorizontalAlignmentReadsBackFromGeoText() {
        AppCommon app = newApp();
        app.getKernel().getAlgebraProcessor()
                .processAlgebraCommand("t = Text[\"hello\", (1, 2)]", false);
        GeoElement geo = app.getKernel().lookupLabel("t");
        assertNotNull(geo);
        assertTrue(geo instanceof GeoText);
        GeoText text = (GeoText) geo;
        List<GeoElement> geos = List.of(text);

        assertTrue(GfvEuclidianStyleBar.applyHorizontalAlignment(
                geos, GfvEuclidianStyleBar.HORIZONTAL_ALIGN_LEFT));
        assertEquals(-1, text.getHorizontalAlignment());
        assertFalse(GfvEuclidianStyleBar.applyHorizontalAlignment(
                geos, GfvEuclidianStyleBar.HORIZONTAL_ALIGN_LEFT));

        assertTrue(GfvEuclidianStyleBar.applyHorizontalAlignment(
                geos, GfvEuclidianStyleBar.HORIZONTAL_ALIGN_CENTER));
        assertEquals(0, text.getHorizontalAlignment());

        assertTrue(GfvEuclidianStyleBar.applyHorizontalAlignment(
                geos, GfvEuclidianStyleBar.HORIZONTAL_ALIGN_RIGHT));
        assertEquals(1, text.getHorizontalAlignment());
    }

    @Test
    void angleIntervalStyleAndApplyUpdateAngleStyle() {
        AppCommon app = newApp();
        app.getKernel().getAlgebraProcessor()
                .processAlgebraCommand("alpha = Angle[(0, 0), (1, 0), (0, 1)]", false);
        GeoElement geo = app.getKernel().lookupLabel("alpha");
        assertNotNull(geo);
        assertTrue(geo instanceof GeoAngle);
        assertEquals(3, GfvEuclidianStyleBar.angleIntervalCount());
        assertEquals(GeoAngle.AngleStyle.ANTICLOCKWISE,
                GfvEuclidianStyleBar.angleIntervalStyle(0));
        assertEquals(GeoAngle.AngleStyle.NOTREFLEX,
                GfvEuclidianStyleBar.angleIntervalStyle(1));
        assertEquals(GeoAngle.AngleStyle.ISREFLEX,
                GfvEuclidianStyleBar.angleIntervalStyle(2));
        assertEquals(GeoAngle.AngleStyle.ANTICLOCKWISE,
                GfvEuclidianStyleBar.angleIntervalStyle(3));

        assertNotNull(EuclidianStyleBarStatic.checkGeosForAngleInterval(List.of(geo)));
        AngleProperties angle = (AngleProperties) geo;
        assertEquals(0, angle.getAngleStyle().getXmlVal());
        assertTrue(EuclidianStyleBarStatic.applyAngleInterval(List.of(geo), 1));
        assertEquals(1, angle.getAngleStyle().getXmlVal());
        assertFalse(EuclidianStyleBarStatic.applyAngleInterval(List.of(geo), 1));
        assertTrue(EuclidianStyleBarStatic.applyAngleInterval(List.of(geo), 2));
        assertEquals(2, angle.getAngleStyle().getXmlVal());
    }

    @Test
    void tableTextFormatHelpersAndApplyPreserveState() {
        AppCommon app = newApp();
        app.getKernel().getAlgebraProcessor()
                .processAlgebraCommand("tt = TableText[{{1, 2}, {3, 4}}, \"l\"]", false);
        GeoElement geo = app.getKernel().lookupLabel("tt");
        assertNotNull(geo);
        assertTrue(geo instanceof GeoText);
        AlgoTableText table = EuclidianStyleBarStatic.updateTableText(List.of(geo), 0);
        assertNotNull(table);
        assertEquals("l", GfvEuclidianStyleBar.getTableJustification(table));
        assertEquals(0, GfvEuclidianStyleBar.tableBracketIndex(table));
        assertFalse(table.isVerticalLines());
        assertFalse(table.isHorizontalLines());

        EuclidianStyleBarStatic.applyTableTextFormat(
                List.of(geo), "c", true, true, 2, app);
        List<GeoElement> selected = app.getSelectionManager().getSelectedGeos();
        assertFalse(selected.isEmpty());
        GeoElement redefined = selected.get(0);
        assertTrue(redefined instanceof GeoText);
        assertTrue(redefined.getParentAlgorithm() instanceof AlgoTableText);
        AlgoTableText updated = (AlgoTableText) redefined.getParentAlgorithm();
        assertEquals("c", GfvEuclidianStyleBar.getTableJustification(updated));
        assertEquals(2, GfvEuclidianStyleBar.tableBracketIndex(updated));
        assertTrue(updated.isVerticalLines());
        assertTrue(updated.isHorizontalLines());
        assertEquals("(", updated.getOpenSymbol());
        assertEquals(")", updated.getCloseSymbol());
    }
}
