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
import com.bingbaihanji.geo.common.kernel.geos.HasTextFormatter;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.geo.common.properties.PropertyResource;
import com.bingbaihanji.geo.common.properties.ToggleableIconProperty;
import com.bingbaihanji.geo.common.properties.impl.AbstractValuedProperty;
import com.bingbaihanji.geo.common.properties.impl.objects.delegate.FontStyleUtil;
import com.bingbaihanji.geo.common.properties.impl.objects.delegate.NotApplicablePropertyException;

public class UnderlineProperty extends AbstractValuedProperty<Boolean>
		implements ToggleableIconProperty {
	private final HasTextFormatter element;

	/**
	 * Underline property
	 * @param localization localization
	 * @param element element
	 */
	public UnderlineProperty(Localization localization, GeoElement element)
			throws NotApplicablePropertyException {
		super(localization, "Underline");
		if (!FontStyleUtil.isInlineWithSupportedFont(element)) {
			throw new NotApplicablePropertyException(element);
		}
		this.element = (HasTextFormatter) element;
	}

	@Override
	protected void doSetValue(Boolean value) {
		if (!value.equals(element.getFormat("underline", false))) {
			element.format("underline", value);
		}
		((GeoElement) element).updateVisualStyle(GProperty.COMBINED);
	}

	@Override
	public Boolean getValue() {
		return element.getFormat("underline", false);
	}

	@Override
	public PropertyResource getIcon() {
		return PropertyResource.ICON_UNDERLINE;
	}
}
