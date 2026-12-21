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

package com.bingbaihanji.geo.common.kernel.algos;

import com.bingbaihanji.geo.common.kernel.Construction;
import com.bingbaihanji.geo.common.kernel.Kernel;
import com.bingbaihanji.geo.common.kernel.arithmetic.FunctionNVar;
import com.bingbaihanji.geo.common.kernel.arithmetic.FunctionalNVar;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.GeoFunction;
import com.bingbaihanji.geo.common.kernel.geos.GeoFunctionNVar;
import com.bingbaihanji.geo.common.plugin.GeoClass;
import com.bingbaihanji.geo.common.plugin.Operation;

/**
 * Sum helper for nvar functions
 *
 */
public class FunctionNvarFold implements FoldComputer {

	private GeoFunctionNVar result;

	@Override
	public GeoElement getTemplate(Construction cons, GeoClass listElement) {
		return this.result = new GeoFunctionNVar(cons);
	}

	@Override
	public void add(GeoElement geoElement, Operation op) {
		FunctionNVar fn = GeoFunction.operationSymb(op, result, (FunctionalNVar) geoElement)
				.deepCopy(geoElement.getKernel());
		fn.setExpression(AlgoDependentFunction.expandFunctionDerivativeNodes(fn.getExpression(), true)
				.wrap());
		result.setFunction(fn);
		this.result.setDefined(true);
	}

	@Override
	public void setFrom(GeoElement geoElement, Kernel kernel) {
		this.result.set(geoElement);
		this.result.setDefined(true);
	}

	@Override
	public boolean check(GeoElement geoElement) {
		return geoElement instanceof FunctionalNVar;
	}

	@Override
	public void finish() {
		this.result.setDefined(true);
	}
}
