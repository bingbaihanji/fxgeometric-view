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

package com.bingbaihanji.geo.common.gui.view.algebra;

import java.util.ArrayList;
import java.util.Arrays;

import com.bingbaihanji.geo.common.gui.view.algebra.scicalc.LabelHiderCallback;
import com.bingbaihanji.geo.common.kernel.algos.GetCommand;
import com.bingbaihanji.geo.common.kernel.arithmetic.SymbolicMode;
import com.bingbaihanji.geo.common.kernel.commands.AlgebraProcessor;
import com.bingbaihanji.geo.common.kernel.commands.CommandNotLoadedError;
import com.bingbaihanji.geo.common.kernel.commands.Commands;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.GeoList;
import com.bingbaihanji.geo.common.kernel.geos.GeoSymbolic;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoElementND;
import com.bingbaihanji.geo.common.main.error.ErrorHelper;
import com.bingbaihanji.geo.common.scientific.LabelController;

public final class SuggestionStatistics extends Suggestion {

	private static Suggestion INSTANCE = new SuggestionStatistics();

	private static final int MIN = 0;
	private static final int Q1 = 1;
	private static final int MEDIAN = 2;
	private static final int Q3 = 3;
	private static final int MAX = 4;

	private ArrayList<String> statCommands = new ArrayList<>(Arrays.asList(
			Commands.Min.getCommand(),
			Commands.Q1.getCommand(),
			Commands.Median.getCommand(),
			Commands.Q3.getCommand(),
			Commands.Max.getCommand()));

	@Override
	public void runCommands(GeoElementND geo) {
		boolean[] neededAlgos = getNeededAlgos(geo);
		boolean isSymbolicMode = geo.getKernel().getSymbolicMode() == SymbolicMode.SYMBOLIC_AV;
		String cmd;

		new LabelController().ensureHasLabel(geo);
		checkDependentAlgo(geo, INSTANCE, neededAlgos);

		AlgebraProcessor algebraProcessor = geo.getKernel().getAlgebraProcessor();

		if (neededAlgos[MIN]) {
			cmd = "Min[" + geo.getLabelSimple() + "]";
			processCommand(algebraProcessor, cmd, isSymbolicMode);
		}
		if (neededAlgos[Q1]) {
			cmd = "Q1[" + geo.getLabelSimple() + "]";
			processCommand(algebraProcessor, cmd, isSymbolicMode);
		}
		if (neededAlgos[MEDIAN]) {
			cmd = "Median[" + geo.getLabelSimple() + "]";
			processCommand(algebraProcessor, cmd, isSymbolicMode);
		}
		if (neededAlgos[Q3]) {
			cmd = "Q3[" + geo.getLabelSimple() + "]";
			processCommand(algebraProcessor, cmd, isSymbolicMode);
		}
		if (neededAlgos[MAX]) {
			cmd = "Max[" + geo.getLabelSimple() + "]";
			processCommand(algebraProcessor, cmd, isSymbolicMode);
		}
	}

	private static void ensureCommandsAreLoaded(AlgebraProcessor algebraProcessor) {
		try {
			algebraProcessor.getCommandDispatcher().getStatsCommandProcessorFactory();
		} catch (CommandNotLoadedError expected) {
			// ignore
		}
	}

	private void processCommand(
			AlgebraProcessor algebraProcessor, String cmd, boolean isSymbolicMode) {
		LabelHiderCallback callback;
		if (isSymbolicMode) {
			callback = new LabelHiderCallback();
			callback.setStoreUndo(false);
		} else {
			callback = null;
		}
		algebraProcessor.processAlgebraCommandNoExceptionHandling(
				cmd, false, ErrorHelper.silent(), false, callback);
	}

	private static boolean[] getNeededAlgos(GeoElementND geo) {
		boolean[] neededAlgos = {true, true, true, true, true};

		GeoElementND statGeoElement =
				geo instanceof GeoSymbolic ? ((GeoSymbolic) geo).getTwinGeo() : geo;

		if (statGeoElement instanceof GeoList && ((GeoList) statGeoElement).size() < 2) {
			neededAlgos[Q1] = false;
			neededAlgos[Q3] = false;
		}

		return neededAlgos;
	}

	/**
	 * @param geo construction element
	 * @return statistics suggestion if applicable
	 */
	public static Suggestion get(GeoElement geo) {
		if (isListOfNumbers(geo) && !checkDependentAlgo(geo, INSTANCE, getNeededAlgos(geo))) {
			ensureCommandsAreLoaded(geo.getKernel().getAlgebraProcessor());
			return INSTANCE;
		}
		return null;
	}

	private static boolean isListOfNumbers(GeoElementND geoElement) {
		GeoElementND statGeoElement =
				geoElement instanceof GeoSymbolic ? ((GeoSymbolic) geoElement).getTwinGeo() : geoElement;

		if (statGeoElement instanceof GeoList && ((GeoList) statGeoElement).size() > 0) {
			GeoList geoList = (GeoList) statGeoElement;
			return geoList.elements().allMatch(GeoElement::isGeoNumeric);
		}
		return false;
	}

	@Override
	protected boolean allAlgosExist(
			GetCommand className, GeoElement[] input, boolean[] algosMissing) {

		if (statCommands.contains(className.getCommand())) {
			algosMissing[statCommands.indexOf(className.getCommand())] = false;
		}

		return !algosMissing[MIN]
				&& !algosMissing[Q1]
				&& !algosMissing[MEDIAN]
				&& !algosMissing[Q3]
				&& !algosMissing[MAX];
	}
}
