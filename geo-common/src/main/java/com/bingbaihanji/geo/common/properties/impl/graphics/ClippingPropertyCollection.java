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
import com.bingbaihanji.geo.common.geogebra3D.euclidian3D.EuclidianView3D;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.geo.common.properties.Property;
import com.bingbaihanji.geo.common.properties.impl.collections.AbstractPropertyCollection;

public class ClippingPropertyCollection extends AbstractPropertyCollection<Property> {

	/**
	 * Constructs a clipping property collection.
	 * @param localization localization for the title
	 * @param euclidianView EV view
	 */
	public ClippingPropertyCollection(
			Localization localization, EuclidianViewInterfaceCommon euclidianView) {
		super(localization, "Clipping");

		ArrayList<Property> properties = new ArrayList<>();
		properties.add(new UseClippingBooleanProperty(localization, (EuclidianView3D) euclidianView));
		properties.add(new ShowClippingBooleanProperty(localization, (EuclidianView3D) euclidianView));
		properties.add(
				new ClippingBoxSizeProperty(localization, ((EuclidianView3D) euclidianView).getSettings()));
		setProperties(properties.toArray(new Property[0]));
	}
}
