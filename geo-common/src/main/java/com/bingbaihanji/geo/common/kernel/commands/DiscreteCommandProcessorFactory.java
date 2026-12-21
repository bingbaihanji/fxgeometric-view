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
import com.bingbaihanji.geo.common.kernel.barycentric.CmdBarycenter;
import com.bingbaihanji.geo.common.kernel.barycentric.CmdCubic;
import com.bingbaihanji.geo.common.kernel.barycentric.CmdKimberling;
import com.bingbaihanji.geo.common.kernel.barycentric.CmdTriangleCurve;
import com.bingbaihanji.geo.common.kernel.barycentric.CmdTrilinear;
import com.bingbaihanji.geo.common.kernel.discrete.CmdConvexHull;
import com.bingbaihanji.geo.common.kernel.discrete.CmdDelauneyTriangulation;
import com.bingbaihanji.geo.common.kernel.discrete.CmdHull;
import com.bingbaihanji.geo.common.kernel.discrete.CmdMinimumSpanningTree;
import com.bingbaihanji.geo.common.kernel.discrete.CmdShortestDistance;
import com.bingbaihanji.geo.common.kernel.discrete.CmdTravelingSalesman;
import com.bingbaihanji.geo.common.kernel.discrete.CmdVoronoi;

/**
 * Factory for discrete math commands.
 * @see CommandProcessorFactory
 */
public class DiscreteCommandProcessorFactory implements CommandProcessorFactory {
	@Override
	public CommandProcessor getProcessor(Commands command, Kernel kernel) {
		switch (command) {
			case TriangleCenter:
				return new CmdKimberling(kernel);
			case Barycenter:
				return new CmdBarycenter(kernel);
			case Trilinear:
				return new CmdTrilinear(kernel);
			case Cubic:
				return new CmdCubic(kernel);
			case TriangleCurve:
				return new CmdTriangleCurve(kernel);

			case Voronoi:
				return new CmdVoronoi(kernel);
			case Hull:
				return new CmdHull(kernel);
			case ConvexHull:
				return new CmdConvexHull(kernel);
			case MinimumSpanningTree:
				return new CmdMinimumSpanningTree(kernel);
			case DelaunayTriangulation:
			case DelauneyTriangulation:
				return new CmdDelauneyTriangulation(kernel);
			case TravelingSalesman:
				return new CmdTravelingSalesman(kernel);
			case ShortestDistance:
				return new CmdShortestDistance(kernel);
			default:
				break;
		}
		return null;
	}
}
