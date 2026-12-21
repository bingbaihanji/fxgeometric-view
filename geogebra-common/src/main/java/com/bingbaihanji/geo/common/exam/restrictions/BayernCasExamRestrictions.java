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

import java.util.Set;

import com.bingbaihanji.geo.common.kernel.commands.Commands;
import com.bingbaihanji.geo.common.kernel.commands.filter.ExamCommandArgumentFilter;
import com.bingbaihanji.geo.common.kernel.commands.selector.CommandFilter;
import com.bingbaihanji.geo.common.kernel.commands.selector.CommandNameFilter;
import com.bingbaihanji.geo.common.restrictions.Restrictions;

public final class BayernCasExamRestrictions extends Restrictions {

	/** Constructs the restrictions for Bayern CAS exam. */
	public BayernCasExamRestrictions() {
		super(
				Set.of(GRAPHING, GEOMETRY, G3D, PROBABILITY, SCIENTIFIC),
				CAS,
				null,
				null,
				null,
				createCommandFilters(),
				Set.of(new ExamCommandArgumentFilter()),
				null,
				null,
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
		CommandNameFilter nameFilter = new CommandNameFilter(true);
		nameFilter.addCommands(Commands.Plane);
		return Set.of(nameFilter);
	}
}
