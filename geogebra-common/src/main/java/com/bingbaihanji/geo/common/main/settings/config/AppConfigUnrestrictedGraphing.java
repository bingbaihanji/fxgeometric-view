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
import com.bingbaihanji.geo.common.kernel.arithmetic.filter.ExpressionFilter;
import com.bingbaihanji.geo.common.kernel.commands.filter.CommandArgumentFilter;
import com.bingbaihanji.geo.common.kernel.commands.selector.CommandFilter;
import com.bingbaihanji.geo.common.kernel.geos.properties.FillType;
import com.bingbaihanji.geo.common.kernel.parser.function.ParserFunctionsFactory;
import com.bingbaihanji.geo.common.main.AppKeyboardType;
import com.bingbaihanji.geo.common.main.settings.config.equationforms.DefaultEquationBehaviour;
import com.bingbaihanji.geo.common.main.syntax.suggestionfilter.SyntaxFilter;
import org.jspecify.annotations.Nullable;

/**
 * Config for the Suite app (currently graphing before tool removal)
 */
public class AppConfigUnrestrictedGraphing extends AppConfigGraphing {

	public AppConfigUnrestrictedGraphing() {
		super(GeoGebraConstants.SUITE_APPCODE, null);
	}

	public AppConfigUnrestrictedGraphing(String appCode) {
		super(appCode, GeoGebraConstants.GRAPHING_APPCODE);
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
	public String getAppTitle() {
		return "CalculatorSuite";
	}

	@Override
	public String getAppName() {
		return "GeoGebraCalculatorSuite";
	}

	@Override
	public String getAppNameShort() {
		return GeoGebraConstants.SUITE_SHORT_NAME;
	}

	@Override
	public CommandArgumentFilter getCommandArgumentFilter() {
		return null;
	}

	@Override
	public AppType getToolbarType() {
		return AppType.SUITE;
	}

	@Override
	public ExpressionFilter createExpressionFilter() {
		return null;
	}

	@Override
	public CommandFilter createCommandFilter() {
		return null;
	}

	@Override
	public @Nullable SyntaxFilter newCommandSyntaxFilter() {
		return null;
	}

	@Override
	public ParserFunctionsFactory createParserFunctionsFactory() {
		return ParserFunctionsFactory.createParserFunctionsFactory();
	}

	@Override
	public void initializeEquationBehaviour() {
		equationBehaviour = new DefaultEquationBehaviour();
	}

	@Override
	public boolean shouldHideEquations() {
		return false;
	}

	@Override
	public boolean hasAnsButtonInAv() {
		return true;
	}

	@Override
	public GeoGebraConstants.Version getVersion() {
		return GeoGebraConstants.Version.SUITE;
	}

	@Override
	public boolean isCASEnabled() {
		return true;
	}

	@Override
	public String getTutorialKey() {
		return "TutorialSuite";
	}

	@Override
	public AppKeyboardType getKeyboardType() {
		return AppKeyboardType.SUITE;
	}

	@Override
	public boolean isCoordinatesObjectSettingEnabled() {
		return true;
	}

	@Override
	public boolean hasLabelForDescription() {
		return true;
	}
}
