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

import com.bingbaihanji.geo.common.kernel.geos.GProperty;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.HasHeadStyle;
import com.bingbaihanji.geo.common.kernel.geos.VectorHeadStyle;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.geo.common.properties.IconsEnumeratedProperty;
import com.bingbaihanji.geo.common.properties.PropertyResource;
import com.bingbaihanji.geo.common.properties.impl.AbstractEnumeratedProperty;
import com.bingbaihanji.geo.common.properties.impl.objects.delegate.NotApplicablePropertyException;
import org.jspecify.annotations.Nullable;

public class VectorHeadProperty extends AbstractEnumeratedProperty<VectorHeadStyle>
		implements IconsEnumeratedProperty<VectorHeadStyle> {

	private final HasHeadStyle vector;

	/**
	 * @param localization localization
	 * @param element construction element
	 */
	public VectorHeadProperty(Localization localization, GeoElement element)
			throws NotApplicablePropertyException {
		super(localization, "Properties.Style");
		if (!(element instanceof HasHeadStyle)) {
			throw new NotApplicablePropertyException(element);
		}
		setValues(List.of(VectorHeadStyle.values()));
		vector = (HasHeadStyle) element;
	}

	@Override
	public PropertyResource[] getValueIcons() {
		return new PropertyResource[] {
			PropertyResource.ICON_VECTOR_DECO_DEFAULT, PropertyResource.ICON_VECTOR_DECO_ARROW
		};
	}

	@Override
	public @Nullable String[] getToolTipLabels() {
		return null;
	}

	@Override
	protected void doSetValue(VectorHeadStyle value) {
		vector.setHeadStyle(value);
		vector.updateVisualStyleRepaint(GProperty.DECORATION);
	}

	@Override
	public VectorHeadStyle getValue() {
		return vector.getHeadStyle();
	}
}
