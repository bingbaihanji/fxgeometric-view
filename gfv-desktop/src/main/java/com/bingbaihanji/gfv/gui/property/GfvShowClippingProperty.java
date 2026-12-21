package com.bingbaihanji.gfv.gui.property;

import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.geo.common.main.settings.EuclidianSettings3D;
import com.bingbaihanji.geo.common.properties.aliases.BooleanProperty;
import com.bingbaihanji.geo.common.properties.impl.AbstractValuedProperty;
import com.bingbaihanji.geo.common.properties.impl.graphics.SettingsDependentProperty;

/**
 * GFV 3D 裁剪盒显示属性: 绑定 {@link EuclidianSettings3D} 的裁剪盒显示开关.
 * <p>
 * geo-common 的 ShowClippingBooleanProperty 依赖公共 EuclidianView3D,
 * GFV 3D 视图不使用该实现, 因此提供直接读写设置对象的替代属性.
 */
public final class GfvShowClippingProperty extends AbstractValuedProperty<Boolean>
        implements BooleanProperty, SettingsDependentProperty {

    private final EuclidianSettings3D settings;

    /**
     * 构造裁剪盒显示属性.
     *
     * @param localization 本地化对象
     * @param settings 3D 视图设置
     */
    public GfvShowClippingProperty(Localization localization, EuclidianSettings3D settings) {
        super(localization, "ShowClipping");
        this.settings = settings;
    }

    @Override
    public Boolean getValue() {
        return settings.showClippingCube();
    }

    @Override
    protected void doSetValue(Boolean value) {
        settings.setShowClippingCube(Boolean.TRUE.equals(value));
    }

    @Override
    public EuclidianSettings3D getSettings() {
        return settings;
    }
}
