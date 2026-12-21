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

package com.bingbaihanji.geo.common.kernel.scripting;

import com.bingbaihanji.geo.common.kernel.Kernel;
import com.bingbaihanji.geo.common.kernel.StringTemplate;
import com.bingbaihanji.geo.common.kernel.arithmetic.Command;
import com.bingbaihanji.geo.common.kernel.arithmetic.ExpressionNode;
import com.bingbaihanji.geo.common.kernel.commands.CmdScripting;
import com.bingbaihanji.geo.common.kernel.commands.EvalInfo;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.GeoText;
import com.bingbaihanji.geo.common.kernel.geos.LabelManager;
import com.bingbaihanji.geo.common.main.MyError;

/**
 * Rename
 */
public class CmdRename extends CmdScripting {

	/**
	 * Create new command processor
	 *
	 * @param kernel
	 *            kernel
	 */
	public CmdRename(Kernel kernel) {
		super(kernel);
	}

	@Override
	protected final GeoElement[] perform(Command c) throws MyError {
		int n = c.getArgumentNumber();
		EvalInfo argInfo = new EvalInfo(false);
		switch (n) {
			case 2:
				// adapted from resArgs()
				boolean oldMacroMode = cons.isSuppressLabelsActive();
				cons.setSuppressLabelCreation(true);
				ExpressionNode[] args = c.getArguments();
				GeoElement[] arg = new GeoElement[args.length];

				// resolve first argument
				args[0].resolveVariables(argInfo);
				arg[0] = resArg(args[0], argInfo);

				try {
					// resolve second argument
					args[1].resolveVariables(argInfo);
					arg[1] = resArg(args[1], argInfo);
				} catch (Error e) {
					// if there's a problem with the second argument, just wrap in
					// quotes in case it's a color
					// eg SetColor[A,blue] rather than SetColor[A,"blue"]
					String val = args[1].toString(StringTemplate.defaultTemplate);
					if (args[1].unwrap() instanceof Command) {
						val = ((Command) args[1].unwrap()).getName();
					}
					arg[1] = new GeoText(cons, val);
				}
				cons.setSuppressLabelCreation(oldMacroMode);

				if (arg[1].isGeoText()) {

					GeoElement geo = arg[0];
					String newLabel = ((GeoText) arg[1]).getTextString();
					try {
						// get rid of trailing spaces, also "a b"->"a"
						newLabel = kernel.getAlgebraProcessor().parseLabel(newLabel);
					} catch (Throwable expected) {
						// isValidLabel should fail
					}
					if (LabelManager.isValidLabel(newLabel, kernel, geo)) {
						geo.rename(newLabel);
						geo.updateRepaint();

						return arg;
					}
					throw argErr(c, arg[1]);
				}
				throw argErr(c, arg[1]);

			default:
				throw argNumErr(c);
		}
	}
}
