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

package com.bingbaihanji.geo.common.kernel.kernelND;

import com.bingbaihanji.geo.common.kernel.MyPoint;
import com.bingbaihanji.geo.common.kernel.geos.ChangeableParent;
import com.bingbaihanji.geo.common.kernel.geos.FromMeta;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.GeoNumberValue;
import com.bingbaihanji.geo.common.kernel.geos.LimitedPath;
import com.bingbaihanji.geo.common.kernel.matrix.Coords;

/**
 * Simple interface used to join GeoSegment and GeoSegment3D
 *
 * @author ggb3D
 *
 */
public interface GeoSegmentND
		extends GeoLineND, LimitedPath, GeoNumberValue, FromMeta, Parametrizable {

	/**
	 * Sets start point and end point with inhom coords
	 *
	 * @param start
	 *            start point
	 * @param end
	 *            end point
	 */
	void setTwoPointsInhomCoords(Coords start, Coords end);

	/** @return length of the segment */
	double getLength();

	/**
	 * @return start point
	 */
	GeoElement getStartPointAsGeoElement();

	/**
	 * @return end point
	 */
	GeoElement getEndPointAsGeoElement();

	/**
	 * return the x-coordinate of the point on the segment according to the
	 * parameter value
	 *
	 * @param parameter
	 *            the parameter
	 * @return the x-coordinate of the point
	 */
	double getPointX(double parameter);

	/**
	 * return the y-coordinate of the point on the segment according to the
	 * parameter value
	 *
	 * @param parameter
	 *            the parameter
	 * @return the y-coordinate of the point
	 */
	double getPointY(double parameter);

	/**
	 * modify the input points
	 *
	 * @param P
	 *            new first point
	 * @param Q
	 *            new second point
	 */
	void modifyInputPoints(GeoPointND P, GeoPointND Q);

	/**
	 * set the segment through the two points
	 *
	 * @param locusPoint
	 *            first point
	 * @param locusPoint2
	 *            second point
	 */
	void setCoords(MyPoint locusPoint, MyPoint locusPoint2);

	/**
	 *
	 * @return unlabeled copy with free Input Points
	 */
	GeoElement copyFreeSegment();

	/**
	 * used for GeoSegment3D
	 *
	 * @param ccp
	 *            changeable coord parent
	 */
	void setChangeableParentIfNull(ChangeableParent ccp);
}
