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

package com.bingbaihanji.geo.common.kernel.statistics;

import com.bingbaihanji.geo.common.kernel.Kernel;
import com.bingbaihanji.geo.common.kernel.algos.AlgoFunctionFreehand;
import com.bingbaihanji.geo.common.kernel.arithmetic.Command;
import com.bingbaihanji.geo.common.kernel.commands.CommandProcessor;
import com.bingbaihanji.geo.common.kernel.commands.EvalInfo;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.GeoFunction;
import com.bingbaihanji.geo.common.kernel.geos.GeoList;
import com.bingbaihanji.geo.common.kernel.geos.GeoNumberValue;
import com.bingbaihanji.geo.common.main.MyError;
import com.bingbaihanji.geo.common.plugin.GeoClass;

/**
 * FitPoly[&lt;List of Points&gt;,&lt;degree&gt;]
 *
 * @author Hans-Petter Ulven
 * @version 06.04.08
 */
public class CmdFitPoly extends CommandProcessor {
	/**
	 * Create new command processor
	 *
	 * @param kernel
	 *            kernel
	 */
	public CmdFitPoly(Kernel kernel) {
		super(kernel);
	}

	@Override
	public GeoElement[] process(Command c, EvalInfo info) throws MyError {
		int n = c.getArgumentNumber();
		GeoElement[] arg = resArgs(c, info);

		switch (n) {
			case 1:
				if (arg[0].isGeoList()) {
					GeoElement[] ret = {fitPoly((GeoList) arg[0], null)};
					ret[0].setLabel(c.getLabel());
					return ret;
				}
				throw argErr(c, arg[0]);
			case 2:
				if (arg[0].isGeoList() && arg[1].isNumberValue()) {
					GeoElement[] ret = {fitPoly((GeoList) arg[0], (GeoNumberValue) arg[1])};
					ret[0].setLabel(c.getLabel());
					return ret;
				} else if (arg[0].isGeoFunction() && arg[1].isNumberValue()) {
					// FitPoly[ <Freehand Function>, <Order> ]
					return fitPolyFunction(c, arg);
				}
				return generalCase(arg, c);

			default:
				return generalCase(arg, c);
		}
	}

	private GeoElement[] generalCase(GeoElement[] arg, Command c) {
		int points = arg.length;
		GeoNumberValue degree = null;
		if (points > 1 && arg[points - 1] instanceof GeoNumberValue) {
			degree = (GeoNumberValue) arg[arg.length - 1];
			points--;
		}
		// try to create list of points
		GeoList list = wrapInList(arg, points, GeoClass.POINT, c);
		if (list != null) {
			GeoElement[] ret = {fitPoly(list, degree)};
			ret[0].setLabel(c.getLabel());
			return ret;
		}
		throw argNumErr(c);
	}

	private GeoElement[] fitPolyFunction(Command c, GeoElement[] arg) {
		GeoFunction fun = (GeoFunction) arg[0];
		if (fun.getParentAlgorithm() instanceof AlgoFunctionFreehand) {

			GeoList list =
					wrapFreehandFunctionArgInList(kernel, (AlgoFunctionFreehand) fun.getParentAlgorithm());

			if (list != null) {
				GeoElement[] ret = {fitPoly(list, (GeoNumberValue) arg[1])};
				ret[0].setLabel(c.getLabel());
				return ret;
			}
		}
		throw argErr(c, arg[0]);
	}

	/**
	 * FitPoly[list of coords,degree]
	 */
	private GeoFunction fitPoly(GeoList list, GeoNumberValue degree) {
		AlgoFitPoly algo = new AlgoFitPoly(cons, list, degree);
		return algo.getFitPoly();
	}
}
