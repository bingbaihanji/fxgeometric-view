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

package com.bingbaihanji.geo.common.geogebra3D.kernel3D.algos;

import com.bingbaihanji.geo.common.geogebra3D.kernel3D.geos.GeoVector3D;
import com.bingbaihanji.geo.common.kernel.Construction;
import com.bingbaihanji.geo.common.kernel.algos.AlgoUnitVector;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoDirectionND;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoLineND;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoPointND;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoVectorND;
import com.bingbaihanji.geo.common.kernel.matrix.Coords;
import com.bingbaihanji.geo.common.util.DoubleUtil;

public class AlgoUnitVector3D extends AlgoUnitVector {

	/**
	 * @param cons
	 *            construction
	 * @param line
	 *            line
	 * @param normalize
	 *            whether to return unit vector
	 */
	public AlgoUnitVector3D(Construction cons, GeoDirectionND line, boolean normalize) {
		super(cons, (GeoElement) line, normalize);
	}

	@Override
	protected GeoVectorND createVector(Construction cons1) {
		return new GeoVector3D(cons1);
	}

	@Override
	public final void compute() {

		Coords coords = ((GeoDirectionND) inputGeo).getDirectionInD3();
		length = coords.norm();
		if (!normalize) {
			((GeoVector3D) u).setCoords(coords);
		} else if (DoubleUtil.isZero(length)) {
			u.setUndefined();
		} else {
			((GeoVector3D) u).setCoords(coords.mul(1 / length));
		}
	}

	@Override
	protected GeoPointND getInputStartPoint() {

		if (inputGeo.isGeoLine()) {
			return ((GeoLineND) inputGeo).getStartPoint();
		}

		if (inputGeo.isGeoVector()) {
			return ((GeoVectorND) inputGeo).getStartPoint();
		}

		return null; // TODO start point for GeoDirectionND
	}
}
