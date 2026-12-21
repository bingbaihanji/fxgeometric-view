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

import com.bingbaihanji.geo.common.gui.dialog.handler.RedefineInputHandler;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.geo.common.main.error.ErrorHandler;
import com.bingbaihanji.geo.common.main.error.ErrorHelper;
import com.bingbaihanji.geo.common.properties.aliases.StringProperty;
import com.bingbaihanji.geo.common.properties.impl.AbstractValuedProperty;
import com.bingbaihanji.geo.common.properties.impl.objects.delegate.NotApplicablePropertyException;
import org.jspecify.annotations.Nullable;

public class DefinitionProperty extends AbstractValuedProperty<String> implements StringProperty {
	private final GeoElement element;
	private ErrorHandler handler = ErrorHelper.silent();

	/**
	 * @param localization this is used to localize the name
	 * @param element the construction element
	 */
	public DefinitionProperty(Localization localization, GeoElement element)
			throws NotApplicablePropertyException {
		super(localization, "Definition");
		if (!element.isAlgebraViewEditable()) {
			throw new NotApplicablePropertyException(element);
		}
		this.element = element;
	}

	@Override
	public @Nullable String validateValue(String value) {
		return null;
	}

	@Override
	protected void doSetValue(String value) {
		RedefineInputHandler redefineInputHandler = new RedefineInputHandler(
				element.getKernel().getApplication(), element, element.getRedefineString(false, true));
		redefineInputHandler.processInput(value, handler, ok -> {
			if (ok && element != redefineInputHandler.getGeoElement()) {
				element.getApp().getSelectionManager().clearSelectedGeos(false, false);
				element.getApp().getSelectionManager().addSelectedGeo(redefineInputHandler.getGeoElement());
			}
		});
	}

	@Override
	public String getValue() {
		return element.getRedefineString(false, true);
	}

	/**
	 * @param handler error handler
	 */
	public void setErrorHandler(ErrorHandler handler) {
		this.handler = handler;
	}
}
