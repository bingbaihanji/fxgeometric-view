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

package com.bingbaihanji.geo.common.kernel.commands;

import com.bingbaihanji.geo.common.kernel.Kernel;
import com.bingbaihanji.geo.common.kernel.algos.AlgoPolynomialFromCoordinates;
import com.bingbaihanji.geo.common.kernel.algos.AlgoPolynomialFromFunction;
import com.bingbaihanji.geo.common.kernel.algos.AlgoPolynomialFromFunctionNVar;
import com.bingbaihanji.geo.common.kernel.arithmetic.Command;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.GeoFunction;
import com.bingbaihanji.geo.common.kernel.geos.GeoFunctionNVar;
import com.bingbaihanji.geo.common.kernel.geos.GeoFunctionable;
import com.bingbaihanji.geo.common.kernel.geos.GeoList;
import com.bingbaihanji.geo.common.main.MyError;
import com.bingbaihanji.geo.common.plugin.GeoClass;

/**
 * Polynomial[ &lt;GeoFunction&gt; ]
 */
public class CmdPolynomial extends CommandProcessor {

	/**
	 * Create new command processor
	 *
	 * @param kernel
	 *            kernel
	 */
	public CmdPolynomial(Kernel kernel) {
		super(kernel);
	}

	@Override
	public final GeoElement[] process(Command c, EvalInfo info) throws MyError {
		int n = c.getArgumentNumber();

		GeoElement[] arg;
		arg = resArgs(c, info);

		switch (n) {
			case 1:
				if (arg[0].isRealValuedFunction()) {

					AlgoPolynomialFromFunction algo =
							new AlgoPolynomialFromFunction(cons, c.getLabel(), (GeoFunctionable) arg[0]);

					GeoElement[] ret = {algo.getPolynomial()};
					return ret;
				} else if (arg[0].isGeoFunctionNVar()) {
					AlgoPolynomialFromFunctionNVar algo =
							new AlgoPolynomialFromFunctionNVar(cons, c.getLabel(), (GeoFunctionNVar) arg[0]);
					GeoElement[] ret = {algo.getPolynomial()};
					return ret;
				}
				// PolynomialFromCoordinates
				else if (arg[0].isGeoList()) {
					GeoElement[] ret = {polynomialFunction(c.getLabel(), (GeoList) arg[0])};
					return ret;
				} else {
					throw argErr(c, arg[0]);
				}

			// more than one argument
			default:
				// try to create list of points
				GeoList list = wrapInList(kernel, arg, arg.length, GeoClass.POINT);
				if (list != null) {
					GeoElement[] ret = {polynomialFunction(c.getLabel(), list)};
					return ret;
				}
				throw argNumErr(c);
		}
	}

	/**
	 * Fits a polynomial exactly to a list of coordinates.
	 */
	private GeoFunction polynomialFunction(String label, GeoList list) {
		AlgoPolynomialFromCoordinates algo = new AlgoPolynomialFromCoordinates(cons, label, list);
		return algo.getPolynomial();
	}
}
