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

package com.bingbaihanji.geo.common.kernel.advanced;

import com.bingbaihanji.geo.common.kernel.Kernel;
import com.bingbaihanji.geo.common.kernel.arithmetic.Command;
import com.bingbaihanji.geo.common.kernel.arithmetic.NumberValue;
import com.bingbaihanji.geo.common.kernel.cas.AlgoPolynomialCD;
import com.bingbaihanji.geo.common.kernel.commands.CommandProcessor;
import com.bingbaihanji.geo.common.kernel.commands.EvalInfo;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.GeoFunction;
import com.bingbaihanji.geo.common.kernel.geos.GeoNumberValue;
import com.bingbaihanji.geo.common.main.MyError;

/**
 * CommonDenominator[ a, b ]
 */
public class CmdCommonDenominator extends CommandProcessor {

	/**
	 * Create new command processor
	 *
	 * @param kernel
	 *            kernel
	 */
	public CmdCommonDenominator(Kernel kernel) {
		super(kernel);
	}

	@Override
	public final GeoElement[] process(Command c, EvalInfo info) throws MyError {
		int n = c.getArgumentNumber();
		boolean[] ok = new boolean[n];
		GeoElement[] arg;

		switch (n) {
			case 2:
				arg = resArgs(c, info);
				if ((ok[0] = arg[0] instanceof NumberValue) && (ok[1] = arg[1] instanceof GeoNumberValue)) {
					AlgoCommonDenominator algo = new AlgoCommonDenominator(
							cons, c.getLabel(), (GeoNumberValue) arg[0], (GeoNumberValue) arg[1]);
					GeoElement[] ret = {algo.getResult()};
					return ret;

				} else if ((ok[0] = arg[0].isGeoFunction()) && (ok[1] = arg[1].isGeoFunction())) {
					AlgoPolynomialCD algo =
							new AlgoPolynomialCD(cons, c.getLabel(), (GeoFunction) arg[0], (GeoFunction) arg[1]);
					GeoElement[] ret = {algo.getResult()};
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
