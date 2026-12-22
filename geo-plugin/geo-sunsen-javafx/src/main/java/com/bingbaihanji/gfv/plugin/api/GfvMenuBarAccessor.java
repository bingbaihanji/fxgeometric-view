package com.bingbaihanji.gfv.plugin.api;

import javafx.scene.control.Menu;
import javafx.scene.control.MenuBar;

/**
 * 宿主提供给插件菜单扩展的菜单栏访问器.
 */
public interface GfvMenuBarAccessor {

    /**
     * 获取当前正在构建的 JavaFX 菜单栏.
     *
     * @return 菜单栏实例
     */
    MenuBar getMenuBar();

    /**
     * 查找标准菜单或已创建的自定义菜单.
     *
     * @param menuId 菜单标识, 常用值见 {@link GfvMenuIds}
     * @return 菜单实例, 未找到返回 null
     */
    Menu findMenu(String menuId);

    /**
     * 获取或创建顶层自定义菜单, 首次创建时追加到菜单栏末尾.
     *
     * @param menuId 菜单唯一标识
     * @param title 菜单显示标题
     * @return 自定义菜单实例
     */
    Menu getOrCreateMenu(String menuId, String title);

    /**
     * 请求宿主刷新菜单栏, 仅在菜单动作回调中调用, 避免在 extendMenus 内递归刷新.
     */
    void requestMenuRefresh();
}
