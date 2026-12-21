package com.bingbaihanji.gfv.gui.property;

import static java.util.Map.entry;

import java.util.List;

import com.bingbaihanji.geo.common.euclidian3D.EuclidianView3DInterface;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.geo.common.main.settings.EuclidianSettings3D;
import com.bingbaihanji.geo.common.properties.impl.AbstractNamedEnumeratedProperty;

/**
 * GFV 3D 投影属性: 仅提供 GFV 支持的正交与透视两种模式.
 */
public final class GfvProjectionProperty extends AbstractNamedEnumeratedProperty<Integer> {

    // 3D 设置对象
    private final EuclidianSettings3D settings;

    /**
     * 构造 3D 投影属性.
     *
     * @param localization 本地化对象
     * @param settings 3D 视图设置
     */
    public GfvProjectionProperty(Localization localization, EuclidianSettings3D settings) {
        super(localization, "Projection");
        this.settings = settings;
        setNamedValues(List.of(
                entry(EuclidianView3DInterface.PROJECTION_ORTHOGRAPHIC,
                        "stylebar.ParallelProjection"),
                entry(EuclidianView3DInterface.PROJECTION_PERSPECTIVE,
                        "stylebar.PerspectiveProjection")));
    }

    @Override
    public Integer getValue() {
        // 非透视模式 (如眼镜/斜投影导出文件) 统一回显为正交
        return settings.getProjection() == EuclidianView3DInterface.PROJECTION_PERSPECTIVE
                ? EuclidianView3DInterface.PROJECTION_PERSPECTIVE
                : EuclidianView3DInterface.PROJECTION_ORTHOGRAPHIC;
    }

    @Override
    protected void doSetValue(Integer value) {
        // 只写入正交/透视两种受支持值
        settings.setProjection(value != null
                && value == EuclidianView3DInterface.PROJECTION_PERSPECTIVE
                ? EuclidianView3DInterface.PROJECTION_PERSPECTIVE
                : EuclidianView3DInterface.PROJECTION_ORTHOGRAPHIC);
    }
}
