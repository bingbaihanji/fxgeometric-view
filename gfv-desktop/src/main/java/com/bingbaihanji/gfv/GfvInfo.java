package com.bingbaihanji.gfv;

import java.net.URL;

import javafx.scene.image.Image;
import javafx.stage.Stage;

/**
 * GeoFunVis 应用元信息 (名称/版本/作者/图标) 的单一来源.
 */
public final class GfvInfo {

    /** 应用名称. */
    public static final String APP_NAME = "GeoFunVis";

    /** 应用简称. */
    public static final String APP_SHORT_NAME = "GFV";

    /** 版本号 (优先取 manifest 实现版本). */
    public static final String VERSION = resolveVersion();

    /** 作者. */
    public static final String AUTHOR = "bingbaihanji";

    /** 联系邮箱. */
    public static final String EMAIL = "bingbaihanji@gmail.com";

    /** 应用图标资源路径. */
    public static final String LOGO_RESOURCE = "/gfv/image/logo.png";

    // 应用图标缓存 (仅在 JavaFX 线程首次加载)
    private static Image cachedLogo;

    private GfvInfo() {
        throw new AssertionError("No instances");
    }

    // 从包实现版本解析版本号, 开发环境回退到默认快照版本
    private static String resolveVersion() {
        String version = GfvInfo.class.getPackage() == null
                ? null : GfvInfo.class.getPackage().getImplementationVersion();
        return version == null || version.trim().isEmpty() ? "1.0-SNAPSHOT" : version.trim();
    }

    /**
     * 加载应用图标 (复用自 FXGeometricView 的 logo.png).
     *
     * @return JavaFX 图像, 资源缺失返回 null
     */
    public static Image loadLogo() {
        if (cachedLogo != null) {
            return cachedLogo;
        }
        URL url = GfvInfo.class.getResource(LOGO_RESOURCE);
        if (url == null) {
            return null;
        }
        cachedLogo = new Image(url.toExternalForm());
        return cachedLogo;
    }

    /**
     * 为窗口设置应用图标 (主窗口/对话框统一复用 FXGeometricView 图标).
     *
     * @param stage 窗口
     */
    public static void applyIcon(Stage stage) {
        if (stage == null) {
            return;
        }
        Image logo = loadLogo();
        if (logo != null && !stage.getIcons().contains(logo)) {
            stage.getIcons().add(logo);
        }
    }
}
