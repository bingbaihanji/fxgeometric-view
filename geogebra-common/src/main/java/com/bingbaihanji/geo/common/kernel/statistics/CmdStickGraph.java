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
import com.bingbaihanji.geo.common.kernel.algos.AlgoStickGraph;
import com.bingbaihanji.geo.common.kernel.arithmetic.Command;
import com.bingbaihanji.geo.common.kernel.commands.CommandProcessor;
import com.bingbaihanji.geo.common.kernel.commands.EvalInfo;
import com.bingbaihanji.geo.common.kernel.geos.GeoBoolean;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.GeoList;
import com.bingbaihanji.geo.common.main.MyError;

/**
 * Stick Graph
 *
 * @author G. Sturr
 *
 */
public class CmdStickGraph extends CommandProcessor {
	/**
	 * Create new command processor
	 *
	 * @param kernel
	 *            kernel
	 */
	public CmdStickGraph(Kernel kernel) {
		super(kernel);
	}

	@Override
	public final GeoElement[] process(Command c, EvalInfo info) throws MyError {
		int n = c.getArgumentNumber();
		boolean[] ok = new boolean[n];
		GeoElement[] arg;

		switch (n) {
			case 1:

				// StickGraph[ <list of points> ]
				arg = resArgs(c, info);
				if (arg[0].isGeoList()) {

					AlgoStickGraph algo = new AlgoStickGraph(cons, c.getLabel(), (GeoList) arg[0]);
					GeoElement[] ret = {algo.getSum()};
					return ret;
				}
				throw argErr(c, getBadArg(ok, arg));

			case 2:

				// StickGraph[ <x List>, <y list> ]
				arg = resArgs(c, info);
				if ((ok[0] = arg[0].isGeoList()) && (ok[1] = arg[1].isGeoList())) {

					AlgoStickGraph algo =
							new AlgoStickGraph(cons, c.getLabel(), (GeoList) arg[0], (GeoList) arg[1]);
					GeoElement[] ret = {algo.getSum()};
					return ret;

					// StickGraph[ <list of points>, <isHorizontal> ]
				} else if ((ok[0] = arg[0].isGeoList()) && (ok[1] = arg[1].isGeoBoolean())) {

					AlgoStickGraph algo =
							new AlgoStickGraph(cons, c.getLabel(), (GeoList) arg[0], (GeoBoolean) arg[1]);
					GeoElement[] ret = {algo.getSum()};
					return ret;
				}

				throw argErr(c, getBadArg(ok, arg));

			case 3:

				// StickGraph[ <x List>, <y list>, <isHorizontal> ]
				arg = resArgs(c, info);
				if ((ok[0] = arg[0].isGeoList())
						&& (ok[1] = arg[1].isGeoList())
						&& (ok[2] = arg[2].isGeoBoolean())) {

					AlgoStickGraph algo = new AlgoStickGraph(
							cons, c.getLabel(), (GeoList) arg[0], (GeoList) arg[1], (GeoBoolean) arg[2]);
					GeoElement[] ret = {algo.getSum()};
					return ret;
				}
				throw argErr(c, getBadArg(ok, arg));

			default:
				throw argNumErr(c);
		}
	}
}
