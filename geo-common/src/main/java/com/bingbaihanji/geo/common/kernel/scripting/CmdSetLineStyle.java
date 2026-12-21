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

import com.bingbaihanji.geo.common.euclidian.EuclidianView;
import com.bingbaihanji.geo.common.kernel.Kernel;
import com.bingbaihanji.geo.common.kernel.arithmetic.Command;
import com.bingbaihanji.geo.common.kernel.commands.CmdScripting;
import com.bingbaihanji.geo.common.kernel.geos.GProperty;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.main.MyError;

/**
 * LineStyle
 */
public class CmdSetLineStyle extends CmdScripting {

	/**
	 * Create new command processor
	 *
	 * @param kernel
	 *            kernel
	 */
	public CmdSetLineStyle(Kernel kernel) {
		super(kernel);
	}

	@Override
	protected final GeoElement[] perform(Command c) throws MyError {
		int n = c.getArgumentNumber();

		switch (n) {
			case 2:
				GeoElement[] arg = resArgs(c);
				if (arg[1].isNumberValue()) {

					int style = (int) arg[1].evaluateDouble();
					// Integer[] types = EuclidianView.getLineTypes();

					// For invalid number we assume it's 0
					// We do this also for SetPointStyle

					if (style < 0 || style >= EuclidianView.getLineTypeLength()) {
						style = 0;
					}

					arg[0].setLineType(EuclidianView.getLineType(style));
					arg[0].updateVisualStyleRepaint(GProperty.LINE_STYLE);

					return arg;
				}
				throw argErr(c, arg[1]);

			default:
				throw argNumErr(c);
		}
	}
}
