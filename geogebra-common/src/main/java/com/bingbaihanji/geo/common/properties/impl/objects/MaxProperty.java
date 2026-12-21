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

import com.bingbaihanji.geo.common.kernel.arithmetic.NumberValue;
import com.bingbaihanji.geo.common.kernel.commands.AlgebraProcessor;
import com.bingbaihanji.geo.common.kernel.geos.GProperty;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.GeoNumberValue;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.geo.common.properties.impl.AbstractNumericProperty;
import com.bingbaihanji.geo.common.properties.impl.objects.delegate.NotApplicablePropertyException;
import com.bingbaihanji.geo.common.properties.impl.objects.delegate.SliderPropertyDelegate;

/**
 * Max property
 */
public class MaxProperty extends AbstractNumericProperty {

	private final SliderPropertyDelegate delegate;

	/***/
	public MaxProperty(AlgebraProcessor processor, Localization localization, GeoElement element)
			throws NotApplicablePropertyException {
		super(processor, localization, "Maximum.short");
		delegate = new SliderPropertyDelegate(element);
	}

	@Override
	protected void setNumberValue(GeoNumberValue value) {
		delegate.getElement().setIntervalMax(value);
		delegate.getElement().updateVisualStyle(GProperty.COMBINED);
	}

	@Override
	protected NumberValue getNumberValue() {
		return delegate.getElement().getIntervalMaxObject();
	}
}
