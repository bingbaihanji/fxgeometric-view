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

import com.bingbaihanji.geo.common.kernel.CircularDefinitionException;
import com.bingbaihanji.geo.common.kernel.StringTemplate;
import com.bingbaihanji.geo.common.kernel.arithmetic.ValidExpression;
import com.bingbaihanji.geo.common.kernel.arithmetic.ValueType;
import com.bingbaihanji.geo.common.kernel.geos.GeoBoolean;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.parser.ParseException;
import com.bingbaihanji.geo.common.kernel.parser.TokenMgrException;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.geo.common.main.MyError;
import com.bingbaihanji.geo.common.properties.aliases.StringProperty;
import com.bingbaihanji.geo.common.properties.impl.AbstractValuedProperty;
import com.bingbaihanji.geo.common.util.StringUtil;
import org.jspecify.annotations.Nullable;

/**
 * {@code Property} responsible for setting and optional condition to decide about the visibility of its object.
 */
public final class ShowConditionProperty extends AbstractValuedProperty<String>
		implements StringProperty {
	private final GeoElement element;

	/**
	 * Constructs the property for the given element with the provided localization.
	 */
	public ShowConditionProperty(Localization localization, GeoElement element) {
		super(localization, "Condition.ShowObject");
		this.element = element;
	}

	@Override
	public @Nullable String validateValue(String value) {
		if (StringUtil.emptyTrim(value)) {
			return null;
		}
		try {
			ValidExpression validExpression =
					element.getKernel().getParser().parseGeoGebraExpression(value);
			return validExpression.getValueType() == ValueType.BOOLEAN ? null : "";
		} catch (ParseException | MyError validationError) {
			return validationError.getLocalizedMessage();
		} catch (TokenMgrException lexicalError) {
			return getLocalization().getInvalidInputError();
		}
	}

	@Override
	protected void doSetValue(String value) {
		try {
			if (StringUtil.emptyTrim(value)) {
				element.setShowObjectCondition(null);
				return;
			}
			GeoBoolean condition = element
					.getKernel()
					.getAlgebraProcessor()
					.evaluateToBoolean(value, element.getApp().getErrorHandler());
			element.setShowObjectCondition(condition);
			element.updateRepaint();
			if (condition != null) {
				condition.updateRepaint();
			}
		} catch (CircularDefinitionException ignored) {
			// Ignore exception
		}
	}

	@Override
	public String getValue() {
		if (element.getShowObjectCondition() == null) {
			return "";
		}
		return element.getShowObjectCondition().getLabel(StringTemplate.editTemplate);
	}
}
