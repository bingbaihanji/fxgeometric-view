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

import com.bingbaihanji.geo.common.kernel.algos.AlgoIntersectAbstract;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.geo.common.properties.aliases.BooleanProperty;
import com.bingbaihanji.geo.common.properties.impl.AbstractValuedProperty;
import com.bingbaihanji.geo.common.properties.impl.objects.delegate.NotApplicablePropertyException;

public class TrimmedIntersectionsProperty extends AbstractValuedProperty<Boolean>
		implements BooleanProperty {
	private final GeoElement element;

	/**
	 * @param localization localization
	 * @param element construction element
	 */
	public TrimmedIntersectionsProperty(Localization localization, GeoElement element)
			throws NotApplicablePropertyException {
		super(localization, "ShowTrimmed");
		if (!(element.getParentAlgorithm() instanceof AlgoIntersectAbstract)) {
			throw new NotApplicablePropertyException(element);
		}
		this.element = element;
	}

	@Override
	protected void doSetValue(Boolean value) {
		element.setShowTrimmedIntersectionLines(value);
		element.getParentAlgorithm().getInput()[0].setEuclidianVisible(!value);
		element.getParentAlgorithm().getInput()[1].setEuclidianVisible(!value);
		element.getParentAlgorithm().getInput()[0].updateRepaint();
		element.getParentAlgorithm().getInput()[1].updateRepaint();
		element.updateRepaint();
	}

	@Override
	public Boolean getValue() {
		return element.getShowTrimmedIntersectionLines();
	}
}
