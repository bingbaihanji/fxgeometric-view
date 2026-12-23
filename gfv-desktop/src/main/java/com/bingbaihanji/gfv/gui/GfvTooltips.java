package com.bingbaihanji.gfv.gui;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

import javafx.scene.control.Tooltip;
import javafx.util.Duration;

/**
 * GFV 工具提示工厂与统一显示时长管理.
 * <p>
 * 高级设置中的提示超时通过这里应用到所有由 GFV 创建的工具提示; 使用弱引用登记实例,
 * 不会阻止已释放界面元素被回收.
 */
public final class GfvTooltips {

    // 已创建工具提示的弱引用集合.
    private static final Map<Tooltip, Boolean> INSTANCES =
            Collections.synchronizedMap(new WeakHashMap<>());
    // 当前全局显示时长秒数, 负数表示不自动隐藏.
    private static volatile int timeoutSeconds = 5;

    private GfvTooltips() {
    }

    /**
     * 创建空文本工具提示并应用当前显示时长.
     *
     * @return 工具提示
     */
    public static Tooltip create() {
        return configure(new Tooltip());
    }

    /**
     * 创建带文本的工具提示并应用当前显示时长.
     *
     * @param text 提示文本
     * @return 工具提示
     */
    public static Tooltip create(String text) {
        return configure(new Tooltip(text));
    }

    /**
     * 登记已有工具提示并应用当前显示时长.
     *
     * @param tooltip 工具提示
     * @return 原工具提示
     */
    public static Tooltip configure(Tooltip tooltip) {
        if (tooltip == null) {
            return null;
        }
        INSTANCES.put(tooltip, Boolean.TRUE);
        applyTimeout(tooltip, timeoutSeconds);
        return tooltip;
    }

    /**
     * 设置全局工具提示显示时长并更新已创建的工具提示.
     *
     * @param seconds 显示秒数, 负数表示不自动隐藏
     */
    public static void setGlobalTimeout(int seconds) {
        timeoutSeconds = seconds;
        for (Tooltip tooltip : new ArrayList<>(INSTANCES.keySet())) {
            applyTimeout(tooltip, seconds);
        }
    }

    private static void applyTimeout(Tooltip tooltip, int seconds) {
        if (tooltip == null) {
            return;
        }
        try {
            tooltip.setShowDuration(seconds < 0
                    ? Duration.INDEFINITE : Duration.seconds(Math.max(1, seconds)));
        } catch (RuntimeException e) {
            // 显示时长设置失败时保持 JavaFX 默认值.
        }
    }
}
