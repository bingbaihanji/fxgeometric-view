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
import com.bingbaihanji.geo.common.kernel.algos.AlgoIntervalMidpoint;
import com.bingbaihanji.geo.common.kernel.arithmetic.Command;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.GeoFunction;
import com.bingbaihanji.geo.common.kernel.geos.GeoPoint;
import com.bingbaihanji.geo.common.kernel.geos.GeoSegment;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoConicND;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoPointND;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoSegmentND;
import com.bingbaihanji.geo.common.main.MyError;

/**
 * Midpoint[ &lt;GeoConic&gt; ]
 *
 * Midpoint[ &lt;GeoPoint&gt;, &lt;GeoPoint&gt; ]
 */
public class CmdMidpoint extends CommandProcessor {
	/**
	 * Create new command processor
	 *
	 * @param kernel
	 *            kernel
	 */
	public CmdMidpoint(Kernel kernel) {
		super(kernel);
	}

	@Override
	public GeoElement[] process(Command c, EvalInfo info) throws MyError {
		int n = c.getArgumentNumber();
		boolean[] ok = new boolean[n];
		GeoElement[] arg;

		switch (n) {
			case 1:
				arg = resArgs(c, info);
				return process1(c, arg[0]);

			case 2:
				arg = resArgs(c, info);
				if ((ok[0] = arg[0].isGeoPoint()) && (ok[1] = arg[1].isGeoPoint())) {
					return twoPoints(c.getLabel(), (GeoPointND) arg[0], (GeoPointND) arg[1]);
				}
				throw argErr(c, getBadArg(ok, arg));

			default:
				throw argNumErr(c);
		}
	}

	/**
	 *
	 * @param label
	 *            label
	 * @param segment
	 *            segment
	 * @return midpoint for segment
	 */
	protected GeoElement[] segment(String label, GeoSegmentND segment) {
		GeoElement mp = getAlgoDispatcher().midpoint((GeoSegment) segment);
		mp.setLabel(label);
		GeoElement[] ret = {mp};
		return ret;
	}

	/**
	 * process when 1 arg
	 *
	 * @param c
	 *            command
	 * @param arg
	 *            single argument
	 * @return result
	 * @throws MyError
	 *             when argument type is wrong
	 */
	protected GeoElement[] process1(Command c, GeoElement arg) throws MyError {
		if (arg.isGeoConic()) {
			return conic(c.getLabel(), (GeoConicND) arg);
		} else if (arg.isGeoSegment()) {
			return segment(c.getLabel(), (GeoSegmentND) arg);
		} else if (arg.isGeoFunctionBoolean()) {
			AlgoIntervalMidpoint algo = new AlgoIntervalMidpoint(cons, (GeoFunction) arg);
			algo.getResult().setLabel(c.getLabel());
			GeoElement[] ret = {algo.getResult()};
			return ret;
		} else {
			throw argErr(c, arg);
		}
	}

	/**
	 *
	 * @param label
	 *            label
	 * @param conic
	 *            conic
	 * @return midpoint for conic
	 */
	protected GeoElement[] conic(String label, GeoConicND conic) {
		GeoElement[] ret = {(GeoElement) getAlgoDispatcher().center(label, conic)};
		return ret;
	}

	/**
	 *
	 * @param label
	 *            label
	 * @param p1
	 *            first point
	 * @param p2
	 *            second point
	 * @return midpoint for two points
	 */
	protected GeoElement[] twoPoints(String label, GeoPointND p1, GeoPointND p2) {
		GeoElement[] ret = {getAlgoDispatcher().midpoint(label, (GeoPoint) p1, (GeoPoint) p2)};
		return ret;
	}
}
