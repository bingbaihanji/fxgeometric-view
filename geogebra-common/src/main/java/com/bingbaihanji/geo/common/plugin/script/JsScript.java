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

package com.bingbaihanji.geo.common.plugin.script;

import com.bingbaihanji.geo.common.kernel.StringTemplate;
import com.bingbaihanji.geo.common.main.App;
import com.bingbaihanji.geo.common.plugin.Event;
import com.bingbaihanji.geo.common.plugin.EventType;
import com.bingbaihanji.geo.common.plugin.ScriptError;
import com.bingbaihanji.geo.common.plugin.ScriptType;
import com.bingbaihanji.geo.common.util.debug.Log;

/**
 * @author arno Class for JavaScript scripts
 */
public class JsScript extends Script {

	/**
	 * @param app
	 *            the script's application
	 * @param text
	 *            the script's source code
	 */
	public JsScript(App app, String text) {
		super(app, text);
	}

	@Override
	public boolean run(Event evt) throws ScriptError {
		String label = evt.target.getLabel(StringTemplate.defaultTemplate);
		boolean update = evt.type == EventType.UPDATE;
		try {
			if (app.isApplet() && app.useBrowserForJavaScript() && !update) {
				app.callAppletJavaScript("ggb" + label, evt.argument);
			} else if (app.isHTML5Applet() && app.useBrowserForJavaScript()) {
				String functionPrefix = update ? "ggbUpdate" : "ggb";
				app.callAppletJavaScript(functionPrefix + label, evt.argument);
			} else {
				app.evalJavaScript(app, text, evt.argument);
			}
			return true;
		} catch (Exception e) {
			Log.debug(e);
			throw new ScriptError(
					app.getLocalization().getMenu(update ? "OnUpdate" : "OnClick") + " " + label
							+ ":\n"
							+ app.getLocalization().getMenuDefault("ErrorInJavaScript", "Error in JavaScript")
							+ "\n" + e.getLocalizedMessage(),
					e);
		}
	}

	@Override
	public ScriptType getType() {
		return ScriptType.JAVASCRIPT;
	}

	@Override
	public Script copy() {
		return new JsScript(app, text);
	}

	/**
	 * The text of this script is modified by changing every whole word oldLabel
	 * to newLabel.
	 *
	 * @return whether any renaming happened
	 */
	@Override
	public boolean renameGeo(String oldLabel, String newLabel) {
		// TODO: this method is hard to write,
		// as JavaScript might contain many kinds of strings
		// which may clash with oldLabel...
		return false;
	}
}
