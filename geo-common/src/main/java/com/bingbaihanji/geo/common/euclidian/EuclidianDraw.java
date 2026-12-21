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

package com.bingbaihanji.geo.common.euclidian;

import com.bingbaihanji.geo.common.awt.GColor;
import com.bingbaihanji.geo.common.euclidian.draw.DrawAudio;
import com.bingbaihanji.geo.common.euclidian.draw.DrawBarGraph;
import com.bingbaihanji.geo.common.euclidian.draw.DrawBoolean;
import com.bingbaihanji.geo.common.euclidian.draw.DrawBoxPlot;
import com.bingbaihanji.geo.common.euclidian.draw.DrawButton;
import com.bingbaihanji.geo.common.euclidian.draw.DrawConic;
import com.bingbaihanji.geo.common.euclidian.draw.DrawConicPart;
import com.bingbaihanji.geo.common.euclidian.draw.DrawConicSection;
import com.bingbaihanji.geo.common.euclidian.draw.DrawEmbed;
import com.bingbaihanji.geo.common.euclidian.draw.DrawFormula;
import com.bingbaihanji.geo.common.euclidian.draw.DrawImage;
import com.bingbaihanji.geo.common.euclidian.draw.DrawImageResizable;
import com.bingbaihanji.geo.common.euclidian.draw.DrawImplicitCurve;
import com.bingbaihanji.geo.common.euclidian.draw.DrawInequality;
import com.bingbaihanji.geo.common.euclidian.draw.DrawInlineTable;
import com.bingbaihanji.geo.common.euclidian.draw.DrawInlineText;
import com.bingbaihanji.geo.common.euclidian.draw.DrawInputBox;
import com.bingbaihanji.geo.common.euclidian.draw.DrawIntegral;
import com.bingbaihanji.geo.common.euclidian.draw.DrawIntegralFunctions;
import com.bingbaihanji.geo.common.euclidian.draw.DrawLine;
import com.bingbaihanji.geo.common.euclidian.draw.DrawList;
import com.bingbaihanji.geo.common.euclidian.draw.DrawLocus;
import com.bingbaihanji.geo.common.euclidian.draw.DrawMindMap;
import com.bingbaihanji.geo.common.euclidian.draw.DrawPieChart;
import com.bingbaihanji.geo.common.euclidian.draw.DrawPoint;
import com.bingbaihanji.geo.common.euclidian.draw.DrawPointPlot;
import com.bingbaihanji.geo.common.euclidian.draw.DrawPolyLine;
import com.bingbaihanji.geo.common.euclidian.draw.DrawPolygon;
import com.bingbaihanji.geo.common.euclidian.draw.DrawRay;
import com.bingbaihanji.geo.common.euclidian.draw.DrawSegment;
import com.bingbaihanji.geo.common.euclidian.draw.DrawSlider;
import com.bingbaihanji.geo.common.euclidian.draw.DrawSlope;
import com.bingbaihanji.geo.common.euclidian.draw.DrawStadium;
import com.bingbaihanji.geo.common.euclidian.draw.DrawStickyNote;
import com.bingbaihanji.geo.common.euclidian.draw.DrawSurface;
import com.bingbaihanji.geo.common.euclidian.draw.DrawText;
import com.bingbaihanji.geo.common.euclidian.draw.DrawTurtle;
import com.bingbaihanji.geo.common.euclidian.draw.DrawUpperLowerSum;
import com.bingbaihanji.geo.common.euclidian.draw.DrawVector;
import com.bingbaihanji.geo.common.euclidian.draw.DrawVideo;
import com.bingbaihanji.geo.common.euclidian.draw.dropdown.DrawDropDownList;
import com.bingbaihanji.geo.common.kernel.AlgoCasCellInterface;
import com.bingbaihanji.geo.common.kernel.ConstructionDefaults;
import com.bingbaihanji.geo.common.kernel.algos.AlgoBarChart;
import com.bingbaihanji.geo.common.kernel.algos.AlgoBoxPlot;
import com.bingbaihanji.geo.common.kernel.algos.AlgoElement;
import com.bingbaihanji.geo.common.kernel.algos.AlgoFunctionAreaSums;
import com.bingbaihanji.geo.common.kernel.algos.AlgoSlope;
import com.bingbaihanji.geo.common.kernel.arithmetic.Command;
import com.bingbaihanji.geo.common.kernel.arithmetic.FunctionalNVar;
import com.bingbaihanji.geo.common.kernel.arithmetic.ValidExpression;
import com.bingbaihanji.geo.common.kernel.cas.AlgoIntegralDefinite;
import com.bingbaihanji.geo.common.kernel.cas.AlgoIntegralFunctions;
import com.bingbaihanji.geo.common.kernel.geos.BarChartGeoNumeric;
import com.bingbaihanji.geo.common.kernel.geos.GeoAngle;
import com.bingbaihanji.geo.common.kernel.geos.GeoAudio;
import com.bingbaihanji.geo.common.kernel.geos.GeoBoolean;
import com.bingbaihanji.geo.common.kernel.geos.GeoButton;
import com.bingbaihanji.geo.common.kernel.geos.GeoEmbed;
import com.bingbaihanji.geo.common.kernel.geos.GeoFormula;
import com.bingbaihanji.geo.common.kernel.geos.GeoFunction;
import com.bingbaihanji.geo.common.kernel.geos.GeoImage;
import com.bingbaihanji.geo.common.kernel.geos.GeoInlineTable;
import com.bingbaihanji.geo.common.kernel.geos.GeoInlineText;
import com.bingbaihanji.geo.common.kernel.geos.GeoInputBox;
import com.bingbaihanji.geo.common.kernel.geos.GeoList;
import com.bingbaihanji.geo.common.kernel.geos.GeoLocusNDInterface;
import com.bingbaihanji.geo.common.kernel.geos.GeoMindMapNode;
import com.bingbaihanji.geo.common.kernel.geos.GeoNumeric;
import com.bingbaihanji.geo.common.kernel.geos.GeoPolyLine;
import com.bingbaihanji.geo.common.kernel.geos.GeoPolygon;
import com.bingbaihanji.geo.common.kernel.geos.GeoStadium;
import com.bingbaihanji.geo.common.kernel.geos.GeoStickyNote;
import com.bingbaihanji.geo.common.kernel.geos.GeoSymbolic;
import com.bingbaihanji.geo.common.kernel.geos.GeoText;
import com.bingbaihanji.geo.common.kernel.geos.GeoTurtle;
import com.bingbaihanji.geo.common.kernel.geos.GeoVideo;
import com.bingbaihanji.geo.common.kernel.geos.ParametricCurve;
import com.bingbaihanji.geo.common.kernel.implicit.GeoImplicit;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoConicND;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoConicPartND;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoCurveCartesianND;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoElementND;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoLineND;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoPointND;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoRayND;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoSegmentND;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoSurfaceCartesian2D;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoVectorND;
import com.bingbaihanji.geo.common.kernel.matrix.CoordSys;
import com.bingbaihanji.geo.common.kernel.statistics.AlgoDotPlot;
import com.bingbaihanji.geo.common.kernel.statistics.GeoPieChart;
import com.bingbaihanji.geo.common.plugin.EuclidianStyleConstants;

/**
 * Factory class for drawables
 *
 */
public class EuclidianDraw {
	/**
	 * adds a GeoElement to ev view
	 *
	 * @param ev
	 *            euclidian view
	 *
	 * @param geo
	 *            GeoElement to be added
	 * @return drawable for given GeoElement
	 */
	public static DrawableND newDrawable(EuclidianView ev, GeoElementND geo) {
		DrawableND d = null;
		switch (geo.getGeoClassType()) {
			default:
				break;
			case BOOLEAN:
				d = new DrawBoolean(ev, (GeoBoolean) geo);
				break;

			case BUTTON:
				d = new DrawButton(ev, (GeoButton) geo);
				break;

			case TEXTFIELD:
				d = new DrawInputBox(ev, (GeoInputBox) geo);
				break;

			case POINT:
			case POINT3D:
				d = new DrawPoint(ev, (GeoPointND) geo);
				break;

			case SEGMENT:
			case SEGMENT3D:
				d = new DrawSegment(ev, (GeoSegmentND) geo);
				break;
			case PIECHART:
				d = new DrawPieChart(ev, (GeoPieChart) geo);
				break;

			case RAY:
			case RAY3D:
				d = new DrawRay(ev, (GeoRayND) geo);
				break;

			case LINE:
			case LINE3D:
				d = new DrawLine(ev, (GeoLineND) geo);
				break;

			case POLYGON:
			case POLYGON3D:
				d = new DrawPolygon(ev, (GeoPolygon) geo);
				break;

			case PENSTROKE:
				d = new DrawLocus(ev, ((GeoLocusNDInterface) geo).getLocus(), CoordSys.XOY);
				d.update();
				break;
			case SHAPE_STADIUM:
				d = new DrawStadium(ev, (GeoStadium) geo, CoordSys.XOY);
				d.update();
				break;
			case POLYLINE:
			case POLYLINE3D:
				d = new DrawPolyLine(ev, (GeoPolyLine) geo);
				break;

			case FUNCTION_NVAR:
				// create inequality drawable for *all* functions as a placeholder
				// x+y may later become x>y via SetValue / input box
				d = new DrawInequality(ev, (FunctionalNVar) geo);
				break;
			case ANGLE:
				if (geo.isIndependent()) {
					// independent number may be shown as slider
					if (geo.isEuclidianVisible()) {
						// make sure min/max initialized properly on redefinition
						// eg f(x)=x^2
						// f = 1
						geo.setEuclidianVisible(false);
						geo.setEuclidianVisible(true);
						geo.setLineType(EuclidianStyleConstants.LINE_TYPE_FULL);
						if (!geo.isColorSet()) {
							geo.setLineThickness(GeoNumeric.DEFAULT_SLIDER_THICKNESS);
							geo.setLineType(EuclidianStyleConstants.LINE_TYPE_FULL);
						}
					}
					d = new DrawSlider(ev, (GeoNumeric) geo);
				} else {
					d = ev.getCompanion().newDrawAngle((GeoAngle) geo);
					if (geo.isDrawable()) {
						if (!geo.isColorSet()) {
							GColor col = geo.getConstruction()
									.getConstructionDefaults()
									.getDefaultGeo(ConstructionDefaults.DEFAULT_ANGLE)
									.getObjectColor();
							geo.setObjColor(col);
						}
					}
				}
				break;

			case NUMERIC:
				AlgoElement algo = geo.getDrawAlgorithm();
				if (algo == null) {
					// independent number may be shown as slider
					if (geo.isEuclidianVisible()) {
						// make sure min/max initialized properly on redefinition
						// eg f(x)=x^2
						// f = 1
						geo.setEuclidianVisible(false);
						geo.setEuclidianVisible(true);
						geo.setLineType(EuclidianStyleConstants.LINE_TYPE_FULL);
					}
					d = new DrawSlider(ev, (GeoNumeric) geo);
				} else if (algo instanceof AlgoSlope) {
					d = new DrawSlope(ev, (GeoNumeric) geo);
				} else if (algo instanceof AlgoIntegralDefinite) {
					d = new DrawIntegral(ev, (GeoNumeric) geo, false);
				} else if (algo instanceof AlgoIntegralFunctions) {
					d = new DrawIntegralFunctions(ev, (GeoNumeric) geo, false);
				} else if (algo instanceof AlgoFunctionAreaSums) {
					d = new DrawUpperLowerSum(ev, (GeoNumeric) geo);
				} else if (algo instanceof AlgoBoxPlot) {
					d = new DrawBoxPlot(ev, (GeoNumeric) geo);
				} else if (algo instanceof AlgoBarChart) {
					d = new DrawBarGraph(ev, (BarChartGeoNumeric) geo);
				} else if (algo instanceof AlgoCasCellInterface) {
					ValidExpression ve = ((AlgoCasCellInterface) algo).getCasCell().getInputVE();
					if (ve.isTopLevelCommand()) {
						Command cmd = ve.getTopLevelCommand();
						String name = cmd.getName();
						if ("IntegralBetween".equals(name) && cmd.getArgumentNumber() == 4) {
							d = new DrawIntegralFunctions(ev, (GeoNumeric) geo, true);
						} else if ("Integral".equals(name) && cmd.getArgumentNumber() == 3) {
							d = new DrawIntegral(ev, (GeoNumeric) geo, true);
						}
					}
				}
				if (d != null) {
					if (!geo.isColorSet()) {
						ConstructionDefaults consDef = geo.getConstruction().getConstructionDefaults();
						if (geo.isIndependent()) {
							GColor col =
									consDef.getDefaultGeo(ConstructionDefaults.DEFAULT_NUMBER).getObjectColor();
							geo.setObjColor(col);
							geo.setLineThickness(GeoNumeric.DEFAULT_SLIDER_THICKNESS);
							geo.setLineOpacity(GeoNumeric.DEFAULT_SLIDER_LINE_OPACITY);
							geo.setLineType(EuclidianStyleConstants.LINE_TYPE_FULL);
						} else {
							GColor col =
									consDef.getDefaultGeo(ConstructionDefaults.DEFAULT_POLYGON).getObjectColor();
							geo.setObjColor(col);
						}
					}
				}
				break;

			case VECTOR:
			case VECTOR3D:
				d = new DrawVector(ev, (GeoVectorND) geo);
				break;
			case SURFACECARTESIAN:
			case SURFACECARTESIAN3D:
				if (geo instanceof GeoSurfaceCartesian2D) {
					d = new DrawSurface(ev, (GeoSurfaceCartesian2D) geo);
				}
				break;
			case CONICPART:
				d = new DrawConicPart(ev, (GeoConicPartND) geo);
				break;

			case CONIC:
			case CONIC3D:
				d = new DrawConic(ev, (GeoConicND) geo, false);
				break;

			case CONICSECTION:
				d = new DrawConicSection(ev, (GeoConicND) geo);
				break;

			case IMPLICIT_POLY:
				d = new DrawImplicitCurve(ev, (GeoImplicit) geo);
				break;
			case FUNCTION:
				if (((GeoFunction) geo).isBooleanFunction()) {
					d = new DrawInequality(ev, (FunctionalNVar) geo);
				} else {
					d = ev.getCompanion().newDrawParametricCurve((ParametricCurve) geo);
					d.update();
				}
				break;
			case FORMULA:
				GeoFormula equation = (GeoFormula) geo;
				d = new DrawFormula(ev, equation);
				break;
			case TEXT:
				GeoText text = (GeoText) geo;
				d = new DrawText(ev, text);
				break;

			case IMAGE:
				d = createDrawImage(ev, (GeoImage) geo);
				break;

			case LOCUS:
				d = new DrawLocus(ev, ((GeoLocusNDInterface) geo).getLocus(), CoordSys.XOY);
				d.update();
				break;

			case CURVE_CARTESIAN:
			case CURVE_CARTESIAN3D:
				d = ev.getCompanion().newDrawParametricCurve((GeoCurveCartesianND) geo);
				d.update();
				break;

			case LIST:
				algo = geo.getParentAlgorithm();
				if (algo instanceof AlgoDotPlot) {
					d = new DrawPointPlot(ev, (GeoList) geo, DrawPointPlot.DrawType.DOT_PLOT);
				} else if (((GeoList) geo).drawAsComboBox()) {
					d = new DrawDropDownList(ev, (GeoList) geo);
				} else {
					d = new DrawList(ev, (GeoList) geo);
				}
				break;

			case TURTLE:
				d = new DrawTurtle(ev, (GeoTurtle) geo);
				break;

			case AUDIO:
				d = new DrawAudio(ev, (GeoAudio) geo);
				break;

			case VIDEO:
				d = new DrawVideo(ev, (GeoVideo) geo);
				break;

			case EMBED:
				d = new DrawEmbed(ev, (GeoEmbed) geo);
				break;
			case SYMBOLIC:
				d = new DrawSymbolic(ev, (GeoSymbolic) geo);
				break;
			case INLINE_TEXT:
				d = new DrawInlineText(ev, (GeoInlineText) geo);
				d.update();
				break;
			case STICKY_NOTE:
				d = new DrawStickyNote(ev, (GeoStickyNote) geo);
				d.update();
				break;
			case TABLE:
				d = new DrawInlineTable(ev, (GeoInlineTable) geo);
				break;
			case MIND_MAP:
				d = new DrawMindMap(ev, (GeoMindMapNode) geo);
				d.update();
		}
		if (geo.hasDynamicCaption() && d != null) {
			((Drawable) d).initDynamicCaption();
		}
		return d;
	}

	private static DrawableND createDrawImage(EuclidianView ev, GeoImage geo) {
		DrawableND d;
		if (ev.getApplication().isWhiteboardActive()) {
			d = new DrawImageResizable(ev, geo);
		} else {
			d = new DrawImage(ev, geo);
		}
		d.update();
		return d;
	}
}
