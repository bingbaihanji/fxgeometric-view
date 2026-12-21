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

package com.bingbaihanji.geo.common.kernel.statistics;

import org.apache.commons.math3.distribution.PoissonDistribution;
import com.bingbaihanji.geo.common.kernel.Construction;
import com.bingbaihanji.geo.common.kernel.commands.Commands;
import com.bingbaihanji.geo.common.kernel.geos.GeoBoolean;
import com.bingbaihanji.geo.common.kernel.geos.GeoNumberValue;
import com.bingbaihanji.geo.common.util.debug.Log;

/**
 *
 * @author G. Sturr
 */
public class AlgoPoisson extends AlgoDistribution {

	public AlgoPoisson(
			Construction cons, GeoNumberValue a, GeoNumberValue b, GeoBoolean isCumulative) {
		super(cons, a, b, null, isCumulative);
	}

	@Override
	public Commands getClassName() {
		return Commands.Poisson;
	}

	@Override
	public final void compute() {

		if (input[0].isDefined() && input[1].isDefined() && input[2].isDefined()) {
			double param = a.getDouble();
			int val = (int) Math.round(b.getDouble());
			try {
				PoissonDistribution dist = getPoissonDistribution(param);
				if (isCumulative.getBoolean()) {
					num.setValue(dist.cumulativeProbability(val)); // P(X <=
					// val)
				} else {
					num.setValue(dist.probability(val)); // P(X = val)
				}
			} catch (Exception e) {
				Log.debug(e.getMessage());
				num.setUndefined();
			}
		} else {
			num.setUndefined();
		}
	}
}
