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

package com.bingbaihanji.geo.common.kernel.barycentric;

import com.bingbaihanji.geo.common.kernel.Kernel;
import com.bingbaihanji.geo.common.kernel.arithmetic.Command;
import com.bingbaihanji.geo.common.kernel.arithmetic.Equation;
import com.bingbaihanji.geo.common.kernel.commands.CommandProcessor;
import com.bingbaihanji.geo.common.kernel.commands.EvalInfo;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.GeoNumeric;
import com.bingbaihanji.geo.common.kernel.geos.GeoPoint;
import com.bingbaihanji.geo.common.kernel.implicit.AlgoDependentImplicitPoly;
import com.bingbaihanji.geo.common.kernel.implicit.GeoImplicit;
import com.bingbaihanji.geo.common.main.MyError;

/**
 * TriangleCurve[Point,Point,Point,Equation in A,B,C]
 *
 * @author Zbynek
 *
 */
public class CmdTriangleCurve extends CommandProcessor {

	/**
	 * Create new command processor
	 *
	 * @param kernel
	 *            kernel
	 */
	public CmdTriangleCurve(Kernel kernel) {
		super(kernel);
	}

	@Override
	public final GeoElement[] process(Command c, EvalInfo info) throws MyError {
		int n = c.getArgumentNumber();
		boolean[] ok = new boolean[n];
		GeoElement[] arg;

		switch (n) {
			case 4:
				arg = new GeoElement[4];
				for (int i = 0; i < 3; i++) {
					arg[i] = resArgSilent(c, i, new EvalInfo(false));
				}
				GeoNumeric ta = new GeoNumeric(cons);
				GeoNumeric tb = new GeoNumeric(cons);
				GeoNumeric tc = new GeoNumeric(cons);
				cons.addLocalVariable("A", ta);
				cons.addLocalVariable("B", tb);
				cons.addLocalVariable("C", tc);
				if (!(c.getArgument(3).unwrap() instanceof Equation)) {
					clearLocal();
					throw argErr(c, c.getArgument(3));
				}
				// need to allow constants as A+B=C does not include x
				boolean oldMacroMode = cons.isSuppressLabelsActive();
				cons.setSuppressLabelCreation(true);
				arg[3] = kernel.getAlgebraProcessor()
						.processEquation(
								(Equation) c.getArgument(3).unwrap(), c.getArgument(3), true, new EvalInfo(false))[
						0];
				cons.setSuppressLabelCreation(oldMacroMode);
				if ((ok[0] = arg[0] instanceof GeoPoint)
						&& (ok[1] = arg[1] instanceof GeoPoint)
						&& (ok[2] = arg[2] instanceof GeoPoint)
						&& (ok[3] = arg[3].isGeoImplicitCurve()
								&& arg[3].getParentAlgorithm() instanceof AlgoDependentImplicitPoly)) {

					AlgoTriangleCurve algo = new AlgoTriangleCurve(
							cons,
							c.getLabel(),
							(GeoPoint) arg[0],
							(GeoPoint) arg[1],
							(GeoPoint) arg[2],
							(GeoImplicit) arg[3],
							ta,
							tb,
							tc);

					GeoElement[] ret = {algo.getResult()};
					clearLocal();
					return ret;
				}
				clearLocal();
				throw argErr(c, getBadArg(ok, arg));

			default:
				clearLocal();
				throw argNumErr(c);
		}
	}

	private void clearLocal() {
		cons.removeLocalVariable("A");
		cons.removeLocalVariable("B");
		cons.removeLocalVariable("C");
	}
}
