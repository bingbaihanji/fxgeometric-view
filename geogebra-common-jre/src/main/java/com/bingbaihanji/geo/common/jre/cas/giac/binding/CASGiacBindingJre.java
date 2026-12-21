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

package com.bingbaihanji.geo.common.jre.cas.giac.binding;

import com.bingbaihanji.geo.common.cas.giac.binding.CASGiacBinding;
import com.bingbaihanji.geo.common.cas.giac.binding.Context;
import com.bingbaihanji.geo.common.cas.giac.binding.Gen;

public class CASGiacBindingJre implements CASGiacBinding {

	@Override
	public Context createContext() {
		return new ContextImpl();
	}

	@Override
	public Gen createGen(String string, Context context) {
		return new GenImpl(string, context);
	}
}
