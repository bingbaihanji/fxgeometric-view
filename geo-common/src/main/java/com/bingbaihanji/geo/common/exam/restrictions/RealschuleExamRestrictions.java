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

package com.bingbaihanji.geo.common.exam.restrictions;

import static com.bingbaihanji.geo.common.SuiteSubApp.CAS;
import static com.bingbaihanji.geo.common.SuiteSubApp.G3D;
import static com.bingbaihanji.geo.common.SuiteSubApp.GEOMETRY;
import static com.bingbaihanji.geo.common.SuiteSubApp.GRAPHING;
import static com.bingbaihanji.geo.common.SuiteSubApp.PROBABILITY;
import static com.bingbaihanji.geo.common.SuiteSubApp.SCIENTIFIC;
import static com.bingbaihanji.geo.common.contextmenu.TableValuesContextMenuItem.Item.Regression;
import static com.bingbaihanji.geo.common.exam.restrictions.visibility.VisibilityRestriction.Effect.HIDE;
import static com.bingbaihanji.geo.common.exam.restrictions.visibility.VisibilityRestriction.Effect.IGNORE;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.AffineRatio;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Angle;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.AngleBisector;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Arc;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.AreCollinear;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.AreConcurrent;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.AreConcyclic;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.AreCongruent;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.AreEqual;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.AreParallel;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.ArePerpendicular;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Area;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Assume;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Asymptote;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Axes;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Barycenter;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Bottom;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.CFactor;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.CIFactor;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.CSolutions;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.CSolve;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Center;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Centroid;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.CharacteristicPolynomial;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Circle;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.CircularArc;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.CircularSector;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.CircumcircularArc;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.CircumcircularSector;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Circumference;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.ClosestPoint;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.ClosestPointRegion;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Coefficients;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.CommonDenominator;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.CompleteSquare;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Cone;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.ConeInfinite;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Conic;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.ConjugateDiameter;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Cross;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.CrossRatio;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Cube;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Cubic;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Cylinder;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.CylinderInfinite;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Degree;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Dilate;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Direction;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Directrix;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Distance;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Div;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Division;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Dodecahedron;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Dot;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Eccentricity;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Eigenvectors;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Eliminate;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Ellipse;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Ends;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Envelope;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Expand;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.ExtendedGCD;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Factor;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Factors;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Focus;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Function;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.GroebnerDegRevLex;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.GroebnerLex;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.GroebnerLexDeg;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Height;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Hyperbola;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.IFactor;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Icosahedron;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.ImplicitDerivative;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Incircle;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.IntegralSymbolic;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.IntersectConic;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.IntersectPath;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.InverseLaplace;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.IsTangent;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.IsVertexForm;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.JordanDiagonalization;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.LUDecomposition;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Laplace;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Length;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Limit;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.LimitAbove;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.LimitBelow;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Line;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.LinearEccentricity;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Locus;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.LocusEquation;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.MajorAxis;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Midpoint;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.MinimalPolynomial;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.MinorAxis;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.MixedNumber;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Mod;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.ModularExponent;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.NSolutions;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.NSolve;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Net;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.NextPrime;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Numeric;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Octahedron;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.OrthogonalPlane;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.OsculatingCircle;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Parabola;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Parameter;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.ParametricDerivative;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.PartialFractions;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Perimeter;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.PerpendicularBisector;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.PerpendicularLine;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.PerpendicularVector;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Plane;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.PlaneBisector;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.PlotSolve;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Polar;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Polygon;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Polyline;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Polynomial;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.PreviousPrime;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Prism;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Prove;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.ProveDetails;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Pyramid;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.QRDecomposition;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.QuadricSide;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Radius;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Rationalize;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Reflect;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Relation;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.RemovableDiscontinuity;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.RigidPolygon;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Rotate;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Sector;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Segment;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.SemiMajorAxisLength;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.SemiMinorAxisLength;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Semicircle;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Shear;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Simplify;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Slope;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Solutions;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Solve;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.SolveCubic;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.SolveODE;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.SolveQuartic;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Sphere;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Stretch;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Substitute;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.SurdText;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Surface;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Tangent;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.TaylorPolynomial;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Tetrahedron;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.ToExponential;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Top;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Translate;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.TriangleCenter;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.TriangleCurve;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.TrigCombine;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.TrigExpand;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.TrigSimplify;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Trilinear;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.UnitPerpendicularVector;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.UnitVector;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Vertex;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Volume;
import static com.bingbaihanji.geo.common.plugin.Operation.ALT;
import static com.bingbaihanji.geo.common.plugin.Operation.ARG;

import java.util.Map;
import java.util.Set;

import com.bingbaihanji.geo.common.contextmenu.ContextMenuItemFilter;
import com.bingbaihanji.geo.common.euclidian.EuclidianConstants;
import com.bingbaihanji.geo.common.euclidian.EuclidianView;
import com.bingbaihanji.geo.common.exam.restrictions.realschule.RealschuleAlgebraOutputFilter;
import com.bingbaihanji.geo.common.exam.restrictions.realschule.RealschuleEquationBehaviour;
import com.bingbaihanji.geo.common.exam.restrictions.visibility.VisibilityRestriction;
import com.bingbaihanji.geo.common.gui.toolcategorization.ToolCollectionFilter;
import com.bingbaihanji.geo.common.gui.toolcategorization.impl.ToolCollectionSetFilter;
import com.bingbaihanji.geo.common.kernel.ConstructionDefaults;
import com.bingbaihanji.geo.common.kernel.EquationBehaviour;
import com.bingbaihanji.geo.common.kernel.Kernel;
import com.bingbaihanji.geo.common.kernel.arithmetic.Command;
import com.bingbaihanji.geo.common.kernel.arithmetic.EquationValue;
import com.bingbaihanji.geo.common.kernel.arithmetic.filter.ExpressionFilter;
import com.bingbaihanji.geo.common.kernel.arithmetic.filter.OperationFilter;
import com.bingbaihanji.geo.common.kernel.arithmetic.filter.graphing.GraphingExpressionFilterFactory;
import com.bingbaihanji.geo.common.kernel.commands.CommandProcessor;
import com.bingbaihanji.geo.common.kernel.commands.Commands;
import com.bingbaihanji.geo.common.kernel.commands.filter.CommandArgumentFilter;
import com.bingbaihanji.geo.common.kernel.commands.filter.ExamCommandArgumentFilter;
import com.bingbaihanji.geo.common.kernel.commands.selector.CommandFilter;
import com.bingbaihanji.geo.common.kernel.commands.selector.CommandNameFilter;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoPointND;
import com.bingbaihanji.geo.common.main.MyError;
import com.bingbaihanji.geo.common.main.settings.EuclidianSettings;
import com.bingbaihanji.geo.common.main.settings.Settings;
import com.bingbaihanji.geo.common.main.syntax.Syntax;
import com.bingbaihanji.geo.common.main.syntax.suggestionfilter.LineSelectorSyntaxFilter;
import com.bingbaihanji.geo.common.main.syntax.suggestionfilter.SyntaxFilter;
import com.bingbaihanji.geo.common.plugin.EuclidianStyleConstants;
import com.bingbaihanji.geo.common.plugin.Operation;
import com.bingbaihanji.geo.common.properties.PropertyKey;
import com.bingbaihanji.geo.common.properties.impl.objects.LinearEquationFormProperty;
import com.bingbaihanji.geo.common.properties.impl.objects.QuadraticEquationFormProperty;
import com.bingbaihanji.geo.common.restrictions.FeatureRestriction;
import com.bingbaihanji.geo.common.restrictions.PropertyRestriction;
import com.bingbaihanji.geo.common.restrictions.Restrictions;
import org.jspecify.annotations.NonNull;

public final class RealschuleExamRestrictions extends Restrictions {

	/** Constructs the restrictions for Realschule exam. */
	public RealschuleExamRestrictions() {
		super(
				Set.of(CAS, GEOMETRY, G3D, PROBABILITY, SCIENTIFIC),
				GRAPHING,
				createFeatureRestrictions(),
				getInputExpressionFilter(),
				null,
				createCommandFilters(),
				createCommandArgumentFilters(),
				createOperationFilter(),
				createContextMenuItemFilters(),
				createSyntaxFilter(),
				createToolsFilter(),
				createPropertyRestrictions(),
				createVisibilityRestrictions(),
				createEquationBehaviour(),
				null,
				null,
				null,
				new RealschuleAlgebraOutputFilter());
	}

	private static Set<FeatureRestriction> createFeatureRestrictions() {
		return Set.of(
				FeatureRestriction.HIDE_CALCULATED_EQUATION,
				FeatureRestriction.RESTRICT_CHANGING_EQUATION_FORM);
	}

	private static Set<CommandFilter> createCommandFilters() {
		return Set.of(new CommandNameFilter(
				true,
				Volume,
				Bottom,
				Cone,
				Cube,
				Cylinder,
				Dodecahedron,
				Ends,
				Icosahedron,
				Octahedron,
				Plane,
				QuadricSide,
				Surface,
				Tetrahedron,
				Top,
				Sphere,
				Prism,
				Pyramid,
				PlaneBisector,
				OrthogonalPlane,
				ConeInfinite,
				CylinderInfinite,
				IntersectConic,
				Height,
				Net,
				Assume,
				CFactor,
				CIFactor,
				IntegralSymbolic,
				Eliminate,
				GroebnerLex,
				GroebnerDegRevLex,
				GroebnerLexDeg,
				Numeric,
				MixedNumber,
				Rationalize,
				SolveCubic,
				SolveQuartic,
				JordanDiagonalization,
				Eigenvectors,
				Laplace,
				InverseLaplace,
				Substitute,
				ToExponential,
				ExtendedGCD,
				ModularExponent,
				CharacteristicPolynomial,
				MinimalPolynomial,
				LUDecomposition,
				QRDecomposition,
				PerpendicularVector,
				UnitPerpendicularVector,
				UnitVector,
				Cross,
				Dot,
				Dilate,
				Reflect,
				Rotate,
				Shear,
				Stretch,
				Translate,
				AngleBisector,
				Angle,
				Axes,
				Center,
				Circle,
				Conic,
				ConjugateDiameter,
				Directrix,
				Eccentricity,
				Ellipse,
				Focus,
				Hyperbola,
				Incircle,
				LinearEccentricity,
				MajorAxis,
				MinorAxis,
				Parabola,
				Parameter,
				Polar,
				SemiMajorAxisLength,
				SemiMinorAxisLength,
				Semicircle,
				Relation,
				AffineRatio,
				Arc,
				AreCollinear,
				AreConcurrent,
				AreConcyclic,
				AreCongruent,
				AreEqual,
				AreParallel,
				ArePerpendicular,
				Area,
				Barycenter,
				Centroid,
				CircularArc,
				CircularSector,
				CircumcircularArc,
				CircumcircularSector,
				Circumference,
				ClosestPoint,
				ClosestPointRegion,
				CrossRatio,
				Cubic,
				Direction,
				Distance,
				Envelope,
				IntersectPath,
				Locus,
				LocusEquation,
				Midpoint,
				Perimeter,
				PerpendicularBisector,
				PerpendicularLine,
				Polygon,
				Polyline,
				Prove,
				ProveDetails,
				Radius,
				RigidPolygon,
				Sector,
				Segment,
				Slope,
				Tangent,
				TriangleCenter,
				TriangleCurve,
				Trilinear,
				Vertex,
				Polynomial,
				TaylorPolynomial,
				Asymptote,
				OsculatingCircle,
				CommonDenominator,
				CompleteSquare,
				Div,
				Mod,
				Division,
				Function,
				Solve,
				NSolve,
				Solutions,
				NSolutions,
				CSolve,
				CSolutions,
				Coefficients,
				Degree,
				Expand,
				Factor,
				Factors,
				IFactor,
				ImplicitDerivative,
				IsTangent,
				IsVertexForm,
				Limit,
				LimitAbove,
				LimitBelow,
				NextPrime,
				ParametricDerivative,
				PartialFractions,
				PlotSolve,
				PreviousPrime,
				RemovableDiscontinuity,
				Simplify,
				SolveODE,
				SurdText,
				TrigCombine,
				TrigExpand,
				TrigSimplify));
	}

	private static Set<CommandArgumentFilter> createCommandArgumentFilters() {
		return Set.of(new ExamCommandArgumentFilter(), new RealschuleCommandArgumentFilter());
	}

	private static OperationFilter createOperationFilter() {
		Set<Operation> restrictedOperations = Set.of(ALT, ARG);
		return operation -> !restrictedOperations.contains(operation);
	}

	private static Set<ContextMenuItemFilter> createContextMenuItemFilters() {
		return Set.of(contextMenuItem -> !Regression.isSameItemAs(contextMenuItem));
	}

	private static SyntaxFilter createSyntaxFilter() {
		return new RealschuleSyntaxFilter();
	}

	private static ToolCollectionFilter createToolsFilter() {
		return new ToolCollectionSetFilter(
				EuclidianConstants.MODE_FITLINE,
				EuclidianConstants.MODE_IMAGE,
				EuclidianConstants.MODE_TEXT,
				EuclidianConstants.MODE_ANGLE,
				EuclidianConstants.MODE_DISTANCE,
				EuclidianConstants.MODE_AREA,
				EuclidianConstants.MODE_ANGLE_FIXED,
				EuclidianConstants.MODE_SLOPE,
				EuclidianConstants.MODE_COMPLEX_NUMBER,
				EuclidianConstants.MODE_MIDPOINT,
				EuclidianConstants.MODE_ORTHOGONAL,
				EuclidianConstants.MODE_LINE_BISECTOR,
				EuclidianConstants.MODE_PARALLEL,
				EuclidianConstants.MODE_ANGULAR_BISECTOR,
				EuclidianConstants.MODE_TANGENTS,
				EuclidianConstants.MODE_LOCUS,
				EuclidianConstants.MODE_SEGMENT,
				EuclidianConstants.MODE_SEGMENT_FIXED,
				EuclidianConstants.MODE_POLAR_DIAMETER,
				EuclidianConstants.MODE_POLYLINE,
				EuclidianConstants.MODE_POLYGON,
				EuclidianConstants.MODE_REGULAR_POLYGON,
				EuclidianConstants.MODE_VECTOR_POLYGON,
				EuclidianConstants.MODE_RIGID_POLYGON,
				EuclidianConstants.MODE_CIRCLE_TWO_POINTS,
				EuclidianConstants.MODE_COMPASSES,
				EuclidianConstants.MODE_SEMICIRCLE,
				EuclidianConstants.MODE_CIRCLE_POINT_RADIUS,
				EuclidianConstants.MODE_CIRCLE_THREE_POINTS,
				EuclidianConstants.MODE_CIRCLE_ARC_THREE_POINTS,
				EuclidianConstants.MODE_CIRCUMCIRCLE_ARC_THREE_POINTS,
				EuclidianConstants.MODE_CIRCLE_SECTOR_THREE_POINTS,
				EuclidianConstants.MODE_CIRCUMCIRCLE_SECTOR_THREE_POINTS,
				EuclidianConstants.MODE_ELLIPSE_THREE_POINTS,
				EuclidianConstants.MODE_CONIC_FIVE_POINTS,
				EuclidianConstants.MODE_PARABOLA,
				EuclidianConstants.MODE_HYPERBOLA_THREE_POINTS,
				EuclidianConstants.MODE_MIRROR_AT_LINE,
				EuclidianConstants.MODE_MIRROR_AT_POINT,
				EuclidianConstants.MODE_TRANSLATE_BY_VECTOR,
				EuclidianConstants.MODE_ROTATE_BY_ANGLE,
				EuclidianConstants.MODE_DILATE_FROM_POINT,
				EuclidianConstants.MODE_MIRROR_AT_CIRCLE,
				EuclidianConstants.MODE_RELATION,
				EuclidianConstants.MODE_BUTTON_ACTION,
				EuclidianConstants.MODE_SHOW_HIDE_CHECKBOX,
				EuclidianConstants.MODE_TEXTFIELD_ACTION);
	}

	@Override
	protected RestorableSettings createSavedSettings() {
		return new RealschuleSettings();
	}

	@Override
	public void applySettingsRestrictions(Settings settings, ConstructionDefaults defaults) {
		super.applySettingsRestrictions(settings, defaults);
		EuclidianSettings euclidian = settings.getEuclidian(1);
		settings.getGeneral().setCoordFormat(Kernel.COORD_STYLE_AUSTRIAN);
		euclidian.beginBatch();
		euclidian.setAxisLabel(0, "x");
		euclidian.setAxisLabel(1, "y");
		euclidian.setGridType(EuclidianView.GRID_CARTESIAN);
		euclidian.endBatch();
		settings.getAlgebra().setEquationChangeByDragRestricted(true);
		settings.getAlgebra().setEngineeringNotationEnabled(true);
		for (int index : ConstructionDefaults.POINT_INDICES) {
			GeoPointND point = (GeoPointND) defaults.getDefaultGeo(index);
			if (point != null) {
				point.setPointStyle(EuclidianStyleConstants.POINT_STYLE_CROSS);
			}
		}
	}

	private static final class RealschuleCommandArgumentFilter implements CommandArgumentFilter {
		private final Map<Commands, Set<Syntax>> allowedSyntaxesForRestrictedCommands = Map.of(
				Length,
						Set.of(
								Syntax.of(Length, GeoElement::isGeoList), Syntax.of(Length, GeoElement::isGeoText)),
				Line,
						Set.of(
								Syntax.of(Line, GeoElement::isGeoPoint, GeoElement::isGeoPoint),
								Syntax.of(Line, GeoElement::isGeoPoint, GeoElement::isGeoVector)));

		@Override
		public void checkAllowed(Command command, CommandProcessor commandProcessor) throws MyError {
			Syntax.checkRestrictedSyntaxes(
					allowedSyntaxesForRestrictedCommands, command, commandProcessor);
		}
	}

	private static final class RealschuleSyntaxFilter extends LineSelectorSyntaxFilter {

		private RealschuleSyntaxFilter() {
			// Allow only Length(<Object>)
			addSelector(Length, 0);
			// Allow only Line(<Point>, <Point>) and Line(<Point>, <Direction Vector>)
			addSelector(Line, 0, 2);
		}
	}

	private static Map<PropertyKey, PropertyRestriction> createPropertyRestrictions() {
		return Map.of(
				PropertyKey.of(LinearEquationFormProperty.class),
				new PropertyRestriction(true, null),
				PropertyKey.of(QuadraticEquationFormProperty.class),
				new PropertyRestriction(true, null));
	}

	private static Set<VisibilityRestriction> createVisibilityRestrictions() {
		return Set.of(new HiddenSingleVariableEquationVisibilityRestriction());
	}

	private static EquationBehaviour createEquationBehaviour() {
		return new RealschuleEquationBehaviour();
	}

	/**
	 * Restricts the visibility of equations with a single variable x.
	 * <p>Examples: </p>
	 * <ul>
	 *     <li>x = 0</li>
	 *     <li>x^2 = 0</li>
	 *     <li>sin(x) = 0</li>
	 * </ul>
	 */
	private static final class HiddenSingleVariableEquationVisibilityRestriction
			implements VisibilityRestriction {
		@Override
		public @NonNull Effect getEffect(GeoElement geoElement) {
			return (geoElement instanceof EquationValue
							&& isOnlyX(((EquationValue) geoElement).getEquationVariables()))
					? HIDE
					: IGNORE;
		}

		private boolean isOnlyX(String[] equationVariables) {
			return equationVariables.length == 1 && "x".equals(equationVariables[0]);
		}
	}

	private static Set<ExpressionFilter> getInputExpressionFilter() {
		return Set.of(GraphingExpressionFilterFactory.createFilter());
	}
}
