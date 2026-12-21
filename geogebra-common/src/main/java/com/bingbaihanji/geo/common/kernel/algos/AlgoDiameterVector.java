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

package com.bingbaihanji.geo.common.kernel.algos;

import com.bingbaihanji.geo.common.kernel.Construction;
import com.bingbaihanji.geo.common.kernel.geos.GeoLine;
import com.bingbaihanji.geo.common.kernel.geos.GeoVector;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoConicND;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoVectorND;

/**
 *
 * @author Markus
 */
public class AlgoDiameterVector extends AlgoDiameterVectorND {

	/**
	 * Creates new AlgoDiameterVector
	 *
	 * @param cons
	 *            construction
	 * @param label
	 *            output label
	 * @param c
	 *            conic
	 * @param v
	 *            vector
	 */
	public AlgoDiameterVector(Construction cons, String label, GeoConicND c, GeoVectorND v) {
		super(cons, label, c, v);
	}

	@Override
	protected void createOutput(Construction cons1) {
		diameter = new GeoLine(cons1);
	}

	// calc diameter line of v relative to c
	@Override
	public final void compute() {
		c.diameterLine((GeoVector) v, (GeoLine) diameter);
	}
}
