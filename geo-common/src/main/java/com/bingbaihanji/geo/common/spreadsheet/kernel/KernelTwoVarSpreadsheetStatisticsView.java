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

import com.bingbaihanji.geo.common.gui.view.table.dialog.StatisticGroup;
import com.bingbaihanji.geo.common.gui.view.table.dialog.StatisticGroupsBuilder;
import com.bingbaihanji.geo.common.kernel.Kernel;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.GeoList;
import com.bingbaihanji.geo.common.kernel.statistics.AlgoCellRange;
import com.bingbaihanji.geo.common.spreadsheet.core.SpreadsheetReference;
import com.bingbaihanji.geo.common.spreadsheet.core.SpreadsheetStatistics;
import com.bingbaihanji.geo.common.spreadsheet.core.SpreadsheetStatistics.Input.TwoVarInput;
import com.bingbaihanji.geo.common.spreadsheet.core.SpreadsheetStatistics.Result;
import com.bingbaihanji.geo.common.spreadsheet.core.SpreadsheetStatistics.StatisticsReferenceDelegate;
import com.bingbaihanji.geo.common.spreadsheet.core.SpreadsheetStatisticsView;
import com.bingbaihanji.geo.common.spreadsheet.core.TabularRange;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

public final class KernelTwoVarSpreadsheetStatisticsView
		extends KernelSpreadsheetStatisticsView<TwoVarInput>
		implements SpreadsheetStatisticsView.TwoVar {

	private @Nullable AlgoCellRange algoCellRangeX;
	private @Nullable AlgoCellRange algoCellRangeY;

	KernelTwoVarSpreadsheetStatisticsView(
			@NonNull Kernel kernel,
			@NonNull StatisticGroupsBuilder statisticGroupsBuilder,
			@NonNull TabularRange range,
			@NonNull StatisticsReferenceDelegate statisticsReferenceDelegate) {
		super(
				kernel,
				statisticGroupsBuilder,
				new TwoVarInput(range),
				"2VariableStatistics",
				statisticsReferenceDelegate);
		recalculate();
	}

	// -- KernelSpreadsheetStatisticsView --

	@Override
	protected @NonNull Result calculate(@NonNull TwoVarInput input) {
		SpreadsheetReference inputRangeX = input.cellRangeX();
		if (inputRangeX == null || inputRangeX.isSingleCell()) {
			return newInvalidResult(
					SpreadsheetStatistics.Error.TWO_NUMERIC_DATA_RANGES_OF_EQUAL_LENGTH_REQUIRED,
					SpreadsheetStatistics.DataRange.X);
		}
		SpreadsheetReference inputRangeY = input.cellRangeY();

		if (inputRangeY == null
				|| inputRangeY.isSingleCell()
				|| inputRangeX.cellCount() != inputRangeY.cellCount()) {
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
		List<StatisticGroup> statistics = statisticGroupsBuilder.buildTwoVariableStatistics(
				cleanedLists[0], "x",
				cleanedLists[1], "y");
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
	public void updateInputRange(
			@NonNull SpreadsheetReference reference, SpreadsheetStatistics.DataRange range) {
		setInput(
				range == SpreadsheetStatistics.DataRange.X
						? new TwoVarInput(reference, getInput().cellRangeY())
						: new TwoVarInput(getInput().cellRangeX(), reference));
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
	}

	@Override
	public int getViewID() {
		return 737;
	}
}
