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
import com.bingbaihanji.geo.common.kernel.geos.GeoConic;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.GeoLine;
import com.bingbaihanji.geo.common.kernel.prover.AlgoIsTangent;
import com.bingbaihanji.geo.common.main.MyError;

/**
 * IsTangent[&lt;Line&gt;, &lt;Conic&gt;]
 *
 * @author Zoltan Kovacs
 *
 */
public class CmdIsTangent extends CommandProcessor {

	/**
	 * Create new command processor
	 *
	 * @param kernel kernel
	 */
	public CmdIsTangent(Kernel kernel) {
		super(kernel);
	}

	@Override
	public GeoElement[] process(Command c, EvalInfo info)
			throws MyError, CircularDefinitionException {
		int n = c.getArgumentNumber();
		boolean[] ok = new boolean[n];
		GeoElement[] arg;
		arg = resArgs(c, info);
		if (n == 2) {

			if ((ok[0] = arg[0].isGeoLine()) && (ok[1] = arg[1].isGeoConic())) {

				AlgoIsTangent algo =
						new AlgoIsTangent(cons, c.getLabel(), (GeoLine) arg[0], (GeoConic) arg[1]);
				GeoElement[] ret = {algo.getResult()};

				return ret;
			}
			throw argErr(c, getBadArg(ok, arg));
		}
		throw argNumErr(c);
	}
}
