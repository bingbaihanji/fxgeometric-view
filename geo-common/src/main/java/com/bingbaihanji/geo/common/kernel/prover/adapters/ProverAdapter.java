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

package com.bingbaihanji.geo.common.kernel.prover.adapters;

import com.bingbaihanji.geo.common.kernel.prover.polynomial.PPolynomial;
import com.bingbaihanji.geo.common.kernel.prover.polynomial.PVariable;

public class ProverAdapter {
	protected PPolynomial[] botanaPolynomials;
	protected PVariable[] botanaVars;

	public PVariable[] getBotanaVars() {
		return botanaVars;
	}
}
