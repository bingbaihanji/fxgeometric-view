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

package com.bingbaihanji.geo.common.kernel.cas;

import com.bingbaihanji.geo.common.kernel.Construction;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoPlaneND;
import com.bingbaihanji.geo.common.kernel.matrix.Coords;

/**
 * Algorithm for coefficients of a plane
 */
public class AlgoPlaneCoefficients extends AlgoEquationCoefficients {

	/**
	 * @param cons
	 *            construction
	 * @param label
	 *            label for output
	 * @param plane
	 *            plane
	 */
	public AlgoPlaneCoefficients(Construction cons, String label, GeoPlaneND plane) {
		super(cons, label, plane, 4);
	}

	@Override
	public final void extractCoefficients() {
		Coords matrix = ((GeoPlaneND) eqn).getCoordSys().getEquationVector();
		for (int i = 0; i < 4; i++) {
			setCoeff(i, matrix.get(i + 1));
		}
	}
}
