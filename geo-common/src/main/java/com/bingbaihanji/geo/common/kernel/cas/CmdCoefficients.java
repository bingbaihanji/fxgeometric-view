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

package com.bingbaihanji.geo.common.kernel.cas;

import com.bingbaihanji.geo.common.kernel.Kernel;
import com.bingbaihanji.geo.common.kernel.arithmetic.Command;
import com.bingbaihanji.geo.common.kernel.commands.CommandProcessor;
import com.bingbaihanji.geo.common.kernel.commands.EvalInfo;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.GeoFunction;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoConicND;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoPlaneND;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoQuadricND;
import com.bingbaihanji.geo.common.main.MyError;

/**
 * Coefficients
 */
public class CmdCoefficients extends CommandProcessor implements UsesCAS {

	/**
	 * Create new command processor
	 *
	 * @param kernel
	 *            kernel
	 */
	public CmdCoefficients(Kernel kernel) {
		super(kernel);
	}

	@Override
	public final GeoElement[] process(Command c, EvalInfo info) throws MyError {
		int n = c.getArgumentNumber();
		GeoElement[] arg;
		arg = resArgs(c, info);

		switch (n) {
			case 1:
				if (arg[0].isGeoFunction()) {

					AlgoCoefficients algo = new AlgoCoefficients(cons, c.getLabel(), (GeoFunction) arg[0]);
					GeoElement[] ret = {algo.getResult()};
					return ret;
				} else if (arg[0].isGeoConic()) {
					AlgoEquationCoefficients algo =
							new AlgoConicCoefficients(cons, c.getLabel(), (GeoConicND) arg[0]);
					GeoElement[] ret = {algo.getResult()};
					return ret;
				} else if (arg[0].isGeoQuadric()) {
					AlgoQuadricCoefficients algo =
							new AlgoQuadricCoefficients(cons, c.getLabel(), (GeoQuadricND) arg[0]);
					GeoElement[] ret = {algo.getResult()};
					return ret;
				} else if (arg[0].isGeoPlane()) {
					AlgoPlaneCoefficients algo =
							new AlgoPlaneCoefficients(cons, c.getLabel(), (GeoPlaneND) arg[0]);
					GeoElement[] ret = {algo.getResult()};
					return ret;
				} else {
					throw argErr(c, arg[0]);
				}

			// more than one argument
			default:
				throw argNumErr(c);
		}
	}
}
