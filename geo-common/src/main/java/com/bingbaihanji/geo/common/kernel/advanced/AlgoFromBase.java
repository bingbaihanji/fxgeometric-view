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

package com.bingbaihanji.geo.common.kernel.advanced;

import com.bingbaihanji.geo.common.kernel.Construction;
import com.bingbaihanji.geo.common.kernel.algos.AlgoElement;
import com.bingbaihanji.geo.common.kernel.commands.Commands;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.GeoNumberValue;
import com.bingbaihanji.geo.common.kernel.geos.GeoNumeric;
import com.bingbaihanji.geo.common.kernel.geos.GeoText;
import com.bingbaihanji.geo.common.util.StringUtil;

public class AlgoFromBase extends AlgoElement {

	private GeoNumberValue base;
	private GeoText number;
	private GeoNumeric result;

	/**
	 * @param c
	 *            construction
	 * @param label
	 *            output label
	 * @param number
	 *            number in given base
	 * @param base
	 *            base
	 */
	public AlgoFromBase(Construction c, String label, GeoText number, GeoNumberValue base) {
		super(c);
		this.base = base;
		this.number = number;
		result = new GeoNumeric(cons);
		setInputOutput();
		compute();
		result.setLabel(label);
	}

	@Override
	protected void setInputOutput() {
		input = new GeoElement[] {number, base.toGeoElement()};
		setOnlyOutput(result);
		setDependencies();
	}

	/**
	 * @return result as text
	 */
	public GeoNumeric getResult() {
		return result;
	}

	@Override
	public void compute() {
		if (!number.isDefined() || !base.isDefined()) {
			result.setUndefined();
			return;
		}
		int b = (int) base.getDouble();
		if (b < 2 || b > 36) {
			result.setUndefined();
			return;
		}
		double val = 0;

		String in = number.getTextStringSafe();
		int pos = in.indexOf('.');
		String s =
				pos > -1 ? StringUtil.toLowerCaseUS(in.substring(0, pos)) : StringUtil.toLowerCaseUS(in);
		for (int i = 0; i < s.length(); i++) {
			int last = s.charAt(i) - 0x30;
			if (last > 9) {
				last -= 0x30 - 9;
			}
			if (last >= b || last < 0) {
				result.setUndefined();
				return;
			}
			val = val * b + last;
		}
		if (pos > -1) {
			s = StringUtil.toLowerCaseUS(in.substring(pos + 1));
			double power = 1;
			for (int i = 0; i < s.length(); i++) {
				int last = s.charAt(i) - 0x30;
				if (last > 9) {
					last -= 0x30 - 9;
				}
				if (last >= b || last < 0) {
					result.setUndefined();
					return;
				}
				power /= b;
				val += power * last;
			}
		}
		result.setValue(val);
	}

	@Override
	public Commands getClassName() {
		return Commands.FromBase;
	}
}
