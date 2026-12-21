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

package com.bingbaihanji.geo.common.kernel.scripting;

import com.bingbaihanji.geo.common.kernel.Kernel;
import com.bingbaihanji.geo.common.kernel.arithmetic.Command;
import com.bingbaihanji.geo.common.kernel.commands.CmdScripting;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.GeoList;
import com.bingbaihanji.geo.common.main.MyError;

/**
 * Relation[ &lt;GeoElement&gt;, &lt;GeoElement&gt; ]
 */
public class CmdRelation extends CmdScripting {

	/**
	 * Create new command processor
	 *
	 * @param kernel
	 *            kernel
	 */
	public CmdRelation(Kernel kernel) {
		super(kernel);
	}

	@Override
	protected final GeoElement[] perform(Command c) throws MyError {
		int n = c.getArgumentNumber();
		boolean[] ok;

		GeoElement[] arg = resArgs(c);
		switch (n) {
			case 2:
				ok = new boolean[2];
				// show relation string in a message dialog
				if ((ok[0] = arg[0].isGeoElement()) && (ok[1] = arg[1].isGeoElement())) {
					app.showRelation(arg[0], arg[1], null, null);
					return arg;
				}

				// syntax error
				throw argErr(c, getBadArg(ok, arg));

			case 1:
				if (arg[0] instanceof GeoList) {
					GeoElement list = arg[0];
					GeoElement[] ge = list.getParentAlgorithm().getInput();
					int size = ge.length;

					ok = new boolean[size];
					if (ge.length == 2) {
						if ((ok[0] = ge[0].isGeoElement()) && (ok[1] = ge[1].isGeoElement())) {
							app.showRelation(ge[0], ge[1], null, null);
							return ge;
						}
						// syntax error
						throw argErr(c, getBadArg(ok, ge));
					}
					if (ge.length == 3) {
						if ((ok[0] = ge[0].isGeoElement())
								&& (ok[1] = ge[1].isGeoElement())
								&& (ok[2] = ge[2].isGeoElement())) {
							app.showRelation(ge[0], ge[1], ge[2], null);
							return ge;
						}
						// syntax error
						throw argErr(c, getBadArg(ok, ge));
					}
					if (ge.length == 4) {
						if ((ok[0] = ge[0].isGeoElement())
								&& (ok[1] = ge[1].isGeoElement())
								&& (ok[2] = ge[2].isGeoElement())
								&& (ok[3] = ge[3].isGeoElement())) {
							app.showRelation(ge[0], ge[1], ge[2], ge[3]);
							return ge;
						}
						// syntax error
						throw argErr(c, getBadArg(ok, ge));
					}
				}

				ok = new boolean[1];
				ok[0] = false;
				// syntax error
				throw argErr(c, getBadArg(ok, arg));

			default:
				throw argNumErr(c);
		}
	}
}
