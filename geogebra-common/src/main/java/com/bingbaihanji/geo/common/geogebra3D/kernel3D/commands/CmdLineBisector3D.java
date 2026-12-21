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
import com.bingbaihanji.geo.common.kernel.arithmetic.Command;
import com.bingbaihanji.geo.common.kernel.commands.CmdLineBisector;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoDirectionND;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoPointND;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoSegmentND;
import com.bingbaihanji.geo.common.main.MyError;

/**
 * Line bisector
 *
 */
public class CmdLineBisector3D extends CmdLineBisector {
	/**
	 * @param kernel
	 *            Kernel
	 */
	public CmdLineBisector3D(Kernel kernel) {
		super(kernel);
	}

	@Override
	protected GeoElement[] process2(Command c, GeoElement[] arg, boolean[] ok) throws MyError {

		// line through point orthogonal to vector
		if ((ok[0] = arg[0].isGeoSegment()) && (ok[1] = arg[1] instanceof GeoDirectionND)) {
			GeoElement[] ret = {
				kernel.getManager3D().lineBisector3D(c.getLabel(), (GeoSegmentND) arg[0], (GeoDirectionND)
						arg[1])
			};
			return ret;
		}

		return super.process2(c, arg, ok);
	}

	@Override
	protected GeoElement lineBisector(String label, GeoSegmentND segment) {

		GeoDirectionND orientation = CommandProcessor3D.getCurrentViewOrientationNoSpace(kernel, app);
		if (orientation == null) {
			if (segment.isGeoElement3D()) {
				orientation = kernel.getXOYPlane();
			} else {
				// use 2D algo
				return super.lineBisector(label, segment);
			}
		}

		return kernel.getManager3D().lineBisector3D(label, segment, orientation);
	}

	@Override
	protected GeoElement lineBisector(String label, GeoPointND a, GeoPointND b) {

		GeoDirectionND orientation = CommandProcessor3D.getCurrentViewOrientationNoSpace(kernel, app);
		if (orientation == null) {
			if (a.isGeoElement3D() || b.isGeoElement3D()) {
				orientation = kernel.getXOYPlane();
			} else {
				// use 2D algo
				return super.lineBisector(label, a, b);
			}
		}

		return kernel.getManager3D().lineBisector3D(label, a, b, orientation);
	}

	@Override
	protected GeoElement[] process3(Command c, GeoElement[] arg, boolean[] ok) throws MyError {

		if ((ok[0] = arg[0].isGeoPoint())
				&& (ok[1] = arg[1].isGeoPoint())
				&& (ok[2] = arg[2] instanceof GeoDirectionND)) {

			GeoElement[] ret = {
				kernel
						.getManager3D()
						.lineBisector3D(
								c.getLabel(), (GeoPointND) arg[0], (GeoPointND) arg[1], (GeoDirectionND) arg[2])
			};
			return ret;
		}

		return null;
	}
}
