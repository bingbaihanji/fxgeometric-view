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

package com.bingbaihanji.geo.common.cas;

import com.bingbaihanji.geo.common.kernel.Construction;
import com.bingbaihanji.geo.common.kernel.algos.AlgoElement;
import com.bingbaihanji.geo.common.kernel.cas.UsesCAS;
import com.bingbaihanji.geo.common.kernel.commands.Commands;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.GeoFunction;
import com.bingbaihanji.geo.common.kernel.geos.GeoLine;
import com.bingbaihanji.geo.common.kernel.geos.GeoList;
import com.bingbaihanji.geo.common.plugin.EuclidianStyleConstants;

/**
 * Find asymptotes
 *
 * @author Michael Borcherds
 */
public class AlgoAsymptoteFunction extends AlgoElement implements UsesCAS {

	private final GeoFunction f; // input
	private final GeoList g; // output

	private final StringBuilder sb = new StringBuilder();

	// make sure Asymptote() gives undefined in Graphing/Geometry, not {}
	private boolean enabled = false;

	/**
	 * Asymptotes for function
	 *
	 * @param cons
	 *            construction
	 * @param label
	 *            label for output
	 * @param f
	 *            function
	 */
	public AlgoAsymptoteFunction(Construction cons, String label, GeoFunction f) {
		super(cons);
		this.f = f;

		g = new GeoList(cons);
		g.setLineType(EuclidianStyleConstants.LINE_TYPE_DASHED_SHORT);
		g.setTypeStringForXML("line");
		setInputOutput(); // for AlgoElement
		compute();
		g.setLabel(label);
	}

	@Override
	public Commands getClassName() {
		return Commands.Asymptote;
	}

	// for AlgoElement
	@Override
	protected void setInputOutput() {
		input = new GeoElement[1];
		input[0] = f;

		setOnlyOutput(g);
		setDependencies(); // done by AlgoElement
	}

	/**
	 * @return list of asymptotes
	 */
	public GeoList getResult() {
		return g;
	}

	@Override
	public final void compute() {

		if (!enabled) {
			// check again, CAS might now be loaded
			enabled = kernel.getApplication().getSettings().getCasSettings().isEnabled();
		}

		if (!enabled || !f.isDefined() || !containsValidFunctionVariable()) {
			g.setUndefined();
			return;
		}

		try {
			sb.setLength(0);
			sb.append("{");
			boolean posHorizontal = f.getHorizontalPositiveAsymptote(sb);
			boolean negHorizontal = f.getHorizontalNegativeAsymptote(sb);
			if (!posHorizontal) {
				f.getDiagonalPositiveAsymptote(sb);
			}
			if (!negHorizontal) {
				f.getDiagonalNegativeAsymptote(sb);
			}

			f.getVerticalAsymptotes(sb);

			sb.append("}");
			g.set(kernel.getAlgebraProcessor().evaluateToList(sb.toString()));
			g.elements().forEach(geo -> {
				if (geo instanceof GeoLine) {
					((GeoLine) geo).setToExplicitForm();
				}
			});
		} catch (Throwable th) {
			g.setUndefined();
		}
	}

	/**
	 * @return True if the input function contains only one function variable that is x/y/z/t,
	 * false else
	 */
	private boolean containsValidFunctionVariable() {
		if (f.getFunctionVariables().length == 1) {
			String var = f.getFunctionVariables()[0].getSetVarString();
			return var.equals("x") || var.equals("y") || var.equals("z") || var.equals("t");
		}
		return false;
	}
}
