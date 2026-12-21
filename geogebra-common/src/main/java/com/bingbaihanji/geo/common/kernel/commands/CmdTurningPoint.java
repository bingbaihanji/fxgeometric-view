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
import com.bingbaihanji.geo.common.kernel.algos.AlgoTurningPointPolyInterval;
import com.bingbaihanji.geo.common.kernel.algos.AlgoTurningPointPolynomial;
import com.bingbaihanji.geo.common.kernel.arithmetic.Command;
import com.bingbaihanji.geo.common.kernel.arithmetic.ExpressionNode;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.GeoFunctionable;
import com.bingbaihanji.geo.common.kernel.geos.GeoPoint;
import com.bingbaihanji.geo.common.main.MyError;

/**
 * InflectionPoint[ &lt;GeoFunction&gt; ]
 */
public class CmdTurningPoint extends CommandProcessor {

	/**
	 * Create new command processor
	 *
	 * @param kernel
	 *            kernel
	 */
	public CmdTurningPoint(Kernel kernel) {
		super(kernel);
	}

	@Override
	public final GeoElement[] process(Command c, EvalInfo info) throws MyError {
		int n = c.getArgumentNumber();
		GeoElement[] arg;

		switch (n) {
			case 1:
				arg = resArgs(c, info);
				if (arg[0].isRealValuedFunction()) {

					GeoFunctionable f = (GeoFunctionable) arg[0];

					// special case for If
					// non-polynomial -> undefined
					ExpressionNode exp = f.getFunction().getFunctionExpression();
					if (exp.getOperation().isIf()) {

						AlgoTurningPointPolyInterval algo =
								new AlgoTurningPointPolyInterval(cons, c.getLabels(), f);
						GeoPoint[] g = algo.getRootPoints();
						return g;
					}

					AlgoTurningPointPolynomial algo = new AlgoTurningPointPolynomial(cons, c.getLabels(), f);

					return algo.getRootPoints();
				}
				throw argErr(c, arg[0]);

			default:
				throw argNumErr(c);
		}
	}
}
