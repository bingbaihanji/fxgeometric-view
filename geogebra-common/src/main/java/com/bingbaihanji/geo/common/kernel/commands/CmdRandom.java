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
import com.bingbaihanji.geo.common.kernel.algos.AlgoDependentNumber;
import com.bingbaihanji.geo.common.kernel.algos.AlgoRandom;
import com.bingbaihanji.geo.common.kernel.algos.AlgoRandomFixed;
import com.bingbaihanji.geo.common.kernel.arithmetic.BooleanValue;
import com.bingbaihanji.geo.common.kernel.arithmetic.Command;
import com.bingbaihanji.geo.common.kernel.arithmetic.ExpressionNode;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.GeoNumberValue;
import com.bingbaihanji.geo.common.kernel.geos.GeoNumeric;
import com.bingbaihanji.geo.common.kernel.statistics.AlgoRandomList;
import com.bingbaihanji.geo.common.kernel.statistics.AlgoRandomUniformList;
import com.bingbaihanji.geo.common.main.MyError;
import com.bingbaihanji.geo.common.plugin.Operation;

/**
 * RandomBetween[a,b] RandomBetween[a,b,fixed] RandomBetween[a,b,samplesize]
 */
public class CmdRandom extends CommandProcessor {
	/**
	 * Creates new command processor
	 *
	 * @param kernel
	 *            kernel
	 */
	public CmdRandom(Kernel kernel) {
		super(kernel);
	}

	@Override
	public GeoElement[] process(Command c, EvalInfo info) throws MyError {
		int n = c.getArgumentNumber();
		GeoElement[] arg;

		switch (n) {
			case 0:
				GeoNumeric num = new GeoNumeric(cons, 0);
				cons.addRandomGeo(num);
				num.setValue(kernel.randomNumberGenerator.getRandomNumber());
				AlgoDependentNumber algoDepNumber = new AlgoDependentNumber(
						cons, new ExpressionNode(kernel, num, Operation.RANDOM, null), false);
				algoDepNumber.getOutput(0).setLabel(c.getLabel());
				return algoDepNumber.getOutput();
			case 3:
				arg = resArgs(c, info);
				if (arg[2] instanceof BooleanValue) {

					if (((BooleanValue) arg[2]).getBoolean()) {
						// don't pass (BooleanValue)arg[2] (dummy variable, always
						// true)

						AlgoRandomFixed algo = new AlgoRandomFixed(
								cons, c.getLabel(), (GeoNumberValue) arg[0], (GeoNumberValue) arg[1]);
						GeoElement[] ret = {algo.getResult()};

						return ret;
					}
					// else fall through to case 2:

				} else if (arg[2] instanceof GeoNumberValue) {
					AlgoRandomUniformList algo = new AlgoRandomList(
							cons, c.getLabel(), (GeoNumberValue) arg[0], (GeoNumberValue) arg[1], (GeoNumberValue)
									arg[2]);
					GeoElement[] ret = {algo.getResult()};
					return ret;
				} else {
					throw argErr(c, arg[2]);
				}

			// fall through if arg[2] == false

			case 2:
				arg = resArgs(c, info);
				if ((arg[0] instanceof GeoNumberValue) && (arg[1] instanceof GeoNumberValue)) {

					AlgoRandom algo =
							new AlgoRandom(cons, c.getLabel(), (GeoNumberValue) arg[0], (GeoNumberValue) arg[1]);
					GeoElement[] ret = {algo.getResult()};

					return ret;
				}
				throw argErr(c, arg[0] instanceof GeoNumberValue ? arg[1] : arg[0]);

			default:
				throw argNumErr(c);
		}
	}
}
