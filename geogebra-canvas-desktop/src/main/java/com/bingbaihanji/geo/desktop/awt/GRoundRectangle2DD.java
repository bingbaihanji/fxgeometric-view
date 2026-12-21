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

package com.bingbaihanji.geo.desktop.awt;

import java.awt.Shape;
import java.awt.geom.RoundRectangle2D;

import com.bingbaihanji.geo.common.awt.GAffineTransform;
import com.bingbaihanji.geo.common.awt.GPathIterator;
import com.bingbaihanji.geo.common.awt.GRectangle;
import com.bingbaihanji.geo.common.awt.GRectangle2D;
import com.bingbaihanji.geo.common.awt.GRoundRectangle2D;

public class GRoundRectangle2DD implements GRoundRectangle2D, GShapeD {

	RoundRectangle2D impl = new RoundRectangle2D.Double();

	@Override
	public void setRoundRect(double x, double y, double width, double height, double rx, double ry) {
		impl.setRoundRect(x, y, width, height, rx, ry);
	}

	@Override
	public boolean intersects(int x, int y, int w, int h) {
		return impl.intersects(x, y, w, h);
	}

	@Override
	public boolean contains(int x, int y) {
		return impl.contains(x, y);
	}

	@Override
	public GRectangle getBounds() {
		return new GRectangleD(impl.getBounds());
	}

	@Override
	public GRectangle2D getBounds2D() {
		return new GGenericRectangle2DD(impl.getBounds2D());
	}

	@Override
	public boolean contains(GRectangle2D rectangle) {
		return impl.contains(((GRectangle2DD) rectangle).getImpl());
	}

	@Override
	public boolean contains(double x, double y) {
		return impl.contains(x, y);
	}

	@Override
	public GPathIterator getPathIterator(GAffineTransform affineTransform) {
		return new GPathIteratorD(
				impl.getPathIterator(GAffineTransformD.getAwtAffineTransform(affineTransform)));
	}

	@Override
	public boolean intersects(double x, double y, double w, double h) {
		return impl.intersects(x, y, w, h);
	}

	@Override
	public boolean intersects(GRectangle2D r) {
		return impl.intersects(((GRectangle2DD) r).getImpl());
	}

	@Override
	public Shape getAwtShape() {
		return impl;
	}
}
