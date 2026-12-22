package com.bingbaihanji.gfv.plugin.api;

import com.bingbaihanji.sunsen.api.annotation.ExtensionPoint;

/**
 * GFV 菜单栏扩展点.
 * <p>
 * 插件实现本接口并标注 {@code @Extension}, 可在 GFV 菜单栏增加顶层菜单或向已有菜单添加菜单项.
 * 宿主每次重建菜单栏(如语言切换, 插件热重载)都会重新调用本方法, 实现应在方法内重新创建菜单项,
 * 不要缓存已挂到旧菜单上的 JavaFX 节点.
 */
@ExtensionPoint(id = "gfv.menu", description = "向 GFV 菜单栏添加菜单或菜单项")
public interface GfvMenuExtension {

    /**
     * 扩展 GFV 菜单栏.
     *
     * @param menuBar 菜单栏访问器, 支持查找标准菜单与创建自定义菜单
     */
    void extendMenus(GfvMenuBarAccessor menuBar);
}
