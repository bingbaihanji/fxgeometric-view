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

package com.bingbaihanji.geo.common.exam.restrictions.wtr;

import com.bingbaihanji.geo.common.exam.restrictions.AngleConversionFilter;
import com.bingbaihanji.geo.common.exam.restrictions.PercentageOutputFilter;
import com.bingbaihanji.geo.common.gui.view.algebra.filter.AlgebraOutputFilter;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoElementND;

public final class WtrAlgebraOutputFilter implements AlgebraOutputFilter {

	private final AngleConversionFilter angleConversionFilter = new AngleConversionFilter();
	private final PercentageOutputFilter percentageOutputFilter = new PercentageOutputFilter();

	@Override
	public boolean isAllowed(GeoElementND element) {
		if (element == null) {
			return false;
		}
		if (!angleConversionFilter.isAllowed(element)) {
			return false;
		}
		if (!percentageOutputFilter.isAllowed(element)) {
			return false;
		}
		return true;
	}
}
