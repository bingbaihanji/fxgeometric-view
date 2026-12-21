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

package com.bingbaihanji.geo.common.exam.restrictions;

import static com.bingbaihanji.geo.common.SuiteSubApp.CAS;
import static com.bingbaihanji.geo.common.SuiteSubApp.G3D;
import static com.bingbaihanji.geo.common.SuiteSubApp.GEOMETRY;
import static com.bingbaihanji.geo.common.SuiteSubApp.GRAPHING;
import static com.bingbaihanji.geo.common.SuiteSubApp.PROBABILITY;
import static com.bingbaihanji.geo.common.SuiteSubApp.SCIENTIFIC;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.BinomialCoefficient;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.BinomialDist;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Normal;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.nCr;
import static com.bingbaihanji.geo.common.main.syntax.Syntax.ArgumentMatcher.isNumber;
import static com.bingbaihanji.geo.common.plugin.Operation.ABS;
import static com.bingbaihanji.geo.common.plugin.Operation.ACOSH;
import static com.bingbaihanji.geo.common.plugin.Operation.ARCCOS;
import static com.bingbaihanji.geo.common.plugin.Operation.ARCCOSD;
import static com.bingbaihanji.geo.common.plugin.Operation.ARCSIN;
import static com.bingbaihanji.geo.common.plugin.Operation.ARCSIND;
import static com.bingbaihanji.geo.common.plugin.Operation.ARCTAN;
import static com.bingbaihanji.geo.common.plugin.Operation.ARCTAND;
import static com.bingbaihanji.geo.common.plugin.Operation.ASINH;
import static com.bingbaihanji.geo.common.plugin.Operation.ATANH;
import static com.bingbaihanji.geo.common.plugin.Operation.CBRT;
import static com.bingbaihanji.geo.common.plugin.Operation.CEIL;
import static com.bingbaihanji.geo.common.plugin.Operation.COS;
import static com.bingbaihanji.geo.common.plugin.Operation.COSH;
import static com.bingbaihanji.geo.common.plugin.Operation.COT;
import static com.bingbaihanji.geo.common.plugin.Operation.COTH;
import static com.bingbaihanji.geo.common.plugin.Operation.CSC;
import static com.bingbaihanji.geo.common.plugin.Operation.CSCH;
import static com.bingbaihanji.geo.common.plugin.Operation.DIVIDE;
import static com.bingbaihanji.geo.common.plugin.Operation.EXP;
import static com.bingbaihanji.geo.common.plugin.Operation.FACTORIAL;
import static com.bingbaihanji.geo.common.plugin.Operation.FLOOR;
import static com.bingbaihanji.geo.common.plugin.Operation.LOG;
import static com.bingbaihanji.geo.common.plugin.Operation.LOG10;
import static com.bingbaihanji.geo.common.plugin.Operation.LOG2;
import static com.bingbaihanji.geo.common.plugin.Operation.LOGB;
import static com.bingbaihanji.geo.common.plugin.Operation.MINUS;
import static com.bingbaihanji.geo.common.plugin.Operation.MULTIPLY;
import static com.bingbaihanji.geo.common.plugin.Operation.NCR;
import static com.bingbaihanji.geo.common.plugin.Operation.NROOT;
import static com.bingbaihanji.geo.common.plugin.Operation.PLUS;
import static com.bingbaihanji.geo.common.plugin.Operation.POWER;
import static com.bingbaihanji.geo.common.plugin.Operation.ROUND;
import static com.bingbaihanji.geo.common.plugin.Operation.ROUND2;
import static com.bingbaihanji.geo.common.plugin.Operation.SEC;
import static com.bingbaihanji.geo.common.plugin.Operation.SECH;
import static com.bingbaihanji.geo.common.plugin.Operation.SEQUENCE;
import static com.bingbaihanji.geo.common.plugin.Operation.SGN;
import static com.bingbaihanji.geo.common.plugin.Operation.SIN;
import static com.bingbaihanji.geo.common.plugin.Operation.SINH;
import static com.bingbaihanji.geo.common.plugin.Operation.SQRT;
import static com.bingbaihanji.geo.common.plugin.Operation.TAN;
import static com.bingbaihanji.geo.common.plugin.Operation.TANH;
import static com.bingbaihanji.geo.common.restrictions.FeatureRestriction.DISABLE_MIXED_NUMBERS;
import static com.bingbaihanji.geo.common.restrictions.FeatureRestriction.RATIONALIZATION;
import static com.bingbaihanji.geo.common.restrictions.FeatureRestriction.SURD;
import static com.bingbaihanji.geo.common.util.StreamUtils.filter;
import static com.bingbaihanji.geo.common.util.StreamUtils.streamOf;

import java.util.Arrays;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import com.bingbaihanji.geo.common.exam.restrictions.expression.ExpressionRestriction;
import com.bingbaihanji.geo.common.exam.restrictions.wtr.WtrAlgebraOutputFilter;
import com.bingbaihanji.geo.common.kernel.ConstructionDefaults;
import com.bingbaihanji.geo.common.kernel.arithmetic.BooleanValue;
import com.bingbaihanji.geo.common.kernel.arithmetic.Command;
import com.bingbaihanji.geo.common.kernel.arithmetic.ExpressionNode;
import com.bingbaihanji.geo.common.kernel.arithmetic.ExpressionValue;
import com.bingbaihanji.geo.common.kernel.arithmetic.MyList;
import com.bingbaihanji.geo.common.kernel.arithmetic.ValueType;
import com.bingbaihanji.geo.common.kernel.arithmetic.filter.ExpressionFilter;
import com.bingbaihanji.geo.common.kernel.arithmetic.filter.OperationFilter;
import com.bingbaihanji.geo.common.kernel.arithmetic.filter.RadianGradianFilter;
import com.bingbaihanji.geo.common.kernel.commands.CommandProcessor;
import com.bingbaihanji.geo.common.kernel.commands.Commands;
import com.bingbaihanji.geo.common.kernel.commands.filter.CommandArgumentFilter;
import com.bingbaihanji.geo.common.kernel.commands.filter.ExamCommandArgumentFilter;
import com.bingbaihanji.geo.common.kernel.commands.selector.CommandFilter;
import com.bingbaihanji.geo.common.kernel.commands.selector.CommandNameFilter;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.main.MyError;
import com.bingbaihanji.geo.common.main.settings.Settings;
import com.bingbaihanji.geo.common.main.syntax.Syntax;
import com.bingbaihanji.geo.common.main.syntax.suggestionfilter.LineSelectorSyntaxFilter;
import com.bingbaihanji.geo.common.main.syntax.suggestionfilter.SyntaxFilter;
import com.bingbaihanji.geo.common.plugin.Operation;
import com.bingbaihanji.geo.common.restrictions.Restrictions;
import org.jspecify.annotations.NonNull;

public class WtrExamRestrictions extends Restrictions {

	/** Constructs the restrictions for WTR exam. */
	public WtrExamRestrictions() {
		super(
				Set.of(GRAPHING, GEOMETRY, G3D, CAS, PROBABILITY),
				SCIENTIFIC,
				Set.of(SURD, RATIONALIZATION, DISABLE_MIXED_NUMBERS),
				createInputExpressionFilters(),
				createOutputExpressionFilters(),
				createCommandFilters(),
				createCommandArgumentFilters(),
				createOperationFilter(),
				null,
				createSyntaxFilter(),
				null,
				null,
				null,
				null,
				null,
				null,
				null,
				new WtrAlgebraOutputFilter());
	}

	private static Set<ExpressionFilter> createInputExpressionFilters() {
		return Set.of(
				ExpressionRestriction.toFilter(
						new RestrictComplexExpressions(),
						new RestrictBooleanExpressions(),
						new AllowBooleanAndListCommandArguments(),
						new RestrictLists()),
				new RadianGradianFilter());
	}

	private static Set<ExpressionFilter> createOutputExpressionFilters() {
		return Set.of(ExpressionRestriction.toFilter(
				new RestrictComplexExpressions(),
				new RestrictBooleanExpressions(),
				new AllowBooleanAndListCommandArguments(),
				new RestrictLists()));
	}

	private static Set<CommandFilter> createCommandFilters() {
		return Set.of(new CommandNameFilter(false, BinomialCoefficient, nCr, BinomialDist, Normal));
	}

	private static OperationFilter createOperationFilter() {
		Set<Operation> allowedOperations = Set.of(
				PLUS, MINUS, MULTIPLY, DIVIDE, POWER, FACTORIAL, ABS, SGN, FLOOR, CEIL, ROUND, ROUND2, SQRT,
				CBRT, NROOT, EXP, LOG, LOG2, LOG10, LOGB, COS, SIN, TAN, SEC, CSC, COT, ARCCOS, ARCCOSD,
				ARCSIN, ARCSIND, ARCTAN, ARCTAND, COSH, SINH, TANH, SECH, CSCH, COTH, ACOSH, ASINH, ATANH,
				NCR, SEQUENCE);
		return allowedOperations::contains;
	}

	private static SyntaxFilter createSyntaxFilter() {
		return new WtrSyntaxFilter();
	}

	private static Set<CommandArgumentFilter> createCommandArgumentFilters() {
		return Set.of(new ExamCommandArgumentFilter(), new WtrCommandArgumentFilter());
	}

	private static final class WtrSyntaxFilter extends LineSelectorSyntaxFilter {

		private WtrSyntaxFilter() {
			// BinomialDist(<Number of Trials>, <Probability of Success>, <Variable Value>,
			// <Boolean Cumulative>)
			addSelector(BinomialDist, 1, 2);
			// Normal( <Mean>, <Standard Deviation>, <Variable Value> )
			// Normal( <Mean>, <Standard Deviation>, <Variable Value u> , <Variable Value v>)
			addSelector(Normal, 0, 2);
		}
	}

	private static final class WtrCommandArgumentFilter implements CommandArgumentFilter {
		private final Map<Commands, Set<Syntax>> allowedSyntaxesForRestrictedCommands = Map.of(
				BinomialDist,
						Set.of(
								Syntax.of(
										BinomialDist, isNumber(), isNumber(), isNumber(), GeoElement::isGeoBoolean),
								Syntax.of(BinomialDist, isNumber(), isNumber(), GeoElement::isGeoList)),
				Normal,
						Set.of(
								Syntax.of(Normal, isNumber(), isNumber(), isNumber()),
								Syntax.of(Normal, isNumber(), isNumber(), isNumber(), isNumber())));

		@Override
		public void checkAllowed(Command command, CommandProcessor commandProcessor) throws MyError {
			Syntax.checkRestrictedSyntaxes(
					allowedSyntaxesForRestrictedCommands, command, commandProcessor);
		}
	}

	private static final class RestrictComplexExpressions implements ExpressionRestriction {
		@Override
		public @NonNull Set<ExpressionValue> getRestrictedSubExpressions(
				@NonNull ExpressionValue expression) {
			return filter(expression, subExpression -> subExpression.getValueType() == ValueType.COMPLEX);
		}
	}

	private static final class RestrictBooleanExpressions implements ExpressionRestriction {
		@Override
		public @NonNull Set<ExpressionValue> getRestrictedSubExpressions(
				@NonNull ExpressionValue expression) {
			return filter(expression, subExpression -> subExpression instanceof BooleanValue);
		}
	}

	private static final class AllowBooleanAndListCommandArguments implements ExpressionRestriction {
		@Override
		public @NonNull Set<ExpressionValue> getAllowedSubExpressions(
				@NonNull ExpressionValue expression) {
			return streamOf(expression)
					// For commands,
					.filter(subExpression -> subExpression instanceof Command)
					// (downcast)
					.map(command -> (Command) command)
					// iterate through arguments,
					.flatMap(command -> Arrays.stream(command.getArguments())
							// (unwrap expression value)
							.map(ExpressionNode::unwrap)
							// and allow booleans
							.filter(argument -> argument instanceof BooleanValue
									|| argument instanceof MyList
									|| argument.isOperation(SEQUENCE)))
					.collect(Collectors.toSet());
		}
	}

	private static final class RestrictLists implements ExpressionRestriction {
		@Override
		public @NonNull Set<ExpressionValue> getRestrictedSubExpressions(
				@NonNull ExpressionValue expression) {
			return filter(expression, subExpression -> subExpression instanceof MyList);
		}
	}

	@Override
	public void applySettingsRestrictions(Settings settings, ConstructionDefaults defaults) {
		super.applySettingsRestrictions(settings, defaults);
		settings.getAlgebra().setAngleConversionRestricted(true);
	}

	@Override
	public void removeSettingsRestrictions(Settings settings, ConstructionDefaults defaults) {
		super.removeSettingsRestrictions(settings, defaults);
		settings.getAlgebra().setAngleConversionRestricted(false);
	}
}
