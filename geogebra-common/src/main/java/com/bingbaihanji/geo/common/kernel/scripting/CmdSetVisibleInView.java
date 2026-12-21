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

import com.bingbaihanji.geo.common.euclidian.EuclidianViewInterfaceSlim;
import com.bingbaihanji.geo.common.kernel.Kernel;
import com.bingbaihanji.geo.common.kernel.arithmetic.Command;
import com.bingbaihanji.geo.common.kernel.arithmetic.NumberValue;
import com.bingbaihanji.geo.common.kernel.commands.CmdScripting;
import com.bingbaihanji.geo.common.kernel.geos.GeoBoolean;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoAxisND;
import com.bingbaihanji.geo.common.main.App;
import com.bingbaihanji.geo.common.main.MyError;
import com.bingbaihanji.geo.common.main.settings.EuclidianSettings;

/**
 * SetVisibleInView
 */
public class CmdSetVisibleInView extends CmdScripting {

	/**
	 * Create new command processor
	 *
	 * @param kernel
	 *            kernel
	 */
	public CmdSetVisibleInView(Kernel kernel) {
		super(kernel);
	}

	@Override
	protected final GeoElement[] perform(Command c) throws MyError {
		int n = c.getArgumentNumber();

		switch (n) {
			case 3:
				GeoElement[] arg = resArgs(c);
				if (!(arg[1] instanceof NumberValue)) {
					throw argErr(c, arg[1]);
				}

				if (arg[2].isGeoBoolean()) {

					GeoElement geo = arg[0];

					int viewNo = (int) arg[1].evaluateDouble();

					EuclidianViewInterfaceSlim ev = null;
					boolean show = ((GeoBoolean) arg[2]).getBoolean();

					int viewID;
					switch (viewNo) {
						case 1:
							viewID = App.VIEW_EUCLIDIAN;
							ev = app.getEuclidianView1();
							break;
						case 2:
							viewID = App.VIEW_EUCLIDIAN2;
							if (app.hasEuclidianView2(1)) {

								ev = app.getEuclidianView2(1);
							}
							break;
						case -1:
							viewID = App.VIEW_EUCLIDIAN3D;
							if (app.isEuclidianView3Dinited()) {
								ev = app.getEuclidianView3D();
							}
							break;
						default:
							return arg;
					}
					if (geo instanceof GeoAxisND) {

						EuclidianSettings evs = app.getSettings().getEuclidian(viewNo < 0 ? 3 : viewNo);

						evs.setShowAxis(((GeoAxisND) geo).getType(), show);
						geo.updateRepaint();
						return arg;
					}
					if (show) {
						geo.setEuclidianVisible(true);
						geo.addView(viewID);
						if (ev != null) {
							ev.add(geo);
							geo.updateRepaint();
						}
					} else {
						geo.removeView(viewID);
						if (ev != null) {
							ev.remove(geo);
							geo.updateRepaint();
						}
					}

					return arg;
				}
				throw argErr(c, arg[2]);

			default:
				throw argNumErr(c);
		}
	}
}
