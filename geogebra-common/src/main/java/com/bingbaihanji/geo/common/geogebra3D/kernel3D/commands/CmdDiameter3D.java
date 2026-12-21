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

package com.bingbaihanji.geo.common.geogebra3D.kernel3D.commands;

import com.bingbaihanji.geo.common.kernel.Kernel;
import com.bingbaihanji.geo.common.kernel.commands.CmdDiameter;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoConicND;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoLineND;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoVectorND;

/**
 * Diameter line
 *
 */
public class CmdDiameter3D extends CmdDiameter {

	/**
	 * @param kernel
	 *            kernel
	 */
	public CmdDiameter3D(Kernel kernel) {
		super(kernel);
	}

	@Override
	protected GeoElement diameter(String label, GeoLineND l, GeoConicND c) {
		return kernel.getManager3D().diameterLine3D(label, l, c);
	}

	@Override
	protected GeoElement diameter(String label, GeoVectorND v, GeoConicND c) {
		return kernel.getManager3D().diameterLine3D(label, v, c);
	}
}
