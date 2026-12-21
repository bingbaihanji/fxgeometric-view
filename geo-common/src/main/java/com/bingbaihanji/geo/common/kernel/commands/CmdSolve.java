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

import static com.bingbaihanji.geo.common.kernel.commands.Commands.CSolutions;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.CSolve;

import com.bingbaihanji.geo.common.kernel.Kernel;
import com.bingbaihanji.geo.common.kernel.arithmetic.Command;
import com.bingbaihanji.geo.common.kernel.arithmetic.EquationValue;
import com.bingbaihanji.geo.common.kernel.cas.AlgoComplexSolve;
import com.bingbaihanji.geo.common.kernel.cas.AlgoSolve;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.GeoFunction;

/**
 * Allows use of CAS commands Solve and NSolve in input bar
 * @author Zbynek
 */
public class CmdSolve extends CommandProcessor {

	private Commands type;

	/**
	 * @param kernel kernel
	 * @param command one of (N?)Solve, (N?)Solutions
	 */
	public CmdSolve(Kernel kernel, Commands command) {
		super(kernel);
		this.type = command;
	}

	@Override
	public GeoElement[] process(Command c, EvalInfo info) {
		GeoElement[] args = this.resArgs(c, info);
		switch (args.length) {
			case 1:
				return solve(args[0], null, c, info);
			case 2:
				if (type == Commands.PlotSolve) {
					throw argNumErr(c);
				}
				return solve(args[0], args[1], c, info);
		}
		throw argNumErr(c);
	}

	private GeoElement[] solve(GeoElement arg, GeoElement hint, Command c, EvalInfo info) {
		if (arg.isGeoList() || arg instanceof EquationValue || arg instanceof GeoFunction) {
			AlgoSolve solve;
			if (c.getName().equals(CSolve.name()) || c.getName().equals(CSolutions.name())) {
				solve = new AlgoComplexSolve(cons, arg, hint, type);
			} else {
				solve = new AlgoSolve(cons, arg, hint, type);
			}

			if (info.isLabelOutput()) {
				solve.getOutput(0).setLabel(c.getLabel());
			}
			return solve.getOutput();
		}
		throw argErr(arg, c);
	}
}
