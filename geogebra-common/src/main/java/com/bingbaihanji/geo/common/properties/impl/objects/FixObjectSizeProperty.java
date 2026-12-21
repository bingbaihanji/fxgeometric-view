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
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.geo.common.properties.aliases.BooleanProperty;
import com.bingbaihanji.geo.common.properties.impl.AbstractValuedProperty;
import com.bingbaihanji.geo.common.properties.impl.objects.delegate.NotApplicablePropertyException;

public class FixObjectSizeProperty extends AbstractValuedProperty<Boolean>
		implements BooleanProperty, GeoElementDependentProperty {
	private final GeoElement geoElement;

	/**
	 * Constructs the property for the given element with the provided localization.
	 */
	public FixObjectSizeProperty(Localization localization, GeoElement geoElement)
			throws NotApplicablePropertyException {
		super(localization, "ObjectProperties.FixSize");
		this.geoElement = geoElement;
	}

	@Override
	public Boolean getValue() {
		return geoElement.isFixedSize();
	}

	@Override
	public void doSetValue(Boolean fixedSize) {
		geoElement.setFixedSize(fixedSize);
		geoElement.updateVisualStyleRepaint(GProperty.COMBINED);
	}

	@Override
	public boolean isEnabled() {
		return !geoElement.isLocked();
	}

	@Override
	public GeoElement getGeoElement() {
		return geoElement;
	}
}
