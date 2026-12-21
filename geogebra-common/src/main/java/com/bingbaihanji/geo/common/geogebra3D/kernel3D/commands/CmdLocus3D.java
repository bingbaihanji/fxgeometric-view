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

package com.bingbaihanji.geo.common.geogebra3D.kernel3D.commands;

import com.bingbaihanji.geo.common.kernel.Kernel;
import com.bingbaihanji.geo.common.kernel.commands.CmdLocus;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.GeoNumeric;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoPointND;

/**
 * Locus command
 *
 */
public class CmdLocus3D extends CmdLocus {
	/**
	 * @param kernel
	 *            Kernel
	 */
	public CmdLocus3D(Kernel kernel) {
		super(kernel);
	}

	@Override
	protected GeoElement locus(String label, GeoPointND p1, GeoPointND p2) {

		if (p1.isGeoElement3D() || p2.isGeoElement3D()) {
			return kernel.getManager3D().locus3D(label, p1, p2);
		}

		return super.locus(label, p1, p2);
	}

	@Override
	protected GeoElement locus(String label, GeoPointND p, GeoNumeric slider) {
		if (p.isGeoElement3D()) {
			return kernel.getManager3D().locus3D(label, p, slider);
		}
		return super.locus(label, p, slider);
	}
}
