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

package com.bingbaihanji.geo.common.properties.impl.objects.delegate;

import com.bingbaihanji.geo.common.kernel.EquationBehaviour;
import com.bingbaihanji.geo.common.kernel.Kernel;
import com.bingbaihanji.geo.common.kernel.QuadraticEquationRepresentable;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.GeoList;

public class QuadraticEquationFormDelegate extends AbstractGeoElementDelegate {

	/**
	 * Construct a quadratic equation form element delegate.
	 * @param element element representable as a quadratic equation form
	 * @throws NotApplicablePropertyException when the element is not representable
	 * as a quadratic equation form
	 */
	public QuadraticEquationFormDelegate(GeoElement element) throws NotApplicablePropertyException {
		super(element);
	}

	@Override
	protected boolean checkIsApplicable(GeoElement element) {
		if (element instanceof GeoList) {
			return isApplicableToGeoList((GeoList) element);
		}
		if (element instanceof QuadraticEquationRepresentable) {
			Kernel kernel = element.getKernel();
			EquationBehaviour equationBehaviour = kernel.getEquationBehaviour();
			if (equationBehaviour != null) {
				return equationBehaviour.allowsChangingEquationFormsByUser();
			}
			return true;
		}
		return false;
	}
}
