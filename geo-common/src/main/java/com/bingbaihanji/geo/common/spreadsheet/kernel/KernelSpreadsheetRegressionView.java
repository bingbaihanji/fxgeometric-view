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

package com.bingbaihanji.geo.common.spreadsheet.kernel;

import java.util.List;

import com.bingbaihanji.geo.common.gui.view.table.dialog.RegressionBuilder;
import com.bingbaihanji.geo.common.gui.view.table.dialog.StatisticGroup;
import com.bingbaihanji.geo.common.gui.view.table.dialog.StatisticGroupsBuilder;
import com.bingbaihanji.geo.common.gui.view.table.regression.RegressionSpecification;
import com.bingbaihanji.geo.common.gui.view.table.regression.RegressionSpecificationBuilder;
import com.bingbaihanji.geo.common.kernel.Kernel;
import com.bingbaihanji.geo.common.kernel.arithmetic.Command;
import com.bingbaihanji.geo.common.kernel.arithmetic.MyVecNode;
import com.bingbaihanji.geo.common.kernel.commands.EvalInfo;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.GeoList;
import com.bingbaihanji.geo.common.kernel.statistics.AlgoCellRange;
import com.bingbaihanji.geo.common.spreadsheet.core.SpreadsheetReference;
import com.bingbaihanji.geo.common.spreadsheet.core.SpreadsheetStatistics;
import com.bingbaihanji.geo.common.spreadsheet.core.SpreadsheetStatistics.Input.RegressionInput;
import com.bingbaihanji.geo.common.spreadsheet.core.SpreadsheetStatistics.Result;
import com.bingbaihanji.geo.common.spreadsheet.core.SpreadsheetStatistics.StatisticsReferenceDelegate;
import com.bingbaihanji.geo.common.spreadsheet.core.SpreadsheetStatisticsView;
import com.bingbaihanji.geo.common.spreadsheet.core.TabularRange;
import com.bingbaihanji.geo.common.util.debug.Log;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

public final class KernelSpreadsheetRegressionView
		extends KernelSpreadsheetStatisticsView<RegressionInput>
		implements SpreadsheetStatisticsView.Regression {

	private @Nullable AlgoCellRange algoCellRangeX;
	private @Nullable AlgoCellRange algoCellRangeY;
	private final @NonNull List<RegressionSpecification> regressionSpecifications;
	private RegressionSpecification regressionSpecification;

	KernelSpreadsheetRegressionView(
			@NonNull Kernel kernel,
			@NonNull StatisticGroupsBuilder statisticGroupsBuilder,
			@NonNull RegressionSpecificationBuilder regressionSpecificationBuilder,
			@NonNull TabularRange range,
			@NonNull StatisticsReferenceDelegate statisticsReferenceDelegate) {
		super(
				kernel,
				statisticGroupsBuilder,
				new RegressionInput(range),
				"Regression",
				statisticsReferenceDelegate);
		this.regressionSpecifications =
				regressionSpecificationBuilder.getForListSize(Integer.MAX_VALUE);
		recalculate();
	}

	// -- KernelSpreadsheetStatisticsView --

	@Override
	protected @NonNull Result calculate(@NonNull RegressionInput input) {
		SpreadsheetReference inputRangeX = input.cellRangeX();
		if (inputRangeX == null || inputRangeX.isSingleCell()) {
			return newInvalidResult(
					SpreadsheetStatistics.Error.TWO_NUMERIC_DATA_RANGES_OF_EQUAL_LENGTH_REQUIRED,
					SpreadsheetStatistics.DataRange.X);
		}
		SpreadsheetReference inputRangeY = input.cellRangeY();
		if (inputRangeY == null || inputRangeY.isSingleCell()) {
			return newInvalidResult(
					SpreadsheetStatistics.Error.TWO_NUMERIC_DATA_RANGES_OF_EQUAL_LENGTH_REQUIRED,
					SpreadsheetStatistics.DataRange.Y);
		}
		algoCellRangeX = setCellRange(inputRangeX, algoCellRangeX);
		algoCellRangeX.compute();
		GeoList listX = algoCellRangeX.getList();

		algoCellRangeY = setCellRange(inputRangeY, algoCellRangeY);
		algoCellRangeY.compute();
		GeoList listY = algoCellRangeY.getList();

		GeoList[] cleanedLists = statisticGroupsBuilder.getCleanListsTwoVariable(listX, listY);
		if (cleanedLists.length < 2
				|| cleanedLists[0].isEmptyList()
				|| cleanedLists[1].isEmptyList()
				|| cleanedLists[0].size() != cleanedLists[1].size()) {
			return newInvalidResult(
					SpreadsheetStatistics.Error.TWO_NUMERIC_DATA_RANGES_OF_EQUAL_LENGTH_REQUIRED, null);
		}
		regressionSpecification = input.regression();
		if (regressionSpecification == null) {
			regressionSpecification = regressionSpecifications.get(0);
		}
		List<StatisticGroup> statistics = new RegressionBuilder(cleanedLists[0], cleanedLists[1])
				.getRegression(regressionSpecification);
		if (statistics.isEmpty()) {
			return newInvalidResult(
					SpreadsheetStatistics.Error.TWO_NUMERIC_DATA_RANGES_OF_EQUAL_LENGTH_REQUIRED, null);
		}
		return new Result.GroupList(statistics);
	}

	@Override
	protected boolean isWithinAlgoRange(@NonNull GeoElement element) {
		SpreadsheetReference cellRangeX = getInput().cellRangeX();
		SpreadsheetReference cellRangeY = getInput().cellRangeY();
		return cellRangeX != null && isElementInRange(element, cellRangeX)
				|| cellRangeY != null && isElementInRange(element, cellRangeY);
	}

	@Override
	public @NonNull List<RegressionSpecification> getRegressionSpecifications() {
		return regressionSpecifications;
	}

	@Override
	public void updateInputRange(
			@NonNull SpreadsheetReference reference, SpreadsheetStatistics.DataRange range) {
		setInput(
				range == SpreadsheetStatistics.DataRange.X
						? new RegressionInput(reference, getInput().cellRangeY(), getInput().regression())
						: new RegressionInput(getInput().cellRangeX(), reference, getInput().regression()));
	}

	@Override
	public void tearDown() {
		super.tearDown();

		if (algoCellRangeX != null) {
			algoCellRangeX.remove();
			algoCellRangeX = null;
		}
		if (algoCellRangeY != null) {
			algoCellRangeY.remove();
			algoCellRangeY = null;
		}
		regressionSpecification = null;
	}

	// -- View

	@Override
	public void reset() {
		super.reset();

		if (algoCellRangeX != null) {
			algoCellRangeX.remove();
			algoCellRangeX = null;
		}
		if (algoCellRangeY != null) {
			algoCellRangeY.remove();
			algoCellRangeY = null;
		}
		regressionSpecification = null;
	}

	@Override
	public void plotResult() {
		getResult(); // ensure result calculated
		if (regressionSpecification != null && algoCellRangeX != null && algoCellRangeY != null) {
			Command command = regressionSpecification.buildCommand(
					kernel, new MyVecNode(kernel, algoCellRangeX.getList(), algoCellRangeY.getList()));
			EvalInfo info = new EvalInfo(true, true).withSymbolicMode(kernel.getSymbolicMode());
			try {
				kernel.getAlgebraProcessor().processValidExpression(command, info);
				kernel.getApplication().storeUndoInfo();
			} catch (Exception e) {
				Log.error(e);
			}
		}
	}

	@Override
	public int getViewID() {
		return 747;
	}
}
