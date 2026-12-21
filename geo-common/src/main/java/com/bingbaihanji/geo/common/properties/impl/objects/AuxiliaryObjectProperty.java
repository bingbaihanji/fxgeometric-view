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

import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.geo.common.properties.aliases.BooleanProperty;
import com.bingbaihanji.geo.common.properties.impl.AbstractValuedProperty;

/**
 * {@code Property} responsible for setting if an object is auxiliary.
 */
public class AuxiliaryObjectProperty extends AbstractValuedProperty<Boolean>
		implements BooleanProperty {
	private final GeoElement geoElement;

	/**
	 * Constructs the property for the given element with the provided localization.
	 */
	public AuxiliaryObjectProperty(Localization localization, GeoElement geoElement) {
		super(localization, "AuxiliaryObject");
		this.geoElement = geoElement;
	}

	@Override
	public Boolean getValue() {
		return geoElement.isAuxiliaryObject();
	}

	@Override
	protected void doSetValue(Boolean value) {
		geoElement.setAuxiliaryObject(value);
		geoElement.getApp().updateGuiForShowAuxiliaryObjects();
	}
}
