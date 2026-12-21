package com.bingbaihanji.gfv.gui.dialog;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Vector;

import com.bingbaihanji.geo.common.euclidian.EuclidianConstants;
import com.bingbaihanji.geo.common.gui.toolbar.ToolBar;
import com.bingbaihanji.geo.common.gui.toolbar.ToolbarItem;
import com.bingbaihanji.geo.common.kernel.Kernel;
import com.bingbaihanji.geo.common.main.App;

/**
 * 自定义工具栏定义字符串的解析, 校验与规范化工具 (纯 Java).
 * <p>
 * 语法与公共 {@link ToolBar} 保持一致: 数字为工具编号, 逗号 (,) 为组内分隔,
 * 单竖线 (|) 开始新的工具组, 双竖线 (||) 在新组前插入组间分隔.
 */
public final class GfvToolbarConfigModel {

    /** 工具栏定义为空时的错误 key. */
    public static final String ERROR_EMPTY = "toolbar.error.empty";

    /** 工具栏定义包含非法字符时的错误 key. */
    public static final String ERROR_INVALID_CHARACTER = "toolbar.error.invalidCharacter";

    /** 工具栏定义分隔符或逗号位置非法时的错误 key. */
    public static final String ERROR_INVALID_SEPARATOR = "toolbar.error.invalidSeparator";

    /** 工具栏定义包含未知工具编号时的错误 key. */
    public static final String ERROR_INVALID_TOOL = "toolbar.error.invalidTool";

    private GfvToolbarConfigModel() {
        throw new AssertionError("Utility class");
    }

    /**
     * 校验工具栏定义字符串.
     *
     * @param definition 工具栏定义字符串
     * @param app 当前应用, 可为 null (此时只校验宏编号范围格式, 不核对内核中是否存在对应宏)
     * @return 合法时返回 null, 否则返回错误 key
     */
    public static String validate(String definition, App app) {
        if (definition == null || definition.trim().isEmpty()) {
            return ERROR_EMPTY;
        }
        String text = definition.trim();
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            boolean allowed = (ch >= '0' && ch <= '9') || Character.isWhitespace(ch)
                    || ch == ',' || ch == '|';
            if (!allowed) {
                return ERROR_INVALID_CHARACTER;
            }
        }

        // 按分组逐段检查分隔符, 逗号与工具编号合法性
        String[] menus = text.split("\\|", -1);
        boolean sawTool = false;
        int consecutiveEmpty = 0;
        for (int i = 0; i < menus.length; i++) {
            String menu = menus[i].trim();
            if (menu.isEmpty()) {
                if (i == 0 || i == menus.length - 1) {
                    return ERROR_INVALID_SEPARATOR;
                }
                consecutiveEmpty++;
                if (consecutiveEmpty > 1) {
                    return ERROR_INVALID_SEPARATOR;
                }
                continue;
            }
            consecutiveEmpty = 0;
            String[] items = menu.split(",", -1);
            for (String item : items) {
                String trimmedItem = item.trim();
                if (trimmedItem.isEmpty()) {
                    return ERROR_INVALID_SEPARATOR;
                }
                String[] tokens = trimmedItem.split("\\s+");
                for (String token : tokens) {
                    int mode;
                    try {
                        mode = Integer.parseInt(token);
                    } catch (NumberFormatException e) {
                        return ERROR_INVALID_TOOL;
                    }
                    if (!isSupportedMode(mode, app)) {
                        return ERROR_INVALID_TOOL;
                    }
                    sawTool = true;
                }
            }
        }
        if (!sawTool) {
            return ERROR_INVALID_TOOL;
        }

        // 复用公共解析器确认结果可被工具栏构建流程正常消费
        try {
            Vector<ToolbarItem> parsed = ToolBar.parseToolbarString(text);
            if (parsed == null || parsed.isEmpty()) {
                return ERROR_INVALID_TOOL;
            }
        } catch (RuntimeException e) {
            return ERROR_INVALID_TOOL;
        }
        return null;
    }

    /**
     * 校验工具栏定义语法 (不检查内核宏编号范围).
     *
     * @param definition 工具栏定义字符串
     * @return 是否合法
     */
    public static boolean isValidDefinition(String definition) {
        return validate(definition, null) == null;
    }

    /**
     * 校验工具栏定义语法与工具编号合法性.
     *
     * @param definition 工具栏定义字符串
     * @param app 当前应用
     * @return 是否合法
     */
    public static boolean isValidDefinition(String definition, App app) {
        return validate(definition, app) == null;
    }

    /**
     * 规范化工具栏定义字符串 (去除多余空白并统一分隔符格式).
     *
     * @param definition 工具栏定义字符串
     * @param app 当前应用
     * @return 规范化后的定义字符串
     * @throws IllegalArgumentException 定义非法时抛出, 消息为错误 key
     */
    public static String normalize(String definition, App app) {
        String error = validate(definition, app);
        if (error != null) {
            throw new IllegalArgumentException(error);
        }
        return canonicalize(definition.trim());
    }

    /**
     * 重置默认工具栏定义 (包含当前构造中的自定义工具).
     *
     * @param app 当前应用
     * @return 默认工具栏定义字符串
     */
    public static String defaultDefinition(App app) {
        if (app == null) {
            return "";
        }
        return ToolBar.getAllTools(app);
    }

    /**
     * 从工具栏定义中移除指定的工具编号, 不误删其他编号或编号子串.
     *
     * @param definition 工具栏定义字符串
     * @param mode 待移除的工具编号
     * @return 清理后的定义字符串; 若定义无效或没有剩余工具则返回空字符串
     */
    public static String removeMode(String definition, int mode) {
        if (definition == null || definition.trim().isEmpty()) {
            return "";
        }
        if (!isValidDefinition(definition)) {
            return definition;
        }
        String[] menus = definition.split("\\|", -1);
        StringBuilder result = new StringBuilder();
        boolean pendingSeparator = false;
        boolean hasMenu = false;
        for (String rawMenu : menus) {
            String menu = rawMenu.trim();
            if (menu.isEmpty()) {
                if (hasMenu) {
                    pendingSeparator = true;
                }
                continue;
            }
            List<String> keptItems = new ArrayList<>();
            for (String rawItem : menu.split(",", -1)) {
                List<String> keptTokens = new ArrayList<>();
                for (String token : rawItem.trim().split("\\s+")) {
                    if (token.isEmpty()) {
                        continue;
                    }
                    int value;
                    try {
                        value = Integer.parseInt(token);
                    } catch (NumberFormatException e) {
                        // 校验失败后保持原有语义, 非法 token 原样保留
                        keptTokens.add(token);
                        continue;
                    }
                    if (value != mode) {
                        keptTokens.add(Integer.toString(value));
                    }
                }
                if (!keptTokens.isEmpty()) {
                    keptItems.add(String.join(" ", keptTokens));
                }
            }
            if (keptItems.isEmpty()) {
                continue;
            }
            if (hasMenu) {
                result.append(pendingSeparator ? " || " : " | ");
            }
            result.append(String.join(" , ", keptItems));
            hasMenu = true;
            pendingSeparator = false;
        }
        return result.toString();
    }

    /**
     * 提取工具栏定义中出现的所有非负工具编号 (去重并保持出现顺序).
     *
     * @param definition 工具栏定义字符串
     * @return 工具编号列表
     */
    public static List<Integer> extractModes(String definition) {
        LinkedHashSet<Integer> modes = new LinkedHashSet<>();
        if (definition == null || definition.trim().isEmpty()) {
            return new ArrayList<>(modes);
        }
        try {
            Vector<ToolbarItem> items = ToolBar.parseToolbarString(definition);
            for (ToolbarItem item : items) {
                if (item.getMenu() != null) {
                    for (Integer mode : item.getMenu()) {
                        if (mode != null && mode >= 0) {
                            modes.add(mode);
                        }
                    }
                } else if (item.getMode() != null && item.getMode() >= 0) {
                    modes.add(item.getMode());
                }
            }
        } catch (RuntimeException e) {
            // 无法解析时返回空列表, 由调用方决定回退策略
            return new ArrayList<>();
        }
        return new ArrayList<>(modes);
    }

    /**
     * 判断工具编号是否为当前内核支持的标准工具或宏工具.
     *
     * @param mode 工具编号
     * @param app 当前应用, 可为 null
     * @return 是否支持
     */
    public static boolean isSupportedMode(int mode, App app) {
        if (mode < 0) {
            return false;
        }
        if (mode >= EuclidianConstants.MACRO_MODE_ID_OFFSET) {
            if (app == null) {
                return true;
            }
            Kernel kernel = app.getKernel();
            if (kernel == null) {
                return false;
            }
            int index = mode - EuclidianConstants.MACRO_MODE_ID_OFFSET;
            return index >= 0 && index < kernel.getMacroNumber() && kernel.getMacro(index) != null;
        }
        String modeText = EuclidianConstants.getModeText(mode);
        return modeText != null && !modeText.isEmpty();
    }

    // 生成规范化的工具栏定义字符串
    private static String canonicalize(String text) {
        String[] menus = text.split("\\|", -1);
        List<String> menuTexts = new ArrayList<>();
        List<Boolean> separatorBefore = new ArrayList<>();
        boolean pendingSeparator = false;
        for (String rawMenu : menus) {
            String menu = rawMenu.trim();
            if (menu.isEmpty()) {
                pendingSeparator = true;
                continue;
            }
            menuTexts.add(canonicalizeMenu(menu));
            separatorBefore.add(menuTexts.size() > 1 && pendingSeparator);
            pendingSeparator = false;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < menuTexts.size(); i++) {
            if (i > 0) {
                sb.append(separatorBefore.get(i) ? " || " : " | ");
            }
            sb.append(menuTexts.get(i));
        }
        return sb.toString();
    }

    // 规范化单个分组内的编号与逗号分隔
    private static String canonicalizeMenu(String menu) {
        List<String> items = new ArrayList<>();
        for (String rawItem : menu.split(",", -1)) {
            List<String> tokens = new ArrayList<>();
            for (String token : rawItem.trim().split("\\s+")) {
                if (!token.isEmpty()) {
                    tokens.add(Integer.toString(Integer.parseInt(token)));
                }
            }
            items.add(String.join(" ", tokens));
        }
        return String.join(" , ", items);
    }
}
