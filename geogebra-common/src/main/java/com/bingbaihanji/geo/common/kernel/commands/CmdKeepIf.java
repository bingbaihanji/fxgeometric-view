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
import com.bingbaihanji.geo.common.kernel.StringTemplate;
import com.bingbaihanji.geo.common.kernel.algos.AlgoKeepIf;
import com.bingbaihanji.geo.common.kernel.algos.AlgoKeepIf3;
import com.bingbaihanji.geo.common.kernel.arithmetic.Command;
import com.bingbaihanji.geo.common.kernel.arithmetic.MyStringBuffer;
import com.bingbaihanji.geo.common.kernel.arithmetic.ValidExpression;
import com.bingbaihanji.geo.common.kernel.geos.GeoBoolean;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.GeoFunction;
import com.bingbaihanji.geo.common.kernel.geos.GeoList;
import com.bingbaihanji.geo.common.kernel.parser.ParseException;
import com.bingbaihanji.geo.common.main.MyError;

/**
 * KeepIf (also see CmdCountIf)
 */
public class CmdKeepIf extends CommandProcessor {

	/**
	 * Create new command processor
	 *
	 * @param kernel
	 *            kernel
	 */
	public CmdKeepIf(Kernel kernel) {
		super(kernel);
	}

	@Override
	public GeoElement[] process(Command c, EvalInfo info) throws MyError {
		int n = c.getArgumentNumber();
		boolean[] ok = new boolean[n];
		GeoElement arg;
		GeoElement[] args;
		String arg1Str;
		switch (n) {
			case 3:
				// eg KeepIf[x(A)<2,A,{(1,1),(2,2),(3,3)}]

				// eg KeepIf[x(A)<3, A+B, {1,2,3}]
				arg1Str = c.getArgument(1).toString(StringTemplate.defaultTemplate);
				try {
					if (!arg1Str.equals(kernel.getParser().parseLabel(arg1Str))) {
						throw argErr(c, new MyStringBuffer(kernel, arg1Str));
					}
				} catch (ParseException e) {
					throw argErr(c.getName(), new MyStringBuffer(kernel, arg1Str), e);
				}

				GeoElement[] vars = new GeoElement[1];
				GeoList[] over = new GeoList[1];
				boolean oldval = cons.isSuppressLabelsActive();
				try {
					cons.setSuppressLabelCreation(true);
					arg = resArgsForZip(c, vars, over);
				} finally {
					for (GeoElement localVar : vars) {
						if (localVar != null) {
							cons.removeLocalVariable(localVar.getLabelSimple());
						}
					}
					cons.setSuppressLabelCreation(oldval);
				}

				if (arg instanceof GeoBoolean) {

					GeoElement[] ret = getResult3(c, (GeoBoolean) arg, vars, over);
					return ret;
				}

				throw argErr(c, arg);

			case 2:
				args = resArgs(c, info);

				if ((ok[0] = args[0] instanceof GeoFunction) && (ok[1] = args[1].isGeoList())) {
					GeoFunction booleanFun = (GeoFunction) args[0];
					// undefined functions are OK: may happen on file loading
					if ((ok[0] = booleanFun.isBooleanFunction() || !booleanFun.isDefined())
							&& (ok[1] = args[1].isGeoList())) {

						GeoElement[] ret2 = getResult2(c, booleanFun, args);
						return ret2;
					}
				}

				throw argErr(c, getBadArg(ok, args));

			default:
				throw argNumErr(c);
		}
	}

	/**
	 * Returns result for two-parametric version of this command
	 *
	 * @param c
	 *            construction
	 * @param booleanFun
	 *            condition
	 * @param args
	 *            both arguments
	 * @return result of the command
	 */
	protected GeoElement[] getResult2(ValidExpression c, GeoFunction booleanFun, GeoElement[] args) {
		AlgoKeepIf algo = new AlgoKeepIf(cons, c.getLabel(), booleanFun, (GeoList) args[1]);
		GeoElement[] ret = {algo.getResult()};

		return ret;
	}

	/**
	 * Returns result for two-parametric version of this command
	 *
	 * @param c
	 *            construction
	 * @param arg
	 *            condition
	 * @param vars
	 *            list of variables
	 * @param over
	 *            list of lists we iterate over
	 * @return result of the command
	 */
	protected GeoElement[] getResult3(
			ValidExpression c, GeoBoolean arg, GeoElement[] vars, GeoList[] over) {
		AlgoKeepIf3 algo = new AlgoKeepIf3(cons, c.getLabel(), arg, vars[0], over[0]);
		GeoElement[] ret = {algo.getResult()};

		return ret;
	}
}
