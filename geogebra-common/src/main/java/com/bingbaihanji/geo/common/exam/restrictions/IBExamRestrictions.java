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
import static com.bingbaihanji.geo.common.SuiteSubApp.SCIENTIFIC;
import static com.bingbaihanji.geo.common.euclidian.EuclidianConstants.MODE_ANGLE;
import static com.bingbaihanji.geo.common.euclidian.EuclidianConstants.MODE_ANGLE_FIXED;
import static com.bingbaihanji.geo.common.euclidian.EuclidianConstants.MODE_ANGULAR_BISECTOR;
import static com.bingbaihanji.geo.common.euclidian.EuclidianConstants.MODE_AREA;
import static com.bingbaihanji.geo.common.euclidian.EuclidianConstants.MODE_CIRCLE_ARC_THREE_POINTS;
import static com.bingbaihanji.geo.common.euclidian.EuclidianConstants.MODE_CIRCLE_POINT_RADIUS;
import static com.bingbaihanji.geo.common.euclidian.EuclidianConstants.MODE_CIRCLE_SECTOR_THREE_POINTS;
import static com.bingbaihanji.geo.common.euclidian.EuclidianConstants.MODE_CIRCLE_THREE_POINTS;
import static com.bingbaihanji.geo.common.euclidian.EuclidianConstants.MODE_CIRCLE_TWO_POINTS;
import static com.bingbaihanji.geo.common.euclidian.EuclidianConstants.MODE_CIRCUMCIRCLE_ARC_THREE_POINTS;
import static com.bingbaihanji.geo.common.euclidian.EuclidianConstants.MODE_CIRCUMCIRCLE_SECTOR_THREE_POINTS;
import static com.bingbaihanji.geo.common.euclidian.EuclidianConstants.MODE_COMPASSES;
import static com.bingbaihanji.geo.common.euclidian.EuclidianConstants.MODE_CONIC_FIVE_POINTS;
import static com.bingbaihanji.geo.common.euclidian.EuclidianConstants.MODE_DILATE_FROM_POINT;
import static com.bingbaihanji.geo.common.euclidian.EuclidianConstants.MODE_DISTANCE;
import static com.bingbaihanji.geo.common.euclidian.EuclidianConstants.MODE_ELLIPSE_THREE_POINTS;
import static com.bingbaihanji.geo.common.euclidian.EuclidianConstants.MODE_FREEHAND_SHAPE;
import static com.bingbaihanji.geo.common.euclidian.EuclidianConstants.MODE_HYPERBOLA_THREE_POINTS;
import static com.bingbaihanji.geo.common.euclidian.EuclidianConstants.MODE_IMAGE;
import static com.bingbaihanji.geo.common.euclidian.EuclidianConstants.MODE_JOIN;
import static com.bingbaihanji.geo.common.euclidian.EuclidianConstants.MODE_LINE_BISECTOR;
import static com.bingbaihanji.geo.common.euclidian.EuclidianConstants.MODE_LOCUS;
import static com.bingbaihanji.geo.common.euclidian.EuclidianConstants.MODE_MIDPOINT;
import static com.bingbaihanji.geo.common.euclidian.EuclidianConstants.MODE_MIRROR_AT_CIRCLE;
import static com.bingbaihanji.geo.common.euclidian.EuclidianConstants.MODE_MIRROR_AT_LINE;
import static com.bingbaihanji.geo.common.euclidian.EuclidianConstants.MODE_MIRROR_AT_POINT;
import static com.bingbaihanji.geo.common.euclidian.EuclidianConstants.MODE_ORTHOGONAL;
import static com.bingbaihanji.geo.common.euclidian.EuclidianConstants.MODE_PARABOLA;
import static com.bingbaihanji.geo.common.euclidian.EuclidianConstants.MODE_PARALLEL;
import static com.bingbaihanji.geo.common.euclidian.EuclidianConstants.MODE_POLAR_DIAMETER;
import static com.bingbaihanji.geo.common.euclidian.EuclidianConstants.MODE_POLYGON;
import static com.bingbaihanji.geo.common.euclidian.EuclidianConstants.MODE_POLYLINE;
import static com.bingbaihanji.geo.common.euclidian.EuclidianConstants.MODE_RAY;
import static com.bingbaihanji.geo.common.euclidian.EuclidianConstants.MODE_REGULAR_POLYGON;
import static com.bingbaihanji.geo.common.euclidian.EuclidianConstants.MODE_RELATION;
import static com.bingbaihanji.geo.common.euclidian.EuclidianConstants.MODE_RIGID_POLYGON;
import static com.bingbaihanji.geo.common.euclidian.EuclidianConstants.MODE_ROTATE_BY_ANGLE;
import static com.bingbaihanji.geo.common.euclidian.EuclidianConstants.MODE_SEGMENT;
import static com.bingbaihanji.geo.common.euclidian.EuclidianConstants.MODE_SEGMENT_FIXED;
import static com.bingbaihanji.geo.common.euclidian.EuclidianConstants.MODE_SEMICIRCLE;
import static com.bingbaihanji.geo.common.euclidian.EuclidianConstants.MODE_TEXT;
import static com.bingbaihanji.geo.common.euclidian.EuclidianConstants.MODE_TRANSLATE_BY_VECTOR;
import static com.bingbaihanji.geo.common.euclidian.EuclidianConstants.MODE_VECTOR;
import static com.bingbaihanji.geo.common.euclidian.EuclidianConstants.MODE_VECTOR_FROM_POINT;
import static com.bingbaihanji.geo.common.euclidian.EuclidianConstants.MODE_VECTOR_POLYGON;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.AffineRatio;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Angle;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.AngleBisector;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Append;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Arc;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.AreCollinear;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.AreConcurrent;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.AreConcyclic;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.AreCongruent;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.AreEqual;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.AreParallel;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.ArePerpendicular;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Area;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Asymptote;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Axes;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.BarChart;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Barycenter;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Bernoulli;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.BetaDist;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.BezierCurve;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Bottom;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.BoxPlot;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.CFactor;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Cauchy;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Center;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Centroid;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Circle;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.CircularArc;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.CircularSector;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.CircumcircularArc;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.CircumcircularSector;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Circumference;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Classes;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.ClosestPoint;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.ClosestPointRegion;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Coefficients;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.CompleteSquare;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Cone;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Conic;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.ConjugateDiameter;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.ContingencyTable;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.ContinuedFraction;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.ConvexHull;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Corner;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.CountIf;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Covariance;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Cross;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.CrossRatio;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Cube;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Cubic;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Curvature;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.CurvatureVector;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Cylinder;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.DataFunction;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.DelaunayTriangulation;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Derivative;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Dilate;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Direction;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Directrix;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Distance;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Division;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Divisors;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.DivisorsList;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.DivisorsSum;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Dodecahedron;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Dot;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.DotPlot;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.DynamicCoordinates;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Eccentricity;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Element;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Ellipse;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Ends;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Envelope;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Erlang;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Execute;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Expand;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Exponential;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.ExportImage;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Factor;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Factors;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.First;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.FitImplicit;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.FitLineX;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Flatten;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Focus;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.FormulaText;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.FractionText;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Frequency;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.FrequencyPolygon;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.FrequencyTable;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Function;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Gamma;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.GeometricMean;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.GroebnerDegRevLex;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.GroebnerLex;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.GroebnerLexDeg;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.HarmonicMean;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Height;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Histogram;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.HistogramRight;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Hyperbola;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.IFactor;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Icosahedron;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.ImplicitCurve;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.ImplicitDerivative;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Incircle;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.IndexOf;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.InfiniteCone;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.InfiniteCylinder;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Insert;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.IntegralBetween;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.IntegralSymbolic;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.InteriorAngles;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.IntersectConic;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.IntersectPath;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Intersection;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.InverseBeta;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.InverseCauchy;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.InverseExponential;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.InverseGamma;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.InverseLogNormal;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.InverseLogistic;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.InversePascal;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.InverseWeibull;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.InverseZipf;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.IsFactored;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.IsPrime;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.IsVertexForm;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Iteration;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.IterationList;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Join;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Last;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.LeftSide;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.LeftSum;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Length;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.LetterToUnicode;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Limit;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.LimitAbove;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.LimitBelow;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Line;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.LinearEccentricity;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Locus;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.LocusEquation;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.LogNormal;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Logistic;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.LowerSum;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.MajorAxis;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.MatrixRank;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Midpoint;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.MinimumSpanningTree;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.MinorAxis;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Mod;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.NSolveODE;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Net;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.NextPrime;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.NormalQuantilePlot;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Normalize;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Numerator;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Octahedron;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Ordinal;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.OrdinalRank;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.OsculatingCircle;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Parabola;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Parameter;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.ParametricDerivative;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.PartialFractions;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Pascal;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.PathParameter;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Percentile;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Perimeter;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.PerpendicularBisector;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.PerpendicularLine;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.PerpendicularPlane;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.PerpendicularVector;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.PieChart;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Plane;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.PlaneBisector;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Point;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.PointIn;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.PointList;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Polar;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Polygon;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Polyline;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Polynomial;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.PreviousPrime;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Prism;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Product;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Prove;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.ProveDetails;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Pyramid;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Radius;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Random;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.RandomBetween;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.RandomBinomial;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.RandomDiscrete;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.RandomElement;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.RandomNormal;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.RandomPointIn;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.RandomPoisson;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.RandomPolynomial;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.RandomUniform;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Ray;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.RectangleSum;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Reflect;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.RemovableDiscontinuity;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Remove;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.ReplaceAll;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.ResidualPlot;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Reverse;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.RightSide;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.RigidPolygon;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.RootList;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.RootMeanSquare;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Rotate;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Sample;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.SampleVariance;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.ScientificText;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Sector;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Segment;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.SelectedIndex;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.SemiMajorAxisLength;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.SemiMinorAxisLength;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Semicircle;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Shear;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.ShortestDistance;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Shuffle;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Side;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.SigmaXX;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.SigmaXY;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.SigmaYY;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Simplify;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.SlopeField;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.SolveODE;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Sort;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Spearman;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Sphere;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Spline;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Split;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.StickGraph;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Stretch;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Substitute;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.SumSquaredErrors;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.SurdText;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Surface;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Sxx;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Sxy;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Syy;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.TTestPaired;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Take;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.TaylorPolynomial;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Tetrahedron;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Text;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.TextToUnicode;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.TiedRank;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.ToComplex;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.ToPoint;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Top;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Translate;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.TrapezoidalSum;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.TravelingSalesman;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.TriangleCenter;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.TriangleCurve;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Triangular;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.TrigCombine;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.TrigExpand;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.TrigSimplify;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Trilinear;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Turtle;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.TurtleBack;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.TurtleDown;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.TurtleForward;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.TurtleLeft;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.TurtleRight;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.TurtleUp;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.UnicodeToLetter;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.UnicodeToText;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Uniform;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Union;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Unique;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.UnitPerpendicularVector;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.UnitVector;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.UpperSum;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Vector;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Vertex;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Volume;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Voronoi;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Weibull;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Zip;
import static com.bingbaihanji.geo.common.kernel.commands.Commands.Zipf;
import static com.bingbaihanji.geo.common.main.settings.ProbabilityCalculatorSettings.Dist.BETA;
import static com.bingbaihanji.geo.common.main.settings.ProbabilityCalculatorSettings.Dist.CAUCHY;
import static com.bingbaihanji.geo.common.main.settings.ProbabilityCalculatorSettings.Dist.EXPONENTIAL;
import static com.bingbaihanji.geo.common.main.settings.ProbabilityCalculatorSettings.Dist.GAMMA;
import static com.bingbaihanji.geo.common.main.settings.ProbabilityCalculatorSettings.Dist.LOGISTIC;
import static com.bingbaihanji.geo.common.main.settings.ProbabilityCalculatorSettings.Dist.LOGNORMAL;
import static com.bingbaihanji.geo.common.main.settings.ProbabilityCalculatorSettings.Dist.PASCAL;
import static com.bingbaihanji.geo.common.main.settings.ProbabilityCalculatorSettings.Dist.WEIBULL;
import static com.bingbaihanji.geo.common.plugin.Operation.FRACTIONAL_PART;
import static com.bingbaihanji.geo.common.plugin.Operation.RANDOM;

import java.util.Map;
import java.util.Set;

import com.bingbaihanji.geo.common.contextmenu.ContextMenuItemFilter;
import com.bingbaihanji.geo.common.contextmenu.MathTemplateContextMenuItem;
import com.bingbaihanji.geo.common.exam.restrictions.ib.IBCommandArgumentFilter;
import com.bingbaihanji.geo.common.exam.restrictions.ib.IBSyntaxFilter;
import com.bingbaihanji.geo.common.exam.restrictions.ib.PointDerivativeFilter;
import com.bingbaihanji.geo.common.gui.toolcategorization.ToolCollectionFilter;
import com.bingbaihanji.geo.common.gui.toolcategorization.impl.ToolCollectionSetFilter;
import com.bingbaihanji.geo.common.kernel.algos.DisabledAlgorithms;
import com.bingbaihanji.geo.common.kernel.arithmetic.filter.ExpressionFilter;
import com.bingbaihanji.geo.common.kernel.arithmetic.filter.OperationFilter;
import com.bingbaihanji.geo.common.kernel.commands.filter.CommandArgumentFilter;
import com.bingbaihanji.geo.common.kernel.commands.filter.ExamCommandArgumentFilter;
import com.bingbaihanji.geo.common.kernel.commands.selector.CommandFilter;
import com.bingbaihanji.geo.common.kernel.commands.selector.CommandNameFilter;
import com.bingbaihanji.geo.common.main.settings.ProbabilityCalculatorSettings;
import com.bingbaihanji.geo.common.main.syntax.suggestionfilter.SyntaxFilter;
import com.bingbaihanji.geo.common.plugin.Operation;
import com.bingbaihanji.geo.common.properties.PropertyKey;
import com.bingbaihanji.geo.common.properties.impl.distribution.DistributionTypeProperty;
import com.bingbaihanji.geo.common.restrictions.PropertyRestriction;
import com.bingbaihanji.geo.common.restrictions.Restrictions;

public final class IBExamRestrictions extends Restrictions {

	/** Constructs the restrictions for IB exam. */
	public IBExamRestrictions() {
		super(
				Set.of(CAS, G3D, GEOMETRY, SCIENTIFIC),
				GRAPHING,
				null,
				createExpressionFilters(),
				null,
				createCommandFilters(),
				createCommandArgumentFilters(),
				createOperationFilter(),
				createContextMenuItemFilters(),
				createSyntaxFilter(),
				createToolCollectionFilter(),
				createDistributionPropertyRestriction(),
				null,
				null,
				createDisabledAlgorithms(),
				null,
				null,
				null);
	}

	private static Set<ExpressionFilter> createExpressionFilters() {
		return Set.of(new PointDerivativeFilter());
	}

	private static Set<CommandFilter> createCommandFilters() {
		CommandNameFilter nameFilter = new CommandNameFilter(
				true,
				Bottom,
				Cone,
				Cube,
				Cylinder,
				Dodecahedron,
				Ends,
				Height,
				Icosahedron,
				InfiniteCone,
				InfiniteCylinder,
				IntersectConic,
				Net,
				Octahedron,
				PerpendicularPlane,
				Plane,
				PlaneBisector,
				Prism,
				Pyramid,
				Side,
				Sphere,
				Surface,
				Tetrahedron,
				Top,
				Volume,
				CompleteSquare,
				Cross,
				Division,
				Divisors,
				DivisorsList,
				DivisorsSum,
				Dot,
				Expand,
				Factor,
				IFactor,
				IsFactored,
				IsPrime,
				LeftSide,
				Mod,
				NextPrime,
				PreviousPrime,
				RightSide,
				Simplify,
				BarChart,
				BoxPlot,
				ContingencyTable,
				DotPlot,
				FrequencyPolygon,
				FrequencyTable,
				Histogram,
				HistogramRight,
				NormalQuantilePlot,
				PieChart,
				ResidualPlot,
				StickGraph,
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
				ConvexHull,
				DelaunayTriangulation,
				MinimumSpanningTree,
				ShortestDistance,
				TravelingSalesman,
				Voronoi,
				Asymptote,
				Coefficients,
				Curvature,
				CurvatureVector,
				DataFunction,
				Derivative,
				Factors,
				Function,
				ImplicitCurve,
				ImplicitDerivative,
				IntegralBetween,
				IntegralSymbolic,
				Iteration,
				IterationList,
				IsVertexForm,
				LeftSum,
				Limit,
				LimitAbove,
				LimitBelow,
				LowerSum,
				NSolveODE,
				Normalize,
				Numerator,
				OsculatingCircle,
				ParametricDerivative,
				PartialFractions,
				PathParameter,
				Polynomial,
				RectangleSum,
				RemovableDiscontinuity,
				RootList,
				SlopeField,
				SolveODE,
				BezierCurve,
				Spline,
				TaylorPolynomial,
				TrapezoidalSum,
				TrigCombine,
				TrigExpand,
				TrigSimplify,
				UpperSum,
				AffineRatio,
				Angle,
				AngleBisector,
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
				Intersection,
				Length,
				Line,
				Locus,
				LocusEquation,
				Midpoint,
				Perimeter,
				PerpendicularBisector,
				PerpendicularLine,
				Point,
				PointIn,
				Polygon,
				Polyline,
				Prove,
				ProveDetails,
				Radius,
				Ray,
				RigidPolygon,
				Sector,
				Segment,
				TriangleCenter,
				TriangleCurve,
				Trilinear,
				Vertex,
				Corner,
				DynamicCoordinates,
				ToComplex,
				ToPoint,
				Append,
				Classes,
				Element,
				First,
				Flatten,
				Frequency,
				IndexOf,
				Insert,
				Join,
				Last,
				OrdinalRank,
				PointList,
				Product,
				RandomElement,
				Remove,
				Reverse,
				SelectedIndex,
				Shuffle,
				Sort,
				Take,
				TiedRank,
				Union,
				Unique,
				Zip,
				CountIf,
				Bernoulli,
				Cauchy,
				Erlang,
				Exponential,
				Gamma,
				InverseCauchy,
				InverseExponential,
				InverseGamma,
				InverseLogNormal,
				InverseLogistic,
				InversePascal,
				InverseWeibull,
				InverseZipf,
				LogNormal,
				Logistic,
				Pascal,
				RandomBetween,
				RandomBinomial,
				RandomDiscrete,
				RandomNormal,
				RandomPointIn,
				RandomPoisson,
				RandomPolynomial,
				RandomUniform,
				Triangular,
				Uniform,
				Weibull,
				Zipf,
				Covariance,
				FitImplicit,
				FitLineX,
				GeometricMean,
				HarmonicMean,
				Percentile,
				RootMeanSquare,
				Sample,
				SampleVariance,
				SigmaXX,
				SigmaXY,
				SigmaYY,
				Spearman,
				SumSquaredErrors,
				Sxx,
				Sxy,
				Syy,
				TTestPaired,
				ContinuedFraction,
				FormulaText,
				FractionText,
				LetterToUnicode,
				Ordinal,
				ReplaceAll,
				Split,
				ScientificText,
				SurdText,
				Text,
				TextToUnicode,
				UnicodeToLetter,
				UnicodeToText,
				Dilate,
				Reflect,
				Rotate,
				Shear,
				Stretch,
				Translate,
				MatrixRank,
				PerpendicularVector,
				UnitPerpendicularVector,
				UnitVector,
				Vector,
				CFactor,
				GroebnerDegRevLex,
				GroebnerLexDeg,
				GroebnerLex,
				Substitute,
				BetaDist,
				InverseBeta,
				InteriorAngles,
				Random,
				Execute,
				ExportImage,
				Turtle,
				TurtleBack,
				TurtleForward,
				TurtleLeft,
				TurtleRight,
				TurtleUp,
				TurtleDown);
		return Set.of(nameFilter);
	}

	private static Set<CommandArgumentFilter> createCommandArgumentFilters() {
		return Set.of(new ExamCommandArgumentFilter(), new IBCommandArgumentFilter());
	}

	private static OperationFilter createOperationFilter() {
		Set<Operation> restrictedOperations = Set.of(FRACTIONAL_PART, RANDOM);
		return operation -> !restrictedOperations.contains(operation);
	}

	private static Set<ContextMenuItemFilter> createContextMenuItemFilters() {
		return Set.of(contextMenuItem -> !Set.of(
						MathTemplateContextMenuItem.Sum, MathTemplateContextMenuItem.Product)
				.contains(contextMenuItem));
	}

	private static SyntaxFilter createSyntaxFilter() {
		return new IBSyntaxFilter();
	}

	private static ToolCollectionFilter createToolCollectionFilter() {
		return new ToolCollectionSetFilter(
				MODE_IMAGE,
				MODE_TEXT,
				MODE_ANGLE,
				MODE_DISTANCE,
				MODE_AREA,
				MODE_ANGLE_FIXED,
				MODE_MIDPOINT,
				MODE_ORTHOGONAL,
				MODE_LINE_BISECTOR,
				MODE_PARALLEL,
				MODE_ANGULAR_BISECTOR,
				MODE_LOCUS,
				MODE_SEGMENT,
				MODE_JOIN,
				MODE_RAY,
				MODE_VECTOR,
				MODE_SEGMENT_FIXED,
				MODE_VECTOR_FROM_POINT,
				MODE_POLAR_DIAMETER,
				MODE_POLYLINE,
				MODE_POLYGON,
				MODE_REGULAR_POLYGON,
				MODE_VECTOR_POLYGON,
				MODE_RIGID_POLYGON,
				MODE_CIRCLE_TWO_POINTS,
				MODE_COMPASSES,
				MODE_SEMICIRCLE,
				MODE_CIRCLE_POINT_RADIUS,
				MODE_CIRCLE_THREE_POINTS,
				MODE_CIRCLE_ARC_THREE_POINTS,
				MODE_CIRCUMCIRCLE_ARC_THREE_POINTS,
				MODE_CIRCLE_SECTOR_THREE_POINTS,
				MODE_CIRCUMCIRCLE_SECTOR_THREE_POINTS,
				MODE_ELLIPSE_THREE_POINTS,
				MODE_CONIC_FIVE_POINTS,
				MODE_PARABOLA,
				MODE_HYPERBOLA_THREE_POINTS,
				MODE_MIRROR_AT_LINE,
				MODE_MIRROR_AT_POINT,
				MODE_TRANSLATE_BY_VECTOR,
				MODE_ROTATE_BY_ANGLE,
				MODE_DILATE_FROM_POINT,
				MODE_MIRROR_AT_CIRCLE,
				MODE_FREEHAND_SHAPE,
				MODE_RELATION);
	}

	private static Map<PropertyKey, PropertyRestriction> createDistributionPropertyRestriction() {
		Set<ProbabilityCalculatorSettings.Dist> restrictedDistributions =
				Set.of(EXPONENTIAL, CAUCHY, WEIBULL, GAMMA, BETA, LOGNORMAL, LOGISTIC, PASCAL);
		return Map.of(
				PropertyKey.of(DistributionTypeProperty.class),
				new PropertyRestriction(false, value -> !restrictedDistributions.contains(value)));
	}

	private static Set<DisabledAlgorithms> createDisabledAlgorithms() {
		return Set.of(
				DisabledAlgorithms.TangentPointImplicitCurve,
				DisabledAlgorithms.TangentPointConic,
				DisabledAlgorithms.TangentConicConic,
				DisabledAlgorithms.TangentLineConic);
	}
}
