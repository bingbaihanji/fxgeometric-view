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

import com.bingbaihanji.geo.common.kernel.Kernel;
import com.bingbaihanji.geo.common.kernel.arithmetic.Command;
import com.bingbaihanji.geo.common.kernel.commands.CommandProcessor;
import com.bingbaihanji.geo.common.kernel.commands.EvalInfo;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.main.MyError;

/**
 * ConstructionStep[] ConstructionStep[ &lt;Object&gt; ]
 *
 * @author Michael Borcherds
 * @version 2008-03-06
 */
public class CmdConstructionStep extends CommandProcessor {

	/**
	 * Create new command processor
	 *
	 * @param kernel
	 *            kernel
	 */
	public CmdConstructionStep(Kernel kernel) {
		super(kernel);
	}

	@Override
	public GeoElement[] process(Command c, EvalInfo info) throws MyError {
		int n = c.getArgumentNumber();
		GeoElement[] arg;
		arg = resArgs(c, info);

		switch (n) {
			case 0:
				AlgoConstructionStep algo = new AlgoConstructionStep(cons, c.getLabel());
				GeoElement[] ret = {algo.getResult()};
				return ret;

			case 1:
				AlgoStepObject algo2 = new AlgoStepObject(cons, c.getLabel(), arg[0]);
				GeoElement[] ret2 = {algo2.getResult()};
				return ret2;

			default:
				throw argNumErr(c);
		}
	}
}
