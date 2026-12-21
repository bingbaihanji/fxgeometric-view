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

package com.bingbaihanji.geo.common.geogebra3D.euclidianFor3D;

import com.bingbaihanji.geo.common.awt.AwtFactory;
import com.bingbaihanji.geo.common.awt.GAffineTransform;
import com.bingbaihanji.geo.common.euclidian.DrawableND;
import com.bingbaihanji.geo.common.euclidian.EuclidianView;
import com.bingbaihanji.geo.common.euclidian.EuclidianViewCompanion;
import com.bingbaihanji.geo.common.euclidian.draw.DrawParametricCurve;
import com.bingbaihanji.geo.common.geogebra3D.kernel3D.geos.GeoCurveCartesian3D;
import com.bingbaihanji.geo.common.io.XMLStringBuilder;
import com.bingbaihanji.geo.common.kernel.geos.GeoAngle;
import com.bingbaihanji.geo.common.kernel.geos.ParametricCurve;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoConicND;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoElementND;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoPointND;
import com.bingbaihanji.geo.common.kernel.matrix.Coords;
import com.bingbaihanji.geo.common.plugin.GeoClass;

/**
 * companion for view for 3D
 *
 * @author mathieu
 *
 */
public class EuclidianViewFor3DCompanion extends EuclidianViewCompanion {

	private GAffineTransform transform = AwtFactory.getPrototype().newAffineTransform();

	/**
	 * constructor
	 *
	 * @param view
	 *            view attached
	 */
	public EuclidianViewFor3DCompanion(EuclidianView view) {
		super(view);
	}

	@Override
	public DrawableND newDrawable(GeoElementND geo) {
		// first try super method
		DrawableND d = super.newDrawable(geo);
		if (d != null) {
			return d;
		}

		// try 3D geos
		if (geo.getGeoClassType() == GeoClass.ANGLE3D) {
			d = new DrawAngleFor3D(view, (GeoAngle) geo);
		}

		return d;
	}

	/**
	 *
	 * @param geo
	 *            curve
	 * @return drawable for curve
	 */
	@Override
	public DrawableND newDrawParametricCurve(ParametricCurve geo) {
		if (geo instanceof GeoCurveCartesian3D) {
			return new DrawParametricCurve(view, new CurveEvaluableFor3D((GeoCurveCartesian3D) geo));
		}
		return super.newDrawParametricCurve(geo);
	}

	@Override
	public GAffineTransform getTransform(GeoConicND conic, Coords M, Coords[] ev) {

		// use already computed for this view midpoint M and eigen vecs ev
		transform.setTransform(
				ev[0].getX(), ev[0].getY(), ev[1].getX(), ev[1].getY(), M.getX(), M.getY());

		return transform;
	}

	@Override
	public Coords getCoordsForView(GeoPointND point) {
		return view.getCoordsForView(point.getInhomCoordsInD3());
	}

	@Override
	public void getXMLid(XMLStringBuilder sbxml) {
		getXMLidNoCheck(sbxml);
	}
}
