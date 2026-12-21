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
import com.bingbaihanji.geo.common.kernel.arithmetic.Command;
import com.bingbaihanji.geo.common.kernel.commands.CommandProcessor;
import com.bingbaihanji.geo.common.kernel.commands.EvalInfo;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.GeoList;
import com.bingbaihanji.geo.common.main.MyError;

/**
 * RandomDiscrete[]
 *
 * @author Rrubaa Panchendrarajan (GSoC 2015)
 */
public class CmdRandomDiscrete extends CommandProcessor {

	/**
	 * @param kernel
	 *            kernel
	 */
	public CmdRandomDiscrete(Kernel kernel) {
		super(kernel);
	}

	@Override
	public GeoElement[] process(Command c, EvalInfo info) throws MyError {
		int n = c.getArgumentNumber();
		GeoElement[] arg = resArgs(c, info);

		if (n != 2) {
			throw argNumErr(c);
		}

		if (!arg[0].isGeoList()) {
			throw argErr(arg[0], c);
		}
		if (!arg[1].isGeoList()) {
			throw argErr(arg[1], c);
		}
		AlgoRandomDiscrete algo =
				new AlgoRandomDiscrete(cons, c.getLabel(), (GeoList) arg[0], (GeoList) arg[1]);

		GeoElement[] ret = {algo.getResult()};
		return ret;
	}
}
