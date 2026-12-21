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

package com.bingbaihanji.geo.common.euclidian.draw;

import com.bingbaihanji.geo.common.awt.GColor;
import com.bingbaihanji.geo.common.awt.GGraphics2D;
import com.bingbaihanji.geo.common.euclidian.EmbedManager;
import com.bingbaihanji.geo.common.euclidian.EuclidianView;
import com.bingbaihanji.geo.common.euclidian.RemoveNeeded;
import com.bingbaihanji.geo.common.kernel.geos.GeoEmbed;
import com.bingbaihanji.geo.common.kernel.geos.GeoWidget;
import com.bingbaihanji.geo.common.main.App.ExportType;

/**
 * Drawable for embedded apps
 */
public class DrawEmbed extends DrawWidget implements RemoveNeeded {

	private final GeoEmbed geoEmbed;
	private final EmbedManager embedManager;

	/**
	 * @param view
	 *            view
	 * @param geo
	 *            embedded applet
	 */
	public DrawEmbed(EuclidianView view, GeoEmbed geo) {
		super(view, geo, false);
		this.geoEmbed = geo;
		embedManager = view.getApplication().getEmbedManager();
		update();
	}

	@Override
	public void update() {
		getGeoElement().zoomIfNeeded();
		updateBounds();

		if (geoEmbed.getEmbedID() >= 0 && embedManager != null) {
			embedManager.add(this);
		}
		if (embedManager != null) {
			embedManager.update(this);
		}
	}

	@Override
	public void draw(GGraphics2D g2) {
		if (view.getApplication().getExportType() == ExportType.NONE) {
			view.embed(g2, this);
			return;
		}

		g2.saveTransform();
		g2.transform(getTransform());
		int sx = (int) getWidth();
		int sy = (int) getHeight();

		g2.setColor(GColor.WHITE);
		g2.fillRect(0, 0, sx, sy);
		g2.setColor(GColor.BLACK);
		g2.drawRect(0, 0, sx, sy);
		if (embedManager != null) {
			embedManager.drawPreview(g2, this, sx, sy, getGeoEmbed().getAngle());
		}

		g2.restoreTransform();
	}

	@Override
	public GeoWidget getGeoElement() {
		return geoEmbed;
	}

	@Override
	public int getEmbedID() {
		return geoEmbed.getEmbedID();
	}

	@Override
	public boolean isBackground() {
		return geoEmbed.isBackground();
	}

	@Override
	public void setBackground(boolean background) {
		geoEmbed.setBackground(background);
	}

	/**
	 * @return embedded applet as geo
	 */
	public GeoEmbed getGeoEmbed() {
		return geoEmbed;
	}

	@Override
	public void remove() {
		if (embedManager != null) {
			embedManager.remove(this);
		}
	}
}
