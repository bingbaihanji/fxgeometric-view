package com.bingbaihanji.gfv;

import com.bingbaihanji.geo.common.main.settings.config.AppConfigDefault;
import com.bingbaihanji.geo.common.properties.factory.PropertiesFactory;
import com.bingbaihanji.gfv.gui.property.GfvPropertiesFactory;

/**
 * GFV 应用配置: 使用 GFV 属性工厂替换默认 Classic 工厂, 使 Options 设置对话框适配 GFV 的 3D 视图.
 */
public class GfvAppConfig extends AppConfigDefault {

    // 返回 GFV 专用的属性工厂
    @Override
    public PropertiesFactory createPropertiesFactory() {
        return new GfvPropertiesFactory();
    }
}
