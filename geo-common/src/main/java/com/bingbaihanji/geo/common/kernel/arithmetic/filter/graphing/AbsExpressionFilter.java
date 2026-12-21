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

package com.bingbaihanji.geo.common.kernel.arithmetic.filter.graphing;

import com.bingbaihanji.geo.common.kernel.arithmetic.ExpressionNode;
import com.bingbaihanji.geo.common.kernel.arithmetic.ExpressionValue;
import com.bingbaihanji.geo.common.kernel.arithmetic.FunctionNVar;
import com.bingbaihanji.geo.common.kernel.arithmetic.filter.ExpressionNodeOperationFilter;
import com.bingbaihanji.geo.common.plugin.Operation;
import org.jspecify.annotations.NonNull;

public final class AbsExpressionFilter extends ExpressionNodeOperationFilter {

	public AbsExpressionFilter() {
		super(Operation.ABS);
	}

	@Override
	protected boolean isExpressionNodeAllowedForOperation(@NonNull ExpressionNode expression) {
		ExpressionValue left = expression.getLeft();
		return left.evaluatesToNumber(true) || left instanceof FunctionNVar;
	}
}
