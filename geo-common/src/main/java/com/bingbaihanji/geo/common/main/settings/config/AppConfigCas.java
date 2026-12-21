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
import com.bingbaihanji.geo.common.kernel.Kernel;
import com.bingbaihanji.geo.common.kernel.StringTemplate;
import com.bingbaihanji.geo.common.kernel.arithmetic.SymbolicMode;
import com.bingbaihanji.geo.common.kernel.arithmetic.filter.ExpressionFilter;
import com.bingbaihanji.geo.common.kernel.commands.filter.CommandArgumentFilter;
import com.bingbaihanji.geo.common.kernel.commands.selector.CommandFilter;
import com.bingbaihanji.geo.common.kernel.commands.selector.CommandFilterFactory;
import com.bingbaihanji.geo.common.kernel.geos.properties.FillType;
import com.bingbaihanji.geo.common.kernel.parser.function.ParserFunctionsFactory;
import com.bingbaihanji.geo.common.main.settings.config.equationforms.DefaultEquationBehaviour;
import com.bingbaihanji.geo.common.main.settings.updater.CasSettingsUpdater;
import com.bingbaihanji.geo.common.main.settings.updater.SettingsUpdater;
import com.bingbaihanji.geo.common.main.syntax.suggestionfilter.CASSyntaxFilter;
import com.bingbaihanji.geo.common.main.syntax.suggestionfilter.SyntaxFilter;
import com.bingbaihanji.geo.common.properties.factory.CasPropertiesFactory;
import com.bingbaihanji.geo.common.properties.factory.PropertiesFactory;
import org.jspecify.annotations.Nullable;

/**
 * Config for CAS Calculator app
 */
public class AppConfigCas extends AppConfigGraphing {

	public AppConfigCas() {
		super(GeoGebraConstants.CAS_APPCODE, null);
	}

	public AppConfigCas(String appCode) {
		super(appCode, GeoGebraConstants.CAS_APPCODE);
	}

	@Override
	public String getAppTitle() {
		return "CASCalculator";
	}

	@Override
	public String getAppName() {
		return "GeoGebraCASCalculator";
	}

	@Override
	public String getAppNameShort() {
		return "CAS";
	}

	@Override
	public String getAppNameWithoutCalc() {
		return "CAS";
	}

	@Override
	public String getTutorialKey() {
		return getSubAppCode() == null ? "cas_tutorials" : "TutorialSuite";
	}

	@Override
	public boolean isCASEnabled() {
		return true;
	}

	@Override
	public String getPreferencesKey() {
		return "_cas";
	}

	@Override
	public SymbolicMode getSymbolicMode() {
		return SymbolicMode.SYMBOLIC_AV;
	}

	@Override
	public CommandFilter createCommandFilter() {
		return CommandFilterFactory.createCasCommandFilter();
	}

	@Override
	public CommandArgumentFilter getCommandArgumentFilter() {
		return null;
	}

	@Override
	public @Nullable SyntaxFilter newCommandSyntaxFilter() {
		return new CASSyntaxFilter();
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
	public boolean showToolsPanel() {
		return false;
	}

	@Override
	public GeoGebraConstants.Version getVersion() {
		return GeoGebraConstants.Version.CAS;
	}

	@Override
	public String getExamMenuItemText() {
		return "ExamCAS.short";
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
	public ExpressionFilter createExpressionFilter() {
		return null;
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
	public int getDefaultAngleUnit() {
		return Kernel.ANGLE_RADIANT;
	}

	@Override
	public boolean isAngleUnitSettingEnabled() {
		return false;
	}

	@Override
	public boolean isCoordinatesObjectSettingEnabled() {
		return true;
	}

	@Override
	public SettingsUpdater createSettingsUpdater() {
		return new CasSettingsUpdater();
	}

	@Override
	public PropertiesFactory createPropertiesFactory() {
		return new CasPropertiesFactory();
	}

	@Override
	public StringTemplate getOutputStringTemplate() {
		return StringTemplate.numericLatex;
	}

	@Override
	public boolean hasLabelForDescription() {
		return false;
	}

	@Override
	public void initializeEquationBehaviour() {
		equationBehaviour = new DefaultEquationBehaviour();
	}
}
