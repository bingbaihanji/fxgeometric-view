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

package com.bingbaihanji.geo.common.kernel.cas;

import com.bingbaihanji.geo.common.kernel.Construction;
import com.bingbaihanji.geo.common.kernel.StringTemplate;
import com.bingbaihanji.geo.common.kernel.algos.AlgoCasBase;
import com.bingbaihanji.geo.common.kernel.arithmetic.ArbitraryConstantRegistry;
import com.bingbaihanji.geo.common.kernel.commands.Commands;
import com.bingbaihanji.geo.common.kernel.commands.EvalInfo;
import com.bingbaihanji.geo.common.kernel.geos.AlgebraicExpression;
import com.bingbaihanji.geo.common.kernel.implicit.GeoImplicitCurve;

/**
 * Process a function using single argument command
 *
 * @author Markus Hohenwarter
 */
public class AlgoCasBaseSingleArgument extends AlgoCasBase {
	private final ArbitraryConstantRegistry arbconst = new ArbitraryConstantRegistry(this);

	/**
	 * @param cons
	 *            construction
	 * @param label
	 *            label for output
	 * @param f
	 *            function
	 * @param cmd
	 *            command
	 * @param info
	 *            evaluation flags
	 */
	public AlgoCasBaseSingleArgument(
			Construction cons, String label, AlgebraicExpression f, Commands cmd, EvalInfo info) {
		super(cons, f, cmd, info);
		setInputOutput(); // for AlgoElement
		compute();
		if ((cmd == Commands.Factor || cmd == Commands.IFactor)
				&& g instanceof GeoImplicitCurve curve) {
			curve.setToUser();
		}
		g.toGeoElement().setLabel(label);
	}

	@Override
	protected void applyCasCommand(StringTemplate tpl) {
		// factor value form of f
		Commands cmd = this.getClassName();
		g.setUsingCasCommand(cmd.name() + "[%]", f, false, arbconst);
		if (f.isDefined() && !g.isDefined()) {
			g.toGeoElement().set(f.toGeoElement());
		}
	}
}
