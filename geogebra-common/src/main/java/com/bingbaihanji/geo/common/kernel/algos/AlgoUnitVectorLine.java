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
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.GeoLine;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoLineND;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoPointND;

/**
 *
 * @author Markus
 */
public class AlgoUnitVectorLine extends AlgoUnitVector2D {

	/** Creates new AlgoOrthoVectorLine */
	public AlgoUnitVectorLine(Construction cons, GeoLineND g, boolean normalize) {
		super(cons, (GeoElement) g, normalize);
	}

	@Override
	protected final void setXY() {
		x = ((GeoLine) inputGeo).y;
		y = -((GeoLine) inputGeo).x;
	}

	@Override
	protected final GeoPointND getInputStartPoint() {
		return ((GeoLine) inputGeo).getStartPoint();
	}
}
