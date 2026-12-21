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

package com.bingbaihanji.geo.common.properties.factory;

import static com.bingbaihanji.geo.common.properties.factory.PropertiesRegistration.registerProperties;

import java.util.List;

import com.bingbaihanji.geo.common.kernel.Kernel;
import com.bingbaihanji.geo.common.main.App;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.geo.common.properties.PropertiesRegistry;
import com.bingbaihanji.geo.common.properties.impl.general.AngleUnitProperty;
import com.bingbaihanji.geo.common.properties.impl.general.AppFontSizeProperty;
import com.bingbaihanji.geo.common.properties.impl.general.RoundingIndexProperty;
import com.bingbaihanji.geo.common.util.NonNullList;

public class ScientificPropertiesFactory extends DefaultPropertiesFactory {

	@Override
	public List<PropertiesArray> createProperties(
			App app, Localization localization, PropertiesRegistry propertiesRegistry) {
		return List.of(createGeneralProperties(app, localization, propertiesRegistry));
	}

	@Override
	protected PropertiesArray createGeneralProperties(
			App app, Localization localization, PropertiesRegistry propertiesRegistry) {
		Kernel kernel = app.getKernel();
		return new PropertiesArray(
				"General",
				localization,
				registerProperties(
						propertiesRegistry,
						NonNullList.of(
								app.appScope.getLanguageProperty(),
								new RoundingIndexProperty(app, localization),
								new AngleUnitProperty(kernel, localization),
								new AppFontSizeProperty(
										localization,
										app.getSettings().getFontSettings(),
										app.getFontSettingsUpdater()),
								app.getPlatform().isMobile()
										? null
										: createSaveRestoreSettingsProperties(app, localization))));
	}
}
