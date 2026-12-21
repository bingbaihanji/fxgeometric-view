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
import com.bingbaihanji.geo.common.io.layout.Perspective;
import com.bingbaihanji.geo.common.kernel.arithmetic.filter.ExpressionFilter;
import com.bingbaihanji.geo.common.kernel.arithmetic.filter.ScientificOperationArgumentFilter;
import com.bingbaihanji.geo.common.kernel.commands.filter.CommandArgumentFilter;
import com.bingbaihanji.geo.common.kernel.commands.filter.ScientificCommandArgumentFilter;
import com.bingbaihanji.geo.common.kernel.commands.selector.CommandFilter;
import com.bingbaihanji.geo.common.kernel.commands.selector.CommandFilterFactory;
import com.bingbaihanji.geo.common.kernel.geos.properties.FillType;
import com.bingbaihanji.geo.common.kernel.parser.function.ParserFunctionsFactory;
import com.bingbaihanji.geo.common.main.AppKeyboardType;
import com.bingbaihanji.geo.common.main.settings.config.equationforms.DefaultEquationBehaviour;
import com.bingbaihanji.geo.common.main.syntax.suggestionfilter.ScientificSyntaxFilter;
import com.bingbaihanji.geo.common.main.syntax.suggestionfilter.SyntaxFilter;
import com.bingbaihanji.geo.common.properties.factory.PropertiesFactory;
import com.bingbaihanji.geo.common.properties.factory.ScientificPropertiesFactory;
import org.jspecify.annotations.Nullable;

/**
 * Config for Scientific Calculator app
 */
public class AppConfigScientific extends AppConfigGraphing {

	public AppConfigScientific(String appCode) {
		super(appCode, GeoGebraConstants.SCIENTIFIC_APPCODE);
	}

	public AppConfigScientific() {
		super(GeoGebraConstants.SCIENTIFIC_APPCODE, null);
	}

	@Override
	public String getAppTitle() {
		return "ScientificCalculator";
	}

	@Override
	public String getAppName() {
		return "GeoGebraScientificCalculator";
	}

	@Override
	public String getAppNameShort() {
		return "ScientificCalculator.short";
	}

	@Override
	public String getAppNameWithoutCalc() {
		return "Scientific";
	}

	@Override
	public String getTutorialKey() {
		return "TutorialScientific";
	}

	@Override
	public boolean allowsSuggestions() {
		return false;
	}

	@Override
	public boolean showToolsPanel() {
		return false;
	}

	@Override
	public boolean isGreekAngleLabels() {
		return false;
	}

	@Override
	public String getForcedPerspective() {
		return Perspective.SCIENTIFIC + "";
	}

	@Override
	public boolean isEnableStructures() {
		return false;
	}

	@Override
	public boolean hasSlidersInAV() {
		return false;
	}

	@Override
	public boolean hasAutomaticLabels() {
		return false;
	}

	@Override
	public boolean hasAutomaticSliders() {
		return false;
	}

	@Override
	public CommandFilter createCommandFilter() {
		return CommandFilterFactory.createSciCalcCommandFilter();
	}

	@Override
	public CommandArgumentFilter getCommandArgumentFilter() {
		return new ScientificCommandArgumentFilter();
	}

	@Override
	public @Nullable SyntaxFilter newCommandSyntaxFilter() {
		return new ScientificSyntaxFilter();
	}

	@Override
	public GeoGebraConstants.Version getVersion() {
		return GeoGebraConstants.Version.SCIENTIFIC;
	}

	@Override
	public boolean hasExam() {
		return getSubAppCode() != null; // only suite scicalc has exam
	}

	@Override
	public String getExamMenuItemText() {
		return "";
	}

	@Override
	public Set<FillType> getAvailableFillTypes() {
		return new HashSet<>(Arrays.asList(FillType.values()));
	}

	@Override
	public boolean isObjectDraggingRestricted() {
		return false;
	}

	@Override
	public void initializeEquationBehaviour() {
		equationBehaviour = new DefaultEquationBehaviour();
	}

	@Override
	public ExpressionFilter createExpressionFilter() {
		return ScientificOperationArgumentFilter.INSTANCE;
	}

	@Override
	public ParserFunctionsFactory createParserFunctionsFactory() {
		return ParserFunctionsFactory.createParserFunctionsFactory();
	}

	@Override
	public boolean shouldHideEquations() {
		return false;
	}

	@Override
	public PropertiesFactory createPropertiesFactory() {
		return new ScientificPropertiesFactory();
	}

	@Override
	public AppKeyboardType getKeyboardType() {
		return AppKeyboardType.SCIENTIFIC;
	}

	@Override
	public boolean hasLabelForDescription() {
		return true;
	}

	@Override
	public boolean hasEuclidianView() {
		return false;
	}

	@Override
	public boolean hasOneVarStatistics() {
		return false;
	}

	@Override
	public boolean hasSpreadsheetView() {
		return false;
	}

	@Override
	public boolean hasDataImport() {
		return false;
	}

	@Override
	public boolean isCASEnabled() {
		return getSubAppCode() != null;
	}
}
