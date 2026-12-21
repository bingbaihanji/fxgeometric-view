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

package com.bingbaihanji.geo.common.gui.view.probcalculator;

import com.bingbaihanji.geo.common.kernel.Construction;
import com.bingbaihanji.geo.common.kernel.algos.AlgoListElement;
import com.bingbaihanji.geo.common.kernel.algos.AlgoSequence;
import com.bingbaihanji.geo.common.kernel.algos.AlgoSequenceRange;
import com.bingbaihanji.geo.common.kernel.geos.GeoBoolean;
import com.bingbaihanji.geo.common.kernel.geos.GeoList;
import com.bingbaihanji.geo.common.kernel.geos.GeoNumberValue;
import com.bingbaihanji.geo.common.kernel.geos.GeoNumeric;
import com.bingbaihanji.geo.common.kernel.statistics.AlgoHyperGeometric;

public class HyperGeometricProbability extends CachingDiscreteDistribution {

	private final Construction cons;

	/**
	 *
	 * @param cons The construction.
	 */
	public HyperGeometricProbability(Construction cons) {
		this.cons = cons;
	}

	@Override
	protected DiscreteProbability createProbability(DistributionParameters parameters) {
		GeoNumberValue pGeo = parameters.at(0);
		GeoNumberValue nGeo = parameters.at(1);
		GeoNumberValue sGeo = parameters.at(2);

		double p = pGeo.getDouble(); // population size
		double n = nGeo.getDouble(); // n
		double s = sGeo.getDouble(); // sample size

		// ================================================
		// interval bounds:
		// [ max(0, n + s - p) , min(n, s) ]
		// =================================================

		double lowBound = Math.max(0, n + s - p);
		double highBound = Math.min(n, s);

		GeoNumeric lowGeo = new GeoNumeric(cons, lowBound);
		GeoNumeric highGeo = new GeoNumeric(cons, highBound);

		GeoNumeric k = new GeoNumeric(cons);
		AlgoSequenceRange algoSeq = new AlgoSequenceRange(cons, lowGeo, highGeo, null);
		cons.removeFromAlgorithmList(algoSeq);
		GeoList values = (GeoList) algoSeq.getOutput(0);

		AlgoListElement algo = new AlgoListElement(cons, values, k);
		cons.removeFromConstructionList(algo);

		AlgoHyperGeometric hyperGeometric = new AlgoHyperGeometric(
				cons,
				pGeo,
				nGeo,
				sGeo,
				(GeoNumberValue) algo.getOutput(0),
				new GeoBoolean(cons, parameters.isCumulative));
		cons.removeFromConstructionList(hyperGeometric);

		double length = highBound - lowBound + 1;
		GeoNumeric lengthGeo = new GeoNumeric(cons, length);
		AlgoSequence algoSeq2 = new AlgoSequence(
				cons, hyperGeometric.getOutput(0), k, new GeoNumeric(cons, 1.0), lengthGeo, null);
		cons.removeFromConstructionList(algoSeq2);
		GeoList probs = (GeoList) algoSeq2.getOutput(0);
		return new DiscreteProbability(values, probs);
	}
}
