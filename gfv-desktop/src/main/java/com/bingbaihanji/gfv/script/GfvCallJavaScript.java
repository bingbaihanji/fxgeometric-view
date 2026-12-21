package com.bingbaihanji.gfv.script;

import com.bingbaihanji.geo.common.jre.plugin.ScriptUtil;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.geo.common.util.debug.Log;
import com.bingbaihanji.gfv.GfvApp;

import org.mozilla.javascript.BaseFunction;
import org.mozilla.javascript.ClassShutter;
import org.mozilla.javascript.Context;
import org.mozilla.javascript.Scriptable;

/**
 * Rhino JavaScript 执行工具 (移植并精简自 desktop CallJavaScript).
 */
public final class GfvCallJavaScript {

    private static final SandboxClassShutter SHUTTER = new SandboxClassShutter();

    private GfvCallJavaScript() {
    }

    public static Scriptable evalGlobalScript(GfvApp app) {
        try (Context cx = Context.enter()) {
            cx.getWrapFactory().setJavaPrimitiveWrap(false);
            Scriptable scope = cx.initSafeStandardObjects();
            Context.ClassShutterSetter setter = cx.getClassShutterSetter();
            if (setter != null) {
                setter.setClassShutter(SHUTTER);
            }
            GfvGeoGebraGlobal.initStandardObjects(app, scope);
            try {
                cx.evaluateString(scope, app.getKernel().getLibraryJavaScript(),
                        app.getLocalization().getMenu("ErrorAtLine"), 1, null);
            } catch (Throwable e) {
                // 全局脚本错误由具体脚本执行时报告, 此处仅记录调试日志
                Log.debug(e);
            }
            return scope;
        }
    }

    public static void evalScript(Scriptable globalScope, String script, Localization loc) {
        if (script == null) {
            return;
        }
        try (Context cx = Context.enter()) {
            cx.getWrapFactory().setJavaPrimitiveWrap(false);
            Scriptable scope = newScope(globalScope, cx);
            cx.evaluateString(scope, script, loc == null ? "script" : loc.getMenu("ErrorAtLine"),
                    1, null);
        }
    }

    public static void evalFunction(BaseFunction function, Object[] args, Scriptable globalScope) {
        try (Context cx = Context.enter()) {
            cx.getWrapFactory().setJavaPrimitiveWrap(false);
            Scriptable scope = newScope(globalScope, cx);
            function.call(cx, scope, function, args == null ? new Object[0] : args);
        }
    }

    private static Scriptable newScope(Scriptable globalScope, Context cx) {
        Context.ClassShutterSetter setter = cx.getClassShutterSetter();
        if (setter != null) {
            setter.setClassShutter(SHUTTER);
        }
        Scriptable scope = cx.newObject(globalScope);
        scope.setPrototype(globalScope);
        scope.setParentScope(null);
        return scope;
    }

    /**
     * 仅允许白名单 Java 类 (复用 common-jre 的 ScriptUtil 与 GgbAPIHeadless).
     */
    public static final class SandboxClassShutter implements ClassShutter {
        @Override
        public boolean visibleToScripts(String fullClassName) {
            return "com.bingbaihanji.geo.common.jre.headless.GgbAPIHeadless".equals(fullClassName)
                    || ScriptUtil.isVisibleToScripts(fullClassName);
        }
    }
}
