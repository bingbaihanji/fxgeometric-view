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

package com.bingbaihanji.geo.common.kernel.geos.inputbox;

import com.bingbaihanji.geo.common.kernel.StringTemplate;
import com.bingbaihanji.geo.common.kernel.arithmetic.ExpressionNode;
import com.bingbaihanji.geo.common.kernel.arithmetic.MyDouble;
import com.bingbaihanji.geo.common.kernel.arithmetic.MyVecNDNode;
import com.bingbaihanji.geo.common.kernel.arithmetic.MyVecNode;
import com.bingbaihanji.geo.common.kernel.arithmetic3D.MyVec3DNode;
import com.bingbaihanji.geo.common.kernel.geos.GeoInputBox;
import com.bingbaihanji.geo.common.kernel.geos.GeoPoint;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoElementND;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoPointND;
import com.bingbaihanji.geo.common.plugin.Operation;
import com.bingbaihanji.geo.common.util.AsyncOperation;
import com.bingbaihanji.geo.editor.share.util.Unicode;

class InputBoxCallback implements AsyncOperation<GeoElementND> {

	private final GeoInputBox inputBox;
	private final boolean hasSpecialEditor;
	private int toStringMode;

	InputBoxCallback(GeoInputBox inputBox) {
		this.inputBox = inputBox;
		this.hasSpecialEditor = inputBox.getLinkedGeo().hasSpecialEditor();
		saveToStringMode();
	}

	private void saveToStringMode() {
		GeoElementND linkedGeo = inputBox.getLinkedGeo();
		if (linkedGeo instanceof GeoPoint) {
			toStringMode = ((GeoPoint) linkedGeo).getToStringMode();
		}
	}

	private void restoreToStringMode() {
		GeoElementND linkedGeo = inputBox.getLinkedGeo();
		if (linkedGeo instanceof GeoPoint) {
			((GeoPoint) linkedGeo).setMode(toStringMode);
		}
	}

	@Override
	public void callback(GeoElementND obj) {
		restoreToStringMode();
		GeoElementND linkedGeo = inputBox.getLinkedGeo();
		if (GeoPoint.isComplexNumber(linkedGeo)) {
			ExpressionNode def = obj.getDefinition();
			if (def != null
					&& def.getOperation() == Operation.PLUS
					&& def.getRight()
							.toString(StringTemplate.defaultTemplate)
							.equals("0" + Unicode.IMAGINARY)) {
				obj.setDefinition(def.getLeftTree());
				obj.updateRepaint();
			}
		}
		if (hasSpecialEditor && linkedGeo instanceof GeoPointND) {
			ExpressionNode def = linkedGeo.getDefinition();
			if (def != null && !(def.unwrap() instanceof MyVecNDNode)) {
				MyVecNDNode wrappedDef = asVecNode(def, linkedGeo);
				obj.setDefinition(wrappedDef.wrap());
				obj.updateRepaint();
			}
		}
		inputBox.setLinkedGeo(obj);
	}

	private MyVecNDNode asVecNode(ExpressionNode def, GeoElementND linkedGeo) {
		MyDouble zero = new MyDouble(def.getKernel(), 0);
		return linkedGeo.isGeoElement3D()
				? new MyVec3DNode(def.getKernel(), def, zero, zero)
				: new MyVecNode(def.getKernel(), def, zero);
	}
}
