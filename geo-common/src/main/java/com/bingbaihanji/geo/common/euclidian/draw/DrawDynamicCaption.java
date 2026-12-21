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
import com.bingbaihanji.geo.common.awt.GDimension;
import com.bingbaihanji.geo.common.awt.GFont;
import com.bingbaihanji.geo.common.awt.GGraphics2D;
import com.bingbaihanji.geo.common.awt.font.GTextLayout;
import com.bingbaihanji.geo.common.euclidian.Drawable;
import com.bingbaihanji.geo.common.euclidian.EuclidianConstants;
import com.bingbaihanji.geo.common.euclidian.EuclidianView;
import com.bingbaihanji.geo.common.kernel.CircularDefinitionException;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.GeoInputBox;
import com.bingbaihanji.geo.common.kernel.geos.GeoText;
import com.bingbaihanji.geo.common.main.App;
import com.bingbaihanji.geo.common.util.StringUtil;

public class DrawDynamicCaption {
	private final GeoElement geo;
	private final GeoText captionCopy;
	private final DrawText drawCaption;
	private final Drawable drawable;
	private int captionWidth;
	private int captionHeight;

	/**
	 *
	 * @param view {@link EuclidianView}
	 * @param drawable {@link Drawable}
	 */
	public DrawDynamicCaption(EuclidianView view, Drawable drawable) {
		this.drawable = drawable;
		this.geo = drawable.getGeoElement();
		captionCopy = new GeoText(geo.getConstruction());
		drawCaption = new DrawText(view, captionCopy);
		drawCaption.setLabelMargin(0);
	}

	/**
	 * @return whether the geo has a dynamic caption to draw
	 */
	public boolean isEnabled() {
		return geo.hasDynamicCaption();
	}

	/**
	 * draw dynamic caption
	 * @param g2 canvas
	 */
	public void updateAndDraw(GGraphics2D g2) {
		if (noCaption()) {
			return;
		}
		update();
		measure();
		draw(g2);
	}

	/**
	 * draw dynamic caption
	 * @param g2 canvas
	 */
	public void draw(GGraphics2D g2) {
		if (noCaption()) {
			return;
		}
		highlight();
		position();
		drawCaption.draw(g2);
	}

	/**
	 * measure label
	 */
	public void measure() {
		String textString = getDynamicCaption().getTextString();
		if (getDynamicCaption().isLaTeX()) {
			App app = drawCaption.getView().getApplication();
			boolean serif = StringUtil.startsWithFormattingCommand(textString)
					|| getDynamicCaption().isSerifFont();

			GDimension size =
					app.getDrawEquation().measureEquation(app, textString, drawCaption.getTextFont(), serif);
			if (size != null) {
				captionWidth = size.getWidth();
				captionHeight =
						Math.max(size.getHeight(), (int) (1.5 * drawCaption.getTextFont().getSize()));
			}
		} else {
			GFont font = drawCaption.getTextFont();
			GTextLayout layout = drawCaption.getTextLayout(textString, font);
			if (layout != null) {
				captionHeight = (int) layout.getBounds().getHeight();
				captionWidth = (int) layout.getBounds().getWidth();
			} else {
				captionWidth = 0;
				captionHeight = (int) Math.round(font.getSize());
			}
		}
	}

	private boolean noCaption() {
		return getDynamicCaption() == null;
	}

	/**
	 * Update dynamic caption
	 */
	public void update() {
		if (noCaption() || !isEnabled()) {
			return;
		}

		updateCaptionCopy();
		setLabelSize();
	}

	private void updateCaptionCopy() {
		captionCopy.set(getDynamicCaption());
		captionCopy.setAllVisualPropertiesExceptEuclidianVisible(getDynamicCaption(), false, false);
		try {
			captionCopy.setShowObjectCondition(null);
		} catch (CircularDefinitionException ignored) {
			// never happens
		}
		if (geo instanceof GeoInputBox) {
			captionCopy.setFontSizeMultiplier(((GeoInputBox) geo).getFontSizeMultiplier());
		}
		captionCopy.setEuclidianVisible(true);
		captionCopy.setAbsoluteScreenLocActive(true);
		drawCaption.update();
	}

	private GeoText getDynamicCaption() {
		return geo.getDynamicCaption();
	}

	/**
	 * Sets the dimension of the inputbox label.
	 *
	 * @return if label is latex or not.
	 */
	public boolean setLabelSize() {
		if (drawCaption == null) {
			return false;
		}

		if (drawable instanceof CanvasDrawable) {
			((CanvasDrawable) drawable).labelSize.x = captionWidth;
			((CanvasDrawable) drawable).labelSize.y = captionHeight;
			((CanvasDrawable) drawable).calculateBoxBounds();
		}
		return getDynamicCaption().isLaTeX();
	}

	private void position() {
		drawCaption.yLabel = drawable.getCaptionY(getDynamicCaption().isLaTeX(), captionHeight);
		if (drawable instanceof CanvasDrawable) {
			drawCaption.xLabel = drawable.xLabel - captionWidth;
		} else if (drawable instanceof DrawBoolean) {
			int margin = getDynamicCaption().isLaTeX()
					? DrawBoolean.LABEL_MARGIN_LATEX
					: DrawBoolean.LABEL_MARGIN_TEXT;
			drawCaption.xLabel = geo.labelOffsetX
					+ EuclidianConstants.DEFAULT_CHECKBOX_SIZE
					+ margin
					+ DrawBoolean.LEGACY_OFFSET;
		} else {
			drawCaption.xLabel = drawable.xLabel;
		}
		drawCaption.updateLabelRectangleForCaption(captionWidth);
	}

	/**
	 * Highlight the caption.
	 */
	public void highlight() {
		captionCopy.setBackgroundColor(
				isHighlighted() ? GColor.LIGHT_GRAY : getDynamicCaption().getBackgroundColor());
	}

	private boolean isHighlighted() {
		return (drawable instanceof CanvasDrawable) && drawable.isHighlighted();
	}

	public int getHeight() {
		return captionHeight;
	}

	public int getWidth() {
		return captionWidth;
	}

	/**
	 * @param x
	 *            mouse x-coord
	 * @param y
	 *            mouse y-coord
	 * @param hitThreshold
	 *            pixel threshold
	 * @return true if dynamic caption is hit
	 */
	public boolean hit(int x, int y, int hitThreshold) {
		if (!isEnabled()) {
			return false;
		}
		return drawCaption.hit(x, y, hitThreshold);
	}

	/**
	 * @return text of the dynamic caption
	 */
	public String getDynCaptionText() {
		return getDynamicCaption().getTextString();
	}
}
