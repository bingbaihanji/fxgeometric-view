package com.bingbaihanji.gfv.euclidian3d;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicInteger;

import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import com.bingbaihanji.geo.common.euclidian.EuclidianView;
import com.bingbaihanji.geo.common.euclidian3D.EuclidianView3DInterface;
import com.bingbaihanji.geo.common.jre.headless.AppCommon;
import com.bingbaihanji.geo.common.jre.headless.LocalizationCommon;
import com.bingbaihanji.geo.common.jre.headless.Utf8Control;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.geo.common.main.settings.EuclidianSettings3D;
import com.bingbaihanji.geo.common.main.settings.config.AppConfigDefault;
import com.bingbaihanji.geo.ggbjdk.factories.GgbjdkAwtFactory;
import com.bingbaihanji.gfv.gui.property.GfvShowClippingProperty;
import com.bingbaihanji.gfv.gui.property.GfvUseClippingProperty;
import com.bingbaihanji.gfv.gui.stylebar.GfvEuclidian3DStyleBar.ViewDirection;

/**
 * 3D 风格栏与设置页签相关的纯逻辑单元测试 (不依赖 OpenGL 上下文).
 */
class Gfv3DStyleSettingsTest {

    /**
     * 创建无头应用与 3D 设置.
     *
     * @return 测试应用
     */
    private static AppCommon newApp() {
        LocalizationCommon localization = new LocalizationCommon(2);
        localization.setResourceBundleControl(new Utf8Control());
        return new AppCommon(localization, new GgbjdkAwtFactory(), new AppConfigDefault());
    }

    /**
     * 获取测试应用的 3D 设置.
     *
     * @param app 测试应用
     * @return 3D 设置
     */
    private static EuclidianSettings3D settings3D(AppCommon app) {
        return (EuclidianSettings3D) app.getSettings().getEuclidian(-1);
    }

    @Test
    void clippingCubeSettingsToggleFlagsAndNotifyListeners() {
        AppCommon app = newApp();
        EuclidianSettings3D settings = settings3D(app);
        AtomicInteger changes = new AtomicInteger();
        settings.addListener(ev -> changes.incrementAndGet());

        assertFalse(settings.showClippingCube());
        assertFalse(settings.useClippingCube());
        assertEquals(1, settings.getClippingReduction());

        settings.setShowClippingCube(true);
        assertTrue(settings.showClippingCube());
        assertEquals(1, changes.get());
        // 重复写入相同值不应再次触发设置变更
        settings.setShowClippingCube(true);
        assertEquals(1, changes.get());

        settings.setUseClippingCube(true);
        assertTrue(settings.useClippingCube());
        assertEquals(2, changes.get());
        settings.setClippingReduction(3);
        assertEquals(3, settings.getClippingReduction());
        assertEquals(3, changes.get());

        settings.setShowClippingCube(false);
        settings.setUseClippingCube(false);
        assertFalse(settings.showClippingCube());
        assertFalse(settings.useClippingCube());
        assertEquals(5, changes.get());
    }

    @Test
    void showPlateToggleReportsChange() {
        AppCommon app = newApp();
        EuclidianSettings3D settings = settings3D(app);
        assertTrue(settings.getShowPlate());
        assertTrue(settings.setShowPlate(false));
        assertFalse(settings.getShowPlate());
        assertFalse(settings.setShowPlate(false));
        assertTrue(settings.setShowPlate(true));
        assertTrue(settings.getShowPlate());
        settings.togglePlane();
        assertFalse(settings.getShowPlate());
    }

    @Test
    void rotationAnglesUpdateResetAndNotify() {
        AppCommon app = newApp();
        EuclidianSettings3D settings = settings3D(app);
        AtomicInteger changes = new AtomicInteger();
        settings.addListener(ev -> changes.incrementAndGet());
        assertEquals(EuclidianView3DInterface.ANGLE_ROT_OZ, settings.getAngleA(), 1.0e-9);
        assertEquals(EuclidianView3DInterface.ANGLE_ROT_XOY, settings.getAngleB(), 1.0e-9);

        settings.setRotXYinDegrees(-90.0, 90.0);
        assertEquals(-90.0, settings.getAngleA(), 1.0e-9);
        assertEquals(90.0, settings.getAngleB(), 1.0e-9);
        assertEquals(1, changes.get());

        // 相同角度不触发变更
        settings.setRotXYinDegrees(-90.0, 90.0);
        assertEquals(1, changes.get());

        // 视图帧更新接口静默写入, 不触发监听器
        settings.setRotXYinDegreesFromView(-45.0, 35.0);
        assertEquals(-45.0, settings.getAngleA(), 1.0e-9);
        assertEquals(35.0, settings.getAngleB(), 1.0e-9);
        assertEquals(1, changes.get());

        settings.setStandardView();
        assertEquals(EuclidianView3DInterface.ANGLE_ROT_OZ, settings.getAngleA(), 1.0e-9);
        assertEquals(EuclidianView3DInterface.ANGLE_ROT_XOY, settings.getAngleB(), 1.0e-9);
        assertEquals(EuclidianView.SCALE_STANDARD, settings.getXscale(), 1.0e-9);
        assertEquals(EuclidianView.SCALE_STANDARD, settings.getYscale(), 1.0e-9);
        assertEquals(EuclidianView.SCALE_STANDARD, settings.getZscale(), 1.0e-9);
    }

    @Test
    void showClippingPropertyReadsAndWritesSettings() {
        AppCommon app = newApp();
        EuclidianSettings3D settings = settings3D(app);
        Localization localization = app.getLocalization();
        GfvShowClippingProperty property = new GfvShowClippingProperty(localization, settings);

        assertEquals("ShowClipping", property.getRawName());
        assertEquals(localization.getMenu("ShowClipping"), property.getName());
        assertSame(settings, property.getSettings());
        assertFalse(property.getValue());

        property.setValue(true);
        assertTrue(property.getValue());
        assertTrue(settings.showClippingCube());

        property.setValue(false);
        assertFalse(property.getValue());
        assertFalse(settings.showClippingCube());

        // null 视为关闭, 避免拆箱 NPE
        property.setValue(true);
        property.setValue(null);
        assertFalse(property.getValue());
    }

    @Test
    void useClippingPropertyReadsAndWritesSettings() {
        AppCommon app = newApp();
        EuclidianSettings3D settings = settings3D(app);
        Localization localization = app.getLocalization();
        GfvUseClippingProperty property = new GfvUseClippingProperty(localization, settings);

        assertEquals("UseClipping", property.getRawName());
        assertEquals(localization.getMenu("UseClipping"), property.getName());
        assertSame(settings, property.getSettings());
        assertFalse(property.getValue());

        property.setValue(true);
        assertTrue(property.getValue());
        assertTrue(settings.useClippingCube());

        property.setValue(false);
        assertFalse(property.getValue());
        assertFalse(settings.useClippingCube());
    }

    @Test
    void viewDirectionPresetsExposeExpectedAnglesAndMatching() {
        assertEquals(EuclidianView3DInterface.ANGLE_ROT_OZ,
                ViewDirection.DEFAULT.getAngleADeg(), 1.0e-9);
        assertEquals(EuclidianView3DInterface.ANGLE_ROT_XOY,
                ViewDirection.DEFAULT.getAngleBDeg(), 1.0e-9);
        assertEquals(-90.0, ViewDirection.XY.getAngleADeg(), 1.0e-9);
        assertEquals(90.0, ViewDirection.XY.getAngleBDeg(), 1.0e-9);
        assertEquals(-90.0, ViewDirection.XZ.getAngleADeg(), 1.0e-9);
        assertEquals(0.0, ViewDirection.XZ.getAngleBDeg(), 1.0e-9);
        assertEquals(0.0, ViewDirection.YZ.getAngleADeg(), 1.0e-9);
        assertEquals(0.0, ViewDirection.YZ.getAngleBDeg(), 1.0e-9);
        assertEquals(-45.0, ViewDirection.ISOMETRIC.getAngleADeg(), 1.0e-9);
        assertEquals(35.264389682754654, ViewDirection.ISOMETRIC.getAngleBDeg(), 1.0e-9);
        assertTrue(ViewDirection.DEFAULT.getTextKey().startsWith("view3d.view."));
        assertTrue(ViewDirection.ISOMETRIC.getTextKey().startsWith("view3d.view."));

        assertSame(ViewDirection.DEFAULT, ViewDirection.matching(-60.0, 20.0));
        assertSame(ViewDirection.XY, ViewDirection.matching(-90.0, 90.0));
        assertSame(ViewDirection.XZ, ViewDirection.matching(-90.0, 0.0));
        assertSame(ViewDirection.YZ, ViewDirection.matching(0.0, 0.0));
        assertSame(ViewDirection.ISOMETRIC, ViewDirection.matching(-45.0, 35.264389682754654));
        // 容差范围内仍可匹配
        assertSame(ViewDirection.XY, ViewDirection.matching(-89.98, 90.01));
        assertNull(ViewDirection.matching(12.5, 45.0));
    }

    @Test
    void viewDirectionPresetOrientationsLookAlongExpectedAxes() {
        assertEyeDirection(ViewDirection.DEFAULT, new Vector3f(0.4698463f, 0.3420201f, 0.8137977f));
        // 俯视 xOy: 眼睛位于 +Z (渲染空间 +Y) 方向
        assertEyeDirection(ViewDirection.XY, new Vector3f(0.0f, 1.0f, 0.0f));
        // 正视 xOz: 眼睛位于 -Y (渲染空间 +Z) 方向
        assertEyeDirection(ViewDirection.XZ, new Vector3f(0.0f, 0.0f, 1.0f));
        // 侧视 yOz: 眼睛位于 +X 方向
        assertEyeDirection(ViewDirection.YZ, new Vector3f(1.0f, 0.0f, 0.0f));
        // 等轴测: 三轴投影等长, 眼睛方向为 (1, 1, 1) 归一化
        assertEyeDirection(ViewDirection.ISOMETRIC, new Vector3f(1.0f, 1.0f, 1.0f).normalize());
    }

    /**
     * 断言预设视角的相机眼睛朝向.
     *
     * @param direction 视角预设
     * @param expected 期望的渲染空间眼睛朝向 (无需预先归一化)
     */
    private static void assertEyeDirection(ViewDirection direction, Vector3f expected) {
        Quaternionf q = Gfv3DViewport.geoGebraOrientation(direction.getAngleADeg(),
                direction.getAngleBDeg());
        Vector3f eye = q.transform(new Vector3f(0.0f, 0.0f, 1.0f));
        Vector3f unit = new Vector3f(expected).normalize();
        assertEquals(unit.x, eye.x, 1.0e-4f);
        assertEquals(unit.y, eye.y, 1.0e-4f);
        assertEquals(unit.z, eye.z, 1.0e-4f);
    }

    @Test
    void normalizeAngleDegreesWrapsToHalfOpenRange() {
        assertEquals(0.0, Gfv3DViewport.normalizeAngleDegrees(0.0), 1.0e-9);
        assertEquals(-60.0, Gfv3DViewport.normalizeAngleDegrees(-60.0), 1.0e-9);
        assertEquals(90.0, Gfv3DViewport.normalizeAngleDegrees(90.0), 1.0e-9);
        assertEquals(-180.0, Gfv3DViewport.normalizeAngleDegrees(180.0), 1.0e-9);
        assertEquals(-180.0, Gfv3DViewport.normalizeAngleDegrees(-180.0), 1.0e-9);
        assertEquals(-170.0, Gfv3DViewport.normalizeAngleDegrees(190.0), 1.0e-9);
        assertEquals(170.0, Gfv3DViewport.normalizeAngleDegrees(-190.0), 1.0e-9);
        assertEquals(-180.0, Gfv3DViewport.normalizeAngleDegrees(540.0), 1.0e-9);
        assertEquals(0.0, Gfv3DViewport.normalizeAngleDegrees(360.0), 1.0e-9);
        assertEquals(1.0, Gfv3DViewport.normalizeAngleDegrees(361.0), 1.0e-9);
        assertEquals(-1.0, Gfv3DViewport.normalizeAngleDegrees(-361.0), 1.0e-9);
        assertTrue(Double.isNaN(Gfv3DViewport.normalizeAngleDegrees(Double.NaN)));
        assertTrue(Double.isInfinite(Gfv3DViewport.normalizeAngleDegrees(Double.POSITIVE_INFINITY)));
    }
}
