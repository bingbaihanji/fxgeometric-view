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
import com.bingbaihanji.geo.common.kernel.arithmetic.Command;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoConicND;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoLineND;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoVectorND;
import com.bingbaihanji.geo.common.main.MyError;

/**
 * Diameter[ &lt;GeoVector&gt;, &lt;GeoConic&gt; ]
 *
 * Diameter[ &lt;GeoLine&gt;, &lt;GeoConic&gt; ]
 */
public class CmdDiameter extends CommandProcessor {

	/**
	 * Create new command processor
	 *
	 * @param kernel
	 *            kernel
	 */
	public CmdDiameter(Kernel kernel) {
		super(kernel);
	}

	@Override
	public final GeoElement[] process(Command c, EvalInfo info) throws MyError {
		int n = c.getArgumentNumber();
		boolean[] ok = new boolean[n];
		GeoElement[] arg;

		switch (n) {
			case 2:
				arg = resArgs(c, info);

				// diameter line conjugate to vector relative to conic
				if ((ok[0] = arg[0].isGeoVector()) && (ok[1] = arg[1].isGeoConic())) {
					GeoElement[] ret = {diameter(c.getLabel(), (GeoVectorND) arg[0], (GeoConicND) arg[1])};
					return ret;
				}

				// diameter line conjugate to line relative to conic
				if ((ok[0] = arg[0].isGeoLine()) && (ok[1] = arg[1].isGeoConic())) {
					GeoElement[] ret = {diameter(c.getLabel(), (GeoLineND) arg[0], (GeoConicND) arg[1])};
					return ret;
				}
				if (!ok[0]) {
					throw argErr(c, arg[0]);
				}
				throw argErr(c, arg[1]);

			default:
				throw argNumErr(c);
		}
	}

	/**
	 *
	 * @param label
	 *            label
	 * @param l
	 *            line
	 * @param c
	 *            conic
	 * @return diameter line
	 */
	protected GeoElement diameter(String label, GeoLineND l, GeoConicND c) {
		return getAlgoDispatcher().diameterLine(label, l, c);
	}

	/**
	 *
	 * @param label
	 *            label
	 * @param v
	 *            vector
	 * @param c
	 *            conic
	 * @return diameter line
	 */
	protected GeoElement diameter(String label, GeoVectorND v, GeoConicND c) {
		return getAlgoDispatcher().diameterLine(label, v, c);
	}
}
