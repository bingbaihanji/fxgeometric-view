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
import com.bingbaihanji.geo.common.kernel.Region;
import com.bingbaihanji.geo.common.kernel.arithmetic.Command;
import com.bingbaihanji.geo.common.kernel.commands.CommandProcessor;
import com.bingbaihanji.geo.common.kernel.commands.EvalInfo;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoPointND;
import com.bingbaihanji.geo.common.main.MyError;

/**
 * ClosestPointRegion command
 */
public class CmdClosestPointRegion extends CommandProcessor {
	/**
	 * @param kernel
	 *            Kernel
	 */
	public CmdClosestPointRegion(Kernel kernel) {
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

				if ((ok[0] = arg[0].isRegion()) && (ok[1] = arg[1].isGeoPoint())) {
					return new GeoElement[] {
						(GeoElement)
								kernel.getManager3D().closestPoint(c.getLabel(), (Region) arg[0], (GeoPointND)
										arg[1])
					};
				}

				if ((ok[1] = arg[1].isRegion()) && (ok[0] = arg[0].isGeoPoint())) {
					return new GeoElement[] {
						(GeoElement)
								kernel.getManager3D().closestPoint(c.getLabel(), (Region) arg[1], (GeoPointND)
										arg[0])
					};
				}

				if (ok[0] && !ok[1]) {
					throw argErr(c, arg[1]);
				}
				throw argErr(c, arg[0]);

			default:
				// return super.process(c);
				throw argNumErr(c);
		}
	}
}
