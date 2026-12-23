package com.bingbaihanji.gfv.smoke;

import java.io.File;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.List;

import com.bingbaihanji.geo.common.awt.GColor;
import com.bingbaihanji.geo.common.euclidian3D.EuclidianView3DInterface;
import com.bingbaihanji.geo.common.kernel.geos.GeoBoolean;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.main.OptionType;
import com.bingbaihanji.geo.common.main.settings.EuclidianSettings3D;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.GfvFrame;
import com.bingbaihanji.gfv.euclidian.EuclidianViewFx;
import com.bingbaihanji.gfv.euclidian3d.Gfv3DViewport;
import com.bingbaihanji.gfv.euclidian3d.GfvEuclidian3DView;
import com.bingbaihanji.gfv.gui.GfvGuiManager;
import com.bingbaihanji.gfv.gui.property.GfvPropertiesDialog;
import com.bingbaihanji.gfv.gui.property.GfvPropertiesView;

/**
 * GFV 冒烟测试的 3D 绘图区检查.
 * <p>
 * 覆盖 3D OpenGL 渲染与快照, 3D 对象创建, GPU 拾取, 3D .ggb 保存/重载往返,
 * 兼容 web Classic 3D 导出文件渲染以及 3D 设置页签与属性应用检查.
 */
final class GfvSmoke3DChecks {

    private final GfvSmokeContext ctx;
    private final GfvApp app;
    private final GfvFrame frame;
    private final GfvGuiManager gui;
    private final File input;

    /** 兼容导出检查阶段捕获的 3D 视图. */
    private GfvEuclidian3DView exportView;

    /** 兼容导出检查阶段捕获的 3D 视口. */
    private Gfv3DViewport exportVp;

    /** 兼容导出检查阶段捕获的 2D 绘图区引用. */
    private EuclidianViewFx export2dView;

    /**
     * 构造 3D 检查器.
     *
     * @param ctx 冒烟共享上下文
     */
    GfvSmoke3DChecks(GfvSmokeContext ctx) {
        this.ctx = ctx;
        this.app = ctx.app;
        this.frame = ctx.frame;
        this.gui = ctx.gui;
        this.input = ctx.input;
    }

    /**
     * 获取兼容导出检查阶段捕获的 3D 视图.
     *
     * @return 3D 视图, 未初始化为 null
     */
    GfvEuclidian3DView getExportView() {
        return exportView;
    }

    /**
     * 获取兼容导出检查阶段捕获的 2D 绘图区引用.
     *
     * @return 2D 绘图区
     */
    EuclidianViewFx getExport2dView() {
        return export2dView;
    }

    /**
     * 执行 M5 3D 渲染, 对象构建, GPU 拾取与 .ggb 保存/重载往返检查.
     *
     * @throws Exception 快照保存失败
     */
    void runRenderAndRoundtripCheck() throws Exception {
        // M5 3D 绘图区: ZONEM OpenGL 渲染, 3D 对象, GPU 拾取, 截图与 3D .ggb 往返
        gui.setShowView(true, GfvApp.VIEW_EUCLIDIAN3D);
        frame.getRoot().applyCss();
        frame.getRoot().layout();
        GfvEuclidian3DView view3d = gui.getGfvEuclidian3DView();
        Gfv3DViewport vp3d = view3d == null ? null : view3d.getViewport();
        if (view3d != null && vp3d != null) {
            String[] cmds3d = {
                "P3=(0,0,0)", "Q3=(1,0.5,0)", "R3=(1,1,0)", "cube3=Cube(P3,Q3,R3)",
                "sph3=Sphere((3,0,2),1)", "seg3=Segment((0,0,0),(2,2,2))",
                "cir3=Circle((0,0,0),1.5)",
                "HF1=(1,0,0)", "HF2=(3,0,0)", "HP=(2,1,0)",
                "hyp3=Hyperbola(HF1,HF2,HP)",
                "PF=(0,1,0)", "LD1=(0,-1,0)", "LD2=(1,-1,0)",
                "dl=Line(LD1,LD2)", "par3=Parabola(PF,dl)"
            };
            for (String c : cmds3d) {
                try {
                    app.getKernel().getAlgebraProcessor().processAlgebraCommand(c, false);
                } catch (Throwable t) {
                    t.printStackTrace();
                }
            }
            frame.getRoot().applyCss();
            frame.getRoot().layout();
            view3d.rebuildNow();
            boolean firstFrame3d = vp3d.waitForFirstFrame(5000);
            File png3d = new File(input.getAbsolutePath() + ".3d.png");
            boolean captured3d = vp3d.captureToPng(png3d, 5000);
            int nonBg3d = ctx.countNonBackgroundPixels(png3d);
            ctx.log("GFV_SMOKE_3D first=" + firstFrame3d + " frames="
                    + vp3d.getFrameCount() + " objects=" + view3d.getSnapshotObjectCount()
                    + " labels=" + view3d.getLabelCount() + " pickable="
                    + view3d.getPickableCount() + " uploaded=" + vp3d.getRenderedObjectCount()
                    + " drawCalls=" + vp3d.getLastDrawCalls() + " glFailures="
                    + vp3d.getGlFailureCount() + " pngNonBg=" + nonBg3d);
            ctx.view3dOk = firstFrame3d && captured3d && nonBg3d > 1000
                    && view3d.getSnapshotObjectCount() >= 5 && view3d.getLabelCount() > 0
                    && vp3d.getFrameCount() > 0 && vp3d.getRenderedObjectCount() > 0
                    && vp3d.getLastDrawCalls() > 0 && vp3d.getGlFailureCount() == 0
                    && gui.showView(GfvApp.VIEW_EUCLIDIAN3D);
            // GPU 拾取球面中心投影点
            double[] pickScreen3d = vp3d.requestPickAtGeoPoint(3, 0, 2);
            boolean picked3d = vp3d.awaitPick(4000);
            int pickId3d = vp3d.getLastPickId();
            String pickedLabel3d = view3d.getGeoLabelForPickId(pickId3d);
            ctx.log("GFV_SMOKE_3D_PICK screen="
                    + (pickScreen3d == null ? "null"
                            : pickScreen3d[0] + "," + pickScreen3d[1])
                    + " picked=" + picked3d + " id=" + pickId3d + " label="
                    + pickedLabel3d);
            ctx.pick3dOk = picked3d && pickId3d > 0 && "sph3".equals(pickedLabel3d);
            // 3D 保存与 XML 校验
            File out3d = new File(input.getAbsolutePath() + ".3d.roundtrip.ggb");
            boolean saved3d = app.saveFile(out3d);
            boolean xml3d = ctx.zipFileContains(out3d, "geogebra.xml", "euclidianView3D")
                    && ctx.zipFileContains(out3d, "geogebra.xml", "point3d");
            ctx.save3dOk = saved3d && xml3d && out3d.length() > 0;
            // 重载 3D 文件
            boolean reloaded3d = app.loadFile(out3d);
            gui.updateGUIafterLoadFile(reloaded3d, false);
            frame.getRoot().applyCss();
            frame.getRoot().layout();
            view3d.rebuildNow();
            boolean reloadedSph = app.getKernel().lookupLabel("sph3") != null;
            // 强制渲染一帧重载后的场景快照, 并验证 GL 网格已上传
            File png3dReload = new File(input.getAbsolutePath() + ".3d-reload.png");
            boolean reloadCaptured = vp3d.captureToPng(png3dReload, 5000);
            ctx.reload3dOk = reloaded3d && reloadedSph && reloadCaptured
                    && view3d.getSnapshotObjectCount() >= 5
                    && vp3d.getRenderedObjectCount() > 0;
            ctx.log("GFV_SMOKE_3D_FILE saved=" + saved3d + " xml=" + xml3d
                    + " reloaded=" + reloaded3d + " sph=" + reloadedSph
                    + " snapshotObj=" + view3d.getSnapshotObjectCount());
            File png3dFinal = new File(input.getAbsolutePath() + ".3d-window.png");
            ctx.saveSceneSnapshot(frame.getScene(), png3dFinal);
            ctx.log("GFV_SMOKE_3D_PNG " + png3dFinal.getAbsolutePath());
        }
    }

    /**
     * 执行兼容 web Classic 3D 导出文件检查.
     *
     * @throws Exception 样本文件复制或快照保存失败
     */
    void runCompatibilityExportCheck() throws Exception {
        // 兼容 web Classic 3D 导出文件: EV2 映射到 EV1 2D 视图, 自动打开 3D,
        // 渲染参数曲面 GeoSurfaceCartesian3D 与绝对定位 LaTeX 文本
        File fixture = new File(input.getParentFile(), "3d-surface-export.ggb");
        try (InputStream in = getClass()
                .getResourceAsStream("/gfv/samples/3d-surface-export.ggb")) {
            if (in != null) {
                Files.copy(in, fixture.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }
        }
        boolean loadedExport = fixture.exists() && gui.loadFile(fixture, false);
        frame.getRoot().applyCss();
        frame.getRoot().layout();
        exportView = gui.getGfvEuclidian3DView();
        exportVp = exportView == null ? null : exportView.getViewport();
        export2dView = (EuclidianViewFx) app.getEuclidianView1();
        EuclidianViewFx evExport = export2dView;
        evExport.paintNow();
        double ev1Scale = app.getSettings().getEuclidian(1).getXscale();
        boolean drawableF = app.getKernel().lookupLabel("f") != null
                && evExport.getDrawableFor(app.getKernel().lookupLabel("f")) != null;
        boolean drawableA = app.getKernel().lookupLabel("a") != null
                && evExport.getDrawableFor(app.getKernel().lookupLabel("a")) != null;
        ctx.export2dCompatOk = loadedExport && gui.getGfvLayout().isGraphicsViewVisible()
                && !gui.isAlgebraViewVisible()
                && Math.abs(ev1Scale - 11.06668462319021) < 0.2
                && drawableF && drawableA;
        if (exportView != null && exportVp != null) {
            exportView.applyViewSettingsFromStore();
            exportView.rebuildNow();
            boolean titleLabel = exportView.containsLabelText("Solid of Revolution");
            boolean volumeLabel = exportView.containsLabelText("Volume");
            GeoElement boolI = app.getKernel().lookupLabel("i");
            boolean hiddenVolume = false;
            if (boolI instanceof GeoBoolean geoBool) {
                geoBool.setValue(false);
                geoBool.updateCascade();
                exportView.rebuildNow();
                hiddenVolume = !exportView.containsLabelText("Volume");
                geoBool.setValue(true);
                geoBool.updateCascade();
                exportView.rebuildNow();
            }
            boolean restoredVolume = exportView.containsLabelText("Volume");
            File pngExport = new File(input.getAbsolutePath() + ".3d-export.png");
            boolean capturedExport = exportVp.captureToPng(pngExport, 5000);
            int nonBgExport = ctx.countNonBackgroundPixels(pngExport);
            File pngWindowExport = new File(input.getAbsolutePath()
                    + ".3d-export-window.png");
            ctx.saveSceneSnapshot(frame.getScene(), pngWindowExport);
            ctx.log("GFV_SMOKE_3D_EXPORT loaded=" + loadedExport
                    + " show3d=" + gui.showView(GfvApp.VIEW_EUCLIDIAN3D)
                    + " algebraHidden=" + !gui.isAlgebraViewVisible()
                    + " ev1Scale=" + ev1Scale + " drawableF=" + drawableF
                    + " drawableA=" + drawableA + " snap="
                    + exportView.getSnapshotObjectCount() + " labels="
                    + exportView.getLabelCount() + " pickable="
                    + exportView.getPickableCount() + " title=" + titleLabel
                    + " volume=" + volumeLabel + " hiddenVolume=" + hiddenVolume
                    + " restoredVolume=" + restoredVolume + " captured="
                    + capturedExport + " nonBg=" + nonBgExport);
            ctx.export3dCompatOk = gui.showView(GfvApp.VIEW_EUCLIDIAN3D)
                    && exportView.getSnapshotObjectCount() >= 4
                    && exportView.getPickableCount() >= 1 && capturedExport
                    && nonBgExport > 1000 && exportVp.getGlFailureCount() == 0;
            ctx.exportTextOk = titleLabel && volumeLabel && hiddenVolume
                    && restoredVolume;
        }
    }

    /**
     * 执行 3D 设置对话框页签与 3D 属性设置应用检查.
     *
     * @return 设置对话框成功创建并处理时返回 true, 用于决定后续 3D 导出检查是否执行
     * @throws Exception 快照保存失败
     */
    boolean runSettingsCheck() throws Exception {
        // 3D 视图打开时设置对话框应正常构造 3D 设置页签 (避免空 view NPE)
        GfvPropertiesDialog settings3d = gui.showSettingsDialog(OptionType.EUCLIDIAN3D);
        if (settings3d == null) {
            return false;
        }
        GfvPropertiesView propsView = gui.getPropertiesView();
        boolean dockVisible = gui.showView(GfvApp.VIEW_PROPERTIES)
                && propsView != null
                && !propsView.isObjectMode()
                && settings3d.getStage() == gui.getStage();
        List<String> tabs = settings3d.getSelector().getTabTitles();
        String title3d = app.getLocalization().getMenu("GraphicsView3D");
        int index3d = tabs.indexOf(title3d);
        if (index3d >= 0) {
            settings3d.getSelector().setSelectedTabIndex(index3d);
        }
        settings3d.getStage().getScene().getRoot().applyCss();
        settings3d.getStage().getScene().getRoot().layout();
        ctx.saveSceneSnapshot(settings3d.getStage().getScene(),
                new File(input.getAbsolutePath() + ".settings-3d.png"));
        boolean had3d = index3d >= 0;
        settings3d.close();
        ctx.settings3dOk = had3d && dockVisible
                && gui.getOpenPropertyDialogCount() == 0
                && !gui.showView(GfvApp.VIEW_PROPERTIES)
                && gui.showView(GfvApp.VIEW_EUCLIDIAN3D);
        // 通过 3D 设置对象切换网格/投影/颜色, 验证属性设置变化会触发场景重建
        if (app.getSettings().getEuclidian(-1) instanceof EuclidianSettings3D s3d) {
            boolean gridBefore = s3d.getShowGrid();
            s3d.showGrid(!gridBefore);
            boolean gridApplied = s3d.getShowGrid() != gridBefore;
            s3d.showGrid(gridBefore);
            int projectionBefore = s3d.getProjection();
            s3d.setProjection(EuclidianView3DInterface.PROJECTION_PERSPECTIVE);
            boolean perspectiveApplied = exportVp != null && !exportVp.isOrthographic();
            s3d.setProjection(EuclidianView3DInterface.PROJECTION_ORTHOGRAPHIC);
            boolean orthographicApplied = exportVp != null && exportVp.isOrthographic();
            s3d.setProjection(projectionBefore);
            GColor bgBefore = s3d.getBackground();
            s3d.setBackground(GColor.newColorRGB(0x102030));
            boolean backgroundApplied = s3d.getBackground() != null
                    && s3d.getBackground().getRed() == 0x10;
            s3d.setBackground(bgBefore);
            boolean coloredBefore = s3d.getHasColoredAxes();
            s3d.setHasColoredAxes(!coloredBefore);
            boolean axesColorApplied = s3d.getHasColoredAxes() != coloredBefore;
            s3d.setHasColoredAxes(coloredBefore);
            boolean clippingBefore = s3d.showClippingCube();
            s3d.setShowClippingCube(!clippingBefore);
            boolean clippingApplied = s3d.showClippingCube() != clippingBefore;
            s3d.setShowClippingCube(clippingBefore);
            boolean angleApplied = false;
            if (exportVp != null) {
                double aBefore = exportVp.getPoseAngleA();
                double bBefore = exportVp.getPoseAngleB();
                exportVp.setViewRotationAngles(30.0, 20.0);
                angleApplied = Math.abs(exportVp.getPoseAngleA() - 30.0) < 1e-6
                        && Math.abs(exportVp.getPoseAngleB() - 20.0) < 1e-6;
                exportVp.setViewRotationAngles(aBefore, bBefore);
            }
            ctx.settings3dOk = ctx.settings3dOk && gridApplied && perspectiveApplied
                    && orthographicApplied && backgroundApplied
                    && axesColorApplied && clippingApplied && angleApplied
                    && exportView.getSnapshotObjectCount() >= 4;
        } else {
            ctx.settings3dOk = false;
        }
        return true;
    }
}
