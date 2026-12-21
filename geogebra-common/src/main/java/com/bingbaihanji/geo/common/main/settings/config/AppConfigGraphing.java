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

package com.bingbaihanji.geo.common.main.settings.config;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import com.bingbaihanji.geo.common.GeoGebraConstants;
import com.bingbaihanji.geo.common.gui.toolcategorization.AppType;
import com.bingbaihanji.geo.common.io.layout.DockPanelData;
import com.bingbaihanji.geo.common.io.layout.Perspective;
import com.bingbaihanji.geo.common.kernel.Kernel;
import com.bingbaihanji.geo.common.kernel.StringTemplate;
import com.bingbaihanji.geo.common.kernel.arithmetic.SymbolicMode;
import com.bingbaihanji.geo.common.kernel.arithmetic.filter.ExpressionFilter;
import com.bingbaihanji.geo.common.kernel.arithmetic.filter.graphing.GraphingExpressionFilterFactory;
import com.bingbaihanji.geo.common.kernel.commands.filter.CommandArgumentFilter;
import com.bingbaihanji.geo.common.kernel.commands.filter.GraphingCommandArgumentFilter;
import com.bingbaihanji.geo.common.kernel.commands.selector.CommandFilter;
import com.bingbaihanji.geo.common.kernel.commands.selector.CommandFilterFactory;
import com.bingbaihanji.geo.common.kernel.geos.properties.FillType;
import com.bingbaihanji.geo.common.kernel.parser.function.ParserFunctionsFactory;
import com.bingbaihanji.geo.common.main.App;
import com.bingbaihanji.geo.common.main.AppKeyboardType;
import com.bingbaihanji.geo.common.main.settings.AlgebraStyle;
import com.bingbaihanji.geo.common.main.settings.LabelVisibility;
import com.bingbaihanji.geo.common.main.settings.config.equationforms.EquationBehaviourStandaloneGraphing;
import com.bingbaihanji.geo.common.main.syntax.suggestionfilter.GraphingSyntaxFilter;
import com.bingbaihanji.geo.common.main.syntax.suggestionfilter.SyntaxFilter;
import com.bingbaihanji.geo.common.properties.factory.DefaultPropertiesFactory;
import com.bingbaihanji.geo.common.properties.factory.PropertiesFactory;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

/**
 * Config for Graphing Calculator app
 */
public class AppConfigGraphing extends AbstractAppConfig {

	public AppConfigGraphing() {
		super(GeoGebraConstants.GRAPHING_APPCODE);
	}

	public AppConfigGraphing(String appCode) {
		super(appCode, GeoGebraConstants.GRAPHING_APPCODE);
	}

	AppConfigGraphing(String appCode, String subAppCode) {
		super(appCode, subAppCode);
	}

	@Override
	public void adjust(DockPanelData dp) {
		if (dp.getViewId() == App.VIEW_ALGEBRA) {
			dp.setLocation("3");
		} else if (dp.getViewId() == App.VIEW_EUCLIDIAN) {
			dp.setLocation("1");
		}
	}

	@Override
	public String getAVTitle() {
		return "Algebra";
	}

	@Override
	public String getAppTitle() {
		return "GraphingCalculator";
	}

	@Override
	public String getAppName() {
		return "GeoGebraGraphingCalculator";
	}

	@Override
	public String getAppNameShort() {
		return "GraphingCalculator.short";
	}

	@Override
	public String getAppNameWithoutCalc() {
		return "GraphingCalculator.short";
	}

	@Override
	public String getTutorialKey() {
		return "TutorialGraphing";
	}

	@Override
	public boolean showKeyboardHelpButton() {
		return true;
	}

	@Override
	public boolean hasPreviewPoints() {
		return true;
	}

	@Override
	public boolean allowsSuggestions() {
		return true;
	}

	@Override
	public boolean shouldKeepRatioEuclidian() {
		return false;
	}

	@Override
	public int getDefaultPrintDecimals() {
		return Kernel.STANDARD_PRINT_DECIMALS_GRAPHING;
	}

	@Override
	public boolean hasSingleEuclidianViewWhichIs3D() {
		return false;
	}

	@Override
	public int[] getDecimalPlaces() {
		return new int[] {0, 1, 2, 3, 4, 5, 10, 13, 15};
	}

	@Override
	public int[] getSignificantFigures() {
		return new int[] {3, 5, 10, 15};
	}

	@Override
	public boolean isGreekAngleLabels() {
		return true;
	}

	@Override
	public boolean isCASEnabled() {
		return false;
	}

	@Override
	public String getPreferencesKey() {
		return "_graphing";
	}

	@Override
	public String getForcedPerspective() {
		return Perspective.GRAPHING + "";
	}

	@Override
	public boolean isEnableStructures() {
		return true;
	}

	@Override
	public AppType getToolbarType() {
		return AppType.GRAPHING_CALCULATOR;
	}

	@Override
	public boolean showGridOnFileNew() {
		return true;
	}

	@Override
	public boolean showAxesOnFileNew() {
		return true;
	}

	@Override
	public boolean hasTableView() {
		return true;
	}

	@Override
	public SymbolicMode getSymbolicMode() {
		return SymbolicMode.NONE;
	}

	@Override
	public boolean hasSlidersInAV() {
		return true;
	}

	@Override
	public boolean hasAutomaticLabels() {
		return true;
	}

	@Override
	public boolean hasAutomaticSliders() {
		return true;
	}

	@Override
	public @NonNull AlgebraStyle getDefaultAlgebraStyle() {
		return AlgebraStyle.DEFINITION_AND_VALUE;
	}

	@Override
	public String getDefaultSearchTag() {
		return "ft.phone-2d";
	}

	@Override
	public LabelVisibility getDefaultLabelingStyle() {
		return LabelVisibility.AlwaysOn;
	}

	@Override
	public CommandFilter createCommandFilter() {
		return CommandFilterFactory.createGraphingCommandFilter();
	}

	@Override
	public CommandArgumentFilter getCommandArgumentFilter() {
		return new GraphingCommandArgumentFilter();
	}

	@Override
	public @Nullable SyntaxFilter newCommandSyntaxFilter() {
		return new GraphingSyntaxFilter();
	}

	@Override
	public boolean showToolsPanel() {
		return true;
	}

	@Override
	public GeoGebraConstants.Version getVersion() {
		return GeoGebraConstants.Version.GRAPHING;
	}

	@Override
	public boolean hasExam() {
		return true;
	}

	@Override
	public String getExamMenuItemText() {
		return "ExamGraphingCalc.short";
	}

	@Override
	public Set<FillType> getAvailableFillTypes() {
		Set<FillType> set = new HashSet<>(Arrays.asList(FillType.values()));
		set.remove(FillType.IMAGE);
		return set;
	}

	@Override
	public boolean isObjectDraggingRestricted() {
		return true;
	}

	@Override
	public int getDefaultAngleUnit() {
		return Kernel.ANGLE_DEGREE;
	}

	@Override
	public boolean isAngleUnitSettingEnabled() {
		return true;
	}

	@Override
	public boolean isCoordinatesObjectSettingEnabled() {
		return false;
	}

	@Override
	public PropertiesFactory createPropertiesFactory() {
		return new DefaultPropertiesFactory();
	}

	@Override
	public boolean disableTraceCM() {
		return false;
	}

	@Override
	public AppKeyboardType getKeyboardType() {
		return AppKeyboardType.GRAPHING;
	}

	@Override
	public ExpressionFilter createExpressionFilter() {
		return GraphingExpressionFilterFactory.createFilter();
	}

	@Override
	public ParserFunctionsFactory createParserFunctionsFactory() {
		return ParserFunctionsFactory.createGraphingParserFunctionsFactory();
	}

	@Override
	public void initializeEquationBehaviour() {
		equationBehaviour = new EquationBehaviourStandaloneGraphing();
	}

	@Override
	public boolean shouldHideEquations() {
		return true;
	}

	@Override
	public boolean hasAnsButtonInAv() {
		return true;
	}

	@Override
	public StringTemplate getOutputStringTemplate() {
		return StringTemplate.latexTemplate;
	}

	@Override
	public boolean sendKeyboardEvents() {
		return false;
	}

	@Override
	public boolean hasLabelForDescription() {
		return true;
	}

	@Override
	public boolean hasEuclidianView() {
		return true;
	}

	@Override
	public boolean hasDistributionView() {
		return false;
	}

	@Override
	public boolean hasAlgebraView() {
		return true;
	}

	@Override
	public boolean hasSpreadsheetView() {
		return true;
	}
}
