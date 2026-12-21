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

package com.bingbaihanji.geo.common.kernel.commands;

import com.bingbaihanji.geo.common.kernel.Kernel;
import com.bingbaihanji.geo.common.kernel.algos.AlgoRandomPoint;
import com.bingbaihanji.geo.common.kernel.algos.AlgoRandomPointInConic;
import com.bingbaihanji.geo.common.kernel.algos.AlgoRandomPointInPoints;
import com.bingbaihanji.geo.common.kernel.algos.AlgoRandomPointInPolygon;
import com.bingbaihanji.geo.common.kernel.arithmetic.Command;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.GeoList;
import com.bingbaihanji.geo.common.kernel.geos.GeoNumberValue;
import com.bingbaihanji.geo.common.kernel.geos.GeoPolygon;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoConicND;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoPointND;
import com.bingbaihanji.geo.common.main.MyError;

/**
 * Processor for random points
 *
 */
public class CmdRandomPointIn extends CommandProcessor {

	/**
	 * @param kernel
	 *            kernel
	 */
	public CmdRandomPointIn(Kernel kernel) {
		super(kernel);
	}

	@Override
	public GeoElement[] process(Command c, EvalInfo info) throws MyError {
		int n = c.getArgumentNumber();
		GeoElement[] arg = resArgs(c, info);

		if (n == 1) {
			if (arg[0].isGeoPolygon()) {
				AlgoRandomPointInPolygon algo = new AlgoRandomPointInPolygon(cons, (GeoPolygon) arg[0]);
				algo.getRandomPoint().setLabel(c.getLabel());
				GeoElement[] ret = {algo.getRandomPoint().toGeoElement()};
				return ret;
			} else if (arg[0].isGeoConic()) {
				AlgoRandomPointInConic algo = new AlgoRandomPointInConic(cons, (GeoConicND) arg[0]);
				algo.getRandomPoint().setLabel(c.getLabel());
				GeoElement[] ret = {algo.getRandomPoint()};
				return ret;
			} else if (arg[0] instanceof GeoList) {
				AlgoRandomPointInPoints algo = new AlgoRandomPointInPoints(cons, null, (GeoList) arg[0]);
				algo.getRandomPoint().setLabel(c.getLabel());
				GeoElement[] ret = {algo.getRandomPoint()};
				return ret;
			} else {
				throw argErr(c, arg[0]);
			}
		} else if (n == 4
				&& arg[0].isNumberValue()
				&& arg[1].isNumberValue()
				&& arg[2].isNumberValue()
				&& arg[3].isNumberValue()) {
			AlgoRandomPoint algo = new AlgoRandomPoint(
					cons,
					(GeoNumberValue) arg[0],
					(GeoNumberValue) arg[1],
					(GeoNumberValue) arg[2],
					(GeoNumberValue) arg[3]);
			algo.getPoint().setLabel(c.getLabel());
			GeoElement[] ret = {algo.getPoint()};
			return ret;

		} else if (n > 2) {
			arg = resArgs(c, info);
			GeoPointND[] points = new GeoPointND[n];

			// check arguments
			for (int i = 0; i < n; i++) {
				if (!arg[i].isGeoPoint()) {
					throw argErr(c, arg[i]);
				}
				points[i] = (GeoPointND) arg[i];
			}
			// everything ok

			AlgoRandomPointInPoints algo = new AlgoRandomPointInPoints(cons, points, null);
			algo.getRandomPoint().setLabel(c.getLabel());
			GeoElement[] ret = {algo.getRandomPoint()};
			return ret;
		} else {
			throw argNumErr(c);
		}
	}
}
