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

package com.bingbaihanji.geo.desktop.awt;

import java.awt.TexturePaint;

import com.bingbaihanji.geo.common.awt.GBufferedImage;
import com.bingbaihanji.geo.common.awt.GRectangle;
import com.bingbaihanji.geo.common.awt.GTexturePaint;

public class GTexturePaintD implements GTexturePaint {
	/**
	 * @param subimage buffered image
	 * @param rect image clip
	 */
	public GTexturePaintD(GBufferedImage subimage, GRectangle rect) {
		impl = new TexturePaint(
				GBufferedImageD.getAwtBufferedImage(subimage), GRectangleD.getAWTRectangle(rect));
	}

	public GTexturePaintD(TexturePaint paint) {
		impl = paint;
	}

	private TexturePaint impl;

	public TexturePaint getPaint() {
		return impl;
	}
}
