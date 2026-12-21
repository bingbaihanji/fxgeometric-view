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

package com.bingbaihanji.geo.common.kernel.commands;

import com.bingbaihanji.geo.common.kernel.Kernel;
import com.bingbaihanji.geo.common.kernel.algos.AlgoUnitOrthoVectorLine;
import com.bingbaihanji.geo.common.kernel.algos.AlgoUnitOrthoVectorVector;
import com.bingbaihanji.geo.common.kernel.arithmetic.Command;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.GeoLine;
import com.bingbaihanji.geo.common.kernel.geos.GeoVec3D;
import com.bingbaihanji.geo.common.main.MyError;

/**
 * UnitOrthogonalVector[ &lt;GeoLine&gt; ] UnitOrthogonalVector[
 * &lt;GeoVector&gt; ]
 */
public class CmdUnitOrthogonalVector extends CommandProcessor {

	/**
	 * Create new command processor
	 *
	 * @param kernel
	 *            kernel
	 */
	public CmdUnitOrthogonalVector(Kernel kernel) {
		super(kernel);
	}

	@Override
	public GeoElement[] process(Command c, EvalInfo info) throws MyError {
		int n = c.getArgumentNumber();
		GeoElement[] arg;

		switch (n) {
			case 1:
				arg = resArgs(c, info);
				if (arg[0] instanceof GeoLine) {
					AlgoUnitOrthoVectorLine algo =
							new AlgoUnitOrthoVectorLine(cons, c.getLabel(), (GeoLine) arg[0]);

					GeoElement[] ret = {algo.getVector()};
					return ret;
				} else if (arg[0] instanceof GeoVec3D) {

					AlgoUnitOrthoVectorVector algo =
							new AlgoUnitOrthoVectorVector(cons, c.getLabel(), (GeoVec3D) arg[0]);

					GeoElement[] ret = {algo.getVector()};
					return ret;
				}
				throw argErr(c, arg[0]);

			default:
				throw argNumErr(c);
		}
	}
}
