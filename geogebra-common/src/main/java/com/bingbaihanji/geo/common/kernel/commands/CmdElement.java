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
import com.bingbaihanji.geo.common.kernel.advanced.AlgoTextElement;
import com.bingbaihanji.geo.common.kernel.algos.AlgoListElement;
import com.bingbaihanji.geo.common.kernel.arithmetic.Command;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.GeoList;
import com.bingbaihanji.geo.common.kernel.geos.GeoNumberValue;
import com.bingbaihanji.geo.common.kernel.geos.GeoText;
import com.bingbaihanji.geo.common.main.MyError;

/**
 * Element[ &lt;List&gt;, &lt;n&gt; ]
 *
 * Element[ &lt;Point&gt;, &lt;n&gt; ]
 */
public class CmdElement extends CommandProcessor {

	/**
	 * Create new command processor
	 *
	 * @param kernel
	 *            kernel
	 */
	public CmdElement(Kernel kernel) {
		super(kernel);
	}

	@Override
	public final GeoElement[] process(Command c, EvalInfo info) throws MyError {
		int n = c.getArgumentNumber();
		boolean[] ok = new boolean[n];
		GeoElement[] arg;

		switch (n) {
			case 0:
			case 1:
				throw argNumErr(c);
			case 2:
				arg = resArgs(c, info);
				// list
				if ((ok[0] = arg[0].isGeoList() || arg[0] instanceof GeoList)
						&& (ok[1] = arg[1] instanceof GeoNumberValue)) {

					AlgoListElement algo = new AlgoListElement(
							cons, (GeoList) arg[0], (GeoNumberValue) arg[1], info.isLabelOutput());
					algo.getElement().setLabel(c.getLabel());
					GeoElement[] ret = {algo.getElement()};
					return ret;
				}
				if ((ok[0] = arg[0].isGeoText()) && (ok[1] = arg[1] instanceof GeoNumberValue)) {

					AlgoTextElement algo =
							new AlgoTextElement(cons, c.getLabel(), (GeoText) arg[0], (GeoNumberValue) arg[1]);

					GeoElement[] ret = {algo.getText()};
					return ret;
				}
				throw argErr(c, getBadArg(ok, arg));

			default:
				arg = resArgs(c, info);
				// list
				GeoNumberValue[] nvs = new GeoNumberValue[n - 1];
				if (!arg[0].isGeoList()) {
					throw argErr(c, arg[0]);
				}
				for (int i = 1; i < n; i++) {
					if (arg[i] instanceof GeoNumberValue) {
						nvs[i - 1] = (GeoNumberValue) arg[i];
					} else {
						throw argErr(c, arg[i]);
					}
				}

				AlgoListElement algo =
						new AlgoListElement(cons, (GeoList) arg[0], nvs, info.isLabelOutput());
				algo.getElement().setLabel(c.getLabel());
				GeoElement[] ret = {algo.getElement()};
				return ret;
		}
	}
}
