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

package com.bingbaihanji.geo.common.kernel.cas;

import com.bingbaihanji.geo.common.kernel.Kernel;
import com.bingbaihanji.geo.common.kernel.algos.AlgoElement;
import com.bingbaihanji.geo.common.kernel.arithmetic.Command;
import com.bingbaihanji.geo.common.kernel.commands.CommandProcessor;
import com.bingbaihanji.geo.common.kernel.commands.Commands;
import com.bingbaihanji.geo.common.kernel.commands.EvalInfo;
import com.bingbaihanji.geo.common.kernel.geos.AlgebraicExpression;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.GeoFunctionable;
import com.bingbaihanji.geo.common.kernel.geos.GeoText;
import com.bingbaihanji.geo.common.main.MyError;

/**
 * Simplify
 */
public class CmdSimplify extends CommandProcessor implements UsesCAS {

	/**
	 * Create new command processor
	 *
	 * @param kernel
	 *            kernel
	 */
	public CmdSimplify(Kernel kernel) {
		super(kernel);
	}

	@Override
	public final GeoElement[] process(Command c, EvalInfo info) throws MyError {
		int n = c.getArgumentNumber();
		GeoElement[] arg;
		arg = resArgs(c, info);
		AlgoElement algo;
		if (n == 1) {
			if (arg[0] instanceof AlgebraicExpression) {
				algo = new AlgoCasBaseSingleArgument(
						cons, c.getLabel(), (AlgebraicExpression) arg[0], Commands.Simplify, info);

			} else if (arg[0] instanceof GeoFunctionable) {
				algo = new AlgoCasBaseSingleArgument(
						cons,
						c.getLabel(),
						((GeoFunctionable) arg[0]).getGeoFunction(),
						Commands.Simplify,
						info);

			} else if (arg[0].isGeoText()) {
				algo = new AlgoSimplifyText(cons, c.getLabel(), (GeoText) arg[0]);

			} else {
				throw argErr(c, arg[0]);
			}
			GeoElement[] ret = {algo.getOutput(0)};
			return ret;
			// more than one argument
		}
		throw argNumErr(c);
	}
}
