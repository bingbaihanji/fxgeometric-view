package com.bingbaihanji.gfv.gui;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Locale;

import com.bingbaihanji.geo.common.euclidian.EuclidianView;
import com.bingbaihanji.geo.common.kernel.geos.GeoImage;
import com.bingbaihanji.geo.common.kernel.geos.GeoPoint;
import com.bingbaihanji.geo.common.util.debug.Log;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.i18n.I18nUtil;

import javafx.application.Platform;
import javafx.scene.image.Image;
import javafx.scene.input.Clipboard;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

/**
 * GFV 图片动作协作类.
 * <p>
 * 负责从文件/剪贴板/文件选择对话框加载图片并插入当前构造, 生成对应的 GeoImage 对象.
 */
public class GfvImageActions {

    private final GfvApp app;
    private final GfvGuiManager gui;
    private final GfvFileWorkflow fileWorkflow;

    /**
     * 构造图片动作协作类.
     *
     * @param app 应用
     * @param gui GUI 管理器
     * @param fileWorkflow 文件流程协作类, 用于共享最近目录
     */
    public GfvImageActions(GfvApp app, GfvGuiManager gui, GfvFileWorkflow fileWorkflow) {
        this.app = app;
        this.gui = gui;
        this.fileWorkflow = fileWorkflow;
    }

    /**
     * 加载图片并插入当前构造, 必要时切换到 JavaFX 线程执行.
     *
     * @param loc 插入位置
     * @param object 图片文件或 null
     * @param fromClipboard 是否从剪贴板读取
     * @param view 目标绘图区
     */
    public void loadImage(GeoPoint loc, Object object, boolean fromClipboard, EuclidianView view) {
        Runnable task = () -> loadImageOnFx(loc, object, fromClipboard);
        if (Platform.isFxApplicationThread()) {
            task.run();
        } else {
            Platform.runLater(task);
        }
    }

    /**
     * 在 JavaFX 线程读取图片文件或剪贴板图片并创建 GeoImage.
     *
     * @param loc 插入位置
     * @param object 图片文件或 null
     * @param fromClipboard 是否从剪贴板读取
     */
    private void loadImageOnFx(GeoPoint loc, Object object, boolean fromClipboard) {
        Image image = null;
        String imageName = null;
        boolean cancelled = false;
        if (fromClipboard) {
            try {
                Clipboard clipboard = Clipboard.getSystemClipboard();
                if (clipboard.hasImage()) {
                    image = clipboard.getImage();
                    imageName = "transferImage.png";
                } else if (clipboard.hasFiles()) {
                    for (File file : clipboard.getFiles()) {
                        if (isSupportedImageFile(file)) {
                            image = readImageFile(file);
                            imageName = file.getName();
                            break;
                        }
                    }
                }
            } catch (RuntimeException e) {
                Log.debug(e);
            }
            if (image == null) {
                // 剪贴板无可用图片
                app.setMoveMode();
                gui.showError(I18nUtil.getString("error.pasteImageFailed"));
                return;
            }
        } else if (object instanceof File file) {
            image = readImageFile(file);
            imageName = file.getName();
        } else {
            FileChooser chooser = new FileChooser();
            chooser.setTitle(app.getLocalization().getMenu("InsertImageFrom"));
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter(
                    app.getLocalization().getMenu("Image") + " (*.png, *.jpg, *.jpeg, *.gif, *.bmp)",
                    "*.png", "*.jpg", "*.jpeg", "*.gif", "*.bmp"));
            File lastDirectory = fileWorkflow.getLastDirectory();
            if (lastDirectory != null && lastDirectory.isDirectory()) {
                chooser.setInitialDirectory(lastDirectory);
            }
            Stage stage = gui.getStage();
            File file = stage == null ? chooser.showOpenDialog(null) : chooser.showOpenDialog(stage);
            if (file == null) {
                cancelled = true;
            } else {
                image = readImageFile(file);
                imageName = file.getName();
                fileWorkflow.setLastDirectory(file.getParentFile());
            }
        }
        if (cancelled) {
            app.setMoveMode();
            return;
        }
        if (image == null || image.isError()) {
            app.setMoveMode();
            gui.showError(I18nUtil.getString("error.insertImageFailed"));
            return;
        }
        if (!insertImage(image, imageName)) {
            app.setMoveMode();
        }
    }

    /**
     * 把已加载的 JavaFX 图像插入当前构造并创建 GeoImage.
     *
     * @param image 图像
     * @param fileName 原始文件名
     * @return 是否创建成功
     */
    public boolean insertImage(Image image, String fileName) {
        if (image == null || image.isError()) {
            return false;
        }
        String stored = app.registerImage(image, fileName);
        if (stored == null) {
            gui.showError(I18nUtil.getString("error.insertImageFailed"));
            return false;
        }
        try {
            GeoImage geoImage = new GeoImage(app.getKernel().getConstruction());
            geoImage.setImageFileName(stored);
            gui.setImageCornersFromSelection(geoImage);
            app.setUnsaved();
            app.getKernel().notifyRepaint();
            gui.updateMenubar();
            gui.updateStyleBar();
            return true;
        } catch (RuntimeException e) {
            Log.debug(e);
            gui.showError(I18nUtil.getString("error.insertImageFailed"));
            return false;
        }
    }

    /**
     * 从文件同步读取 JavaFX 图像.
     *
     * @param file 图片文件
     * @return 图像, 不可用时返回 null
     */
    private static Image readImageFile(File file) {
        if (file == null || !file.isFile()) {
            return null;
        }
        try {
            byte[] bytes = Files.readAllBytes(file.toPath());
            Image image = new Image(new ByteArrayInputStream(bytes));
            return image.isError() ? null : image;
        } catch (IOException | RuntimeException e) {
            Log.debug(e);
            return null;
        }
    }

    /**
     * 判断文件扩展名是否为支持的位图格式.
     *
     * @param file 文件
     * @return 支持时返回 true
     */
    private static boolean isSupportedImageFile(File file) {
        if (file == null || !file.isFile()) {
            return false;
        }
        String name = file.getName().toLowerCase(Locale.ROOT);
        return name.endsWith(".png") || name.endsWith(".jpg") || name.endsWith(".jpeg")
                || name.endsWith(".gif") || name.endsWith(".bmp");
    }
}
