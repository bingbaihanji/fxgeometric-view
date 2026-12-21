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

import com.bingbaihanji.geo.common.geogebra3D.kernel3D.geos.GeoQuadric3D;
import com.bingbaihanji.geo.common.geogebra3D.kernel3D.geos.GeoQuadric3DPart;
import com.bingbaihanji.geo.common.kernel.Kernel;
import com.bingbaihanji.geo.common.kernel.arithmetic.Command;
import com.bingbaihanji.geo.common.kernel.commands.CmdMidpoint;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoConicND;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoPointND;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoQuadricND;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoSegmentND;
import com.bingbaihanji.geo.common.main.MyError;

/**
 * Midpoint command
 *
 */
public class CmdMidpoint3D extends CmdMidpoint {
	/**
	 * @param kernel
	 *            Kernel
	 */
	public CmdMidpoint3D(Kernel kernel) {
		super(kernel);
	}

	@Override
	protected GeoElement[] process1(Command c, GeoElement arg) throws MyError {
		if ((arg instanceof GeoQuadric3D) && !(arg instanceof GeoQuadric3DPart)) {
			GeoElement[] ret = {
				(GeoElement) kernel.getManager3D().centerQuadric(c.getLabel(), (GeoQuadricND) arg)
			};
			return ret;
		}

		return super.process1(c, arg);
	}

	@Override
	protected GeoElement[] segment(String label, GeoSegmentND segment) {

		if (segment.isGeoElement3D()) {
			GeoElement[] ret = {(GeoElement) kernel.getManager3D().midpoint(label, segment)};
			return ret;
		}

		return super.segment(label, segment);
	}

	@Override
	protected GeoElement[] conic(String label, GeoConicND conic) {

		if (conic.isGeoElement3D()) {
			GeoElement[] ret = {(GeoElement) kernel.getManager3D().center(label, conic)};
			return ret;
		}

		return super.conic(label, conic);
	}

	@Override
	protected GeoElement[] twoPoints(String label, GeoPointND p1, GeoPointND p2) {

		if (p1.isGeoElement3D() || p2.isGeoElement3D()) {
			GeoElement[] ret = {(GeoElement) kernel.getManager3D().midpoint(label, p1, p2)};
			return ret;
		}

		return super.twoPoints(label, p1, p2);
	}
}
