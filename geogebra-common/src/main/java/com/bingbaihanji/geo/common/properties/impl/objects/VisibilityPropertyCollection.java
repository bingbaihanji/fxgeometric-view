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

import static com.bingbaihanji.geo.common.util.Util.tryOrNull;

import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.geo.common.properties.Property;
import com.bingbaihanji.geo.common.properties.factory.GeoElementPropertiesFactory;
import com.bingbaihanji.geo.common.properties.impl.collections.AbstractPropertyCollection;
import com.bingbaihanji.geo.common.properties.impl.facade.StringPropertyListFacade;

/**
 * {@code PropertyCollection} containing {@code Property}s related to {@code GeoElement} visibility.
 */
public final class VisibilityPropertyCollection extends AbstractPropertyCollection<Property> {
	/**
	 * Constructs the property for the given elements.
	 * @param propertiesFactory properties factory for creating property facades for the given list
	 * of elements
	 * @param localization localization for translating property names
	 * @param elements the elements to create the property for
	 */
	public VisibilityPropertyCollection(
			GeoElementPropertiesFactory propertiesFactory,
			Localization localization,
			List<GeoElement> elements) {
		super(localization, "ObjectProperties.Visibility");
		boolean isWhiteboard = elements.get(0).getApp().isWhiteboardActive();
		setProperties(Stream.of(
						propertiesFactory.createOptionalPropertyFacade(
								elements,
								element -> new ShowConditionProperty(localization, element),
								StringPropertyListFacade::new),
						isWhiteboard
								? null
								: new LocationPropertyCollection(propertiesFactory, localization, elements),
						tryOrNull(() -> new AlgebraViewVisibilityPropertyCollection(
								propertiesFactory, localization, elements)))
				.filter(Objects::nonNull)
				.toArray(Property[]::new));
	}
}
