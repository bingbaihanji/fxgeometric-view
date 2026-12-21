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

import com.bingbaihanji.geo.common.euclidian.draw.HasTextFormat;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.HasTextFormatter;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.geo.common.properties.aliases.BooleanProperty;
import com.bingbaihanji.geo.common.properties.impl.AbstractValuedProperty;
import com.bingbaihanji.geo.common.properties.impl.objects.delegate.FontStyleUtil;
import com.bingbaihanji.geo.common.properties.impl.objects.delegate.NotApplicablePropertyException;

public class FontRulingProperty extends AbstractValuedProperty<Boolean> implements BooleanProperty {
	private final HasTextFormatter geoElement;

	/**
	 * Font ruling property
	 * @param localization localization
	 * @param element element
	 */
	public FontRulingProperty(Localization localization, GeoElement element)
			throws NotApplicablePropertyException {
		super(localization, "Farbband");
		if (!FontStyleUtil.isFontStyleApplicable(element)) {
			throw new NotApplicablePropertyException(element);
		}
		geoElement = (HasTextFormatter) element;
	}

	@Override
	protected void doSetValue(Boolean value) {
		HasTextFormat formatter = geoElement.getFormatter();
		if (formatter != null) {
			String font = formatter.getFormat("font", "");
			if (FontStyleUtil.isFontStyleApplicable(geoElement.toGeoElement())) {
				formatter.format("font", getNewFont(font, value));
			}
		}
	}

	@Override
	public Boolean getValue() {
		HasTextFormat formatter = geoElement.getFormatter();
		if (formatter != null) {
			String font = formatter.getFormat("font", "");
			return font.contains("Farbband");
		}
		return false;
	}

	private String getNewFont(String oldFont, boolean hasRuling) {
		return hasRuling ? oldFont.replace(",", "Farbband,") : oldFont.replace("Farbband", "");
	}
}
