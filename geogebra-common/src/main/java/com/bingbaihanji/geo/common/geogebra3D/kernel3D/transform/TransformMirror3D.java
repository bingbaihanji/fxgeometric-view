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

package com.bingbaihanji.geo.common.geogebra3D.kernel3D.transform;

import com.bingbaihanji.geo.common.geogebra3D.kernel3D.algos.AlgoMirror3D;
import com.bingbaihanji.geo.common.kernel.Construction;
import com.bingbaihanji.geo.common.kernel.TransformMirror;
import com.bingbaihanji.geo.common.kernel.algos.AlgoTransformation;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoCoordSys2D;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoLineND;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoPointND;

/**
 * 3D rotations
 *
 * @author mathieu
 *
 */
public class TransformMirror3D extends TransformMirror {

	/**
	 * constructor
	 *
	 * @param cons
	 *            construction
	 * @param point
	 *            mirror point
	 *
	 */
	public TransformMirror3D(Construction cons, GeoPointND point) {
		super(cons, (GeoElement) point);
	}

	/**
	 * constructor
	 *
	 * @param cons
	 *            construction
	 * @param line
	 *            mirror line
	 *
	 */
	public TransformMirror3D(Construction cons, GeoLineND line) {
		super(cons, (GeoElement) line);
	}

	/**
	 * constructor
	 *
	 * @param cons
	 *            construction
	 * @param plane
	 *            mirror plane
	 *
	 */
	public TransformMirror3D(Construction cons, GeoCoordSys2D plane) {
		super(cons, (GeoElement) plane);
	}

	@Override
	protected AlgoTransformation getTransformAlgo(GeoElement geo) {
		AlgoTransformation algo = null;
		if (mirror.isGeoPoint()) {
			algo = new AlgoMirror3D(cons, geo, (GeoPointND) mirror);
		} else if (mirror.isGeoLine()) {
			algo = new AlgoMirror3D(cons, geo, (GeoLineND) mirror);
		} else if (mirror instanceof GeoCoordSys2D) {
			algo = new AlgoMirror3D(cons, geo, (GeoCoordSys2D) mirror);
		}
		return algo;
	}
}
