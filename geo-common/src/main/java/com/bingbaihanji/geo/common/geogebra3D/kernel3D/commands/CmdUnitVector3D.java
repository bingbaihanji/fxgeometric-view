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

import com.bingbaihanji.geo.common.geogebra3D.kernel3D.algos.AlgoUnitVector3D;
import com.bingbaihanji.geo.common.geogebra3D.kernel3D.algos.AlgoUnitVectorPoint3D;
import com.bingbaihanji.geo.common.geogebra3D.kernel3D.geos.GeoPoint3D;
import com.bingbaihanji.geo.common.geogebra3D.kernel3D.geos.GeoSpace;
import com.bingbaihanji.geo.common.kernel.Kernel;
import com.bingbaihanji.geo.common.kernel.algos.AlgoUnitVector;
import com.bingbaihanji.geo.common.kernel.arithmetic.Command;
import com.bingbaihanji.geo.common.kernel.arithmetic.VectorNDValue;
import com.bingbaihanji.geo.common.kernel.commands.CmdUnitVector;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoDirectionND;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoLineND;
import com.bingbaihanji.geo.common.main.MyError;

/**
 * UnitOrthogonalVector[ &lt;GeoPlane3D&gt; ]
 */
public class CmdUnitVector3D extends CmdUnitVector {

	/**
	 * @param kernel
	 *            Kernel
	 * @param normalize
	 *            whether this is UnitVector or Direction command
	 */
	public CmdUnitVector3D(Kernel kernel, boolean normalize) {
		super(kernel, normalize);
	}

	@Override
	protected GeoElement[] processNotLineNotVector(Command c, GeoElement arg) throws MyError {

		if (arg instanceof GeoDirectionND && !(arg instanceof GeoSpace)) {
			AlgoUnitVector3D algo = new AlgoUnitVector3D(cons, (GeoDirectionND) arg, normalize);
			algo.getVector().setLabel(c.getLabel());
			GeoElement[] ret = {(GeoElement) algo.getVector()};
			return ret;
		}

		return super.processNotLineNotVector(c, arg);
	}

	@Override
	protected AlgoUnitVector algo(GeoLineND line) {

		if (line.isGeoElement3D()) {
			return new AlgoUnitVector3D(cons, line, normalize);
		}

		return super.algo(line);
	}

	@Override
	protected AlgoUnitVector algo(VectorNDValue v) {
		if (v instanceof GeoPoint3D) {
			return new AlgoUnitVectorPoint3D(cons, (GeoPoint3D) v, normalize);
		}
		if (v.getDimension() == 3) {
			return new AlgoUnitVector3D(cons, (GeoDirectionND) v, normalize);
		}

		return super.algo(v);
	}
}
