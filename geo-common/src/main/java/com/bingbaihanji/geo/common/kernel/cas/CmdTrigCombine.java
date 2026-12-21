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

import com.bingbaihanji.geo.common.kernel.CircularDefinitionException;
import com.bingbaihanji.geo.common.kernel.Kernel;
import com.bingbaihanji.geo.common.kernel.arithmetic.Command;
import com.bingbaihanji.geo.common.kernel.commands.CommandProcessor;
import com.bingbaihanji.geo.common.kernel.commands.EvalInfo;
import com.bingbaihanji.geo.common.kernel.geos.CasEvaluableFunction;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.GeoFunction;
import com.bingbaihanji.geo.common.main.MyError;

/**
 * TrigCombine[&lt;Function&gt;]
 *
 * TrigCombine[&lt;Function&gt;, &lt;Target Function&gt;]
 *
 * @author Zbynek Konecny
 */
public class CmdTrigCombine extends CommandProcessor implements UsesCAS {

	/**
	 * @param kernel
	 *            kernel
	 */
	public CmdTrigCombine(Kernel kernel) {
		super(kernel);
	}

	@Override
	public GeoElement[] process(Command c, EvalInfo info)
			throws MyError, CircularDefinitionException {
		int n = c.getArgumentNumber();
		GeoElement[] arg;
		arg = resArgs(c, info);

		switch (n) {
			case 1:
				if (arg[0].isCasEvaluableObject()) {
					AlgoTrigCombine algo = new AlgoTrigCombine(
							kernel.getConstruction(), c.getLabel(), (CasEvaluableFunction) arg[0], null, info);
					return new GeoElement[] {algo.getResult()};
				}
			case 2:
				if (arg[0].isCasEvaluableObject() && (arg[1] instanceof GeoFunction)) {
					AlgoTrigCombine algo = new AlgoTrigCombine(
							kernel.getConstruction(),
							c.getLabel(),
							(CasEvaluableFunction) arg[0],
							(GeoFunction) arg[1],
							info);
					return new GeoElement[] {algo.getResult()};
				}
				throw argErr(c, arg[0]);

			// more than one argument
			default:
				throw argNumErr(c);
		}
	}
}
