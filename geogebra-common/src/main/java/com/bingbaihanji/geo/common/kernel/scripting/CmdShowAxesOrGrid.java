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
import com.bingbaihanji.geo.common.kernel.arithmetic.BooleanValue;
import com.bingbaihanji.geo.common.kernel.arithmetic.Command;
import com.bingbaihanji.geo.common.kernel.arithmetic.NumberValue;
import com.bingbaihanji.geo.common.kernel.commands.CmdScripting;
import com.bingbaihanji.geo.common.kernel.commands.Commands;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.main.MyError;
import com.bingbaihanji.geo.common.main.settings.EuclidianSettings;

/**
 * ShowAxex[] / ShowGrid[]
 *
 * ShowAxes[Boolean] / ShowGrid[Boolean]
 *
 * ShowAxes[View ID, Boolean] / ShowGrid[View ID/Boolean]
 */
public class CmdShowAxesOrGrid extends CmdScripting {

	private final Commands cmd;

	/**
	 * Create new command processor
	 *
	 * @param kernel
	 *            kernel
	 */
	public CmdShowAxesOrGrid(Kernel kernel, Commands cmd) {
		super(kernel);
		this.cmd = cmd;
	}

	@Override
	protected final GeoElement[] perform(Command c) throws MyError {
		int n = c.getArgumentNumber();

		EuclidianSettings evs;

		GeoElement[] arg = resArgs(c);
		switch (n) {
			case 0:
				evs = app.getActiveEuclidianView().getSettings();
				setAndRepaint(true, evs);
				break;
			case 1:
				if (!(arg[0] instanceof BooleanValue)) {
					throw argErr(c, arg[0]);
				}

				boolean show = ((BooleanValue) arg[0]).getBoolean();
				evs = app.getActiveEuclidianView().getSettings();
				setAndRepaint(show, evs);

				break;
			case 2:
				if (!(arg[0] instanceof NumberValue)) {
					throw argErr(c, arg[0]);
				}
				if (!(arg[1] instanceof BooleanValue)) {
					throw argErr(c, arg[1]);
				}

				show = ((BooleanValue) arg[1]).getBoolean();
				int evNo = (int) arg[0].evaluateDouble();
				if (evNo >= 1 && evNo <= 3 || evNo == -1) {
					evs = app.getSettings().getEuclidian(evNo);
					if (evs != null) {
						setAndRepaint(show, evs);
					}
				}
				break;

			default:
				throw argNumErr(c);
		}
		return arg;
	}

	private void setAndRepaint(boolean show, EuclidianSettings evs) {
		if (this.cmd == Commands.ShowAxes) {
			evs.setShowAxes(show);
		} else {
			evs.showGrid(show);
		}
		kernel.notifyRepaint();
	}
}
