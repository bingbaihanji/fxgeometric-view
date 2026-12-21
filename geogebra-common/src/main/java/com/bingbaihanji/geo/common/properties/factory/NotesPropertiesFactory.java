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

import java.util.Arrays;
import java.util.List;

import com.bingbaihanji.geo.common.euclidian.EuclidianView;
import com.bingbaihanji.geo.common.main.App;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.geo.common.main.settings.EuclidianSettings;
import com.bingbaihanji.geo.common.properties.PropertiesRegistry;
import com.bingbaihanji.geo.common.properties.PropertyCollectionWithLead;
import com.bingbaihanji.geo.common.properties.impl.general.AppFontSizeProperty;
import com.bingbaihanji.geo.common.properties.impl.graphics.AxesBoldProperty;
import com.bingbaihanji.geo.common.properties.impl.graphics.AxesColorProperty;
import com.bingbaihanji.geo.common.properties.impl.graphics.AxesLineStyleProperty;
import com.bingbaihanji.geo.common.properties.impl.graphics.AxesVisibilityProperty;
import com.bingbaihanji.geo.common.properties.impl.graphics.BackgroundPropertyCollection;
import com.bingbaihanji.geo.common.properties.impl.graphics.LabelStylePropertyCollection;
import com.bingbaihanji.geo.common.properties.impl.graphics.RulingPropertiesCollection;
import com.bingbaihanji.geo.common.util.NonNullList;

public class NotesPropertiesFactory extends DefaultPropertiesFactory {

	@Override
	public List<PropertiesArray> createProperties(
			App app, Localization localization, PropertiesRegistry propertiesRegistry) {
		return Arrays.asList(
				createGeneralProperties(app, localization, propertiesRegistry),
				createGraphicsProperties(app, localization, propertiesRegistry));
	}

	@Override
	protected PropertiesArray createGeneralProperties(
			App app, Localization localization, PropertiesRegistry propertiesRegistry) {
		return new PropertiesArray(
				"General",
				localization,
				registerProperties(
						propertiesRegistry,
						NonNullList.of(
								app.appScope.getLanguageProperty(),
								new AppFontSizeProperty(
										localization,
										app.getSettings().getFontSettings(),
										app.getFontSettingsUpdater()),
								app.getPlatform().isMobile()
										? null
										: createSaveRestoreSettingsProperties(app, localization))));
	}

	@Override
	protected PropertiesArray createGraphicsProperties(
			App app, Localization localization, PropertiesRegistry propertiesRegistry) {
		EuclidianView activeView = app.getActiveEuclidianView();
		EuclidianSettings euclidianSettings = activeView.getSettings();
		return new PropertiesArray(
				"DrawingPad",
				localization,
				registerProperties(
						propertiesRegistry,
						new BackgroundPropertyCollection(localization, euclidianSettings),
						new RulingPropertiesCollection(localization, euclidianSettings, activeView),
						new PropertyCollectionWithLead(
								localization,
								"Axes",
								new AxesVisibilityProperty(localization, euclidianSettings),
								new AxesColorProperty(localization, euclidianSettings),
								new AxesLineStyleProperty(localization, euclidianSettings),
								new AxesBoldProperty(localization, euclidianSettings),
								new LabelStylePropertyCollection(localization, euclidianSettings)),
						axisExpandableProperty2D(0, "xAxis", app, localization, activeView),
						axisExpandableProperty2D(1, "yAxis", app, localization, activeView)));
	}
}
