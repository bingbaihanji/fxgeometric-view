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

package com.bingbaihanji.geo.common.kernel.geos;

import com.bingbaihanji.geo.common.kernel.geos.properties.HorizontalAlignment;

/**
 * Object with horizontal alignment property.
 */
public interface HasAlignment {

	/**
	 *  sets the text alignment
	 * @param alignment horizontal alignment
	 */
	void setAlignment(HorizontalAlignment alignment);

	/**
	 *
	 * @return the text alignment
	 */
	HorizontalAlignment getAlignment();
}
