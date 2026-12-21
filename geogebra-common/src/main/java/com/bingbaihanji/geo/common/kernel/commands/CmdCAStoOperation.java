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

import com.bingbaihanji.geo.common.kernel.CircularDefinitionException;
import com.bingbaihanji.geo.common.kernel.Kernel;
import com.bingbaihanji.geo.common.kernel.arithmetic.Command;
import com.bingbaihanji.geo.common.kernel.arithmetic.ExpressionNode;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.main.MyError;
import com.bingbaihanji.geo.common.plugin.Operation;

/**
 * CAS command that gets rewritten as operation in input bar
 *
 * @author zbynek
 *
 */
public class CmdCAStoOperation extends CommandProcessor {

	private final Operation op;

	/**
	 * @param kernel
	 *            kernel
	 * @param op
	 *            operation this command should be rewritten to
	 */
	public CmdCAStoOperation(Kernel kernel, Operation op) {
		super(kernel);
		this.op = op;
	}

	@Override
	public GeoElement[] process(Command c, EvalInfo info)
			throws MyError, CircularDefinitionException {
		ExpressionNode en = simplify(c);

		GeoElement[] ret = kernel.getAlgebraProcessor().processExpressionNode(en, info);

		if (ret != null && ret[0] != null) {
			ret[0].setLabel(c.getLabel());
		}

		return ret;
	}

	@Override
	public ExpressionNode simplify(Command c) {
		EvalInfo info = new EvalInfo(false);
		switch (op) {
			case YCOORD:
			case XCOORD:
				if (c.getArgumentNumber() != 1) {
					throw getFunctionArgNumberError(c);
				}
				c.getArgument(0).resolveVariables(info);
				return new ExpressionNode(kernel, c.getArgument(0).unwrap(), op, null);

			case MULTIPLY:
			case VECTORPRODUCT:
			case NPR:
			case NCR:
			case DOT:
				if (c.getArgumentNumber() != 2) {
					throw getFunctionArgNumberError(c);
				}
				c.getArgument(0).resolveVariables(info);
				c.getArgument(1).resolveVariables(info);
				return new ExpressionNode(
						kernel, c.getArgument(0).unwrap(), op, c.getArgument(1).unwrap());
			default:
				throw new Error("Unhandled operation " + op);
		}
	}

	private MyError getFunctionArgNumberError(Command c) {
		String message = c.getName() + ":\n" + MyError.Errors.IllegalArgumentNumber.getError(loc) + ": "
				+ c.getArgumentNumber();
		return MyError.forCommand(loc, message, null, null, MyError.Errors.IllegalArgumentNumber);
	}
}
