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
import com.bingbaihanji.geo.common.kernel.geos.GeoFunction;
import com.bingbaihanji.geo.common.kernel.geos.GeoList;
import com.bingbaihanji.geo.common.main.MyError;

/**
 * Invert[ &lt;Function&gt; ]
 *
 * Invert[ &lt;Matrix&gt; ]
 */
public class CmdInvert extends CommandProcessor {

	private boolean numeric;

	/**
	 * Create new command processor
	 *
	 * @param kernel
	 *            kernel
	 * @param numeric
	 *            whether to use NInvert
	 */
	public CmdInvert(Kernel kernel, boolean numeric) {
		super(kernel);
		this.numeric = numeric;
	}

	@Override
	public final GeoElement[] process(Command c, EvalInfo info) throws MyError {
		int n = c.getArgumentNumber();
		GeoElement[] arg;

		switch (n) {
			case 1:
				arg = resArgs(c, info);

				if (arg[0].isGeoFunction()) {

					AlgoFunctionInvert algo = new AlgoFunctionInvert(cons, (GeoFunction) arg[0], numeric);
					algo.getResult().setLabel(c.getLabel());
					GeoElement[] ret = {algo.getResult()};
					return ret;

				} else if (arg[0].isGeoList() && !"NInvert".equals(c.getName())) {

					AlgoInvert algo = new AlgoInvert(cons, c.getLabel(), (GeoList) arg[0]);

					GeoElement[] ret = {algo.getResult()};
					return ret;
				}
				throw argErr(c, arg[0]);

			default:
				throw argNumErr(c);
		}
	}
}
