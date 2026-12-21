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
import com.bingbaihanji.geo.common.kernel.geos.GeoText;
import com.bingbaihanji.geo.common.main.ScreenReader;

/**
 * ReadText(Text)
 *
 * @author Zbynek
 *
 */
public class CmdReadText extends CmdScripting {

	/**
	 * @param kernel
	 *            kernel
	 */
	public CmdReadText(Kernel kernel) {
		super(kernel);
	}

	@Override
	protected GeoElement[] perform(Command c) {
		if (c.getArgumentNumber() != 1) {
			throw argNumErr(c);
		}
		GeoElement[] args = resArgs(c);
		if (args[0].isGeoText()) {

			if (app.getActiveEuclidianView() != null) {
				GeoElement selectedGeo = ScreenReader.getSelectedGeo(app);
				// do not steal focus from selected inputbox
				if (selectedGeo == null || !selectedGeo.isGeoInputBox()) {
					app.getActiveEuclidianView()
							.getScreenReader()
							.readDelayed(((GeoText) args[0]).getAuralText());
				}
			}
			return args;
		}
		throw argErr(c, args[0]);
	}
}
