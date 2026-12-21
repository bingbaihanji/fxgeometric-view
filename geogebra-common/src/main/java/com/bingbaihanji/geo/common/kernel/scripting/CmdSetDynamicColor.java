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

import java.util.ArrayList;

import com.bingbaihanji.geo.common.kernel.Kernel;
import com.bingbaihanji.geo.common.kernel.algos.AlgoDependentList;
import com.bingbaihanji.geo.common.kernel.arithmetic.Command;
import com.bingbaihanji.geo.common.kernel.commands.CmdScripting;
import com.bingbaihanji.geo.common.kernel.geos.GProperty;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.GeoList;
import com.bingbaihanji.geo.common.kernel.geos.GeoNumberValue;
import com.bingbaihanji.geo.common.main.MyError;

/**
 * SetDynamicColor
 */
public class CmdSetDynamicColor extends CmdScripting {

	/**
	 * Create new command processor
	 *
	 * @param kernel
	 *            kernel
	 */
	public CmdSetDynamicColor(Kernel kernel) {
		super(kernel);
	}

	@Override
	protected final GeoElement[] perform(Command c) throws MyError {
		int n = c.getArgumentNumber();
		GeoElement[] arg2;
		switch (n) {
			case 4:
				boolean[] ok = new boolean[n];
				arg2 = resArgs(c);

				if ((ok[1] = arg2[1] instanceof GeoNumberValue)
						&& (ok[2] = arg2[2] instanceof GeoNumberValue)
						&& (ok[3] = arg2[3] instanceof GeoNumberValue)) {
					ArrayList<GeoElement> listItems = new ArrayList<>();
					listItems.add(arg2[1]);
					listItems.add(arg2[2]);
					listItems.add(arg2[3]);
					// listItems.add((GeoElement) arg2[4]); // no opacity
					AlgoDependentList algo = new AlgoDependentList(cons, listItems, false);
					kernel.getConstruction().removeFromConstructionList(algo);
					GeoList list = algo.getGeoList();
					GeoElement geo = arg2[0];
					geo.setColorFunction(list);
					geo.updateVisualStyleRepaint(GProperty.COLOR);

					return new GeoElement[0];

				} else if (!ok[1]) {
					throw argErr(c, arg2[1]);
				} else if (!ok[2]) {
					throw argErr(c, arg2[2]);
				} else {
					throw argErr(c, arg2[3]);
				}
			case 5:
				ok = new boolean[n];
				arg2 = resArgs(c);
				if ((ok[1] = arg2[1] instanceof GeoNumberValue)
						&& (ok[2] = arg2[2] instanceof GeoNumberValue)
						&& (ok[3] = arg2[3] instanceof GeoNumberValue)
						&& (ok[4] = arg2[4] instanceof GeoNumberValue)) {

					ArrayList<GeoElement> listItems = new ArrayList<>();
					listItems.add(arg2[1]);
					listItems.add(arg2[2]);
					listItems.add(arg2[3]);
					listItems.add(arg2[4]); // opacity
					AlgoDependentList algo = new AlgoDependentList(cons, listItems, false);
					kernel.getConstruction().removeFromConstructionList(algo);
					GeoList list = algo.getGeoList();
					GeoElement geo = arg2[0];
					geo.setColorFunction(list);
					geo.updateVisualStyleRepaint(GProperty.COLOR);

					return new GeoElement[0];

				} else if (!ok[1]) {
					throw argErr(c, arg2[1]);
				} else if (!ok[2]) {
					throw argErr(c, arg2[2]);
				} else if (!ok[3]) {
					throw argErr(c, arg2[3]);
				} else {
					throw argErr(c, arg2[4]);
				}

			default:
				throw argNumErr(c);
		}
	}
}
