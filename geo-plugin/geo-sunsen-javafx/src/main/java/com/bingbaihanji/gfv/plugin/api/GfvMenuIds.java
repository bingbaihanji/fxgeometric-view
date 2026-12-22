package com.bingbaihanji.gfv.plugin.api;

/**
 * GFV 标准菜单的稳定标识常量.
 */
public final class GfvMenuIds {

    // 文件菜单标识
    public static final String FILE = "file";

    // 编辑菜单标识
    public static final String EDIT = "edit";

    // 视图菜单标识
    public static final String VIEW = "view";

    // 选项菜单标识
    public static final String OPTIONS = "options";

    // 工具菜单标识
    public static final String TOOLS = "tools";

    // 窗口菜单标识
    public static final String WINDOW = "window";

    // 帮助菜单标识
    public static final String HELP = "help";

    // 工具类禁止实例化
    private GfvMenuIds() {
        throw new AssertionError("No instances");
    }
}
