package com.bingbaihanji.gfv.plugin.api;

import javafx.stage.Window;

/**
 * GFV 提供给插件的宿主能力入口.
 */
public interface GfvHostApi {

    /**
     * 获取绘图构造访问 API.
     *
     * @return 绘图 API
     */
    GfvDrawingApi drawing();

    /**
     * 打开已注册的插件视图.
     *
     * @param viewId 视图标识, 对应 {@link GfvViewExtension#getViewId()}
     * @return 找到扩展并成功请求宿主显示返回 true
     */
    boolean showView(String viewId);

    /**
     * 隐藏已打开的插件视图.
     *
     * @param viewId 视图标识
     */
    void hideView(String viewId);

    /**
     * 判断插件视图当前是否正在显示.
     *
     * @param viewId 视图标识
     * @return 正在显示返回 true
     */
    boolean isViewShowing(String viewId);

    /**
     * 获取当前活动窗口所属的 JavaFX Window.
     *
     * @return 活动窗口, 无活动窗口返回 null
     */
    Window getOwnerWindow();
}
