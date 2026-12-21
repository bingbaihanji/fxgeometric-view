package com.bingbaihanji.gfv.export;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.bingbaihanji.geo.common.main.App;
import com.bingbaihanji.geo.common.main.HTML5Export;
import com.bingbaihanji.geo.common.util.debug.Log;
import com.bingbaihanji.gfv.GfvApp;

/**
 * 动态练习网页导出工具: 复用公共 HTML5Export 模板并插入教学说明文本.
 * <p>
 * HTML 生成依赖 GfvApp 的 GgbAPI 与 2D 绘图区快照, 建议在 JavaFX 应用线程调用.
 */
public final class GfvWorksheetExporter {

    // 模板中 GGBApplet 挂载节点
    private static final String APPLET_DIV_OPEN = "<div id=\"ggbApplet\"";
    // 节点闭合标签
    private static final String DIV_CLOSE = "</div>";
    // body 起始标签
    private static final String BODY_OPEN_PREFIX = "<body";
    // 上方说明文本样式类
    private static final String ABOVE_CSS_CLASS = "gfv-worksheet-above";
    // 底部说明文本样式类
    private static final String BELOW_CSS_CLASS = "gfv-worksheet-below";
    // 说明文本块内联样式, pre-wrap 保留用户换行
    private static final String NOTE_STYLE =
            "max-width: 900px; margin: 12px auto; padding: 0 12px; "
            + "font-family: sans-serif; white-space: pre-wrap;";
    // 模板宽度参数行
    private static final Pattern WIDTH_PARAMETER =
            Pattern.compile("(?m)\"width\"\\s*:\\s*-?\\d+,");
    // 模板高度参数行
    private static final Pattern HEIGHT_PARAMETER =
            Pattern.compile("(?m)\"height\"\\s*:\\s*-?\\d+,");

    private GfvWorksheetExporter() {
        throw new AssertionError("No instances");
    }

    /**
     * 生成完整 HTML5 applet 页面并插入教学说明.
     *
     * @param app 应用对象
     * @param above 标题上方文本
     * @param below 底部文本
     * @return HTML 文本, 生成失败返回 null
     */
    public static String generateHtml(App app, String above, String below) {
        if (app == null) {
            return null;
        }
        int width = GfvWorksheetAppSupport.resolveExportWidth(app);
        int height = GfvWorksheetAppSupport.resolveExportHeight(app);
        return generateHtml(app, above, below, width, height);
    }

    /**
     * 生成完整 HTML5 applet 页面并插入教学说明, 指定画布宽高.
     *
     * @param app 应用对象
     * @param above 标题上方文本
     * @param below 底部文本
     * @param width 画布宽度, 非正数时自动解析
     * @param height 画布高度, 非正数时自动解析
     * @return HTML 文本, 生成失败返回 null
     */
    public static String generateHtml(App app, String above, String below, int width, int height) {
        if (app == null) {
            return null;
        }
        String html;
        try {
            // 调用公共 HTML5Export 生成完整 applet 页面模板
            html = HTML5Export.getFullString(app);
        } catch (RuntimeException e) {
            // 公共模板依赖缺失或状态异常时按失败处理, 不向调用方抛出
            Log.debug("HTML5 export template failed: " + e.getMessage());
            return null;
        }
        if (html == null || html.isEmpty()) {
            return null;
        }
        if (html.contains("\"ggbBase64\":\"null\",")) {
            // 构造序列化失败时模板会写入字符串 null, 按导出失败处理
            Log.debug("HTML5 export template has empty construction data");
            return null;
        }
        int exportWidth = width > 0 ? width : GfvWorksheetAppSupport.resolveExportWidth(app);
        int exportHeight = height > 0 ? height : GfvWorksheetAppSupport.resolveExportHeight(app);
        // 修正 AppCommon 默认宽高为 0 的模板参数
        String withDimensions = applyExportDimensions(html, exportWidth, exportHeight);
        // 把教学说明安全插入 ggbApplet 节点附近
        return insertTextAboveBelow(withDimensions, above, below);
    }

    /**
     * 导出网页文件, 以 UTF-8 写入.
     *
     * @param app 应用对象
     * @param file 目标文件
     * @param above 标题上方文本
     * @param below 底部文本
     * @return 写入成功返回 true, HTML 生成失败返回 false
     * @throws IOException 写文件失败
     */
    public static boolean exportHtml(GfvApp app, File file, String above, String below)
            throws IOException {
        return exportHtml(app, file, above, below, 0, 0);
    }

    /**
     * 导出网页文件, 以 UTF-8 写入, 指定画布宽高.
     *
     * @param app 应用对象
     * @param file 目标文件
     * @param above 标题上方文本
     * @param below 底部文本
     * @param width 画布宽度, 非正数时自动解析
     * @param height 画布高度, 非正数时自动解析
     * @return 写入成功返回 true, HTML 生成失败返回 false
     * @throws IOException 写文件失败
     */
    public static boolean exportHtml(App app, File file, String above, String below,
            int width, int height) throws IOException {
        if (app == null) {
            throw new IllegalArgumentException("app must not be null");
        }
        if (file == null) {
            throw new IllegalArgumentException("file must not be null");
        }
        String html = generateHtml(app, above, below, width, height);
        if (html == null || html.isEmpty()) {
            return false;
        }
        Files.writeString(file.toPath(), html, StandardCharsets.UTF_8);
        return true;
    }

    /**
     * 把教学说明文本转义并插入 HTML 的 body 内, 位于 ggbApplet 节点上方与下方.
     * <p>
     * 纯 Java 实现. html 为 null 或空时原样返回; above/below 为 null 或空白时不插入对应文本块.
     * 模板缺少 ggbApplet 节点时回退到 body 起始标签之后插入.
     *
     * @param html 原始 HTML
     * @param above 标题上方文本
     * @param below 底部文本
     * @return 插入说明后的 HTML
     */
    public static String insertTextAboveBelow(String html, String above, String below) {
        if (html == null || html.isEmpty()) {
            return html;
        }
        String aboveBlock = toNoteBlock(above, ABOVE_CSS_CLASS);
        String belowBlock = toNoteBlock(below, BELOW_CSS_CLASS);
        if (aboveBlock.isEmpty() && belowBlock.isEmpty()) {
            return html;
        }
        int appletStart = html.indexOf(APPLET_DIV_OPEN);
        if (appletStart >= 0) {
            int appletEnd = findAppletElementEnd(html, appletStart);
            if (appletEnd > appletStart) {
                return insertAroundApplet(html, appletStart, appletEnd, aboveBlock, belowBlock);
            }
        }
        // 缺少 ggbApplet 节点时回退到 body 起始标签之后
        int insertPos = findBodyContentStart(html);
        if (insertPos < 0) {
            return html;
        }
        StringBuilder sb = new StringBuilder(
                html.length() + aboveBlock.length() + belowBlock.length() + 2);
        sb.append(html, 0, insertPos);
        if (!aboveBlock.isEmpty()) {
            sb.append(aboveBlock).append('\n');
        }
        if (!belowBlock.isEmpty()) {
            sb.append(belowBlock).append('\n');
        }
        sb.append(html, insertPos, html.length());
        return sb.toString();
    }

    /**
     * 修正模板中的宽度与高度参数, 仅替换正整数尺寸.
     *
     * @param html HTML 文本
     * @param width 绘制宽度
     * @param height 绘制高度
     * @return 修正后的 HTML
     */
    static String applyExportDimensions(String html, int width, int height) {
        if (html == null || html.isEmpty()) {
            return html;
        }
        String result = html;
        if (width > 0) {
            Matcher matcher = WIDTH_PARAMETER.matcher(result);
            result = matcher.replaceFirst("\"width\":" + width + ",");
        }
        if (height > 0) {
            Matcher matcher = HEIGHT_PARAMETER.matcher(result);
            result = matcher.replaceFirst("\"height\":" + height + ",");
        }
        return result;
    }

    /**
     * 查找 ggbApplet 节点的结束位置, 包含其后的闭合标签.
     *
     * @param html HTML 文本
     * @param appletStart 节点起始下标
     * @return 结束下标, 无法定位返回 -1
     */
    private static int findAppletElementEnd(String html, int appletStart) {
        int openEnd = html.indexOf('>', appletStart);
        if (openEnd < 0) {
            return -1;
        }
        int afterOpen = openEnd + 1;
        if (html.startsWith(DIV_CLOSE, afterOpen)) {
            return afterOpen + DIV_CLOSE.length();
        }
        return afterOpen;
    }

    /**
     * 在 ggbApplet 节点上下方插入说明文本块.
     *
     * @param html HTML 文本
     * @param appletStart 节点起始下标
     * @param appletEnd 节点结束下标
     * @param aboveBlock 上方文本块
     * @param belowBlock 底部文本块
     * @return 插入后的 HTML
     */
    private static String insertAroundApplet(String html, int appletStart, int appletEnd,
            String aboveBlock, String belowBlock) {
        StringBuilder sb = new StringBuilder(
                html.length() + aboveBlock.length() + belowBlock.length() + 4);
        sb.append(html, 0, appletStart);
        if (!aboveBlock.isEmpty()) {
            sb.append(aboveBlock).append('\n');
        }
        sb.append(html, appletStart, appletEnd);
        if (!belowBlock.isEmpty()) {
            sb.append('\n').append(belowBlock);
        }
        sb.append(html, appletEnd, html.length());
        return sb.toString();
    }

    /**
     * 查找 body 开放标签之后的内容起点, 尽量跳过紧随其后的换行符.
     *
     * @param html HTML 文本
     * @return 插入下标, 无法定位返回 -1
     */
    private static int findBodyContentStart(String html) {
        int bodyStart = html.indexOf(BODY_OPEN_PREFIX);
        if (bodyStart < 0) {
            bodyStart = html.toLowerCase(Locale.ROOT).indexOf(BODY_OPEN_PREFIX);
        }
        if (bodyStart < 0) {
            return -1;
        }
        int bodyOpenEnd = html.indexOf('>', bodyStart);
        if (bodyOpenEnd < 0) {
            return -1;
        }
        int pos = bodyOpenEnd + 1;
        if (pos < html.length() && html.charAt(pos) == '\r') {
            pos++;
        }
        if (pos < html.length() && html.charAt(pos) == '\n') {
            pos++;
        }
        return pos;
    }

    /**
     * 构造转义后的说明文本块.
     *
     * @param text 原始文本
     * @param cssClass 样式类名
     * @return HTML 块, 文本为空时返回空串
     */
    private static String toNoteBlock(String text, String cssClass) {
        if (text == null || text.trim().isEmpty()) {
            return "";
        }
        return "<div class=\"" + cssClass + "\" style=\"" + NOTE_STYLE + "\">"
                + escapeHtml(text) + "</div>";
    }

    /**
     * 转义 HTML 特殊字符, 保留换行由 white-space: pre-wrap 呈现.
     *
     * @param text 原始文本
     * @return 转义后的文本
     */
    private static String escapeHtml(String text) {
        StringBuilder sb = new StringBuilder(text.length() + 16);
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            switch (c) {
                case '&' -> sb.append("&amp;");
                case '<' -> sb.append("&lt;");
                case '>' -> sb.append("&gt;");
                case '"' -> sb.append("&quot;");
                case '\'' -> sb.append("&#39;");
                default -> sb.append(c);
            }
        }
        return sb.toString();
    }
}
