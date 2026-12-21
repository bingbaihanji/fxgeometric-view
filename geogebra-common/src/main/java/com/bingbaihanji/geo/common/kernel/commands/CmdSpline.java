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

import com.bingbaihanji.geo.common.kernel.CircularDefinitionException;
import com.bingbaihanji.geo.common.kernel.Kernel;
import com.bingbaihanji.geo.common.kernel.algos.AlgoSpline;
import com.bingbaihanji.geo.common.kernel.arithmetic.Command;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.GeoFunctionNVar;
import com.bingbaihanji.geo.common.kernel.geos.GeoList;
import com.bingbaihanji.geo.common.kernel.geos.GeoNumberValue;
import com.bingbaihanji.geo.common.kernel.geos.GeoNumeric;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoCurveCartesianND;
import com.bingbaihanji.geo.common.main.MyError;
import com.bingbaihanji.geo.common.plugin.GeoClass;

/**
 *
 * Spline [&lt;List of Points&gt;]
 *
 * @author Giuliano Bellucci
 *
 */
public class CmdSpline extends CommandProcessor {

	/**
	 * @param kernel
	 *            kernel
	 */
	public CmdSpline(Kernel kernel) {
		super(kernel);
	}

	@Override
	public GeoElement[] process(Command c, EvalInfo info)
			throws MyError, CircularDefinitionException {
		int n = c.getArgumentNumber();
		GeoElement[] arg;
		arg = resArgs(c, info);
		switch (n) {
			case 0:
				throw argNumErr(c);
			case 1:
				arg = resArgs(c, info);
				if (arg[0].isGeoList() && arePoint((GeoList) arg[0])) {
					GeoElement[] ret = {spline(c.getLabel(), (GeoList) arg[0])};
					return ret;
				}
				throw argErr(c, arg[0]);
			case 2:
				arg = resArgs(c, info);
				if (arg[0].isGeoList() && arePoint((GeoList) arg[0])) {
					int degree = (int) c.getArgument(1).evaluateDouble();
					if (Double.isNaN(degree) || degree > ((GeoList) arg[0]).size() || degree < 3) {
						throw argErr(c, c.getArgument(1));
					}
					GeoNumberValue degreeNum = (GeoNumberValue) arg[1];
					AlgoSpline algo = new AlgoSpline(cons, c.getLabel(), (GeoList) arg[0], degreeNum, null);
					GeoCurveCartesianND list = algo.getSpline();
					GeoElement[] ret = {list};
					return ret;
				}
				throw argErr(c, arg[0]);
			case 3:
				arg = resArgs(c, info);
				if (!arg[2].isGeoFunctionNVar()) {
					throw argErr(c, arg[2]);
				}
				if (arg[0].isGeoList() && arePoint((GeoList) arg[0])) {
					int degree = (int) c.getArgument(1).evaluateDouble();
					if (Double.isNaN(degree) || degree > ((GeoList) arg[0]).size() || degree < 3) {
						throw argErr(c, c.getArgument(1));
					}
					GeoNumberValue degreeNum = (GeoNumberValue) arg[1];
					AlgoSpline algo = new AlgoSpline(
							cons, c.getLabel(), (GeoList) arg[0], degreeNum, (GeoFunctionNVar) arg[2]);
					GeoCurveCartesianND list = algo.getSpline();
					GeoElement[] ret = {list};
					return ret;
				}
				throw argErr(c, arg[0]);
			default:
				GeoList list = wrapInList(kernel, arg, arg.length, GeoClass.POINT);
				if (list != null) {
					GeoElement[] ret = {spline(c.getLabel(), list)};
					return ret;
				}

				throw argNumErr(c);
		}
	}

	private GeoCurveCartesianND spline(String label, GeoList list) {
		AlgoSpline algo = new AlgoSpline(cons, label, list, new GeoNumeric(cons, 3), null);
		return algo.getSpline();
	}

	private static boolean arePoint(GeoList geoList) {
		for (int i = 0; i < geoList.size() - 1; i++) {
			if (!geoList.get(i).isGeoPoint()) {
				return false;
			}
		}
		return true;
	}
}
