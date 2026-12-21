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

package com.bingbaihanji.geo.common.util.debug.analytics;

import java.util.function.Supplier;

import com.bingbaihanji.geo.common.move.events.BaseEvent;
import com.bingbaihanji.geo.common.move.events.StayLoggedOutEvent;
import com.bingbaihanji.geo.common.move.ggtapi.events.LoginEvent;
import com.bingbaihanji.geo.common.move.views.EventRenderable;
import com.bingbaihanji.geo.common.util.debug.AccessibilityAnalytics;
import com.bingbaihanji.geo.common.util.debug.AccessibilityAnalyticsContext;
import com.bingbaihanji.geo.common.util.debug.Analytics;

public class LoginAnalytics implements EventRenderable {

	private final Supplier<AccessibilityAnalyticsContext> contextSupplier;

	public LoginAnalytics() {
		this(AccessibilityAnalyticsContext::new);
	}

	public LoginAnalytics(Supplier<AccessibilityAnalyticsContext> contextSupplier) {
		this.contextSupplier = contextSupplier;
	}

	@Override
	public void renderEvent(BaseEvent event) {
		if (event instanceof LoginEvent) {
			handleLoginEvent((LoginEvent) event);
		} else if (event instanceof StayLoggedOutEvent) {
			contextSupplier.get().reset();
		}
	}

	private void handleLoginEvent(LoginEvent loginEvent) {
		if (!loginEvent.isAutomatic() && loginEvent.isSuccessful()) {
			Analytics.logEvent(Analytics.Event.LOGIN);
			registerLoginCompleted();
		}
	}

	private void registerLoginCompleted() {
		AccessibilityAnalyticsContext context = contextSupplier.get();
		AccessibilityAnalytics.logLoginCompleted(context.getTrigger(), context.getFlow());
		context.resetLogin();
	}
}
