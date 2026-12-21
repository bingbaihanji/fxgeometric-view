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
import com.bingbaihanji.geo.common.kernel.arithmetic.ExpressionNode;
import com.bingbaihanji.geo.common.kernel.arithmetic.Function;
import com.bingbaihanji.geo.common.kernel.arithmetic.FunctionVariable;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.GeoFunction;
import com.bingbaihanji.geo.common.kernel.geos.GeoFunctionable;
import com.bingbaihanji.geo.common.plugin.GeoClass;
import com.bingbaihanji.geo.common.plugin.Operation;

/**
 * Sum command helper for functions
 *
 */
public class FunctionFold implements FoldComputer {

	private GeoFunction resultFun;

	/*
	 * (non-Javadoc)
	 *
	 * @see
	 * com.bingbaihanji.geo.common.kernel.algos.FoldComputer#getTemplate(com.bingbaihanji.geo.
	 * common.kernel.Construction)
	 */
	@Override
	public GeoElement getTemplate(Construction cons, GeoClass listElement) {
		return this.resultFun = new GeoFunction(cons);
	}

	/*
	 * (non-Javadoc)
	 *
	 * @see
	 * com.bingbaihanji.geo.common.kernel.algos.FoldComputer#add(com.bingbaihanji.geo.common.
	 * kernel.geos.GeoElement, com.bingbaihanji.geo.common.plugin.Operation)
	 */
	@Override
	public void add(GeoElement geoElement, Operation op) {
		resultFun = GeoFunction.add(resultFun, resultFun, (GeoFunctionable) geoElement, op);
	}

	/*
	 * (non-Javadoc)
	 *
	 * @see
	 * com.bingbaihanji.geo.common.kernel.algos.FoldComputer#setFrom(com.bingbaihanji.geo.common
	 * .kernel.geos.GeoElement, com.bingbaihanji.geo.common.kernel.Kernel)
	 */
	@Override
	public void setFrom(GeoElement geoElement, Kernel kernel) {
		if (!geoElement.isRealValuedFunction()) {
			resultFun.setUndefined();
			return;
		}

		Function fun1 = ((GeoFunctionable) geoElement).getFunction();

		FunctionVariable x1 = fun1.getFunction().getFunctionVariable();
		FunctionVariable x = new FunctionVariable(kernel);

		ExpressionNode left = fun1.getFunctionExpression().getCopy(fun1.getKernel());

		Function f = new Function(left.replace(x1, x).wrap(), x);

		resultFun.setFunction(f);
		resultFun.setDefined(true);
	}

	/*
	 * (non-Javadoc)
	 *
	 * @see
	 * com.bingbaihanji.geo.common.kernel.algos.FoldComputer#check(com.bingbaihanji.geo.common.
	 * kernel.geos.GeoElement)
	 */
	@Override
	public boolean check(GeoElement geoElement) {
		return geoElement.isRealValuedFunction();
	}

	@Override
	public void finish() {
		// nothing to do
	}
}
