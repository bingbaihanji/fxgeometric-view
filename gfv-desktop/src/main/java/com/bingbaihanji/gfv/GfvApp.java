package com.bingbaihanji.gfv;

import java.io.File;
import java.io.FileInputStream;
import java.util.HashMap;
import java.util.Map;

import com.bingbaihanji.geo.common.awt.AwtFactory;
import com.bingbaihanji.geo.common.awt.MyImage;
import com.bingbaihanji.geo.common.euclidian.DrawEquation;
import com.bingbaihanji.geo.common.euclidian.EuclidianController;
import com.bingbaihanji.geo.common.euclidian.EuclidianView;
import com.bingbaihanji.geo.common.jre.headless.AppCommon;
import com.bingbaihanji.geo.common.jre.headless.AppDI;
import com.bingbaihanji.geo.common.jre.headless.LocalizationCommon;
import com.bingbaihanji.geo.common.jre.headless.Utf8Control;
import com.bingbaihanji.geo.common.jre.io.MyXMLioJre;
import com.bingbaihanji.geo.common.kernel.Construction;
import com.bingbaihanji.geo.common.kernel.Kernel;
import com.bingbaihanji.geo.common.main.settings.LabelVisibility;
import com.bingbaihanji.geo.common.main.settings.config.AppConfigDefault;
import com.bingbaihanji.geo.common.util.ImageManager;
import com.bingbaihanji.geo.common.util.debug.Log;
import com.bingbaihanji.geo.javafx.awt.FxAwtFactory;
import com.bingbaihanji.gfv.euclidian.DrawEquationFx;
import com.bingbaihanji.gfv.euclidian.EuclidianControllerFx;
import com.bingbaihanji.gfv.euclidian.EuclidianViewFx;
import com.bingbaihanji.gfv.io.GFileHandler;
import com.bingbaihanji.gfv.io.GfvXmlio;
import com.bingbaihanji.gfv.util.ImageManagerFx;

import javafx.application.Platform;

/**
 * GFV 桌面版应用对象（对照 GeoGebra desktop 的 AppD，基于 AppCommon 扩展）。
 * <p>
 * 提供 JavaFX 视图/控制器/绘图上下文/公式渲染/图片管理/.ggb 读写等平台实现。
 */
public class GfvApp extends AppCommon implements AppDI {

    private final Map<String, MyImage> externalImages = new HashMap<>();
    private DrawEquationFx drawEquation;
    private ImageManagerFx imageManager;
    private File currentFile;

    public GfvApp() {
        super(createLocalization(), new FxAwtFactory(), new AppConfigDefault());
    }

    private static LocalizationCommon createLocalization() {
        LocalizationCommon localization = new LocalizationCommon(2);
        localization.setResourceBundleControl(new Utf8Control());
        return localization;
    }

    // ------------------------------------------------------------------
    // 平台钩子
    // ------------------------------------------------------------------

    @Override
    public EuclidianController newEuclidianController(Kernel kernel1) {
        return new EuclidianControllerFx(this, kernel1);
    }

    @Override
    protected EuclidianView newEuclidianView(boolean[] showAxes1, boolean showGrid1) {
        getSettings().getEuclidian(1).setPreferredSize(
                AwtFactory.getPrototype().newDimension(800, 600));
        return new EuclidianViewFx(
                getEuclidianController(), showAxes1, showGrid1, 1, getSettings().getEuclidian(1));
    }

    @Override
    public DrawEquation getDrawEquation() {
        if (drawEquation == null) {
            drawEquation = new DrawEquationFx();
        }
        return drawEquation;
    }

    @Override
    public MyXMLioJre createXMLio(Construction cons) {
        return new GfvXmlio(cons.getKernel(), cons);
    }

    @Override
    public ImageManager getImageManager() {
        if (imageManager == null) {
            imageManager = new ImageManagerFx();
        }
        return imageManager;
    }

    @Override
    public void invokeLater(Runnable runnable) {
        Platform.runLater(runnable);
    }

    @Override
    public LabelVisibility getCurrentLabelingStyle() {
        // M1 尚无代数区：与经典桌面版（代数区可见）一致，默认使用构造默认标签可见性
        return LabelVisibility.UseDefaults;
    }

    // ------------------------------------------------------------------
    // AppDI
    // ------------------------------------------------------------------

    @Override
    public void addExternalImage(String name, MyImage img) {
        if (name != null && img != null) {
            externalImages.put(name, img);
        }
    }

    @Override
    public MyImage getExportImage(double thumbnailPixelsX, double thumbnailPixelsY) {
        // 缩略图导出在后续阶段实现
        return null;
    }

    @Override
    public MyImage getExternalImage(String fileName) {
        return fileName == null ? null : externalImages.get(fileName);
    }

    // ------------------------------------------------------------------
    // 文件读写（.ggb）
    // ------------------------------------------------------------------

    /**
     * 加载 .ggb/.ggt 文件。
     *
     * @param file 文件
     * @return 是否成功
     */
    public boolean loadFile(File file) {
        if (file == null || !file.exists()) {
            return false;
        }
        try (FileInputStream fis = new FileInputStream(file)) {
            boolean ok = GFileHandler.loadXML(this, fis, false);
            if (ok) {
                setCurrentFile(file);
            }
            return ok;
        } catch (Exception e) {
            Log.debug(e);
            resetCurrentFile();
            return false;
        }
    }

    /**
     * 保存 .ggb 文件。
     *
     * @param file 目标文件
     * @return 是否成功
     */
    public boolean saveFile(File file) {
        if (file == null) {
            return false;
        }
        try {
            ((MyXMLioJre) getXMLio()).writeGeoGebraFile(file);
            setSaved();
            setCurrentFile(file);
            return true;
        } catch (Exception e) {
            Log.debug(e);
            return false;
        }
    }

    public File getCurrentFile() {
        return currentFile;
    }

    public void setCurrentFile(File file) {
        this.currentFile = file;
    }

    @Override
    public void resetCurrentFile() {
        currentFile = null;
    }
}
