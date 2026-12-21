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

import static com.bingbaihanji.geo.common.GeoGebraConstants.CAS_APPCODE;
import static com.bingbaihanji.geo.common.GeoGebraConstants.G3D_APPCODE;
import static com.bingbaihanji.geo.common.GeoGebraConstants.GEOMETRY_APPCODE;
import static com.bingbaihanji.geo.common.GeoGebraConstants.GRAPHING_APPCODE;
import static com.bingbaihanji.geo.common.GeoGebraConstants.NOTES_APPCODE;
import static com.bingbaihanji.geo.common.GeoGebraConstants.SCIENTIFIC_APPCODE;
import static com.bingbaihanji.geo.common.GeoGebraConstants.SUITE_APPCODE;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import com.bingbaihanji.geo.common.GeoGebraConstants;
import com.bingbaihanji.geo.common.gui.toolcategorization.AppType;
import com.bingbaihanji.geo.common.io.layout.DockPanelData;
import com.bingbaihanji.geo.common.kernel.Kernel;
import com.bingbaihanji.geo.common.kernel.StringTemplate;
import com.bingbaihanji.geo.common.kernel.arithmetic.SymbolicMode;
import com.bingbaihanji.geo.common.kernel.arithmetic.filter.ExpressionFilter;
import com.bingbaihanji.geo.common.kernel.commands.filter.CommandArgumentFilter;
import com.bingbaihanji.geo.common.kernel.commands.selector.CommandFilter;
import com.bingbaihanji.geo.common.kernel.geos.properties.FillType;
import com.bingbaihanji.geo.common.kernel.parser.function.ParserFunctionsFactory;
import com.bingbaihanji.geo.common.main.AppKeyboardType;
import com.bingbaihanji.geo.common.main.settings.AlgebraStyle;
import com.bingbaihanji.geo.common.main.settings.LabelVisibility;
import com.bingbaihanji.geo.common.main.syntax.suggestionfilter.SyntaxFilter;
import com.bingbaihanji.geo.common.properties.factory.ClassicPropertiesFactory;
import com.bingbaihanji.geo.common.properties.factory.PropertiesFactory;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

/**
 * Config for Classic and derived apps (MR)
 */
public class AppConfigDefault extends AbstractAppConfig {
	public AppConfigDefault() {
		super(GeoGebraConstants.CLASSIC_APPCODE);
	}

	AppConfigDefault(String appCode) {
		super(appCode, null);
	}

	@Override
	public void adjust(DockPanelData dp) {
		// do nothing
	}

	@Override
	public String getAVTitle() {
		return "Algebra";
	}

	@Override
	public String getAppTitle() {
		return "math_apps";
	}

	@Override
	public String getAppName() {
		return getAppTitle();
	}

	@Override
	public String getAppNameShort() {
		return getAppTitle();
	}

	@Override
	public String getAppNameWithoutCalc() {
		return getAppNameShort();
	}

	/**
	 * @param appName app name
	 * @return whether app name is one of the unbundled apps
	 */
	public static boolean isUnbundled(String appName) {
		return GRAPHING_APPCODE.equals(appName)
				|| GEOMETRY_APPCODE.equals(appName)
				|| CAS_APPCODE.equals(appName)
				|| G3D_APPCODE.equals(appName)
				|| SCIENTIFIC_APPCODE.equals(appName)
				|| SUITE_APPCODE.equals(appName);
	}

	/**
	 * @param appName app name
	 * @return whether the app is not classic
	 */
	public static boolean isUnbundledOrNotes(String appName) {
		return isUnbundled(appName) || NOTES_APPCODE.equals(appName);
	}

	@Override
	public String getTutorialKey() {
		return "TutorialClassic";
	}

	@Override
	public boolean showKeyboardHelpButton() {
		return true;
	}

	@Override
	public boolean hasPreviewPoints() {
		return false;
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
		return Kernel.STANDARD_PRINT_DECIMALS_SHORT;
	}

	@Override
	public boolean hasSingleEuclidianViewWhichIs3D() {
		return false;
	}

	@Override
	public int[] getDecimalPlaces() {
		return new int[] {0, 1, 2, 3, 4, 5, 10, 15};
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
		return true;
	}

	@Override
	public String getPreferencesKey() {
		return "";
	}

	@Override
	public String getForcedPerspective() {
		return null;
	}

	@Override
	public boolean isEnableStructures() {
		return true;
	}

	@Override
	public AppType getToolbarType() {
		return AppType.CLASSIC;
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
		return false;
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
		return "";
	}

	@Override
	public LabelVisibility getDefaultLabelingStyle() {
		return LabelVisibility.Automatic;
	}

	@Override
	public CommandFilter createCommandFilter() {
		return null;
	}

	@Override
	public CommandArgumentFilter getCommandArgumentFilter() {
		return null;
	}

	@Override
	public @Nullable SyntaxFilter newCommandSyntaxFilter() {
		return null;
	}

	@Override
	public boolean showToolsPanel() {
		return true;
	}

	@Override
	public GeoGebraConstants.Version getVersion() {
		return GeoGebraConstants.Version.CLASSIC;
	}

	@Override
	public boolean hasExam() {
		return false;
	}

	@Override
	public String getExamMenuItemText() {
		return "";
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
	public Set<FillType> getAvailableFillTypes() {
		return new HashSet<>(Arrays.asList(FillType.values()));
	}

	@Override
	public boolean isObjectDraggingRestricted() {
		return false;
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
		return true;
	}

	@Override
	public PropertiesFactory createPropertiesFactory() {
		return new ClassicPropertiesFactory();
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
	public boolean shouldHideEquations() {
		return false;
	}

	@Override
	public boolean hasAnsButtonInAv() {
		return false;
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
