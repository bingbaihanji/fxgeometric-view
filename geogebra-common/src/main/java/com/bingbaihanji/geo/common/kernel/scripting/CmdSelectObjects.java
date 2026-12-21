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
import com.bingbaihanji.geo.common.kernel.geos.GeoInputBox;
import com.bingbaihanji.geo.common.main.App;
import com.bingbaihanji.geo.common.main.MyError;
import com.bingbaihanji.geo.common.main.ScreenReader;

/**
 * SelectObjects
 */
public class CmdSelectObjects extends CmdScripting {

	/**
	 * Create new command processor
	 *
	 * @param kernel
	 *            kernel
	 */
	public CmdSelectObjects(Kernel kernel) {
		super(kernel);
	}

	@Override
	protected final GeoElement[] perform(Command c) throws MyError {
		int n = c.getArgumentNumber();

		app.getSelectionManager().clearSelectedGeos(false);

		if (n > 0) {
			GeoElement[] arg = resArgs(c);
			for (int i = 0; i < n; i++) {
				if (arg[i].isGeoElement()) {
					final GeoElement geo = arg[i];
					if (geo instanceof GeoInputBox) {
						deferredFocus((GeoInputBox) geo);

					} else {
						app.getSelectionManager().addSelectedGeo(geo, false, false);
						ScreenReader.readText(geo);
					}
				}
			}

			kernel.notifyRepaint();
			return arg;
		}
		app.getActiveEuclidianView().getEuclidianController().cancelDrag();

		kernel.notifyRepaint();
		app.updateSelection(false);
		return new GeoElement[0];
	}

	/**
	 * Keeps focus in an input box using repeated focus calls. TODO replace this
	 * by callback in EuclidianController
	 *
	 * @param geo
	 *            input box
	 */
	void deferredFocus(final GeoInputBox geo) {
		final App app1 = app;
		final long expiration = System.currentTimeMillis() + 1000;
		Runnable callback = () -> {
			if (System.currentTimeMillis() < expiration) {
				app1.getActiveEuclidianView().focusAndShowTextField(geo);
			}
		};
		callback.run();
		app1.getActiveEuclidianView().getEuclidianController().addPointerUpCallback(callback);
	}
}
