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

package com.bingbaihanji.geo.common.gui.view.algebra.contextmenu.impl;

import com.bingbaihanji.geo.common.gui.view.algebra.contextmenu.MenuAction;
import com.bingbaihanji.geo.common.kernel.StringTemplate;
import com.bingbaihanji.geo.common.kernel.arithmetic.SymbolicMode;
import com.bingbaihanji.geo.common.kernel.commands.AlgebraProcessor;
import com.bingbaihanji.geo.common.kernel.commands.EvalInfo;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.GeoNumeric;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoElementND;
import com.bingbaihanji.geo.common.main.error.ErrorHelper;
import com.bingbaihanji.geo.common.util.AsyncOperation;

/** Removes existing sliders */
public class RemoveSlider implements MenuAction<GeoElement>, AsyncOperation<GeoElementND> {

	private final AlgebraProcessor processor;

	/**
	 * Create a new instance of RemoveSlider
	 * @param processor processor
	 */
	public RemoveSlider(AlgebraProcessor processor) {
		this.processor = processor;
	}

	@Override
	public boolean isAvailable(GeoElement element) {
		// asymmetric with CreateSlider: no need for isSimple check, we have a slider already
		if (element instanceof GeoNumeric) {
			GeoNumeric numeric = (GeoNumeric) element;
			return !numeric.isDependentConst() && numeric.isAVSliderOrCheckboxVisible();
		}
		return false;
	}

	@Override
	public void execute(GeoElement element) {
		if (processor.getKernel().getSymbolicMode() == SymbolicMode.NONE) {
			((GeoNumeric) element).removeSlider();
			processor.getKernel().notifyRepaint();
			return;
		}
		String newValue = element.toString(StringTemplate.defaultTemplate);
		EvalInfo info = new EvalInfo(false).withSymbolicMode(SymbolicMode.SYMBOLIC_AV);
		processor.changeGeoElementNoExceptionHandling(
				element, newValue, info, false, this, ErrorHelper.silent());
	}

	@Override
	public void callback(GeoElementND element) {
		element.updateRepaint();
		element.getKernel().storeUndoInfo();
	}
}
