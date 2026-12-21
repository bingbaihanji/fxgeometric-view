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
import com.bingbaihanji.geo.common.kernel.commands.AlgebraProcessor;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.geo.common.main.settings.EuclidianSettings;
import com.bingbaihanji.geo.common.properties.Property;
import com.bingbaihanji.geo.common.properties.impl.collections.AbstractPropertyCollection;

/**
 * This collection groups properties that are related to the crossing of axis.
 */
public class AxisCrossPropertyCollection extends AbstractPropertyCollection<Property> {

	/**
	 * Constructs an axis cross property collection.
	 * @param algebraProcessor algebra processor
	 * @param localization localization for the title
	 * @param euclidianSettings EV settings
	 * @param axis axis number
	 * @param euclidianView euclidian view
	 */
	public AxisCrossPropertyCollection(
			AlgebraProcessor algebraProcessor,
			Localization localization,
			EuclidianSettings euclidianSettings,
			int axis,
			EuclidianViewInterfaceCommon euclidianView) {
		super(localization, "StickToEdge");

		ArrayList<Property> properties = new ArrayList<>();
		properties.add(new StickToEdgeProperty(localization, axis, euclidianSettings, euclidianView));
		properties.add(new CrossAtProperty(
				algebraProcessor, localization, euclidianSettings, euclidianView, axis));
		setProperties(properties.toArray(new Property[0]));
	}
}
