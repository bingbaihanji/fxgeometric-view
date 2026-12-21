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

package com.bingbaihanji.geo.common.euclidian.plot.implicit;

import com.bingbaihanji.geo.common.awt.GGraphics2D;
import com.bingbaihanji.geo.common.euclidian.CoordSystemAnimationListener;
import com.bingbaihanji.geo.common.euclidian.CoordSystemInfo;

/**
 * Plotter with the feature to enable/disable updating.
 * Update can be expensive so sometimes it is good to disable at animation, like zoom or pan.
 */
public abstract class CoordSystemAnimatedPlotter implements CoordSystemAnimationListener {

	private boolean updateEnabled = false;

	@Override
	public void onZoomStop(CoordSystemInfo info) {
		enableUpdate();
	}

	@Override
	public void onMove(CoordSystemInfo info) {
		disableUpdate();
	}

	@Override
	public void onMoveStop() {
		enableUpdate();
	}

	/**
	 * Updates the plotter on demand.
	 */
	public final void update() {
		if (isUpdateEnabled()) {
			doUpdate();
			updateEnabled = false;
		}
	}

	/**
	 * Actually update the state.
	 */
	protected abstract void doUpdate();

	protected void enableUpdate() {
		updateEnabled = true;
	}

	private void disableUpdate() {
		updateEnabled = false;
	}

	/**
	 * Draw the path of this plotter.
	 * @param g2 {@link GGraphics2D}
	 */
	public abstract void draw(GGraphics2D g2);

	public boolean isUpdateEnabled() {
		return updateEnabled;
	}
}
