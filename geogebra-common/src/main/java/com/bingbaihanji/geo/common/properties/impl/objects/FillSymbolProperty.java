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
import com.bingbaihanji.geo.common.kernel.geos.properties.FillType;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.geo.common.properties.aliases.StringProperty;
import com.bingbaihanji.geo.common.properties.impl.AbstractValuedProperty;
import com.bingbaihanji.geo.common.properties.impl.objects.delegate.FillableDelegate;
import com.bingbaihanji.geo.common.properties.impl.objects.delegate.NotApplicablePropertyException;
import org.jspecify.annotations.Nullable;

public class FillSymbolProperty extends AbstractValuedProperty<String>
		implements StringProperty, GeoElementDependentProperty {

	private final FillableDelegate delegate;

	/**
	 * @param loc localization
	 * @param element construction element
	 * @throws NotApplicablePropertyException if filling is not "symbol"
	 */
	public FillSymbolProperty(Localization loc, GeoElement element)
			throws NotApplicablePropertyException {
		super(loc, "Filling.Symbol");
		delegate = new FillableDelegate(element);
	}

	@Override
	public @Nullable String validateValue(String value) {
		return null;
	}

	@Override
	protected void doSetValue(String value) {
		GeoElement element = delegate.getElement();
		element.setFillSymbol(value);
		element.updateVisualStyleRepaint(GProperty.COMBINED);
	}

	@Override
	public String getValue() {
		return delegate.getElement().getFillSymbol();
	}

	@Override
	public boolean isAvailable() {
		return delegate.getElement().getFillType() == FillType.SYMBOLS;
	}

	@Override
	public GeoElement getGeoElement() {
		return delegate.getElement();
	}
}
