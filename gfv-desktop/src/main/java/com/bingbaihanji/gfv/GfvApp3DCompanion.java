package com.bingbaihanji.gfv;

import com.bingbaihanji.geo.common.geogebra3D.euclidianForPlane.EuclidianViewForPlaneCompanion;
import com.bingbaihanji.geo.common.geogebra3D.main.App3DCompanion;
import com.bingbaihanji.geo.common.gui.layout.DockPanel;
import com.bingbaihanji.geo.common.io.XMLStringBuilder;
import com.bingbaihanji.geo.common.kernel.kernelND.ViewCreator;
import com.bingbaihanji.geo.common.main.App;
import com.bingbaihanji.geo.common.main.settings.EuclidianSettings;
import com.bingbaihanji.geo.common.main.settings.EuclidianSettings3D;
import com.bingbaihanji.geo.common.util.debug.Log;

/**
 * GFV 的 3D 应用伴侣对象 (对照 GeoGebra desktop 的 App3DCompanionD 简化).
 * <p>
 * 负责创建 Kernel3D / GeoFactory3D, 并在 XML 中追加 {@code <euclidianView3D>} 设置;
 * 视图对应平面 (EuclidianViewForPlane) 功能暂缓迁移, 相关方法沿用上游约定返回 null.
 */
public class GfvApp3DCompanion extends App3DCompanion {

    /**
     * 构造 3D 应用伴侣.
     *
     * @param app 应用对象
     */
    public GfvApp3DCompanion(App app) {
        super(app);
    }

    // 创建视图对应平面 (视图对应平面功能暂缓迁移, 返回 null)
    @Override
    public EuclidianViewForPlaneCompanion createEuclidianViewForPlane(ViewCreator plane,
            boolean panelSettings) {
        // 视图对应平面 (EuclidianViewForPlane) 暂缓迁移, 返回 null 并记录日志; 调用方需自行判空
        Log.warn("GFV 3D 平面视图暂未实现");
        return null;
    }

    // 创建视图对应平面设置 (视图对应平面功能暂缓迁移, 沿用上游返回 null 约定)
    @Override
    protected EuclidianViewForPlaneCompanion createEuclidianViewForPlane(ViewCreator plane,
            EuclidianSettings evSettings, boolean panelSettings) {
        return null;
    }

    // 获取视图对应平面停靠面板 (视图对应平面功能暂缓迁移, 返回 null)
    @Override
    public DockPanel getPanelForPlane() {
        return null;
    }

    // 写出 2D 视图 XML 并追加 3D 视图设置
    @Override
    public void getEuclidianViewXML(XMLStringBuilder sb, boolean asPreference) {
        // 先写出 2D 视图设置
        super.getEuclidianViewXML(sb, asPreference);
        // GFV 3D 视图未继承公共 EuclidianView3D, 直接由 3D 设置写出视图状态
        EuclidianSettings settings = app.getSettings().getEuclidian(-1);
        if (settings instanceof EuclidianSettings3D settings3D) {
            settings3D.getXML(sb, asPreference);
        }
    }
}
