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
import com.bingbaihanji.geo.common.kernel.commands.CmdSemicircle;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoDirectionND;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoPointND;
import com.bingbaihanji.geo.common.main.MyError;

/**
 * Semicircle[ point, point]
 *
 * Semicircle[point, point, direction]
 *
 */
public class CmdSemicircle3D extends CmdSemicircle {
	/**
	 * @param kernel
	 *            Kernel
	 */
	public CmdSemicircle3D(Kernel kernel) {
		super(kernel);
	}

	@Override
	protected GeoElement semicircle(String label, GeoPointND A, GeoPointND B) {

		GeoDirectionND orientation = CommandProcessor3D.getCurrentViewOrientationNoSpace(kernel, app);
		if (orientation != null) {
			return (GeoElement) kernel.getManager3D().semicircle3D(label, A, B, orientation);
		}

		if (A.isGeoElement3D() || B.isGeoElement3D()) {
			return (GeoElement) kernel.getManager3D().semicircle3D(label, A, B, kernel.getXOYPlane());
		}

		return super.semicircle(label, A, B);
	}

	@Override
	protected GeoElement[] process3(Command c, GeoElement[] arg, boolean[] ok) throws MyError {

		// semicircle joining two points, oriented
		if ((ok[0] = arg[0].isGeoPoint())
				&& (ok[1] = arg[1].isGeoPoint())
				&& (ok[2] = arg[2] instanceof GeoDirectionND)) {

			GeoElement[] ret = {
				(GeoElement) kernel
						.getManager3D()
						.semicircle3D(
								c.getLabel(), (GeoPointND) arg[0], (GeoPointND) arg[1], (GeoDirectionND) arg[2])
			};
			return ret;
		}

		return null;
	}
}
