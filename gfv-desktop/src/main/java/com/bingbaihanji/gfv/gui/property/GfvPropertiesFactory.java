package com.bingbaihanji.gfv.gui.property;

import com.bingbaihanji.geo.common.main.App;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.geo.common.main.settings.EuclidianSettings3D;
import com.bingbaihanji.geo.common.properties.PropertiesRegistry;
import com.bingbaihanji.geo.common.properties.Property;
import com.bingbaihanji.geo.common.properties.PropertyCollection;
import com.bingbaihanji.geo.common.properties.PropertyCollectionWithLead;
import com.bingbaihanji.geo.common.properties.factory.ClassicPropertiesFactory;
import com.bingbaihanji.geo.common.properties.factory.PropertiesArray;
import com.bingbaihanji.geo.common.properties.impl.graphics.AxesColorProperty;
import com.bingbaihanji.geo.common.properties.impl.graphics.AxesColoredProperty;
import com.bingbaihanji.geo.common.properties.impl.graphics.AxesVisibilityProperty;
import com.bingbaihanji.geo.common.properties.impl.graphics.BackgroundColorProperty;
import com.bingbaihanji.geo.common.properties.impl.graphics.ClippingBoxSizeProperty;
import com.bingbaihanji.geo.common.properties.impl.graphics.GridColorProperty;
import com.bingbaihanji.geo.common.properties.impl.graphics.GridVisibilityProperty;
import com.bingbaihanji.geo.common.properties.impl.graphics.PlaneVisibilityProperty;

/**
 * GFV 设置属性工厂: 继承 GeoGebra Classic 工厂, 仅替换 3D 设置页签以适配 GFV 的 ZONEM 3D 视图.
 * <p>
 * GeoGebra 默认 3D 属性工厂依赖公共 {@code EuclidianView3D} (JOGL 管线), 而 GFV 3D 视图为独立的
 * JavaFX + ZONEM 视图, {@code app.getEuclidianView3D()} 返回 null 会导致打开 Options 对话框时 NPE.
 */
public final class GfvPropertiesFactory extends ClassicPropertiesFactory {

    // 工具栏与属性面板共用的 3D 设置页签原始名称
    private static final String GRAPHICS_3D_TAB = "GraphicsView3D";

    /**
     * 构建 GFV 3D 设置页签; 3D 视图未显示或设置不可用时跳过该页签.
     *
     * @param app 应用
     * @param localization 本地化
     * @param propertiesRegistry 属性注册表
     * @return 3D 设置页签, 未打开 3D 视图时返回 null
     */
    @Override
    protected PropertiesArray createGraphics3DProperties(App app, Localization localization,
            PropertiesRegistry propertiesRegistry) {
        if (!app.showView(App.VIEW_EUCLIDIAN3D)) {
            return null;
        }
        if (!(app.getSettings().getEuclidian(-1) instanceof EuclidianSettings3D settings)) {
            return null;
        }
        return new PropertiesArray(
                GRAPHICS_3D_TAB,
                localization,
                register(propertiesRegistry,
                        new PropertyCollectionWithLead(
                                localization,
                                "Grid",
                                new GridVisibilityProperty(localization, settings),
                                new GridColorProperty(localization, settings)),
                        new PropertyCollectionWithLead(
                                localization,
                                "Axes",
                                new AxesVisibilityProperty(localization, settings),
                                new AxesColoredProperty(localization, settings),
                                new AxesColorProperty(localization, settings)),
                        new PlaneVisibilityProperty(localization, settings),
                        new BackgroundColorProperty(localization, settings),
                        new GfvShowClippingProperty(localization, settings),
                        new GfvUseClippingProperty(localization, settings),
                        new ClippingBoxSizeProperty(localization, settings),
                        new GfvProjectionProperty(localization, settings)));
    }

    // 递归注册属性及其子集合, 与 GeoGebra PropertiesRegistration 行为一致
    private static Property[] register(PropertiesRegistry registry, Property... properties) {
        if (registry != null) {
            for (Property property : properties) {
                registerProperty(registry, property);
            }
        }
        return properties;
    }

    // 先注册集合内子属性再注册集合本身
    private static void registerProperty(PropertiesRegistry registry, Property property) {
        if (property instanceof PropertyCollection<?> collection) {
            for (Property child : collection.getProperties()) {
                registerProperty(registry, child);
            }
        }
        registry.register(property);
    }
}
