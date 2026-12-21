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

package com.bingbaihanji.geo.common.geogebra3D.kernel3D.algos;

import com.bingbaihanji.geo.common.geogebra3D.kernel3D.geos.GeoQuadric3DLimited;
import com.bingbaihanji.geo.common.geogebra3D.kernel3D.geos.GeoQuadric3DPart;
import com.bingbaihanji.geo.common.kernel.Construction;
import com.bingbaihanji.geo.common.kernel.commands.Commands;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoConicND;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoConicNDConstants;
import com.bingbaihanji.geo.common.kernel.matrix.Coords;

/**
 * @author ggb3D
 *
 */
public class AlgoQuadricSide extends AlgoQuadric {

	private boolean isHelperAlgo;
	private GeoConicND bottom;

	/**
	 * @param c
	 *            construction
	 * @param inputQuadric
	 *            limited quadric
	 * @param isHelperAlgo
	 *            whether this is helper
	 * @param bottom
	 *            quadric bottom
	 */
	public AlgoQuadricSide(
			Construction c, GeoQuadric3DLimited inputQuadric, boolean isHelperAlgo, GeoConicND bottom) {
		super(c, inputQuadric, null, new AlgoQuadricComputerSide(), !isHelperAlgo);

		this.isHelperAlgo = isHelperAlgo;
		this.bottom = bottom;
		if (!isHelperAlgo) {
			setInputOutput(new GeoElement[] {inputQuadric}, new GeoElement[] {getQuadric()});
		}

		compute();
	}

	/**
	 * @return input quadric
	 */
	public GeoQuadric3DLimited getInputQuadric() {
		return (GeoQuadric3DLimited) getSecondInput();
	}

	@Override
	public void compute() {

		// check origin
		if (!getInputQuadric().isDefined()) {
			getQuadric().setUndefined();
			return;
		}
		double r1 = getInputQuadric().getRadius(), r2;
		Coords eigen = null;
		if (bottom == null) {
			r2 = r1;
		} else {
			r2 = bottom.getType() == GeoConicNDConstants.CONIC_PARABOLA
					? bottom.p
					: r1 * bottom.getHalfAxis(1) / bottom.getHalfAxis(0);
			eigen = bottom.getEigenvec3D(0).normalize();
		}
		// compute the quadric
		getQuadric().setDefined();
		getQuadric().setType(getInputQuadric().getType());
		getComputer()
				.setQuadric(
						getQuadric(),
						getInputQuadric().getOrigin(),
						getInputQuadric().getDirection(),
						eigen,
						r1,
						r2);
		getQuadric()
				.setLimits(getInputQuadric().getBottomParameter(), getInputQuadric().getTopParameter());

		((GeoQuadric3DPart) getQuadric()).calcArea();
	}

	@Override
	public void remove() {
		if (removed) {
			return;
		}
		super.remove();
		if (isHelperAlgo) {
			getInputQuadric().remove();
		}
	}

	@Override
	protected Coords getDirection() {
		return null;
	}

	/*
	 * final public String toString() { return
	 * loc.getPlain("SideOfABetweenBC",((GeoElement)
	 * getInputQuadric()).getLabel(),point.getLabel(),pointThrough.getLabel());
	 * }
	 */

	@Override
	public Commands getClassName() {
		return Commands.QuadricSide;
	}
}
