package com.bingbaihanji.gfv.script;

import java.util.ArrayList;

import com.bingbaihanji.geo.common.jre.plugin.ScriptManagerJre;
import com.bingbaihanji.gfv.GfvApp;

import org.mozilla.javascript.BaseFunction;
import org.mozilla.javascript.Context;
import org.mozilla.javascript.Scriptable;

/**
 * GFV Rhino 脚本管理器（继承公共 {@link ScriptManagerJre}，对照 desktop ScriptManagerD）。
 */
public final class GfvScriptManager extends ScriptManagerJre {

    private Scriptable globalObjects;

    public GfvScriptManager(GfvApp app) {
        super(app);
    }

    @Override
    protected void evalJavaScript(String jsFunction) {
        evalJavaScript(jsFunction, null);
    }

    public void evalJavaScript(String script, String arg) {
        GfvCallJavaScript.evalScript(getGlobalObjects(), script, app.getLocalization());
    }

    @Override
    public void setGlobalScript() {
        globalObjects = GfvCallJavaScript.evalGlobalScript((GfvApp) app);
    }

    @Override
    protected void callNativeListener(Object nativeRunnable, Object[] args) {
        if (nativeRunnable instanceof BaseFunction function) {
            GfvCallJavaScript.evalFunction(function, args, getGlobalObjects());
        }
    }

    @Override
    protected void callListener(String globalFunctionName, Object[] args) {
        Scriptable scope = getGlobalObjects();
        Object nativeFunction = scope.get(globalFunctionName, scope);
        if (nativeFunction instanceof BaseFunction function) {
            GfvCallJavaScript.evalFunction(function, args, scope);
        }
    }

    @Override
    protected Object toNativeArray(ArrayList<String> args) {
        Scriptable scope = getGlobalObjects();
        try (Context cx = Context.enter()) {
            cx.getWrapFactory().setJavaPrimitiveWrap(false);
            return cx.newArray(scope, args.toArray(new Object[0]));
        }
    }

    private Scriptable getGlobalObjects() {
        if (globalObjects == null) {
            globalObjects = GfvCallJavaScript.evalGlobalScript((GfvApp) app);
        }
        return globalObjects;
    }

    @Override
    public void clearGlobalObjects() {
        globalObjects = null;
    }
}
