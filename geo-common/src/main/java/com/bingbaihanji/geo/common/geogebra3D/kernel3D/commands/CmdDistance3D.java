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
import com.bingbaihanji.geo.common.kernel.commands.CmdDistance;
import com.bingbaihanji.geo.common.kernel.commands.EvalInfo;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoLineND;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoPlaneND;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoPointND;
import com.bingbaihanji.geo.common.main.MyError;

/**
 * Distance[ &lt;GeoLineND&gt;, &lt;GeoLineND&gt; ]
 */
public class CmdDistance3D extends CmdDistance {

	/**
	 * @param kernel
	 *            kernel
	 */
	public CmdDistance3D(Kernel kernel) {
		super(kernel);
	}

	@Override
	public GeoElement[] process(Command c, EvalInfo info) throws MyError {
		int n = c.getArgumentNumber();
		GeoElement[] arg;

		switch (n) {
			case 2:
				arg = resArgs(c, info);

				if (arg[0].isGeoElement3D() || arg[1].isGeoElement3D()) {

					if (arg[0].isGeoLine() && arg[1].isGeoLine()) {

						return new GeoElement[] {
							kernel.getAlgoDispatcher().distance(c.getLabel(), (GeoLineND) arg[0], (GeoLineND)
									arg[1])
						};
					}

					if (arg[0].isGeoPoint() && arg[1].isGeoPlane()) {

						return new GeoElement[] {
							kernel.getManager3D().distance(c.getLabel(), (GeoPointND) arg[0], (GeoPlaneND) arg[1])
						};
					}

					if (arg[1].isGeoPoint() && arg[0].isGeoPlane()) {

						return new GeoElement[] {
							kernel.getManager3D().distance(c.getLabel(), (GeoPointND) arg[1], (GeoPlaneND) arg[0])
						};
					}

					if (arg[1].isGeoPlane() && arg[0].isGeoPlane()) {

						return new GeoElement[] {
							kernel.getManager3D().distance(c.getLabel(), (GeoPlaneND) arg[1], (GeoPlaneND) arg[0])
						};
					}
				}

				return super.process(c, info);

			default:
				// return super.process(c);
				throw argNumErr(c);
		}
	}
}
