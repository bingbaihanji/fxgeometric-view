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
import com.bingbaihanji.geo.common.kernel.geos.GeoPoint;
import com.bingbaihanji.geo.common.kernel.prover.AlgoAreConcyclic;
import com.bingbaihanji.geo.common.main.MyError;

/**
 * AreConcyclic[&lt;Point&gt;, &lt;Point&gt;, &lt;Point&gt; ]
 */
public class CmdAreConcyclic extends CommandProcessor {

	/**
	 * Creates new command processor
	 *
	 * @param kernel
	 *            kernel
	 */
	public CmdAreConcyclic(Kernel kernel) {
		super(kernel);
	}

	@Override
	public GeoElement[] process(Command c, EvalInfo info)
			throws MyError, CircularDefinitionException {
		int n = c.getArgumentNumber();
		GeoElement[] arg;
		arg = resArgs(c, info);
		if (n == 4) {
			if (!(arg[0] instanceof GeoPoint)) {
				throw argErr(c, arg[0]);
			}
			if (!(arg[1] instanceof GeoPoint)) {
				throw argErr(c, arg[1]);
			}
			if (!(arg[2] instanceof GeoPoint)) {
				throw argErr(c, arg[2]);
			}
			if (!(arg[3] instanceof GeoPoint)) {
				throw argErr(c, arg[3]);
			}

			AlgoAreConcyclic algo = new AlgoAreConcyclic(
					cons, c.getLabel(), (GeoPoint) arg[0], (GeoPoint) arg[1], (GeoPoint) arg[2], (GeoPoint)
							arg[3]);

			GeoElement[] ret = {algo.getResult()};
			return ret;
		}
		throw argNumErr(c);
	}
}
