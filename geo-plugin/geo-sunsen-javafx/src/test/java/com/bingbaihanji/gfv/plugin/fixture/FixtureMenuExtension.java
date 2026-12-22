package com.bingbaihanji.gfv.plugin.fixture;

import com.bingbaihanji.gfv.plugin.api.GfvMenuBarAccessor;
import com.bingbaihanji.gfv.plugin.api.GfvMenuExtension;
import com.bingbaihanji.gfv.plugin.api.GfvMenuIds;
import com.bingbaihanji.gfv.plugin.api.GfvPluginHost;
import com.bingbaihanji.sunsen.api.annotation.Extension;

import javafx.scene.control.Menu;
import javafx.scene.control.MenuItem;

/**
 * 测试用菜单扩展, 向工具菜单添加菜单项并创建自定义顶层菜单.
 */
@Extension(id = "fixture.menu", description = "测试菜单扩展", order = 10)
public class FixtureMenuExtension implements GfvMenuExtension {

    // 工具菜单项 id
    public static final String TOOLS_ITEM_ID = "fixture.tools.action";
    // 自定义菜单标识
    public static final String CUSTOM_MENU_ID = "fixture.menu";
    // 自定义菜单项 id
    public static final String CUSTOM_ITEM_ID = "fixture.custom.item";

    @Override
    public void extendMenus(GfvMenuBarAccessor menuBar) {
        Menu tools = menuBar.findMenu(GfvMenuIds.TOOLS);
        if (tools != null) {
            MenuItem action = new MenuItem("Fixture Tools Action");
            action.setId(TOOLS_ITEM_ID);
            action.setOnAction(event -> GfvPluginHost.api().showView("fixture.view.id"));
            tools.getItems().add(action);
        }
        Menu custom = menuBar.getOrCreateMenu(CUSTOM_MENU_ID, "Fixture Menu");
        MenuItem customItem = new MenuItem("Fixture Custom Item");
        customItem.setId(CUSTOM_ITEM_ID);
        custom.getItems().add(customItem);
    }
}
