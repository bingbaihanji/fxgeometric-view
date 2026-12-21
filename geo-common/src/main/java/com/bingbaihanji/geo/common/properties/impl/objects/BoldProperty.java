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

import com.bingbaihanji.geo.common.awt.GFont;
import com.bingbaihanji.geo.common.kernel.geos.GProperty;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.HasTextFormatter;
import com.bingbaihanji.geo.common.kernel.geos.TextProperties;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.geo.common.properties.PropertyResource;
import com.bingbaihanji.geo.common.properties.ToggleableIconProperty;
import com.bingbaihanji.geo.common.properties.impl.AbstractValuedProperty;
import com.bingbaihanji.geo.common.properties.impl.objects.delegate.FontStyleNonInputBoxDelegate;
import com.bingbaihanji.geo.common.properties.impl.objects.delegate.GeoElementDelegate;
import com.bingbaihanji.geo.common.properties.impl.objects.delegate.NotApplicablePropertyException;

public class BoldProperty extends AbstractValuedProperty<Boolean>
		implements ToggleableIconProperty {
	private final GeoElementDelegate delegate;

	/**
	 * Bold property
	 * @param localization localization
	 * @param element element
	 */
	public BoldProperty(Localization localization, GeoElement element)
			throws NotApplicablePropertyException {
		super(localization, "Bold");
		delegate = new FontStyleNonInputBoxDelegate(element);
	}

	@Override
	protected void doSetValue(Boolean value) {
		GeoElement element = delegate.getElement();
		if (element instanceof TextProperties textProperties) {
			int oldStyle = textProperties.getFontStyle();
			int newStyle = value ? (oldStyle | GFont.BOLD) : (oldStyle & ~GFont.BOLD);
			if (oldStyle != newStyle) {
				textProperties.setFontStyle(newStyle);
				textProperties.updateVisualStyleRepaint(GProperty.FONT);
			}
		} else if (element instanceof HasTextFormatter) {
			HasTextFormatter hasTextFormatter = (HasTextFormatter) element;
			if (getLocalization() != null && !value.equals(hasTextFormatter.getFormat("bold", false))) {
				hasTextFormatter.format("bold", value);
			}
			element.updateVisualStyle(GProperty.COMBINED);
		}
	}

	@Override
	public Boolean getValue() {
		GeoElement element = delegate.getElement();
		if (element instanceof TextProperties textProperties) {
			return (textProperties.getFontStyle() & GFont.BOLD) != 0;
		} else if (element instanceof HasTextFormatter hasTextFormatter) {
			return hasTextFormatter.getFormat("bold", false);
		}

		return false;
	}

	@Override
	public PropertyResource getIcon() {
		return PropertyResource.ICON_BOLD;
	}
}
