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

package com.bingbaihanji.geo.common.jre.main;

import java.util.ArrayList;
import java.util.Collection;

import com.bingbaihanji.geo.common.kernel.ConstructionDefaults;
import com.bingbaihanji.geo.common.kernel.Kernel;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.main.App;

public class TemplateHelper {
	private final Kernel kernel;
	private final App app;

	/**
	 * @param app target app
	 */
	public TemplateHelper(App app) {
		this.app = app;
		this.kernel = app.getKernel();
	}

	/**
	 * Copy settings and defaults from another app
	 * @param templateApp other app
	 */
	public void applyTemplate(App templateApp) {
		app.setLabelingStyle(templateApp.getLabelingStyle());
		setConstructionDefaults(templateApp.getKernel());
		setAllGeoStylesFromDefaults();
		kernel.updateConstruction(false);
	}

	/**
	 * Use construction defaults to style current geos
	 */
	private void setAllGeoStylesFromDefaults() {
		ArrayList<GeoElement> selected = app.getSelectionManager().getSelectedGeos();

		Collection<GeoElement> target;
		if (selected.isEmpty()) {
			target = kernel.getConstruction().getGeoSetWithCasCellsConstructionOrder();
		} else {
			target = selected;
		}
		ConstructionDefaults objectDefaults = kernel.getConstruction().getConstructionDefaults();

		for (GeoElement actual : target) {
			boolean oldLabelVisible = actual.isLabelVisible();
			objectDefaults.setDefaultVisualStyles(actual, false, false, false);
			// label visibility is tricky because of labeling options: safer to keep old value
			actual.setLabelVisible(oldLabelVisible);
		}
	}

	private void setConstructionDefaults(Kernel otherKernel) {
		kernel
				.getConstruction()
				.getConstructionDefaults()
				.setConstructionDefaults(otherKernel.getConstruction().getConstructionDefaults());
	}
}
