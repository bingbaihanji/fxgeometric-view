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

package com.bingbaihanji.geo.common.exam.restrictions.ib;

import static com.bingbaihanji.geo.common.kernel.commands.Commands.Integral;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Invert;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Tangent;
import static com.bingbaihanji.geo.common.main.syntax.Syntax.ArgumentMatcher.isNumber;

import java.util.Map;
import java.util.Set;

import com.bingbaihanji.geo.common.kernel.arithmetic.Command;
import com.bingbaihanji.geo.common.kernel.commands.CommandProcessor;
import com.bingbaihanji.geo.common.kernel.commands.Commands;
import com.bingbaihanji.geo.common.kernel.commands.filter.CommandArgumentFilter;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.main.MyError;
import com.bingbaihanji.geo.common.main.syntax.Syntax;

public final class IBCommandArgumentFilter implements CommandArgumentFilter {
	private final Map<Commands, Set<Syntax>> allowedSyntaxesOfRestrictedCommands = Map.of(
			Integral, Set.of(Syntax.of(Integral, GeoElement::isGeoFunction, isNumber(), isNumber())),
			Invert, Set.of(Syntax.of(Invert, GeoElement::isMatrix)),
			Tangent,
					Set.of(
							Syntax.of(Tangent, GeoElement::isGeoPoint, GeoElement::isGeoFunction),
							Syntax.of(Tangent, isNumber(), GeoElement::isGeoFunction)));

	@Override
	public void checkAllowed(Command command, CommandProcessor commandProcessor) throws MyError {
		Syntax.checkRestrictedSyntaxes(allowedSyntaxesOfRestrictedCommands, command, commandProcessor);
	}
}
