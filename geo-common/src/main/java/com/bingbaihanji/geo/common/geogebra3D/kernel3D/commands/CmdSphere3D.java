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
import com.bingbaihanji.geo.common.kernel.commands.CommandProcessor;
import com.bingbaihanji.geo.common.kernel.commands.EvalInfo;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.GeoNumberValue;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoPointND;
import com.bingbaihanji.geo.common.main.MyError;

/**
 * Sphere[point, point]
 *
 * Sphere[point, number]
 *
 */
public class CmdSphere3D extends CommandProcessor {
	/**
	 * @param kernel
	 *            Kernel
	 */
	public CmdSphere3D(Kernel kernel) {
		super(kernel);
	}

	@Override
	public GeoElement[] process(Command c, EvalInfo info) throws MyError {
		int n = c.getArgumentNumber();
		boolean[] ok = new boolean[n];
		GeoElement[] arg;

		switch (n) {
			case 2:
				arg = resArgs(c, info);
				if ((ok[0] = arg[0].isGeoPoint()) && (ok[1] = arg[1] instanceof GeoNumberValue)) {
					GeoElement[] ret = {
						kernel.getManager3D().sphere(c.getLabel(), (GeoPointND) arg[0], (GeoNumberValue) arg[1])
					};
					return ret;
				} else if ((ok[0] = arg[0].isGeoPoint()) && (ok[1] = arg[1].isGeoPoint())) {
					GeoElement[] ret = {
						kernel.getManager3D().sphere(c.getLabel(), (GeoPointND) arg[0], (GeoPointND) arg[1])
					};
					return ret;
				} else {
					if (!ok[0]) {
						throw argErr(c, arg[0]);
					}
					throw argErr(c, arg[1]);
				}

			default:
				throw argNumErr(c);
		}
	}
}
