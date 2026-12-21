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

package com.bingbaihanji.geo.common.properties.impl.graphics;

import com.bingbaihanji.geo.common.euclidian.background.BackgroundType;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.geo.common.main.settings.AbstractSettings;
import com.bingbaihanji.geo.common.main.settings.EuclidianSettings;
import com.bingbaihanji.geo.common.properties.aliases.BooleanProperty;
import com.bingbaihanji.geo.common.properties.impl.AbstractValuedProperty;

/**
 * {@code Property} responsible for applying bold style to the euclidian view's grid in Notes.
 * @apiNote For other apps {@link GridBoldProperty} is used instead.
 */
public class RulingGridBoldProperty extends AbstractValuedProperty<Boolean>
		implements BooleanProperty, SettingsDependentProperty {
	private final EuclidianSettings euclidianSettings;

	/**
	 * Creates bold property for grid
	 * @param localization localization
	 * @param euclidianSettings euclidian settings
	 */
	public RulingGridBoldProperty(Localization localization, EuclidianSettings euclidianSettings) {
		super(localization, "Bold");
		this.euclidianSettings = euclidianSettings;
	}

	@Override
	protected void doSetValue(Boolean value) {
		euclidianSettings.setRulerBold(value);
	}

	@Override
	public Boolean getValue() {
		return euclidianSettings.isRulerBold();
	}

	@Override
	public boolean isAvailable() {
		BackgroundType backgroundType = euclidianSettings.getBackgroundType();
		return backgroundType == BackgroundType.RULER
				|| backgroundType == BackgroundType.SQUARE_SMALL
				|| backgroundType == BackgroundType.SQUARE_BIG;
	}

	@Override
	public AbstractSettings<?> getSettings() {
		return euclidianSettings;
	}
}
