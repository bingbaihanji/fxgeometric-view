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

package com.bingbaihanji.geo.common.gui.dialog.options.model;

import com.bingbaihanji.geo.common.kernel.algos.AlgoSlope;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.GeoNumeric;
import com.bingbaihanji.geo.common.main.App;

public class SlopeTriangleSizeModel extends SliderOptionsModel {

	public SlopeTriangleSizeModel(App app) {
		super(app);
	}

	private GeoNumeric getNumericAt(int index) {
		return (GeoNumeric) getObjectAt(index);
	}

	@Override
	public boolean isValidAt(int index) {
		GeoElement geo = getGeoAt(index);
		return geo instanceof GeoNumeric && geo.getParentAlgorithm() instanceof AlgoSlope;
	}

	@Override
	protected void apply(int index, int value) {
		GeoNumeric num = getNumericAt(index);
		num.setSlopeTriangleSize(value);
		num.updateRepaint();
	}

	@Override
	protected int getValueAt(int index) {
		return getNumericAt(index).getSlopeTriangleSize();
	}
}
