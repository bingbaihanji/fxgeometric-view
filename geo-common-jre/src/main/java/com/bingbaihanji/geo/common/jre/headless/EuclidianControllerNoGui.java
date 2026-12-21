/*
 * GeoGebra - Dynamic Mathematics for Everyone
 * Copyright (c) GeoGebra GmbH, Altenbergerstr. 69, 4040 Linz, Austria
 * https://www.geogebra.org
 *
 * This file is licensed by GeoGebra GmbH under the EUPL 1.2 licence and
 * may be used under the EUPL 1.2 in compatible projects (see Article 5
 * and the Appendix of EUPL 1.2 for details).
 * You may obtain a copy of the licence at:
 * https://interoperable-europe.ec.europa.eu/collection/eupl/eupl-text-eupl-12
 *
 * Note: The overall GeoGebra software package is free to use for
 * non-commercial purposes only.
 * See https://www.geogebra.org/license for full licensing details
 */

package com.bingbaihanji.geo.common.jre.headless;

import com.bingbaihanji.geo.common.awt.MyImage;
import com.bingbaihanji.geo.common.euclidian.EuclidianController;
import com.bingbaihanji.geo.common.kernel.Kernel;
import com.bingbaihanji.geo.common.main.App;

public class EuclidianControllerNoGui extends EuclidianController {

	private MyImage rotationImage;

	/**
	 * @param app
	 *            app
	 * @param kernel1
	 *            kernel
	 */
	public EuclidianControllerNoGui(App app, Kernel kernel1) {
		super(app);
		kernel = kernel1;
	}

	@Override
	public MyImage getRotationImage() {
		return rotationImage;
	}

	public void setRotationImage(MyImage image) {
		this.rotationImage = image;
	}
}
