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
import com.bingbaihanji.geo.common.kernel.statistics.CmdANOVA;
import com.bingbaihanji.geo.common.kernel.statistics.CmdBernoulli;
import com.bingbaihanji.geo.common.kernel.statistics.CmdBinomialDist;
import com.bingbaihanji.geo.common.kernel.statistics.CmdBoxPlot;
import com.bingbaihanji.geo.common.kernel.statistics.CmdCell;
import com.bingbaihanji.geo.common.kernel.statistics.CmdCellRange;
import com.bingbaihanji.geo.common.kernel.statistics.CmdChiSquaredTest;
import com.bingbaihanji.geo.common.kernel.statistics.CmdClasses;
import com.bingbaihanji.geo.common.kernel.statistics.CmdColumn;
import com.bingbaihanji.geo.common.kernel.statistics.CmdColumnName;
import com.bingbaihanji.geo.common.kernel.statistics.CmdContingencyTable;
import com.bingbaihanji.geo.common.kernel.statistics.CmdCovariance;
import com.bingbaihanji.geo.common.kernel.statistics.CmdDotPlot;
import com.bingbaihanji.geo.common.kernel.statistics.CmdErlang;
import com.bingbaihanji.geo.common.kernel.statistics.CmdFillCells;
import com.bingbaihanji.geo.common.kernel.statistics.CmdFillColumn;
import com.bingbaihanji.geo.common.kernel.statistics.CmdFillRow;
import com.bingbaihanji.geo.common.kernel.statistics.CmdFit;
import com.bingbaihanji.geo.common.kernel.statistics.CmdFitExp;
import com.bingbaihanji.geo.common.kernel.statistics.CmdFitGrowth;
import com.bingbaihanji.geo.common.kernel.statistics.CmdFitImplicit;
import com.bingbaihanji.geo.common.kernel.statistics.CmdFitLineX;
import com.bingbaihanji.geo.common.kernel.statistics.CmdFitLineY;
import com.bingbaihanji.geo.common.kernel.statistics.CmdFitLog;
import com.bingbaihanji.geo.common.kernel.statistics.CmdFitLogistic;
import com.bingbaihanji.geo.common.kernel.statistics.CmdFitPoly;
import com.bingbaihanji.geo.common.kernel.statistics.CmdFitPow;
import com.bingbaihanji.geo.common.kernel.statistics.CmdFitSin;
import com.bingbaihanji.geo.common.kernel.statistics.CmdFrequency;
import com.bingbaihanji.geo.common.kernel.statistics.CmdFrequencyPolygon;
import com.bingbaihanji.geo.common.kernel.statistics.CmdFrequencyTable;
import com.bingbaihanji.geo.common.kernel.statistics.CmdGeometricMean;
import com.bingbaihanji.geo.common.kernel.statistics.CmdHarmonicMean;
import com.bingbaihanji.geo.common.kernel.statistics.CmdHistogram;
import com.bingbaihanji.geo.common.kernel.statistics.CmdHistogramRight;
import com.bingbaihanji.geo.common.kernel.statistics.CmdHyperGeometric;
import com.bingbaihanji.geo.common.kernel.statistics.CmdInverseBinomial;
import com.bingbaihanji.geo.common.kernel.statistics.CmdInverseBinomialMinimumTrials;
import com.bingbaihanji.geo.common.kernel.statistics.CmdInverseHyperGeometric;
import com.bingbaihanji.geo.common.kernel.statistics.CmdInverseLogNormal;
import com.bingbaihanji.geo.common.kernel.statistics.CmdInverseLogistic;
import com.bingbaihanji.geo.common.kernel.statistics.CmdInversePascal;
import com.bingbaihanji.geo.common.kernel.statistics.CmdInversePoisson;
import com.bingbaihanji.geo.common.kernel.statistics.CmdInverseRealDistribution1Param;
import com.bingbaihanji.geo.common.kernel.statistics.CmdInverseRealDistribution2Params;
import com.bingbaihanji.geo.common.kernel.statistics.CmdInverseZipf;
import com.bingbaihanji.geo.common.kernel.statistics.CmdLineGraph;
import com.bingbaihanji.geo.common.kernel.statistics.CmdLogNormal;
import com.bingbaihanji.geo.common.kernel.statistics.CmdLogistic;
import com.bingbaihanji.geo.common.kernel.statistics.CmdMAD;
import com.bingbaihanji.geo.common.kernel.statistics.CmdMean;
import com.bingbaihanji.geo.common.kernel.statistics.CmdMeanX;
import com.bingbaihanji.geo.common.kernel.statistics.CmdMeanY;
import com.bingbaihanji.geo.common.kernel.statistics.CmdMedian;
import com.bingbaihanji.geo.common.kernel.statistics.CmdMode;
import com.bingbaihanji.geo.common.kernel.statistics.CmdNormalQuantilePlot;
import com.bingbaihanji.geo.common.kernel.statistics.CmdOrdinalRank;
import com.bingbaihanji.geo.common.kernel.statistics.CmdPMCC;
import com.bingbaihanji.geo.common.kernel.statistics.CmdPascal;
import com.bingbaihanji.geo.common.kernel.statistics.CmdPercentile;
import com.bingbaihanji.geo.common.kernel.statistics.CmdPieChart;
import com.bingbaihanji.geo.common.kernel.statistics.CmdPoisson;
import com.bingbaihanji.geo.common.kernel.statistics.CmdQ1;
import com.bingbaihanji.geo.common.kernel.statistics.CmdQ3;
import com.bingbaihanji.geo.common.kernel.statistics.CmdRSquare;
import com.bingbaihanji.geo.common.kernel.statistics.CmdRandomBinomial;
import com.bingbaihanji.geo.common.kernel.statistics.CmdRandomDiscrete;
import com.bingbaihanji.geo.common.kernel.statistics.CmdRandomElement;
import com.bingbaihanji.geo.common.kernel.statistics.CmdRandomNormal;
import com.bingbaihanji.geo.common.kernel.statistics.CmdRandomPoisson;
import com.bingbaihanji.geo.common.kernel.statistics.CmdRandomPolynomial;
import com.bingbaihanji.geo.common.kernel.statistics.CmdRandomUniform;
import com.bingbaihanji.geo.common.kernel.statistics.CmdRealDistribution1Param;
import com.bingbaihanji.geo.common.kernel.statistics.CmdRealDistribution2Params;
import com.bingbaihanji.geo.common.kernel.statistics.CmdResidualPlot;
import com.bingbaihanji.geo.common.kernel.statistics.CmdRootMeanSquare;
import com.bingbaihanji.geo.common.kernel.statistics.CmdRow;
import com.bingbaihanji.geo.common.kernel.statistics.CmdSD;
import com.bingbaihanji.geo.common.kernel.statistics.CmdSDX;
import com.bingbaihanji.geo.common.kernel.statistics.CmdSDY;
import com.bingbaihanji.geo.common.kernel.statistics.CmdSXX;
import com.bingbaihanji.geo.common.kernel.statistics.CmdSXY;
import com.bingbaihanji.geo.common.kernel.statistics.CmdSYY;
import com.bingbaihanji.geo.common.kernel.statistics.CmdSample;
import com.bingbaihanji.geo.common.kernel.statistics.CmdSampleSD;
import com.bingbaihanji.geo.common.kernel.statistics.CmdSampleSDX;
import com.bingbaihanji.geo.common.kernel.statistics.CmdSampleSDY;
import com.bingbaihanji.geo.common.kernel.statistics.CmdSampleVariance;
import com.bingbaihanji.geo.common.kernel.statistics.CmdShuffle;
import com.bingbaihanji.geo.common.kernel.statistics.CmdSigmaXX;
import com.bingbaihanji.geo.common.kernel.statistics.CmdSigmaXY;
import com.bingbaihanji.geo.common.kernel.statistics.CmdSigmaYY;
import com.bingbaihanji.geo.common.kernel.statistics.CmdSpearman;
import com.bingbaihanji.geo.common.kernel.statistics.CmdStemPlot;
import com.bingbaihanji.geo.common.kernel.statistics.CmdStepGraph;
import com.bingbaihanji.geo.common.kernel.statistics.CmdStickGraph;
import com.bingbaihanji.geo.common.kernel.statistics.CmdSumSquaredErrors;
import com.bingbaihanji.geo.common.kernel.statistics.CmdTMean2Estimate;
import com.bingbaihanji.geo.common.kernel.statistics.CmdTMeanEstimate;
import com.bingbaihanji.geo.common.kernel.statistics.CmdTTest;
import com.bingbaihanji.geo.common.kernel.statistics.CmdTTest2;
import com.bingbaihanji.geo.common.kernel.statistics.CmdTTestPaired;
import com.bingbaihanji.geo.common.kernel.statistics.CmdTableToChart;
import com.bingbaihanji.geo.common.kernel.statistics.CmdTiedRank;
import com.bingbaihanji.geo.common.kernel.statistics.CmdTriangular;
import com.bingbaihanji.geo.common.kernel.statistics.CmdUniform;
import com.bingbaihanji.geo.common.kernel.statistics.CmdVariance;
import com.bingbaihanji.geo.common.kernel.statistics.CmdZMean2Estimate;
import com.bingbaihanji.geo.common.kernel.statistics.CmdZMean2Test;
import com.bingbaihanji.geo.common.kernel.statistics.CmdZMeanEstimate;
import com.bingbaihanji.geo.common.kernel.statistics.CmdZMeanTest;
import com.bingbaihanji.geo.common.kernel.statistics.CmdZProportion2Estimate;
import com.bingbaihanji.geo.common.kernel.statistics.CmdZProportion2Test;
import com.bingbaihanji.geo.common.kernel.statistics.CmdZProportionEstimate;
import com.bingbaihanji.geo.common.kernel.statistics.CmdZProportionTest;
import com.bingbaihanji.geo.common.kernel.statistics.CmdZipf;
import com.bingbaihanji.geo.common.main.settings.ProbabilityCalculatorSettings;

/**
 * Factory for statistical commands.
 * @see CommandProcessorFactory
 */
public class StatsCommandProcessorFactory implements CommandProcessorFactory {
	@Override
	public CommandProcessor getProcessor(Commands command, Kernel kernel) {
		switch (command) {
			case RandomElement:
				return new CmdRandomElement(kernel);
			case RandomPolynomial:
				return new CmdRandomPolynomial(kernel);
			case Classes:
				return new CmdClasses(kernel);
			case OrdinalRank:
				return new CmdOrdinalRank(kernel);
			case TiedRank:
				return new CmdTiedRank(kernel);
			case BoxPlot:
				return new CmdBoxPlot(kernel);
			case Histogram:
				return new CmdHistogram(kernel);
			case HistogramRight:
				return new CmdHistogramRight(kernel);
			case DotPlot:
				return new CmdDotPlot(kernel);
			case StemPlot:
				return new CmdStemPlot(kernel);
			case StickGraph:
				return new CmdStickGraph(kernel);
			case StepGraph:
				return new CmdStepGraph(kernel);
			case LineGraph:
				return new CmdLineGraph(kernel);
			case PieChart:
				return new CmdPieChart(kernel);
			case ResidualPlot:
				return new CmdResidualPlot(kernel);
			case FrequencyPolygon:
				return new CmdFrequencyPolygon(kernel);
			case NormalQuantilePlot:
				return new CmdNormalQuantilePlot(kernel);
			case FrequencyTable:
				return new CmdFrequencyTable(kernel);
			case ContingencyTable:
				return new CmdContingencyTable(kernel);
			case Mean:
			case mean:
				return new CmdMean(kernel);
			case var:
			case Variance:
				return new CmdVariance(kernel);
			case stdevp:
			case SD:
				return new CmdSD(kernel);
			case MAD:
			case mad:
				return new CmdMAD(kernel);
			case SampleVariance:
				return new CmdSampleVariance(kernel);
			case stdev:
			case SampleSD:
				return new CmdSampleSD(kernel);
			case Median:
				return new CmdMedian(kernel);
			case Q1:
			case Quartile1:
				return new CmdQ1(kernel);
			case Q3:
			case Quartile3:
				return new CmdQ3(kernel);
			case Mode:
				return new CmdMode(kernel);
			case SigmaXX:
				return new CmdSigmaXX(kernel);
			case SigmaXY:
				return new CmdSigmaXY(kernel);
			case SigmaYY:
				return new CmdSigmaYY(kernel);
			case cov:
			case Covariance:
				return new CmdCovariance(kernel);
			case SXY:
			case Sxy:
				return new CmdSXY(kernel);
			case SXX:
			case Sxx:
				return new CmdSXX(kernel);
			case SYY:
			case Syy:
				return new CmdSYY(kernel);
			case MeanX:
				return new CmdMeanX(kernel);
			case MeanY:
				return new CmdMeanY(kernel);

			case CorrelationCoefficient:
			case PMCC:
				return new CmdPMCC(kernel);

			case SampleSDX:
				return new CmdSampleSDX(kernel);
			case SampleSDY:
				return new CmdSampleSDY(kernel);
			case SDX:
				return new CmdSDX(kernel);
			case SDY:
				return new CmdSDY(kernel);

			case FitLine:
			case FitLineY:
				return new CmdFitLineY(kernel);

			case FitLineX:
				return new CmdFitLineX(kernel);
			case FitPoly:
				return new CmdFitPoly(kernel);
			case FitExp:
				return new CmdFitExp(kernel);
			case FitLog:
				return new CmdFitLog(kernel);
			case FitPow:
				return new CmdFitPow(kernel);
			case Fit:
				return new CmdFit(kernel);
			case FitImplicit:
				return new CmdFitImplicit(kernel);
			case FitGrowth:
				return new CmdFitGrowth(kernel);
			case FitSin:
				return new CmdFitSin(kernel);
			case FitLogistic:
				return new CmdFitLogistic(kernel);
			case SumSquaredErrors:
				return new CmdSumSquaredErrors(kernel);
			case RSquare:
				return new CmdRSquare(kernel);
			case Sample:
				return new CmdSample(kernel);
			case Shuffle:
				return new CmdShuffle(kernel);
			case Spearman:
				return new CmdSpearman(kernel);
			case TTest:
				return new CmdTTest(kernel);
			case TTestPaired:
				return new CmdTTestPaired(kernel);
			case TTest2:
				return new CmdTTest2(kernel);
			case TMeanEstimate:
				return new CmdTMeanEstimate(kernel);
			case TMean2Estimate:
				return new CmdTMean2Estimate(kernel);
			case ChiSquaredTest:
				return new CmdChiSquaredTest(kernel);
			case ANOVA:
				return new CmdANOVA(kernel);
			case Percentile:
				return new CmdPercentile(kernel);
			case GeometricMean:
				return new CmdGeometricMean(kernel);
			case HarmonicMean:
				return new CmdHarmonicMean(kernel);
			case RootMeanSquare:
				return new CmdRootMeanSquare(kernel);
			case RandomDiscrete:
				return new CmdRandomDiscrete(kernel);
			case RandomNormal:
				return new CmdRandomNormal(kernel);
			case RandomUniform:
				return new CmdRandomUniform(kernel);
			case RandomBinomial:
				return new CmdRandomBinomial(kernel);
			case RandomPoisson:
				return new CmdRandomPoisson(kernel);
			case LogNormal:
				return new CmdLogNormal(kernel);
			case InverseLogNormal:
				return new CmdInverseLogNormal(kernel);
			case Logistic:
				return new CmdLogistic(kernel);
			case InverseLogistic:
				return new CmdInverseLogistic(kernel);
			case BinomialDist:
				return new CmdBinomialDist(kernel);
			case Bernoulli:
				return new CmdBernoulli(kernel);
			case InverseBinomial:
				return new CmdInverseBinomial(kernel);
			case InverseBinomialMinimumTrials:
				return new CmdInverseBinomialMinimumTrials(kernel);
			case Normal:
			case Gamma:
			case BetaDist:
			case FDistribution:
			case Cauchy:
			case Weibull:
				return new CmdRealDistribution2Params(
						kernel, ProbabilityCalculatorSettings.Dist.forCommand(command));
			case InverseNormal:
			case InverseBeta:
			case InverseGamma:
			case InverseFDistribution:
			case InverseCauchy:
			case InverseWeibull:
				return new CmdInverseRealDistribution2Params(
						kernel, ProbabilityCalculatorSettings.Dist.forInverse(command));
			case TDistribution:
			case Exponential:
			case ChiSquared:
				return new CmdRealDistribution1Param(
						kernel, ProbabilityCalculatorSettings.Dist.forCommand(command));
			case InverseExponential:
			case InverseChiSquared:
			case InverseTDistribution:
				return new CmdInverseRealDistribution1Param(
						kernel, ProbabilityCalculatorSettings.Dist.forInverse(command));
			case HyperGeometric:
				return new CmdHyperGeometric(kernel);
			case InverseHyperGeometric:
				return new CmdInverseHyperGeometric(kernel);
			case Pascal:
				return new CmdPascal(kernel);
			case InversePascal:
				return new CmdInversePascal(kernel);
			case Poisson:
				return new CmdPoisson(kernel);
			case InversePoisson:
				return new CmdInversePoisson(kernel);
			case Zipf:
				return new CmdZipf(kernel);
			case InverseZipf:
				return new CmdInverseZipf(kernel);
			case Triangular:
				return new CmdTriangular(kernel);
			case Uniform:
				return new CmdUniform(kernel);
			case Erlang:
				return new CmdErlang(kernel);
			case CellRange:
				return new CmdCellRange(kernel); // cell range for spreadsheet
			// like A1:A5
			case Row:
				return new CmdRow(kernel);
			case Column:
				return new CmdColumn(kernel);
			case ColumnName:
				return new CmdColumnName(kernel);
			case FillRow:
				return new CmdFillRow(kernel);
			case FillColumn:
				return new CmdFillColumn(kernel);
			case FillCells:
				return new CmdFillCells(kernel);
			case Cell:
				return new CmdCell(kernel);

			case Frequency:
				return new CmdFrequency(kernel);
			case ZProportionTest:
				return new CmdZProportionTest(kernel);
			case ZProportion2Test:
				return new CmdZProportion2Test(kernel);
			case ZProportionEstimate:
				return new CmdZProportionEstimate(kernel);
			case ZProportion2Estimate:
				return new CmdZProportion2Estimate(kernel);
			case ZMeanEstimate:
				return new CmdZMeanEstimate(kernel);
			case ZMean2Estimate:
				return new CmdZMean2Estimate(kernel);
			case ZMeanTest:
				return new CmdZMeanTest(kernel);
			case ZMean2Test:
				return new CmdZMean2Test(kernel);

			case BarChart:
				return new CmdBarChart(kernel);
			case TableToChart:
				return new CmdTableToChart(kernel);
			default:
				break;
		}
		return null;
	}
}
