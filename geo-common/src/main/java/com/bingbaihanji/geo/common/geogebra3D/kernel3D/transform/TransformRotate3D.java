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

import com.bingbaihanji.geo.common.geogebra3D.kernel3D.algos.AlgoRotate3DLine;
import com.bingbaihanji.geo.common.geogebra3D.kernel3D.algos.AlgoRotate3DPointOrientation;
import com.bingbaihanji.geo.common.kernel.Construction;
import com.bingbaihanji.geo.common.kernel.TransformRotate;
import com.bingbaihanji.geo.common.kernel.algos.AlgoTransformation;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.GeoNumberValue;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoDirectionND;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoLineND;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoPointND;

/**
 * 3D rotations
 *
 * @author mathieu
 *
 */
public class TransformRotate3D extends TransformRotate {

	private GeoDirectionND orientation;

	private GeoLineND line;

	/**
	 * constructor
	 *
	 * @param cons
	 *            construction
	 * @param angle
	 *            rotation angle
	 * @param center
	 *            center
	 * @param orientation
	 *            orientation
	 */
	public TransformRotate3D(
			Construction cons, GeoNumberValue angle, GeoPointND center, GeoDirectionND orientation) {
		super(cons, angle, center);
		this.orientation = orientation;
	}

	/**
	 * constructor
	 *
	 * @param cons
	 *            construction
	 * @param angle
	 *            rotation angle
	 * @param line
	 *            line
	 */
	public TransformRotate3D(Construction cons, GeoNumberValue angle, GeoLineND line) {
		super(cons, angle);
		this.line = line;
	}

	@Override
	protected AlgoTransformation getTransformAlgo(GeoElement geo) {
		AlgoTransformation algo;
		if (line == null) {
			algo = new AlgoRotate3DPointOrientation(cons, geo, angle, center, orientation);
		} else {
			algo = new AlgoRotate3DLine(cons, geo, angle, line);
		}
		return algo;
	}
}
