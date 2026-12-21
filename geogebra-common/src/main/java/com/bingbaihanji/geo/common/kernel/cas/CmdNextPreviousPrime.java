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

package com.bingbaihanji.geo.common.kernel.cas;

import com.bingbaihanji.geo.common.kernel.Kernel;
import com.bingbaihanji.geo.common.kernel.commands.CmdOneNumber;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.GeoNumberValue;

/**
 * NextPrime[number] PreviousPrime[number]
 *
 * @author zbynek
 *
 */
public class CmdNextPreviousPrime extends CmdOneNumber implements UsesCAS {

	private boolean next;

	/**
	 * @param kernel
	 *            kernel
	 * @param next
	 *            true for NextPrime, false for PreviousPrime
	 */
	public CmdNextPreviousPrime(Kernel kernel, boolean next) {
		super(kernel);
		this.next = next;
	}

	@Override
	protected GeoElement getResult(GeoNumberValue num, String label) {

		AlgoNextPreviousPrime algo = new AlgoNextPreviousPrime(cons, label, num, next);
		return algo.getResult();
	}
}
