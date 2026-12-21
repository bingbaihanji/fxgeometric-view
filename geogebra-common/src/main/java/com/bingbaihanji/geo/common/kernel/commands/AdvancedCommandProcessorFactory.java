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
import com.bingbaihanji.geo.common.kernel.advanced.CmdAffineRatio;
import com.bingbaihanji.geo.common.kernel.advanced.CmdApplyMatrix;
import com.bingbaihanji.geo.common.kernel.advanced.CmdAsymptote;
import com.bingbaihanji.geo.common.kernel.advanced.CmdAttachCopyToView;
import com.bingbaihanji.geo.common.kernel.advanced.CmdAxes;
import com.bingbaihanji.geo.common.kernel.advanced.CmdAxis;
import com.bingbaihanji.geo.common.kernel.advanced.CmdAxisLength;
import com.bingbaihanji.geo.common.kernel.advanced.CmdAxisStepX;
import com.bingbaihanji.geo.common.kernel.advanced.CmdCentroid;
import com.bingbaihanji.geo.common.kernel.advanced.CmdClosestPoint;
import com.bingbaihanji.geo.common.kernel.advanced.CmdCommonDenominator;
import com.bingbaihanji.geo.common.kernel.advanced.CmdComplexRoot;
import com.bingbaihanji.geo.common.kernel.advanced.CmdConstructionStep;
import com.bingbaihanji.geo.common.kernel.advanced.CmdContinuedFraction;
import com.bingbaihanji.geo.common.kernel.advanced.CmdCrossRatio;
import com.bingbaihanji.geo.common.kernel.advanced.CmdCurvature;
import com.bingbaihanji.geo.common.kernel.advanced.CmdCurvatureVector;
import com.bingbaihanji.geo.common.kernel.advanced.CmdDeterminant;
import com.bingbaihanji.geo.common.kernel.advanced.CmdDimension;
import com.bingbaihanji.geo.common.kernel.advanced.CmdDirectrix;
import com.bingbaihanji.geo.common.kernel.advanced.CmdDivision;
import com.bingbaihanji.geo.common.kernel.advanced.CmdDivisorsList;
import com.bingbaihanji.geo.common.kernel.advanced.CmdDivisorsOrDivisorsSum;
import com.bingbaihanji.geo.common.kernel.advanced.CmdDynamicCoordinates;
import com.bingbaihanji.geo.common.kernel.advanced.CmdEccentricity;
import com.bingbaihanji.geo.common.kernel.advanced.CmdExcentricity;
import com.bingbaihanji.geo.common.kernel.advanced.CmdFactors;
import com.bingbaihanji.geo.common.kernel.advanced.CmdFinancialFV;
import com.bingbaihanji.geo.common.kernel.advanced.CmdFinancialNper;
import com.bingbaihanji.geo.common.kernel.advanced.CmdFinancialPV;
import com.bingbaihanji.geo.common.kernel.advanced.CmdFinancialPmt;
import com.bingbaihanji.geo.common.kernel.advanced.CmdFinancialRate;
import com.bingbaihanji.geo.common.kernel.advanced.CmdFlatten;
import com.bingbaihanji.geo.common.kernel.advanced.CmdFromBase;
import com.bingbaihanji.geo.common.kernel.advanced.CmdIdentity;
import com.bingbaihanji.geo.common.kernel.advanced.CmdImplicitPoly;
import com.bingbaihanji.geo.common.kernel.advanced.CmdImplicitSurface;
import com.bingbaihanji.geo.common.kernel.advanced.CmdIncircle;
import com.bingbaihanji.geo.common.kernel.advanced.CmdIndexOf;
import com.bingbaihanji.geo.common.kernel.advanced.CmdInsert;
import com.bingbaihanji.geo.common.kernel.advanced.CmdIntersectPath;
import com.bingbaihanji.geo.common.kernel.advanced.CmdIntersection;
import com.bingbaihanji.geo.common.kernel.advanced.CmdInvert;
import com.bingbaihanji.geo.common.kernel.advanced.CmdIsInRegion;
import com.bingbaihanji.geo.common.kernel.advanced.CmdIsPrime;
import com.bingbaihanji.geo.common.kernel.advanced.CmdIteration;
import com.bingbaihanji.geo.common.kernel.advanced.CmdIterationList;
import com.bingbaihanji.geo.common.kernel.advanced.CmdLeftRightSide;
import com.bingbaihanji.geo.common.kernel.advanced.CmdMatrixRank;
import com.bingbaihanji.geo.common.kernel.advanced.CmdMaximize;
import com.bingbaihanji.geo.common.kernel.advanced.CmdMinimize;
import com.bingbaihanji.geo.common.kernel.advanced.CmdNSolveODE;
import com.bingbaihanji.geo.common.kernel.advanced.CmdNumeratorDenominator;
import com.bingbaihanji.geo.common.kernel.advanced.CmdOrdinal;
import com.bingbaihanji.geo.common.kernel.advanced.CmdOsculatingCircle;
import com.bingbaihanji.geo.common.kernel.advanced.CmdParameter;
import com.bingbaihanji.geo.common.kernel.advanced.CmdPathParameter;
import com.bingbaihanji.geo.common.kernel.advanced.CmdPolar;
import com.bingbaihanji.geo.common.kernel.advanced.CmdPrimeFactors;
import com.bingbaihanji.geo.common.kernel.advanced.CmdReducedRowEchelonForm;
import com.bingbaihanji.geo.common.kernel.advanced.CmdRootList;
import com.bingbaihanji.geo.common.kernel.advanced.CmdRoots;
import com.bingbaihanji.geo.common.kernel.advanced.CmdRotateText;
import com.bingbaihanji.geo.common.kernel.advanced.CmdScientificText;
import com.bingbaihanji.geo.common.kernel.advanced.CmdSelectedElement;
import com.bingbaihanji.geo.common.kernel.advanced.CmdSelectedIndex;
import com.bingbaihanji.geo.common.kernel.advanced.CmdSetConstructionStep;
import com.bingbaihanji.geo.common.kernel.advanced.CmdSlopeField;
import com.bingbaihanji.geo.common.kernel.advanced.CmdTaylorSeries;
import com.bingbaihanji.geo.common.kernel.advanced.CmdToBase;
import com.bingbaihanji.geo.common.kernel.advanced.CmdToComplexPolar;
import com.bingbaihanji.geo.common.kernel.advanced.CmdTranspose;
import com.bingbaihanji.geo.common.kernel.advanced.CmdUnion;
import com.bingbaihanji.geo.common.kernel.advanced.CmdUnique;
import com.bingbaihanji.geo.common.kernel.advanced.CmdVerticalText;
import com.bingbaihanji.geo.common.kernel.advanced.CmdZip;
import com.bingbaihanji.geo.common.main.PreviewFeature;

/**
 * Factory for command processors that are not used very often
 * (so they can be loaded asynchronously) but do not fit
 * any specific category (stats, CAS, discrete).
 * @see CommandProcessorFactory
 */
public class AdvancedCommandProcessorFactory implements CommandProcessorFactory {

	@Override
	public CommandProcessor getProcessor(Commands command, Kernel kernel) {
		switch (command) {
			// advanced

			case Factors:
				return new CmdFactors(kernel);
			case IntersectPath:
			case IntersectionPaths: // deprecated
			case IntersectRegion: // deprecated
				return new CmdIntersectPath(kernel);

			case Difference:
				return new CmdDifference(kernel);

			case TaylorPolynomial:
			case TaylorSeries:
				return new CmdTaylorSeries(kernel);
			case SecondAxis:
			case MinorAxis:
				return new CmdAxis(kernel, 1);
			case SemiMinorAxisLength:
			case SecondAxisLength:
				return new CmdAxisLength(kernel, 1);

			case Directrix:
				return new CmdDirectrix(kernel);
			case Numerator:
				return new CmdNumeratorDenominator(kernel, command);
			case Denominator:
				return new CmdNumeratorDenominator(kernel, command);
			case ComplexRoot:
				return new CmdComplexRoot(kernel);
			case SlopeField:
				return new CmdSlopeField(kernel);
			case Iteration:
				return new CmdIteration(kernel);
			case PathParameter:
				return new CmdPathParameter(kernel);
			case Asymptote:
				return new CmdAsymptote(kernel);
			case CurvatureVector:
				return new CmdCurvatureVector(kernel);
			case Curvature:
				return new CmdCurvature(kernel);
			case OsculatingCircle:
				return new CmdOsculatingCircle(kernel);
			case IterationList:
				return new CmdIterationList(kernel);
			case RootList:
				return new CmdRootList(kernel);
			case ImplicitCurve:
				return new CmdImplicitPoly(kernel);
			case ImplicitSurface:
				return !PreviewFeature.isAvailable(PreviewFeature.IMPLICIT_SURFACES)
						? null
						: new CmdImplicitSurface(kernel);
			case Roots:
				return new CmdRoots(kernel);
			case AffineRatio:
				return new CmdAffineRatio(kernel);
			case CrossRatio:
				return new CmdCrossRatio(kernel);
			case ClosestPoint:
				return new CmdClosestPoint(kernel);
			case IsInRegion:
				return new CmdIsInRegion(kernel);
			case PrimeFactors:
				return new CmdPrimeFactors(kernel);
			case Union:
				return new CmdUnion(kernel);
			case ScientificText:
				return new CmdScientificText(kernel);
			case VerticalText:
				return new CmdVerticalText(kernel);
			case RotateText:
				return new CmdRotateText(kernel);
			case Ordinal:
				return new CmdOrdinal(kernel);
			case Parameter:
				return new CmdParameter(kernel);
			case Incircle:
				return new CmdIncircle(kernel);
			case SelectedElement:
				return new CmdSelectedElement(kernel);
			case SelectedIndex:
				return new CmdSelectedIndex(kernel);
			case Unique:
				return new CmdUnique(kernel);
			case Zip:
				return new CmdZip(kernel);
			case Intersection:
				return new CmdIntersection(kernel);
			case PointList:
				return new CmdPointList(kernel);
			case ApplyMatrix:
				return new CmdApplyMatrix(kernel);
			case NInvert:
				return new CmdInvert(kernel, true);
			case Invert:
				return new CmdInvert(
						kernel, !kernel.getApplication().getSettings().getCasSettings().isEnabled());
			case Transpose:
				return new CmdTranspose(kernel);
			case ReducedRowEchelonForm:
				return new CmdReducedRowEchelonForm(kernel);
			case Determinant:
				return new CmdDeterminant(kernel);
			// case MatrixPlot:
			// return new CmdMatrixPlot(kernel);
			case Identity:
				return new CmdIdentity(kernel);
			case Centroid:
				return new CmdCentroid(kernel);

			case MajorAxis:
			case FirstAxis:
				return new CmdAxis(kernel, 0);

			case SemiMajorAxisLength:
			case FirstAxisLength:
				return new CmdAxisLength(kernel, 0);

			case AxisStepX:
				return new CmdAxisStepX(kernel, 0);
			case AxisStepY:
				return new CmdAxisStepX(kernel, 1);
			case ConstructionStep:
				return new CmdConstructionStep(kernel);
			case SetConstructionStep:
				return new CmdSetConstructionStep(kernel);
			case Polar:
				return new CmdPolar(kernel);

			case LinearEccentricity:
			case Excentricity:
				return new CmdExcentricity(kernel);

			case Eccentricity:
				return new CmdEccentricity(kernel);
			case Axes:
				return new CmdAxes(kernel);
			case IndexOf:
				return new CmdIndexOf(kernel);
			case Flatten:
				return new CmdFlatten(kernel);
			case Insert:
				return new CmdInsert(kernel);
			case DynamicCoordinates:
				return new CmdDynamicCoordinates(kernel);
			case Maximize:
				return new CmdMaximize(kernel);
			case Minimize:
				return new CmdMinimize(kernel);
			case ToBase:
				return new CmdToBase(kernel);
			case FromBase:
				return new CmdFromBase(kernel);
			case ContinuedFraction:
				return new CmdContinuedFraction(kernel);
			case AttachCopyToView:
				return new CmdAttachCopyToView(kernel);
			case Divisors:
				return new CmdDivisorsOrDivisorsSum(kernel, false);
			case DivisorsSum:
				return new CmdDivisorsOrDivisorsSum(kernel, true);
			case Dimension:
				return new CmdDimension(kernel);
			case DivisorsList:
				return new CmdDivisorsList(kernel);
			case IsPrime:
				return new CmdIsPrime(kernel);
			case LeftSide:
				return new CmdLeftRightSide(kernel, true);
			case RightSide:
				return new CmdLeftRightSide(kernel, false);
			case Division:
				return new CmdDivision(kernel);
			case MatrixRank:
				return new CmdMatrixRank(kernel);
			case CommonDenominator:
				return new CmdCommonDenominator(kernel);
			case ToPoint:
				return new CmdToComplexPolar(kernel, Kernel.COORD_CARTESIAN);
			case ToComplex:
				return new CmdToComplexPolar(kernel, Kernel.COORD_COMPLEX);
			case ToPolar:
				return new CmdToComplexPolar(kernel, Kernel.COORD_POLAR);
			case NSolveODE:
				return new CmdNSolveODE(kernel);
			case Rate:
				return new CmdFinancialRate(kernel);
			case Periods:
				return new CmdFinancialNper(kernel);
			case Payment:
				return new CmdFinancialPmt(kernel);
			case PresentValue:
				return new CmdFinancialPV(kernel);
			case FutureValue:
				return new CmdFinancialFV(kernel);
			case SVD:
				return new CmdSVD(kernel);
			case IsVertexForm:
				return new CmdIsVertexForm(kernel);
			case ReplaceAll:
				return new CmdReplaceAll(kernel);
			case Split:
				return new CmdSplit(kernel);
			default:
				break;
		}
		return null;
	}
}
