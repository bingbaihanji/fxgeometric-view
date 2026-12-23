package com.bingbaihanji.gfv.euclidian;

import com.bingbaihanji.geo.common.euclidian.EuclidianControllerCompanion;
import com.bingbaihanji.geo.common.geogebra3D.euclidianForPlane.EuclidianControllerForPlaneCompanion;
import com.bingbaihanji.geo.common.kernel.Kernel;
import com.bingbaihanji.geo.common.main.App;

/**
 * 平面视图控制器: 交互与落点限定在对应平面上.
 */
public class EuclidianControllerForPlaneFx extends EuclidianControllerFx {

    /**
     * @param app 应用对象
     * @param kernel 内核
     */
    public EuclidianControllerForPlaneFx(App app, Kernel kernel) {
        super(app, kernel);
    }

    @Override
    protected EuclidianControllerCompanion newCompanion() {
        return new EuclidianControllerForPlaneCompanion(this);
    }
}
