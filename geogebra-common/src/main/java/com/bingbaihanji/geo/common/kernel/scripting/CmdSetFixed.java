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

import com.bingbaihanji.geo.common.gui.dialog.options.model.SelectionAllowedModel;
import com.bingbaihanji.geo.common.kernel.Kernel;
import com.bingbaihanji.geo.common.kernel.arithmetic.Command;
import com.bingbaihanji.geo.common.kernel.commands.CmdScripting;
import com.bingbaihanji.geo.common.kernel.geos.GProperty;
import com.bingbaihanji.geo.common.kernel.geos.GeoBoolean;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.main.MyError;

/**
 * SetFixed
 */
public class CmdSetFixed extends CmdScripting {

	/**
	 * Create new command processor
	 *
	 * @param kernel
	 *            kernel
	 */
	public CmdSetFixed(Kernel kernel) {
		super(kernel);
	}

	@Override
	protected final GeoElement[] perform(Command c) throws MyError {
		int n = c.getArgumentNumber();
		GeoElement[] arg = resArgs(c);
		GeoElement arg2 = null;

		switch (n) {
			case 3:
				arg2 = arg[2];

				if (!arg2.isGeoBoolean()) {
					throw argErr(c, arg2);
				}
			case 2:
				if (arg[1].isGeoBoolean()) {

					GeoElement geo = arg[0];
					geo.setFixed(((GeoBoolean) arg[1]).getBoolean());
					if (arg2 instanceof GeoBoolean) {
						boolean allowSelection = ((GeoBoolean) arg2).getBoolean();
						SelectionAllowedModel.applyTo(geo, app, allowSelection);
					} else {
						geo.updateVisualStyleRepaint(GProperty.COMBINED);
					}
					return arg;
				}
				throw argErr(c, arg[1]);

			default:
				throw argNumErr(c);
		}
	}
}
