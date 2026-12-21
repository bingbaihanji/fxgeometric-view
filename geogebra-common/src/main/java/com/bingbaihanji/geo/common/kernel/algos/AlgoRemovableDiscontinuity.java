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

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.bingbaihanji.geo.common.kernel.Construction;
import com.bingbaihanji.geo.common.kernel.Kernel;
import com.bingbaihanji.geo.common.kernel.MyPoint;
import com.bingbaihanji.geo.common.kernel.StringTemplate;
import com.bingbaihanji.geo.common.kernel.arithmetic.ArbitraryConstantRegistry;
import com.bingbaihanji.geo.common.kernel.arithmetic.Equation;
import com.bingbaihanji.geo.common.kernel.arithmetic.ExpressionNode;
import com.bingbaihanji.geo.common.kernel.arithmetic.ExpressionValue;
import com.bingbaihanji.geo.common.kernel.arithmetic.NumberValue;
import com.bingbaihanji.geo.common.kernel.arithmetic.Traversing;
import com.bingbaihanji.geo.common.kernel.cas.UsesCAS;
import com.bingbaihanji.geo.common.kernel.commands.Commands;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.GeoFunction;
import com.bingbaihanji.geo.common.kernel.geos.GeoPoint;
import com.bingbaihanji.geo.common.kernel.parser.ParseException;
import com.bingbaihanji.geo.common.main.error.ErrorHelper;
import com.bingbaihanji.geo.common.plugin.EuclidianStyleConstants;
import com.bingbaihanji.geo.common.plugin.Operation;
import com.bingbaihanji.geo.common.util.DoubleUtil;
import com.bingbaihanji.geo.common.util.debug.Log;

public class AlgoRemovableDiscontinuity extends AlgoGeoPointsFunction implements UsesCAS {

	private final GeoFunction f; // input
	private final ArbitraryConstantRegistry arbconst = new ArbitraryConstantRegistry(this);
	private final boolean checkLimitsSymbolically;
	private static final double NUMERIC_LIMIT_CHECK_PRECISION = Kernel.MAX_PRECISION;

	/**
	 * @param cons Construction
	 * @param f Function to evaluate for removable discontinuities
	 * @param labels labels for output
	 */
	public AlgoRemovableDiscontinuity(Construction cons, GeoFunction f, String[] labels) {
		super(cons, labels, true);

		this.f = f;
		this.checkLimitsSymbolically = true;

		setInputOutput();
		compute();
	}

	/**
	 * @param cons Construction
	 * @param f Function to evaluate for removable discontinuities
	 * @param labels labels for output
	 * @param setLabels whether to set labels
	 * @param checkLimitsSymbolically Whether to check if limits are equal symbolically (no GIAC)
	 */
	public AlgoRemovableDiscontinuity(
			Construction cons,
			GeoFunction f,
			String[] labels,
			boolean setLabels,
			boolean checkLimitsSymbolically) {
		super(cons, labels, setLabels);

		this.f = f;
		this.checkLimitsSymbolically = checkLimitsSymbolically;

		setInputOutput();
		compute();
	}

	@Override
	public Commands getClassName() {
		return Commands.RemovableDiscontinuity;
	}

	// for AlgoElement
	@Override
	protected void setInputOutput() {
		input = new GeoElement[1];
		input[0] = f.toGeoElement();
		setOutput(getPoints());
		setDependencies(); // done by AlgoElement
	}

	@Override
	public void compute() {
		ExpressionNode fun = f.getFunctionExpression();
		List<MyPoint> result = new ArrayList<>();
		solveExpr(fun, result);

		double[] xs = new double[result.size()];
		double[] ys = new double[result.size()];
		for (int i = 0; i < result.size(); i++) {
			MyPoint point = result.get(i);
			xs[i] = point.x;
			ys[i] = point.y;
		}
		setPoints(xs, ys, xs.length);
		updatePoints();
	}

	private void solveExpr(ExpressionValue expr, List<MyPoint> result) {
		if (expr == null || expr.isConstant()) {
			return;
		}
		if (expr.isExpressionNode()) {
			ExpressionNode node = expr.wrap();
			if (node.getOperation() == Operation.DIVIDE
					&& node.getRight().wrap().containsFreeFunctionVariable(null)) {
				solveDivision(node.getRight(), result);
			}
			solveExpr(node.getLeft(), result);
			solveExpr(node.getRight(), result);
		}
	}

	private void solveDivision(ExpressionValue exp, List<MyPoint> result) {
		arbconst.startBlocking();
		List<NumberValue> values = getValues(exp);
		for (NumberValue value : values) {
			double x = value.getDouble();
			if (checkLimitsSymbolically) {
				add(x, limit(value, 0), result);
			} else if (hasEqualLimit(x, NUMERIC_LIMIT_CHECK_PRECISION)) {
				add(x, f.value(x + NUMERIC_LIMIT_CHECK_PRECISION), result);
			}
		}
	}

	/**
	 * @param x Value of variable x
	 * @param precision Precision to be used when comparing the above and below limit
	 * @return True if the limits above and below are equal, false else
	 */
	private boolean hasEqualLimit(double x, double precision) {
		return DoubleUtil.isEqual(f.value(x + precision), f.value(x - precision), precision);
	}

	private List<NumberValue> getValues(ExpressionValue exp) {
		String input = "Solve(" + exp.toString(StringTemplate.prefixedDefault) + " = 0)";
		String output = kernel.evaluateCachedGeoGebraCAS(input, arbconst);

		try {
			ExpressionNode node = kernel.getParser().parseExpression(output);
			ValueCollector collector = new ValueCollector();
			node.traverse(collector);
			return collector.values;
		} catch (ParseException ignored) {
			return Collections.emptyList();
		}
	}

	private void add(double x, double y, List<MyPoint> result) {
		if (!Double.isInfinite(y) && !Double.isNaN(y)) {
			MyPoint point = new MyPoint(x, y);
			result.add(point);
		}
	}

	private double limit(NumberValue x, int direction) { // from AlgoLimitAbove
		String limitString = f.getLimit(x, direction);

		try {
			String numStr = kernel.evaluateCachedGeoGebraCAS(limitString, arbconst);

			return kernel
					.getAlgebraProcessor()
					.evaluateToNumeric(numStr, ErrorHelper.silent())
					.getDouble();
		} catch (Throwable e) {
			Log.debug(e);
			return Double.NaN;
		}
	}

	private void updatePoints() {
		for (GeoPoint point : points) {
			if (point != null) {
				point.setPointStyle(EuclidianStyleConstants.POINT_STYLE_CIRCLE);
			}
		}
	}

	private static final class ValueCollector implements Traversing {

		private final List<NumberValue> values = new ArrayList<>();

		@Override
		public ExpressionValue process(ExpressionValue ev) {
			if (ev instanceof Equation equation) {
				ExpressionValue rhs = equation.getRHS().unwrap();
				ExpressionNode lhs = equation.getLHS();
				if (lhs.containsFunctionVariable("x") && rhs instanceof NumberValue numberValue) {
					values.add(numberValue);
				}
			}
			return ev;
		}
	}
}
