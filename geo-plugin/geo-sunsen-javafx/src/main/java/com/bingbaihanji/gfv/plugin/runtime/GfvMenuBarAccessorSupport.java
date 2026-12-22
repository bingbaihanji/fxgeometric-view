package com.bingbaihanji.gfv.plugin.runtime;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import com.bingbaihanji.gfv.plugin.api.GfvMenuBarAccessor;

import javafx.scene.control.Menu;
import javafx.scene.control.MenuBar;

/**
 * 单次菜单栏重建期间使用的菜单访问器实现.
 */
final class GfvMenuBarAccessorSupport implements GfvMenuBarAccessor {

    // 当前重建的菜单栏
    private final MenuBar menuBar;
    // 标准菜单标识到 JavaFX 菜单的映射
    private final Map<String, Menu> standardMenus;
    // 本次重建期间由插件创建的自定义顶层菜单
    private final Map<String, Menu> customMenus = new LinkedHashMap<>();
    // 请求重建菜单栏的回调
    private final Runnable refreshAction;

    /**
     * 构造菜单访问器.
     *
     * @param menuBar 菜单栏
     * @param standardMenus 标准菜单映射
     * @param refreshAction 刷新回调
     */
    GfvMenuBarAccessorSupport(MenuBar menuBar, Map<String, Menu> standardMenus, Runnable refreshAction) {
        this.menuBar = Objects.requireNonNull(menuBar, "menuBar");
        this.standardMenus = Objects.requireNonNull(standardMenus, "standardMenus");
        this.refreshAction = refreshAction;
    }

    /**
     * 规范化菜单标识, 统一小写并去除首尾空白.
     *
     * @param menuId 原始标识
     * @return 规范化标识, 空值返回空字符串
     */
    private static String normalizeMenuId(String menuId) {
        return menuId == null ? "" : menuId.trim().toLowerCase(Locale.ROOT);
    }

    @Override
    public MenuBar getMenuBar() {
        return menuBar;
    }

    @Override
    public Menu findMenu(String menuId) {
        String key = normalizeMenuId(menuId);
        if (key.isEmpty()) {
            return null;
        }
        Menu menu = standardMenus.get(key);
        if (menu != null) {
            return menu;
        }
        return customMenus.get(key);
    }

    @Override
    public Menu getOrCreateMenu(String menuId, String title) {
        String key = normalizeMenuId(menuId);
        if (key.isEmpty()) {
            throw new IllegalArgumentException("menuId must not be blank");
        }
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("title must not be blank");
        }
        Menu existing = findMenu(key);
        if (existing != null) {
            return existing;
        }
        // 首次创建时设置 id 并追加至菜单栏末尾
        Menu menu = new Menu(title);
        menu.setId(key);
        customMenus.put(key, menu);
        menuBar.getMenus().add(menu);
        return menu;
    }

    @Override
    public void requestMenuRefresh() {
        if (refreshAction != null) {
            refreshAction.run();
        }
    }
}
