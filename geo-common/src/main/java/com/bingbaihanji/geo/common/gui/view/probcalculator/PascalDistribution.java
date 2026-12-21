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

import static com.bingbaihanji.geo.common.gui.view.probcalculator.ProbabilityCalculatorView.nearlyOne;

import com.bingbaihanji.geo.common.kernel.Construction;
import com.bingbaihanji.geo.common.kernel.Kernel;
import com.bingbaihanji.geo.common.kernel.algos.AlgoDependentNumber;
import com.bingbaihanji.geo.common.kernel.algos.AlgoListElement;
import com.bingbaihanji.geo.common.kernel.algos.AlgoSequence;
import com.bingbaihanji.geo.common.kernel.algos.AlgoSequenceRange;
import com.bingbaihanji.geo.common.kernel.arithmetic.ExpressionNode;
import com.bingbaihanji.geo.common.kernel.arithmetic.MyDouble;
import com.bingbaihanji.geo.common.kernel.geos.GeoBoolean;
import com.bingbaihanji.geo.common.kernel.geos.GeoList;
import com.bingbaihanji.geo.common.kernel.geos.GeoNumberValue;
import com.bingbaihanji.geo.common.kernel.geos.GeoNumeric;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoElementND;
import com.bingbaihanji.geo.common.kernel.statistics.AlgoInversePascal;
import com.bingbaihanji.geo.common.kernel.statistics.AlgoPascal;
import com.bingbaihanji.geo.common.plugin.Operation;

public class PascalDistribution extends CachingDiscreteDistribution {

	private final Construction cons;
	private final Kernel kernel;

	/**
	 *
	 * @param cons The construction.
	 */
	public PascalDistribution(Construction cons) {
		this.cons = cons;
		kernel = cons.getKernel();
	}

	@Override
	protected DiscreteProbability createProbability(DistributionParameters parameters) {
		GeoNumberValue nGeo = parameters.at(0);
		GeoNumberValue pGeo = parameters.at(1);

		AlgoInversePascal n2 = new AlgoInversePascal(cons, nGeo, pGeo, new GeoNumeric(cons, nearlyOne));
		cons.removeFromConstructionList(n2);
		GeoElementND n2Geo = n2.getOutput(0);

		AlgoSequenceRange algoSeq =
				new AlgoSequenceRange(cons, new GeoNumeric(cons, 0.0), (GeoNumberValue) n2Geo, null);
		cons.removeFromAlgorithmList(algoSeq);
		GeoList values = (GeoList) algoSeq.getOutput(0);

		GeoNumeric k = new GeoNumeric(cons);
		AlgoListElement algo = new AlgoListElement(cons, values, k);
		cons.removeFromConstructionList(algo);

		AlgoPascal algoPascal = new AlgoPascal(
				cons,
				nGeo,
				pGeo,
				(GeoNumberValue) algo.getOutput(0),
				new GeoBoolean(cons, parameters.isCumulative));
		cons.removeFromConstructionList(algoPascal);

		ExpressionNode nPlusOne =
				new ExpressionNode(kernel, n2Geo, Operation.PLUS, new MyDouble(kernel, 1.0));
		AlgoDependentNumber plusOneAlgo = new AlgoDependentNumber(cons, nPlusOne, false);
		cons.removeFromConstructionList(plusOneAlgo);

		AlgoSequence algoSeq2 = new AlgoSequence(
				cons,
				algoPascal.getOutput(0),
				k,
				new GeoNumeric(cons, 1.0),
				(GeoNumberValue) plusOneAlgo.getOutput(0),
				null);
		cons.removeFromConstructionList(algoSeq2);

		GeoList probs = (GeoList) algoSeq2.getOutput(0);
		return new DiscreteProbability(values, probs);
	}
}
