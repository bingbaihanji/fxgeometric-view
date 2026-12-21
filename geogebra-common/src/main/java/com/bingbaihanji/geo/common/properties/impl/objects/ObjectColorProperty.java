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

import java.util.List;

import com.bingbaihanji.geo.common.awt.GColor;
import com.bingbaihanji.geo.common.euclidian.EuclidianStyleBarStatic;
import com.bingbaihanji.geo.common.kernel.geos.ChartStyleGeo;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.geo.common.properties.aliases.ColorProperty;
import com.bingbaihanji.geo.common.properties.impl.AbstractEnumeratedProperty;
import com.bingbaihanji.geo.common.properties.impl.DefaultColorValues;
import com.bingbaihanji.geo.common.properties.impl.objects.delegate.ColorPropertyType;
import com.bingbaihanji.geo.common.properties.impl.objects.delegate.NotApplicablePropertyException;

/**
 * {@code Property} responsible for setting the color of objects, excluding those with separate
 * foreground and background or fill color options.
 */
public class ObjectColorProperty extends AbstractEnumeratedProperty<GColor>
		implements ColorProperty {
	private final GeoElement geoElement;

	/**
	 * Constructs a property for the object's color
	 * @param localization localization for property name
	 * @param geoElement GeoElement to create property for
	 * @throws NotApplicablePropertyException if the property is not applicable to the element
	 */
	public ObjectColorProperty(Localization localization, GeoElement geoElement)
			throws NotApplicablePropertyException {
		this(localization, geoElement, DefaultColorValues.BRIGHT);
	}

	/**
	 * Constructs a property for the object's color
	 * @param localization localization for property name
	 * @param geoElement GeoElement to create property for
	 * @param colors applicable colors
	 * @throws NotApplicablePropertyException if the property is not applicable to the element
	 */
	public ObjectColorProperty(Localization localization, GeoElement geoElement, List<GColor> colors)
			throws NotApplicablePropertyException {
		super(localization, "Color");
		if (ColorPropertyType.forElement(geoElement) != ColorPropertyType.OPAQUE
						&& ColorPropertyType.forElement(geoElement) != ColorPropertyType.WITH_OPACITY
				// Handled in ChartStyleGeoColorProperty
				|| geoElement instanceof ChartStyleGeo) {
			throw new NotApplicablePropertyException(geoElement);
		}
		this.geoElement = geoElement;
		setValues(colors);
	}

	@Override
	protected void doSetValue(GColor value) {
		EuclidianStyleBarStatic.applyColor(value, geoElement.getAlphaValue(), List.of(geoElement));
	}

	@Override
	public GColor getValue() {
		return geoElement.getObjectColor();
	}
}
