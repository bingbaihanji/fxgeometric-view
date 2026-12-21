package com.bingbaihanji.gfv.script;

import com.bingbaihanji.geo.common.kernel.StringTemplate;
import com.bingbaihanji.geo.common.main.App;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.geo.common.plugin.GgbAPI;
import com.bingbaihanji.geo.common.util.debug.Log;

import org.mozilla.javascript.BaseFunction;
import org.mozilla.javascript.Context;
import org.mozilla.javascript.IdFunctionObject;
import org.mozilla.javascript.Scriptable;
import org.mozilla.javascript.ScriptableObject;

/**
 * Rhino 全局对象初始化：注入 ggbApplet、alert 与 prompt（移植自 desktop GeoGebraGlobal 并简化）。
 */
public final class GfvGeoGebraGlobal {

    private static final String TAG = "Global";
    private static final int ID_ALERT = 1;
    private static final int ID_PROMPT = 2;
    private static final int ID_SET_TIMEOUT = 3;
    private static final int ID_SET_INTERVAL = 4;
    private static final int ID_CLEAR_TIMEOUT = 5;
    private static final int ID_CLEAR_INTERVAL = 6;
    private static final int LAST = 6;

    private final App app;
    private final Localization loc;

    private GfvGeoGebraGlobal(App app) {
        this.app = app;
        this.loc = app.getLocalization();
    }

    public static void initStandardObjects(App app, Scriptable scope) {
        GgbAPI ggbApi = app.getGgbApi();
        Object wrapped = Context.javaToJS(ggbApi, scope);
        ScriptableObject.putProperty(scope, "ggbApplet", wrapped);
        GfvGeoGebraGlobal obj = new GfvGeoGebraGlobal(app);
        for (int id = 1; id <= LAST; id++) {
            String name = switch (id) {
                case ID_ALERT -> "alert";
                case ID_PROMPT -> "prompt";
                case ID_SET_TIMEOUT -> "setTimeout";
                case ID_SET_INTERVAL -> "setInterval";
                case ID_CLEAR_TIMEOUT -> "clearTimeout";
                case ID_CLEAR_INTERVAL -> "clearInterval";
                default -> throw new IllegalStateException();
            };
            IdFunctionObject fn = new IdFunctionObject(obj::execIdCall, TAG, id, name, 1, scope);
            fn.exportAsScopeProperty();
        }
    }

    public Object execIdCall(IdFunctionObject f, Context cx, Scriptable scope, Scriptable thisObj,
            Object[] args) {
        if (!f.hasTag(TAG)) {
            throw f.unknown();
        }
        int id = f.methodId();
        if (id == ID_ALERT) {
            GgbAPI api = app.getGgbApi();
            if (api instanceof com.bingbaihanji.geo.common.jre.plugin.GgbAPIJre jre) {
                jre.alert(argAsString(args, 0));
            } else {
                Log.debug("JS alert: " + argAsString(args, 0));
            }
            return "";
        }
        if (id == ID_PROMPT) {
            GgbAPI api = app.getGgbApi();
            if (api instanceof com.bingbaihanji.geo.common.jre.plugin.GgbAPIJre jre) {
                return jre.prompt(argAsString(args, 0), argAsString(args, 1));
            }
            return "";
        }
        // setTimeout/setInterval 在桌面版中忽略（脚本内同步执行）
        return null;
    }

    private static String argAsString(Object[] args, int index) {
        if (args == null || args.length <= index || args[index] == null) {
            return "";
        }
        Object value = args[index];
        if (value instanceof org.mozilla.javascript.NativeJavaObject njo) {
            value = njo.unwrap();
        }
        return String.valueOf(value);
    }

    /**
     * 兼容保留：将字符串转为当前作用域中的值（调试用）。
     */
    static Object toJsString(App app, String text) {
        return text == null ? "" : text;
    }
}
