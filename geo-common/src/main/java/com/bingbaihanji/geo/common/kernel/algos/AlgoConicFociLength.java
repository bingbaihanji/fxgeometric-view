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

package com.bingbaihanji.geo.common.kernel.algos;

import com.bingbaihanji.geo.common.kernel.Construction;
import com.bingbaihanji.geo.common.kernel.StringTemplate;
import com.bingbaihanji.geo.common.kernel.geos.GeoConic;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.GeoNumberValue;
import com.bingbaihanji.geo.common.kernel.geos.GeoPoint;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoConicND;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoDirectionND;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoElementND;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoPointND;
import com.bingbaihanji.geo.common.kernel.prover.NoSymbolicParametersException;
import com.bingbaihanji.geo.common.kernel.prover.adapters.BotanaEllipseHyperbolaLength;
import com.bingbaihanji.geo.common.kernel.prover.polynomial.PPolynomial;
import com.bingbaihanji.geo.common.kernel.prover.polynomial.PVariable;

/**
 *
 * @author Markus
 */
public abstract class AlgoConicFociLength extends AlgoConicFociLengthND
		implements SymbolicParametersBotanaAlgo {
	private BotanaEllipseHyperbolaLength botanaParams;

	protected AlgoConicFociLength(
			Construction cons, String label, GeoPointND A, GeoPointND B, GeoNumberValue a) {
		super(cons, label, A, B, a, null);
	}

	@Override
	protected void setOrientation(GeoDirectionND orientation) {
		// no need in 2D
	}

	@Override
	protected GeoConicND newGeoConic(Construction cons1) {
		return new GeoConic(cons1);
	}

	@Override
	protected void setInput() {
		input = new GeoElement[3];
		input[0] = (GeoElement) A;
		input[1] = (GeoElement) B;
		input[2] = ageo;
	}

	@Override
	protected GeoPoint getA2d() {
		return (GeoPoint) A;
	}

	@Override
	protected GeoPoint getB2d() {
		return (GeoPoint) B;
	}

	@Override
	public PVariable[] getBotanaVars(GeoElementND geo) {
		if (botanaParams == null) {
			botanaParams = new BotanaEllipseHyperbolaLength();
		}
		return botanaParams.getBotanaVars();
	}

	@Override
	public PPolynomial[] getBotanaPolynomials(GeoElementND geo) throws NoSymbolicParametersException {
		if (botanaParams == null) {
			botanaParams = new BotanaEllipseHyperbolaLength();
		}
		return botanaParams.getBotanaPolynomials(getFocus1(), getFocus2(), a);
	}

	@Override
	public final String toString(StringTemplate tpl) {

		if (conic.isEllipse() || conic.isCircle()) {
			return getLoc()
					.getPlainDefault(
							"EllipseWithFociABandFirstAxisLengthC",
							"Ellipse with foci %0, %1 and first axis' length %2",
							A.getLabel(tpl),
							B.getLabel(tpl),
							a.toGeoElement().getLabel(tpl));
		}

		return getLoc()
				.getPlainDefault(
						"HyperbolaWithFociABandFirstAxisLengthC",
						"Hyperbola with foci %0, %1 and first axis' length %2",
						A.getLabel(tpl),
						B.getLabel(tpl),
						a.toGeoElement().getLabel(tpl));
	}
}
