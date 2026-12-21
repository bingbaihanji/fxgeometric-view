package com.bingbaihanji.gfv.export;

import com.bingbaihanji.geo.common.euclidian.EuclidianView;
import com.bingbaihanji.geo.common.main.App;
import com.bingbaihanji.gfv.GfvApp;

/**
 * GfvApp 网页导出参数适配.
 * <p>
 * GfvApp 当前未覆写 AppCommon 的 getWidth/getHeight, 默认返回 0.
 * 本工具按 GUI 首选窗口尺寸与绘图区尺寸依次回退, 提供有效的 HTML5 画布宽高.
 */
public final class GfvWorksheetAppSupport {

    /** 默认导出宽度. */
    public static final int DEFAULT_WIDTH = 1000;
    /** 默认导出高度. */
    public static final int DEFAULT_HEIGHT = 700;

    private GfvWorksheetAppSupport() {
        throw new AssertionError("No instances");
    }

    /**
     * 解析网页导出宽度.
     *
     * @param app 应用对象
     * @return 正数宽度, 无法解析时返回默认宽度
     */
    public static int resolveExportWidth(App app) {
        if (app == null) {
            return DEFAULT_WIDTH;
        }
        int width = (int) Math.round(app.getWidth());
        if (width > 0) {
            return width;
        }
        if (app instanceof GfvApp gfvApp && gfvApp.getGfvGuiManager() != null) {
            width = gfvApp.getGfvGuiManager().getPreferredWindowWidth();
            if (width > 0) {
                return width;
            }
        }
        EuclidianView view = app.getEuclidianView1();
        if (view != null && view.getWidth() > 0) {
            return view.getWidth();
        }
        return DEFAULT_WIDTH;
    }

    /**
     * 解析网页导出高度.
     *
     * @param app 应用对象
     * @return 正数高度, 无法解析时返回默认高度
     */
    public static int resolveExportHeight(App app) {
        if (app == null) {
            return DEFAULT_HEIGHT;
        }
        int height = (int) Math.round(app.getHeight());
        if (height > 0) {
            return height;
        }
        if (app instanceof GfvApp gfvApp && gfvApp.getGfvGuiManager() != null) {
            height = gfvApp.getGfvGuiManager().getPreferredWindowHeight();
            if (height > 0) {
                return height;
            }
        }
        EuclidianView view = app.getEuclidianView1();
        if (view != null && view.getHeight() > 0) {
            return view.getHeight();
        }
        return DEFAULT_HEIGHT;
    }
}
