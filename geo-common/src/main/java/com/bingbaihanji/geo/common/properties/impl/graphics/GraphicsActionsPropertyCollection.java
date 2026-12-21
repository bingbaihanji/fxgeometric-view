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

import java.util.ArrayList;

import com.bingbaihanji.geo.common.euclidian.EuclidianViewInterfaceCommon;
import com.bingbaihanji.geo.common.main.App;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.geo.common.properties.aliases.ActionableIconProperty;
import com.bingbaihanji.geo.common.properties.aliases.ActionableIconPropertyCollection;
import com.bingbaihanji.geo.common.properties.impl.collections.AbstractPropertyCollection;

public class GraphicsActionsPropertyCollection
		extends AbstractPropertyCollection<ActionableIconProperty>
		implements ActionableIconPropertyCollection {

	/**
	 * Constructs a GraphicsActionsPropertyCollection.
	 * @param app app
	 * @param localization localization
	 */
	public GraphicsActionsPropertyCollection(
			App app, Localization localization, EuclidianViewInterfaceCommon view) {
		super(localization, "");
		ArrayList<ActionableIconProperty> properties = new ArrayList<>();
		properties.add(new StandardViewAction(localization, view));
		properties.add(new ShowAllObjectsAction(localization, app.getConfig(), view));
		setProperties(properties.toArray(new ActionableIconProperty[0]));
	}
}
