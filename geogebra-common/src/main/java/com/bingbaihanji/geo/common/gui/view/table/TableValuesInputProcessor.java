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

package com.bingbaihanji.geo.common.gui.view.table;

import com.bingbaihanji.geo.common.GeoGebraConstants;
import com.bingbaihanji.geo.common.kernel.Construction;
import com.bingbaihanji.geo.common.kernel.advanced.AlgoParseToNumberOrFunction;
import com.bingbaihanji.geo.common.kernel.commands.CommandNotLoadedError;
import com.bingbaihanji.geo.common.kernel.commands.Commands;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.GeoList;
import com.bingbaihanji.geo.common.kernel.geos.GeoText;
import org.jspecify.annotations.NonNull;

public class TableValuesInputProcessor implements TableValuesProcessor {

	private final Construction cons;
	private final TableValuesView tableValues;
	private final TableValuesModel model;

	/**
	 * Creates a TableValuesInputProcessor
	 * @param cons construction
	 * @param tableValues Table Values view
	 */
	public TableValuesInputProcessor(Construction cons, TableValuesView tableValues) {
		this.cons = cons;
		this.tableValues = tableValues;
		model = tableValues.getTableValuesModel();
	}

	@Override
	public void processInput(@NonNull String input, GeoList list, int rowIndex) {
		GeoElement element = parseInput(input);
		if (model.isEmptyValue(element) && (list == null || rowIndex >= list.size())) {
			// Do not process empty input at the end of the table
			// And do not add empty element to an already empty list
			return;
		}
		GeoList column = ensureList(list);
		tableValues.set(element, column, rowIndex);
		if (list != null) {
			tableValues.updateValuesNoBatch(list);
		} else if (tableValues.getPoints() != null) {
			tableValues.getPoints().setPointsVisible(column.getTableColumn(), true);
		}
		cons.getKernel().notifyRepaint();
	}

	private GeoList ensureList(GeoList list) {
		if (list != null) {
			ensureXColumnLabel(list);
			return list;
		}
		GeoList column = new GeoList(cons);
		column.setAuxiliaryObject(true);
		column.notifyAdd();
		tableValues.doShowColumn(column);
		return column;
	}

	private void ensureXColumnLabel(GeoList list) {
		if (tableValues.getValues() == list && !list.isLabelSet()) {
			model.setupXValues(list);
			list.setLabel(cons.buildIndexedLabel("x", false));
			if (GeoGebraConstants.PROBABILITY_APPCODE.equals(
					cons.getApplication().getConfig().getSubAppCode())) {
				cons.removeFromConstructionList(list);
			}
		}
	}

	private GeoElement parseInput(String input) {
		String trimmedInput = input.trim();
		if (trimmedInput.isEmpty()) {
			return model.createEmptyValue();
		}
		try {
			double parsedInput = Double.parseDouble(trimmedInput);
			return model.createValue(parsedInput);
		} catch (NumberFormatException e) {
			preloadScripting();
			AlgoParseToNumberOrFunction algoParseToNumberOrFunction = new AlgoParseToNumberOrFunction(
					cons, new GeoText(cons, input), null, Commands.ParseToNumber, null);
			GeoElement el = algoParseToNumberOrFunction.getOutput(0);
			if (el.isDefined()) {
				algoParseToNumberOrFunction.remove();
				el.setParentAlgorithm(null);
			}
			return el;
		}
	}

	private void preloadScripting() {
		try {
			cons.getKernel()
					.getAlgebraProcessor()
					.getCommandDispatcher()
					.getScriptingCommandProcessorFactory();
		} catch (CommandNotLoadedError expected) {
			// preloading
		}
	}
}
