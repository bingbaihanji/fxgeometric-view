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
import static com.bingbaihanji.geo.common.SuiteSubApp.GRAPHING;
import static com.bingbaihanji.geo.common.SuiteSubApp.SCIENTIFIC;
import static com.bingbaihanji.geo.common.contextmenu.MathTemplateContextMenuItem.Integral;
import static com.bingbaihanji.geo.common.plugin.Operation.DERIVATIVE;

import java.util.Set;

import com.bingbaihanji.geo.common.contextmenu.ContextMenuItemFilter;
import com.bingbaihanji.geo.common.kernel.arithmetic.filter.OperationFilter;
import com.bingbaihanji.geo.common.kernel.commands.Commands;
import com.bingbaihanji.geo.common.kernel.commands.filter.ExamCommandArgumentFilter;
import com.bingbaihanji.geo.common.kernel.commands.selector.CommandFilter;
import com.bingbaihanji.geo.common.kernel.commands.selector.CommandNameFilter;
import com.bingbaihanji.geo.common.restrictions.Restrictions;

public final class VlaanderenExamRestrictions extends Restrictions {

	/** Constructs the restrictions for Vlaanderen exam. */
	public VlaanderenExamRestrictions() {
		super(
				Set.of(CAS, SCIENTIFIC),
				GRAPHING,
				null,
				null,
				null,
				createCommandFilters(),
				Set.of(new ExamCommandArgumentFilter()),
				createOperationFilter(),
				createContextMenuItemFilters(),
				null,
				null,
				null,
				null,
				null,
				null,
				null,
				null,
				null);
	}

	private static Set<CommandFilter> createCommandFilters() {
		CommandNameFilter nameFilter = new CommandNameFilter(
				true,
				Commands.Derivative,
				Commands.NDerivative,
				Commands.Integral,
				Commands.ImplicitDerivative,
				Commands.IntegralSymbolic,
				Commands.IntegralBetween,
				Commands.NIntegral,
				Commands.Solve,
				Commands.SolveQuartic,
				Commands.SolveODE,
				Commands.SolveCubic,
				Commands.Solutions,
				Commands.NSolve,
				Commands.NSolveODE,
				Commands.NSolutions,
				Commands.CSolve,
				Commands.CSolutions);
		return Set.of(nameFilter);
	}

	private static OperationFilter createOperationFilter() {
		return operation -> operation != DERIVATIVE;
	}

	private static Set<ContextMenuItemFilter> createContextMenuItemFilters() {
		return Set.of(contextMenuItem -> contextMenuItem != Integral);
	}
}
