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
import com.bingbaihanji.geo.common.kernel.StringTemplate;
import com.bingbaihanji.geo.common.kernel.arithmetic.Command;
import com.bingbaihanji.geo.common.kernel.commands.CommandProcessor;
import com.bingbaihanji.geo.common.kernel.commands.EvalInfo;
import com.bingbaihanji.geo.common.kernel.geos.GeoBoolean;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.GeoNumberValue;
import com.bingbaihanji.geo.common.main.MyError;

/**
 * Erlang Distribution
 */
public class CmdErlang extends CommandProcessor {

	/**
	 * Create new command processor
	 *
	 * @param kernel
	 *            kernel
	 */
	public CmdErlang(Kernel kernel) {
		super(kernel);
	}

	@Override
	public GeoElement[] process(Command c, EvalInfo info) throws MyError {
		int n = c.getArgumentNumber();
		boolean[] ok = new boolean[n];
		GeoElement[] arg;

		arg = resArgs(c, info);

		GeoBoolean cumulative = null; // default for n=3
		switch (n) {
			case 4:
				if (arg[3].isGeoBoolean()) {
					cumulative = (GeoBoolean) arg[3];
				} else {
					throw argErr(c, arg[3]);
				}

			// fall through
			case 3:
				if ((ok[0] = arg[0] instanceof GeoNumberValue)
						&& (ok[1] = arg[1] instanceof GeoNumberValue)) {
					if (arg[2].isGeoFunction()
							&& arg[2].toString(StringTemplate.defaultTemplate).equals("x")) {

						AlgoErlangDF algo = new AlgoErlangDF(
								cons,
								c.getLabel(),
								(GeoNumberValue) arg[0],
								(GeoNumberValue) arg[1],
								forceBoolean(cumulative, true));
						return algo.getResult().asArray();

					} else if (arg[2] instanceof GeoNumberValue) {

						AlgoErlang algo = new AlgoErlang(
								cons,
								(GeoNumberValue) arg[0],
								(GeoNumberValue) arg[1],
								(GeoNumberValue) arg[2],
								cumulative);
						algo.getResult().setLabel(c.getLabel());
						return algo.getResult().asArray();

					} else {
						throw argErr(c, arg[2]);
					}

				} else if (!ok[0]) {
					throw argErr(c, arg[0]);
				} else if (!ok[1]) {
					throw argErr(c, arg[1]);
				}

			default:
				throw argNumErr(c);
		}
	}
}
