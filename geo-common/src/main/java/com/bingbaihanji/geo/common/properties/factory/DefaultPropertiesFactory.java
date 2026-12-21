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

package com.bingbaihanji.geo.common.properties.factory;

import static com.bingbaihanji.geo.common.properties.factory.PropertiesRegistration.registerProperties;

import java.util.Arrays;
import java.util.List;

import com.bingbaihanji.geo.common.euclidian.EuclidianView;
import com.bingbaihanji.geo.common.euclidian.EuclidianViewInterfaceCommon;
import com.bingbaihanji.geo.common.geogebra3D.euclidian3D.EuclidianView3D;
import com.bingbaihanji.geo.common.kernel.Kernel;
import com.bingbaihanji.geo.common.main.App;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.geo.common.main.settings.EuclidianSettings;
import com.bingbaihanji.geo.common.main.settings.EuclidianSettings3D;
import com.bingbaihanji.geo.common.main.settings.Settings;
import com.bingbaihanji.geo.common.properties.ActionableProperty;
import com.bingbaihanji.geo.common.properties.PropertiesRegistry;
import com.bingbaihanji.geo.common.properties.Property;
import com.bingbaihanji.geo.common.properties.PropertyCollectionWithLead;
import com.bingbaihanji.geo.common.properties.impl.algebra.AlgebraDescriptionProperty;
import com.bingbaihanji.geo.common.properties.impl.algebra.ShowAuxiliaryProperty;
import com.bingbaihanji.geo.common.properties.impl.collections.ActionablePropertyCollection;
import com.bingbaihanji.geo.common.properties.impl.general.AngleUnitProperty;
import com.bingbaihanji.geo.common.properties.impl.general.AppFontSizeProperty;
import com.bingbaihanji.geo.common.properties.impl.general.CoordinatesProperty;
import com.bingbaihanji.geo.common.properties.impl.general.RestoreSettingsAction;
import com.bingbaihanji.geo.common.properties.impl.general.RoundingIndexProperty;
import com.bingbaihanji.geo.common.properties.impl.general.SaveSettingsAction;
import com.bingbaihanji.geo.common.properties.impl.graphics.ARPropertyCollection;
import com.bingbaihanji.geo.common.properties.impl.graphics.AdvancedApps2DPropertiesCollection;
import com.bingbaihanji.geo.common.properties.impl.graphics.AdvancedApps3DPropertiesCollection;
import com.bingbaihanji.geo.common.properties.impl.graphics.AdvancedClassic2DPropertiesCollection;
import com.bingbaihanji.geo.common.properties.impl.graphics.AdvancedClassic3DPropertiesCollection;
import com.bingbaihanji.geo.common.properties.impl.graphics.AxesBoldProperty;
import com.bingbaihanji.geo.common.properties.impl.graphics.AxesColorProperty;
import com.bingbaihanji.geo.common.properties.impl.graphics.AxesColoredProperty;
import com.bingbaihanji.geo.common.properties.impl.graphics.AxesLineStyleProperty;
import com.bingbaihanji.geo.common.properties.impl.graphics.AxesVisibilityProperty;
import com.bingbaihanji.geo.common.properties.impl.graphics.AxisCrossPropertyCollection;
import com.bingbaihanji.geo.common.properties.impl.graphics.AxisDistancePropertyCollection;
import com.bingbaihanji.geo.common.properties.impl.graphics.AxisLabelProperty;
import com.bingbaihanji.geo.common.properties.impl.graphics.AxisPositiveDirectionProperty;
import com.bingbaihanji.geo.common.properties.impl.graphics.AxisSelectionAllowedProperty;
import com.bingbaihanji.geo.common.properties.impl.graphics.AxisTickProperty;
import com.bingbaihanji.geo.common.properties.impl.graphics.AxisUnitPropertyCollection;
import com.bingbaihanji.geo.common.properties.impl.graphics.AxisVisibilityProperty;
import com.bingbaihanji.geo.common.properties.impl.graphics.Dimension2DPropertiesCollection;
import com.bingbaihanji.geo.common.properties.impl.graphics.GraphicsActionsPropertyCollection;
import com.bingbaihanji.geo.common.properties.impl.graphics.GridBoldProperty;
import com.bingbaihanji.geo.common.properties.impl.graphics.GridColorProperty;
import com.bingbaihanji.geo.common.properties.impl.graphics.GridDistancePropertyCollection;
import com.bingbaihanji.geo.common.properties.impl.graphics.GridLineStyleProperty;
import com.bingbaihanji.geo.common.properties.impl.graphics.GridStyleIconProperty;
import com.bingbaihanji.geo.common.properties.impl.graphics.GridVisibilityProperty;
import com.bingbaihanji.geo.common.properties.impl.graphics.LabelStylePropertyCollection;
import com.bingbaihanji.geo.common.properties.impl.graphics.ProjectionPropertyCollection;
import com.bingbaihanji.geo.common.properties.impl.graphics.VerticalYAxis;
import com.bingbaihanji.geo.common.util.NonNullList;
import org.jspecify.annotations.Nullable;

/**
 * Creates properties for the GeoGebra application.
 */
public class DefaultPropertiesFactory implements PropertiesFactory {

	@Override
	public List<PropertiesArray> createProperties(
			App app, Localization localization, PropertiesRegistry propertiesRegistry) {
		return Arrays.asList(
				createGeneralProperties(app, localization, propertiesRegistry),
				createAlgebraProperties(app, localization, propertiesRegistry),
				createGraphicsProperties(app, localization, propertiesRegistry));
	}

	/**
	 * Creates general properties.
	 * @param app properties for app
	 * @param localization localization for properties
	 * @param propertiesRegistry properties registry
	 * @return an array of general properties
	 */
	protected PropertiesArray createGeneralProperties(
			App app, Localization localization, PropertiesRegistry propertiesRegistry) {
		Kernel kernel = app.getKernel();
		Settings settings = app.getSettings();
		return new PropertiesArray(
				"General",
				localization,
				registerProperties(
						propertiesRegistry,
						NonNullList.of(
								app.appScope.getLanguageProperty(),
								new RoundingIndexProperty(app, localization),
								new CoordinatesProperty(kernel, localization),
								new AngleUnitProperty(kernel, localization),
								new AppFontSizeProperty(
										localization, settings.getFontSettings(), app.getFontSettingsUpdater()),
								app.getPlatform().isMobile()
										? null
										: createSaveRestoreSettingsProperties(app, localization))));
	}

	/**
	 * Creates algebra-specific properties.
	 * @param app properties for app
	 * @param localization localization for properties
	 * @return an array of algebra-specific properties
	 */
	protected PropertiesArray createAlgebraProperties(
			App app, Localization localization, PropertiesRegistry propertiesRegistry) {
		return new PropertiesArray(
				"Algebra",
				localization,
				registerProperties(
						propertiesRegistry,
						new AlgebraDescriptionProperty(app, localization),
						new ShowAuxiliaryProperty(app, localization)));
	}

	protected PropertiesArray createGraphicsProperties(
			App app, Localization localization, PropertiesRegistry propertiesRegistry) {
		EuclidianView view1 = app.getEuclidianView1();
		EuclidianSettings euclidianSettings = view1.getSettings();
		return new PropertiesArray(
				"DrawingPad",
				localization,
				registerProperties(
						propertiesRegistry,
						NonNullList.of(
								app.getPlatform().isMobile()
										? new GraphicsActionsPropertyCollection(app, localization, view1)
										: null,
								new PropertyCollectionWithLead(
										localization,
										"Grid",
										new GridVisibilityProperty(localization, euclidianSettings),
										new GridStyleIconProperty(localization, euclidianSettings),
										new GridColorProperty(localization, euclidianSettings),
										new GridLineStyleProperty(localization, euclidianSettings),
										new GridBoldProperty(localization, euclidianSettings),
										new GridDistancePropertyCollection(
												app, localization, euclidianSettings, view1)),
								new PropertyCollectionWithLead(
										localization,
										"Axes",
										new AxesVisibilityProperty(localization, euclidianSettings),
										new AxesColorProperty(localization, euclidianSettings),
										new AxesLineStyleProperty(localization, euclidianSettings),
										new AxesBoldProperty(localization, euclidianSettings),
										new LabelStylePropertyCollection(localization, euclidianSettings)),
								new Dimension2DPropertiesCollection(app, localization, view1),
								axisExpandableProperty2D(0, "xAxis", app, localization, view1),
								axisExpandableProperty2D(1, "yAxis", app, localization, view1),
								app.isUnbundled()
										? new AdvancedApps2DPropertiesCollection(
												app, localization, euclidianSettings, view1)
										: new AdvancedClassic2DPropertiesCollection(
												app, localization, euclidianSettings, view1))));
	}

	protected PropertiesArray createGraphics2Properties(
			App app, Localization localization, PropertiesRegistry propertiesRegistry) {
		EuclidianView activeView = app.getEuclidianView2(1);
		EuclidianSettings euclidianSettings = activeView.getSettings();
		return new PropertiesArray(
				"DrawingPad2",
				localization,
				registerProperties(
						propertiesRegistry,
						new PropertyCollectionWithLead(
								localization,
								"Grid",
								new GridVisibilityProperty(localization, euclidianSettings),
								new GridStyleIconProperty(localization, euclidianSettings),
								new GridColorProperty(localization, euclidianSettings),
								new GridLineStyleProperty(localization, euclidianSettings),
								new GridBoldProperty(localization, euclidianSettings),
								new GridDistancePropertyCollection(
										app, localization, euclidianSettings, activeView)),
						new PropertyCollectionWithLead(
								localization,
								"Axes",
								new AxesVisibilityProperty(localization, euclidianSettings),
								new AxesColorProperty(localization, euclidianSettings),
								new AxesLineStyleProperty(localization, euclidianSettings),
								new AxesBoldProperty(localization, euclidianSettings),
								new LabelStylePropertyCollection(localization, euclidianSettings)),
						new Dimension2DPropertiesCollection(app, localization, activeView),
						axisExpandableProperty2D(0, "xAxis", app, localization, activeView),
						axisExpandableProperty2D(1, "yAxis", app, localization, activeView),
						app.isUnbundled()
								? new AdvancedApps2DPropertiesCollection(
										app, localization, euclidianSettings, activeView)
								: new AdvancedClassic2DPropertiesCollection(
										app, localization, euclidianSettings, activeView)));
	}

	protected PropertiesArray createGraphics3DProperties(
			App app, Localization localization, PropertiesRegistry propertiesRegistry) {
		EuclidianSettings euclidianSettings = app.getSettings().getEuclidian(-1);
		EuclidianViewInterfaceCommon view = app.getEuclidianView3D();
		return new PropertiesArray(
				"GraphicsView3D",
				localization,
				registerProperties(
						propertiesRegistry,
						new PropertyCollectionWithLead(
								localization,
								"Grid",
								new GridVisibilityProperty(localization, euclidianSettings),
								new GridDistancePropertyCollection(app, localization, euclidianSettings, view)),
						new PropertyCollectionWithLead(
								localization,
								"Axes",
								new AxesVisibilityProperty(localization, euclidianSettings),
								new VerticalYAxis(localization, (EuclidianSettings3D) euclidianSettings),
								new AxesColoredProperty(localization, (EuclidianSettings3D) euclidianSettings),
								new LabelStylePropertyCollection(localization, euclidianSettings)),
						axisExpandableProperty3D(0, "xAxis", app, localization, view),
						axisExpandableProperty3D(1, "yAxis", app, localization, view),
						axisExpandableProperty3D(2, "zAxis", app, localization, view),
						new ProjectionPropertyCollection(
								app, localization, (EuclidianSettings3D) euclidianSettings),
						app.isUnbundled()
								? new AdvancedApps3DPropertiesCollection(
										app, localization, euclidianSettings, (EuclidianView3D) view)
								: new AdvancedClassic3DPropertiesCollection(
										app, localization, euclidianSettings, (EuclidianView3D) view),
						new ARPropertyCollection(localization, (EuclidianView3D) view)));
	}

	protected ActionablePropertyCollection<ActionableProperty> createSaveRestoreSettingsProperties(
			App app, Localization localization) {
		return new ActionablePropertyCollection<>(
				localization,
				List.of(
						new SaveSettingsAction(app, localization),
						new RestoreSettingsAction(app, localization)));
	}

	protected Property axisExpandableProperty2D(
			int axis,
			String label,
			App app,
			Localization localization,
			EuclidianViewInterfaceCommon view) {
		return axisExpandableProperty(
				axis,
				label,
				app,
				localization,
				view,
				new AxisCrossPropertyCollection(
						app.getKernel().getAlgebraProcessor(), localization, view.getSettings(), axis, view));
	}

	protected Property axisExpandableProperty3D(
			int axis,
			String label,
			App app,
			Localization localization,
			EuclidianViewInterfaceCommon view) {
		return axisExpandableProperty(axis, label, app, localization, view, null);
	}

	private Property axisExpandableProperty(
			int axis,
			String label,
			App app,
			Localization localization,
			EuclidianViewInterfaceCommon view,
			@Nullable Property crossProperty) {
		EuclidianSettings euclidianSettings = view.getSettings();
		Property[] properties = NonNullList.of(
						new AxisLabelProperty(localization, euclidianSettings, "Label", axis),
						new AxisTickProperty(localization, euclidianSettings, axis, view),
						new AxisDistancePropertyCollection(app, localization, euclidianSettings, axis, view),
						new AxisUnitPropertyCollection(localization, euclidianSettings, axis, view),
						crossProperty,
						new AxisPositiveDirectionProperty(localization, euclidianSettings, axis, view),
						new AxisSelectionAllowedProperty(localization, euclidianSettings, axis, view))
				.toArray(new Property[0]);
		return new PropertyCollectionWithLead(
				localization,
				label,
				new AxisVisibilityProperty(localization, euclidianSettings, axis, label),
				properties);
	}
}
