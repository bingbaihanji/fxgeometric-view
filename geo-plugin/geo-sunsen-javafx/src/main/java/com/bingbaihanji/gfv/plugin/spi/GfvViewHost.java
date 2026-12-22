package com.bingbaihanji.gfv.plugin.spi;

import com.bingbaihanji.gfv.plugin.api.GfvViewPresentation;
import javafx.scene.Node;
import javafx.stage.Window;

/**
 * 宿主提供给插件运行时的视图承载 SPI.
 * <p>
 * 实现类方法均在 JavaFX 线程上调用.
 */
public interface GfvViewHost {

    /**
     * 显示插件视图.
     *
     * @param viewId 视图标识
     * @param title 视图标题
     * @param content JavaFX 内容节点
     * @param presentation 呈现方式
     */
    void showView(String viewId, String title, Node content, GfvViewPresentation presentation);

    /**
     * 隐藏插件视图.
     *
     * @param viewId 视图标识
     */
    void hideView(String viewId);

    /**
     * 判断插件视图是否显示中.
     *
     * @param viewId 视图标识
     * @return 显示中返回 true
     */
    boolean isViewShowing(String viewId);

    /**
     * 关闭并清理所有插件视图.
     */
    void closeAllViews();

    /**
     * 获取当前活动宿主窗口.
     *
     * @return 活动窗口, 无窗口返回 null
     */
    Window getOwnerWindow();
}
