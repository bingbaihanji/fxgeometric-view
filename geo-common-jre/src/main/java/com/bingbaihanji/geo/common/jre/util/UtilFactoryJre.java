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

package com.bingbaihanji.geo.common.jre.util;

import java.io.UnsupportedEncodingException;

import com.bingbaihanji.geo.common.factories.UtilFactory;
import com.bingbaihanji.geo.common.kernel.prover.AbstractProverReciosMethod;
import com.bingbaihanji.geo.common.util.Prover;
import com.bingbaihanji.geo.common.util.Reflection;
import com.bingbaihanji.geo.common.util.URLEncoder;
import com.bingbaihanji.geo.regexp.server.JavaRegExpFactory;
import com.bingbaihanji.geo.regexp.shared.RegExpFactory;

public abstract class UtilFactoryJre extends UtilFactory {

	public UtilFactoryJre() {
		setupRegexFactory();
	}

	/**
	 * Set regular expression factory prototype.
	 */
	public static void setupRegexFactory() {
		RegExpFactory.setPrototypeIfNull(new JavaRegExpFactory());
	}

	@Override
	public Prover newProver() {
		return new Prover() {
			@Override
			protected ProofResult openGeoProver(ProverEngine pe) {
				return null;
			}

			@Override
			protected AbstractProverReciosMethod getNewReciosProver() {
				return null;
			}
		};
	}

	@Override
	public Reflection newReflection(Class clazz) {
		return new ReflectionJre(clazz);
	}

	@Override
	public double getMillisecondTime() {
		return System.nanoTime() / 1000000.0;
	}

	@Override
	@SuppressWarnings("PMD.UseStandardCharsets") // for Android
	public URLEncoder newURLEncoder() {
		return urlComponent -> {
			try {
				return java.net.URLEncoder.encode(urlComponent, "UTF-8");
			} catch (UnsupportedEncodingException ignored) {
				// cannot happen, UTF-8 supported everywhere
			}
			return urlComponent;
		};
	}
}
