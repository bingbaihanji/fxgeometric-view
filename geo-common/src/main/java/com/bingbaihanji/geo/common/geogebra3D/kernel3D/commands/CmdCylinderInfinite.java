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
import com.bingbaihanji.geo.common.kernel.arithmetic.Command;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.GeoNumberValue;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoPointND;

/**
 * InfiniteCylinder processor
 *
 */
public class CmdCylinderInfinite extends CmdCylinder {

	/**
	 * @param kernel
	 *            kernel
	 */
	public CmdCylinderInfinite(Kernel kernel) {
		super(kernel);
	}

	@Override
	protected GeoElement[] cylinderPointPointRadius(
			Command c, GeoPointND p1, GeoPointND p2, GeoNumberValue r) {
		return new GeoElement[] {kernel.getManager3D().cylinder(c.getLabel(), p1, p2, r)};
	}
}
