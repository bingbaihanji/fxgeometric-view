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

package com.bingbaihanji.geo.common.kernel;

import com.bingbaihanji.geo.common.kernel.geos.GeoElement;

/**
 * Extends the View functionality by layer listener
 *
 * @author Zbynek
 *
 */
public interface LayerView extends View {
	/**
	 * Called when layer is being changed
	 *
	 * @param geo
	 *            element that changed layer
	 * @param oldLayer
	 *            old layer
	 * @param newLayer
	 *            new layer
	 */
	void changeLayer(GeoElement geo, int oldLayer, int newLayer);
}
