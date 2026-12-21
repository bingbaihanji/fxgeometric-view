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
import com.bingbaihanji.geo.common.kernel.scripting.CmdButton;
import com.bingbaihanji.geo.common.kernel.scripting.CmdCenterView;
import com.bingbaihanji.geo.common.kernel.scripting.CmdCheckbox;
import com.bingbaihanji.geo.common.kernel.scripting.CmdDelete;
import com.bingbaihanji.geo.common.kernel.scripting.CmdExecute;
import com.bingbaihanji.geo.common.kernel.scripting.CmdPan;
import com.bingbaihanji.geo.common.kernel.scripting.CmdParseToFunction;
import com.bingbaihanji.geo.common.kernel.scripting.CmdParseToNumber;
import com.bingbaihanji.geo.common.kernel.scripting.CmdPerspective;
import com.bingbaihanji.geo.common.kernel.scripting.CmdPlaySound;
import com.bingbaihanji.geo.common.kernel.scripting.CmdReadText;
import com.bingbaihanji.geo.common.kernel.scripting.CmdRelation;
import com.bingbaihanji.geo.common.kernel.scripting.CmdRename;
import com.bingbaihanji.geo.common.kernel.scripting.CmdRepeat;
import com.bingbaihanji.geo.common.kernel.scripting.CmdRunClickScript;
import com.bingbaihanji.geo.common.kernel.scripting.CmdRunUpdateScript;
import com.bingbaihanji.geo.common.kernel.scripting.CmdSelectObjects;
import com.bingbaihanji.geo.common.kernel.scripting.CmdSetActiveView;
import com.bingbaihanji.geo.common.kernel.scripting.CmdSetAxesRatio;
import com.bingbaihanji.geo.common.kernel.scripting.CmdSetBackgroundColor;
import com.bingbaihanji.geo.common.kernel.scripting.CmdSetCaption;
import com.bingbaihanji.geo.common.kernel.scripting.CmdSetColor;
import com.bingbaihanji.geo.common.kernel.scripting.CmdSetConditionToShowObject;
import com.bingbaihanji.geo.common.kernel.scripting.CmdSetCoords;
import com.bingbaihanji.geo.common.kernel.scripting.CmdSetDecoration;
import com.bingbaihanji.geo.common.kernel.scripting.CmdSetDynamicColor;
import com.bingbaihanji.geo.common.kernel.scripting.CmdSetFilling;
import com.bingbaihanji.geo.common.kernel.scripting.CmdSetFixed;
import com.bingbaihanji.geo.common.kernel.scripting.CmdSetImage;
import com.bingbaihanji.geo.common.kernel.scripting.CmdSetLabelMode;
import com.bingbaihanji.geo.common.kernel.scripting.CmdSetLayer;
import com.bingbaihanji.geo.common.kernel.scripting.CmdSetLevelOfDetail;
import com.bingbaihanji.geo.common.kernel.scripting.CmdSetLineOpacity;
import com.bingbaihanji.geo.common.kernel.scripting.CmdSetLineStyle;
import com.bingbaihanji.geo.common.kernel.scripting.CmdSetLineThickness;
import com.bingbaihanji.geo.common.kernel.scripting.CmdSetPointSize;
import com.bingbaihanji.geo.common.kernel.scripting.CmdSetPointStyle;
import com.bingbaihanji.geo.common.kernel.scripting.CmdSetSeed;
import com.bingbaihanji.geo.common.kernel.scripting.CmdSetTooltipMode;
import com.bingbaihanji.geo.common.kernel.scripting.CmdSetTrace;
import com.bingbaihanji.geo.common.kernel.scripting.CmdSetValue;
import com.bingbaihanji.geo.common.kernel.scripting.CmdSetVisibleInView;
import com.bingbaihanji.geo.common.kernel.scripting.CmdShowAxesOrGrid;
import com.bingbaihanji.geo.common.kernel.scripting.CmdShowHideLayer;
import com.bingbaihanji.geo.common.kernel.scripting.CmdShowLabel;
import com.bingbaihanji.geo.common.kernel.scripting.CmdSlider;
import com.bingbaihanji.geo.common.kernel.scripting.CmdSlowPlot;
import com.bingbaihanji.geo.common.kernel.scripting.CmdStartAnimation;
import com.bingbaihanji.geo.common.kernel.scripting.CmdStartRecord;
import com.bingbaihanji.geo.common.kernel.scripting.CmdToolImage;
import com.bingbaihanji.geo.common.kernel.scripting.CmdTurtle;
import com.bingbaihanji.geo.common.kernel.scripting.CmdTurtleBack;
import com.bingbaihanji.geo.common.kernel.scripting.CmdTurtleDown;
import com.bingbaihanji.geo.common.kernel.scripting.CmdTurtleForward;
import com.bingbaihanji.geo.common.kernel.scripting.CmdTurtleLeft;
import com.bingbaihanji.geo.common.kernel.scripting.CmdTurtleRight;
import com.bingbaihanji.geo.common.kernel.scripting.CmdTurtleUp;
import com.bingbaihanji.geo.common.kernel.scripting.CmdUpdateConstruction;
import com.bingbaihanji.geo.common.kernel.scripting.CmdZoomIn;
import com.bingbaihanji.geo.common.kernel.scripting.CmdZoomOut;

/**
 * Factory for scripting commands.
 * @see CommandProcessorFactory
 */
public class ScriptingCommandProcessorFactory implements CommandProcessorFactory {
	@Override
	public CommandProcessor getProcessor(Commands command, Kernel kernel) {
		switch (command) {
			// scripting
			case Relation:
				return new CmdRelation(kernel);
			case CopyFreeObject:
				return new CmdCopyFreeObject(kernel);
			case DataFunction:
				return new CmdDataFunction(kernel);
			case SetColor:
				return new CmdSetColor(kernel);
			case SetBackgroundColor:
				return new CmdSetBackgroundColor(kernel);
			case SetDecoration:
				return new CmdSetDecoration(kernel);
			case SetDynamicColor:
				return new CmdSetDynamicColor(kernel);
			case SetConditionToShowObject:
				return new CmdSetConditionToShowObject(kernel);
			case SetFilling:
				return new CmdSetFilling(kernel);
			case SetLevelOfDetail:
				return new CmdSetLevelOfDetail(kernel);
			case SetLineOpacity:
				return new CmdSetLineOpacity(kernel);
			case SetLineThickness:
				return new CmdSetLineThickness(kernel);
			case SetLineStyle:
				return new CmdSetLineStyle(kernel);
			case SetPointStyle:
				return new CmdSetPointStyle(kernel);
			case SetPointSize:
				return new CmdSetPointSize(kernel);
			case SetFixed:
				return new CmdSetFixed(kernel);
			case SetTrace:
				return new CmdSetTrace(kernel);
			case Rename:
				return new CmdRename(kernel);
			case HideLayer:
				return new CmdShowHideLayer(kernel, false);
			case ShowLayer:
				return new CmdShowHideLayer(kernel, true);
			case SetCoords:
				return new CmdSetCoords(kernel);
			case Pan:
				return new CmdPan(kernel);
			case CenterView:
				return new CmdCenterView(kernel);
			case ZoomIn:
				return new CmdZoomIn(kernel);
			case SetSeed:
				return new CmdSetSeed(kernel);
			case ZoomOut:
				return new CmdZoomOut(kernel);
			case SetActiveView:
				return new CmdSetActiveView(kernel);
			case SelectObjects:
				return new CmdSelectObjects(kernel);
			case SetLayer:
				return new CmdSetLayer(kernel);
			case SetCaption:
				return new CmdSetCaption(kernel);
			case SetLabelMode:
				return new CmdSetLabelMode(kernel);
			case SetTooltipMode:
				return new CmdSetTooltipMode(kernel);
			case UpdateConstruction:
				return new CmdUpdateConstruction(kernel);
			case SetValue:
				return new CmdSetValue(kernel);
			case PlaySound:
				return new CmdPlaySound(kernel);
			case ReadText:
				return new CmdReadText(kernel);
			case ParseToNumber:
				return new CmdParseToNumber(kernel);
			case ParseToFunction:
				return new CmdParseToFunction(kernel);
			case StartAnimation:
				return new CmdStartAnimation(kernel);
			case SetPerspective:
				return new CmdPerspective(kernel);
			case StartRecord:
				return new CmdStartRecord(kernel);
			case Delete:
				return new CmdDelete(kernel);
			case Repeat:
				return new CmdRepeat(kernel);
			case Slider:
				return new CmdSlider(kernel);
			case Checkbox:
				return new CmdCheckbox(kernel);
			case Button:
				return new CmdButton(kernel);
			case Execute:
				return new CmdExecute(kernel);
			case GetTime:
				return new CmdGetTime(kernel);
			case ShowLabel:
				return new CmdShowLabel(kernel);
			case SetAxesRatio:
				return new CmdSetAxesRatio(kernel);
			case SetVisibleInView:
				return new CmdSetVisibleInView(kernel);
			case ShowAxes:
				return new CmdShowAxesOrGrid(kernel, Commands.ShowAxes);
			case ShowGrid:
				return new CmdShowAxesOrGrid(kernel, Commands.ShowGrid);
			case SlowPlot:
				return new CmdSlowPlot(kernel);
			case ToolImage:
				return new CmdToolImage(kernel);
			case Turtle:
				return new CmdTurtle(kernel);
			case TurtleForward:
				return new CmdTurtleForward(kernel);
			case TurtleBack:
				return new CmdTurtleBack(kernel);
			case TurtleLeft:
				return new CmdTurtleLeft(kernel);
			case TurtleRight:
				return new CmdTurtleRight(kernel);
			case TurtleUp:
				return new CmdTurtleUp(kernel);
			case TurtleDown:
				return new CmdTurtleDown(kernel);
			case RunClickScript:
				return new CmdRunClickScript(kernel);
			case RunUpdateScript:
				return new CmdRunUpdateScript(kernel);
			case SetImage:
				return new CmdSetImage(kernel);
			// case DensityPlot:
			// return new CmdDensityPlot(kernel);
			default:
				break;
		}
		return null;
	}
}
