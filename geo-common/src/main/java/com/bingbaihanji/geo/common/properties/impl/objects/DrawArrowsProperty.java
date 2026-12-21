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

package com.bingbaihanji.geo.common.properties.impl.objects;

import com.bingbaihanji.geo.common.kernel.geos.GProperty;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.GeoLocus;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.geo.common.properties.aliases.BooleanProperty;
import com.bingbaihanji.geo.common.properties.impl.AbstractValuedProperty;
import com.bingbaihanji.geo.common.properties.impl.objects.delegate.NotApplicablePropertyException;

public class DrawArrowsProperty extends AbstractValuedProperty<Boolean> implements BooleanProperty {
	private final GeoLocus locus;

	/**
	 * @param localization localization
	 * @param element construction element
	 */
	public DrawArrowsProperty(Localization localization, GeoElement element)
			throws NotApplicablePropertyException {
		super(localization, "DrawArrows");
		if (!(element instanceof GeoLocus asLocus && asLocus.hasDrawArrows())) {
			throw new NotApplicablePropertyException(element);
		}
		this.locus = asLocus;
	}

	@Override
	protected void doSetValue(Boolean value) {
		locus.drawAsArrows(value);
		locus.updateVisualStyleRepaint(GProperty.COMBINED);
	}

	@Override
	public Boolean getValue() {
		return locus.hasDrawArrows();
	}
}
