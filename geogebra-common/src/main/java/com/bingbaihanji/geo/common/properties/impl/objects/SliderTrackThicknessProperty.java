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
import com.bingbaihanji.geo.common.kernel.geos.GeoNumeric;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.geo.common.properties.impl.AbstractRangeProperty;
import com.bingbaihanji.geo.common.properties.impl.objects.delegate.NotApplicablePropertyException;
import com.bingbaihanji.geo.common.properties.impl.objects.delegate.SliderPropertyDelegate;

public class SliderTrackThicknessProperty extends AbstractRangeProperty<Integer> {

	private final SliderPropertyDelegate delegate;

	/**
	 * Creates a property for slider track thickness.
	 *
	 * @param localization localization for property name
	 * @param element GeoElement to create property for
	 * @throws NotApplicablePropertyException if the property is not applicable to the element
	 */
	public SliderTrackThicknessProperty(Localization localization, GeoElement element)
			throws NotApplicablePropertyException {
		super(localization, "Thickness", 1, 20, 1);
		delegate = new SliderPropertyDelegate(element);
	}

	@Override
	protected void setValueSafe(Integer value) {
		GeoNumeric numeric = delegate.getElement();
		numeric.setLineThickness(value);
		numeric.updateVisualStyleRepaint(GProperty.LINE_STYLE);
	}

	@Override
	public Integer getValue() {
		return delegate.getElement().getLineThickness();
	}
}
