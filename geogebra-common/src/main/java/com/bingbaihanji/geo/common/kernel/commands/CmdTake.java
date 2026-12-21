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
import com.bingbaihanji.geo.common.kernel.algos.AlgoTake;
import com.bingbaihanji.geo.common.kernel.algos.AlgoTakeString;
import com.bingbaihanji.geo.common.kernel.arithmetic.Command;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.GeoList;
import com.bingbaihanji.geo.common.kernel.geos.GeoNumeric;
import com.bingbaihanji.geo.common.kernel.geos.GeoText;
import com.bingbaihanji.geo.common.main.MyError;

/**
 * Take[ &lt;List&gt;,m,n ]
 *
 * @author Michael Borcherds
 */
public class CmdTake extends CommandProcessor {
	/**
	 * Creates new command processor
	 *
	 * @param kernel
	 *            kernel
	 */
	public CmdTake(Kernel kernel) {
		super(kernel);
	}

	@Override
	public GeoElement[] process(Command c, EvalInfo info) throws MyError {
		int n = c.getArgumentNumber();
		boolean[] ok = new boolean[n];
		GeoElement[] arg;
		arg = resArgs(c, info);

		switch (n) {
			case 2:
				if ((ok[0] = arg[0].isGeoList()) && (ok[1] = arg[1].isGeoNumeric())) {
					GeoElement[] ret = {take(c.getLabel(), (GeoList) arg[0], (GeoNumeric) arg[1], null)};
					return ret;
				} else if ((ok[0] = arg[0].isGeoText()) && (ok[1] = arg[1].isGeoNumeric())) {
					GeoElement[] ret = {take(c.getLabel(), (GeoText) arg[0], (GeoNumeric) arg[1], null)};
					return ret;
				} else {
					throw argErr(c, getBadArg(ok, arg));
				}

			case 3:
				if ((ok[0] = arg[0].isGeoList())
						&& (ok[1] = arg[1].isGeoNumeric())
						&& (ok[2] = arg[2].isGeoNumeric())) {
					GeoElement[] ret = {
						take(c.getLabel(), (GeoList) arg[0], (GeoNumeric) arg[1], (GeoNumeric) arg[2])
					};
					return ret;
				} else if ((ok[0] = arg[0].isGeoText())
						&& (ok[1] = arg[1].isGeoNumeric())
						&& (ok[2] = arg[2].isGeoNumeric())) {
					GeoElement[] ret = {
						take(c.getLabel(), (GeoText) arg[0], (GeoNumeric) arg[1], (GeoNumeric) arg[2])
					};
					return ret;
				} else {
					throw argErr(c, getBadArg(ok, arg));
				}

			default:
				throw argNumErr(c);
		}
	}

	/**
	 * First[string,n] Michael Borcherds
	 */
	private GeoText take(String label, GeoText list, GeoNumeric m, GeoNumeric n) {
		AlgoTakeString algo = new AlgoTakeString(cons, label, list, m, n);
		return algo.getResult();
	}

	/**
	 * Take[list,m,n] Michael Borcherds
	 */
	private GeoList take(String label, GeoList list, GeoNumeric m, GeoNumeric n) {
		AlgoTake algo = new AlgoTake(cons, list, m, n);
		GeoList list2 = algo.getResult();
		list2.setLabel(label);
		return list2;
	}
}
