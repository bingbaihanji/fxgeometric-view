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

import com.bingbaihanji.geo.common.kernel.CircularDefinitionException;
import com.bingbaihanji.geo.common.kernel.Kernel;
import com.bingbaihanji.geo.common.kernel.arithmetic.Command;
import com.bingbaihanji.geo.common.kernel.commands.CommandProcessor;
import com.bingbaihanji.geo.common.kernel.commands.EvalInfo;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoPointND;
import com.bingbaihanji.geo.common.kernel.prover.AlgoAreCollinear;
import com.bingbaihanji.geo.common.main.MyError;

/**
 * AreCollinear[&lt;Point&gt;, &lt;Point&gt;, &lt;Point&gt; ]
 */
public class CmdAreCollinear extends CommandProcessor {

	/**
	 * Creates new command processor
	 *
	 * @param kernel
	 *            kernel
	 */
	public CmdAreCollinear(Kernel kernel) {
		super(kernel);
	}

	@Override
	public GeoElement[] process(Command c, EvalInfo info)
			throws MyError, CircularDefinitionException {
		int n = c.getArgumentNumber();
		GeoElement[] arg;
		arg = resArgs(c, info);
		if (n == 3) {
			if (!arg[0].isGeoPoint()) {
				throw argErr(c, arg[0]);
			}
			if (!arg[1].isGeoPoint()) {
				throw argErr(c, arg[1]);
			}
			if (!arg[2].isGeoPoint()) {
				throw argErr(c, arg[2]);
			}

			AlgoAreCollinear algo =
					new AlgoAreCollinear(cons, (GeoPointND) arg[0], (GeoPointND) arg[1], (GeoPointND) arg[2]);
			algo.getResult().setLabel(c.getLabel());
			GeoElement[] ret = {algo.getResult()};
			return ret;
		}
		throw argNumErr(c);
	}
}
