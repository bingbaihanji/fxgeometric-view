package com.bingbaihanji.gfv.gui.view;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.bingbaihanji.geo.common.util.debug.Log;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

/**
 * 把公共 {@code StatisticsCalculatorHTML} 生成的简单 HTML 结果转换为 JavaFX 节点与纯文本.
 */
final class GfvStatisticsHtmlRenderer {

    // 表格整体 (允许 table 标签带属性)
    private static final Pattern TABLE = Pattern.compile("(?is)<table(?:\\s[^>]*)?>(.*?)</table>");
    // 表格行
    private static final Pattern ROW = Pattern.compile("(?is)<tr(?:\\s[^>]*)?>(.*?)</tr>");
    // 表格单元格
    private static final Pattern CELL = Pattern.compile("(?is)<td(?:\\s[^>]*)?>(.*?)</td>");
    // style 属性
    private static final Pattern STYLE_ATTR = Pattern
            .compile("(?i)\\bstyle\\s*=\\s*(\"([^\"]*)\"|'([^']*)'|([^\\s>]+))");
    // color 属性
    private static final Pattern COLOR_ATTR = Pattern
            .compile("(?i)\\bcolor\\s*=\\s*(\"([^\"]*)\"|'([^']*)'|([^\\s>]+))");
    // style 内的 color 声明
    private static final Pattern COLOR_PROPERTY = Pattern.compile("(?i)\\bcolor\\s*:\\s*([^;\"']+)");
    // 常见命名实体与数字实体
    private static final Pattern ENTITY = Pattern
            .compile("&(#[xX][0-9a-fA-F]+|#[0-9]+|nbsp|lt|gt|quot|amp|apos);");
    // 表格单元格样式
    private static final String CELL_STYLE =
            "-fx-border-color: #808080; -fx-padding: 3 10 3 10; -fx-background-color: white;";
    // 标题行样式
    private static final String TITLE_STYLE = "-fx-font-weight: bold; -fx-padding: 0 0 4 0;";
    // 标题行容器内边距
    private static final String TITLE_PADDING = "-fx-padding: 0 0 4 0;";
    // 上标/下标基线偏移
    private static final double SUPERSCRIPT_OFFSET = -5;
    private static final double SUBSCRIPT_OFFSET = 4;
    // 上标/下标缩小字号
    private static final String SMALL_FONT_STYLE = "-fx-font-size: 10px;";

    // 工具类禁止实例化
    private GfvStatisticsHtmlRenderer() {
    }

    /**
     * 把统计结果 HTML 转为纯文本 (每行一条记录, 表格单元格以制表符分隔).
     *
     * @param html 结果 HTML
     * @return 纯文本
     */
    static String toPlainText(String html) {
        if (html == null || html.isEmpty()) {
            return "";
        }
        StringBuilder output = new StringBuilder();
        int index = 0;
        int length = html.length();
        while (index < length) {
            char current = html.charAt(index);
            if (current == '<') {
                if (html.startsWith("<!--", index)) {
                    int commentEnd = html.indexOf("-->", index + 4);
                    index = commentEnd < 0 ? length : commentEnd + 3;
                    continue;
                }
                int tagEnd = findTagEnd(html, index + 1);
                if (tagEnd < 0) {
                    // 未闭合的尖括号按普通文本保留
                    output.append(decodeEntities(html.substring(index)));
                    break;
                }
                appendPlainBreak(output, html.substring(index + 1, tagEnd));
                index = tagEnd + 1;
            } else {
                int nextTag = html.indexOf('<', index);
                int textEnd = nextTag < 0 ? length : nextTag;
                output.append(decodeEntities(html.substring(index, textEnd)));
                index = textEnd;
            }
        }
        return normalizeLines(output.toString());
    }

    /**
     * 把统计结果 HTML 渲染为 JavaFX 节点 (标题文本 + 结果表格).
     *
     * @param html 结果 HTML
     * @return JavaFX 节点
     */
    static Node render(String html) {
        VBox box = new VBox(4);
        if (html == null || html.isEmpty()) {
            return box;
        }
        Matcher tableMatcher = TABLE.matcher(html);
        String titlePart = html;
        String tablePart = null;
        if (tableMatcher.find()) {
            titlePart = html.substring(0, tableMatcher.start());
            tablePart = tableMatcher.group(1);
        }
        List<Line> titleLines = trimLines(parseInline(titlePart));
        for (Line line : titleLines) {
            box.getChildren().add(createTitleLine(line));
        }
        if (tablePart != null) {
            GridPane grid = new GridPane();
            Matcher rowMatcher = ROW.matcher(tablePart);
            int rowIndex = 0;
            while (rowMatcher.find()) {
                Matcher cellMatcher = CELL.matcher(rowMatcher.group(1));
                int colIndex = 0;
                while (cellMatcher.find()) {
                    grid.add(createCell(cellMatcher.group(1)), colIndex, rowIndex);
                    colIndex++;
                }
                rowIndex++;
            }
            box.getChildren().add(grid);
        }
        return box;
    }

    // 从纯文本输出中处理换行/单元格分隔等结构性标签
    private static void appendPlainBreak(StringBuilder output, String rawTag) {
        String body = rawTag.trim();
        if (body.isEmpty() || body.startsWith("!") || body.startsWith("?")) {
            return;
        }
        boolean closing = body.startsWith("/");
        if (closing) {
            body = body.substring(1).trim();
        }
        if (body.endsWith("/")) {
            body = body.substring(0, body.length() - 1).trim();
        }
        String name = tagName(body);
        switch (name) {
            case "br":
                output.append('\n');
                break;
            case "td":
                if (closing) {
                    output.append('\t');
                }
                break;
            case "tr":
                if (closing) {
                    output.append('\n');
                }
                break;
            case "p":
                output.append('\n');
                break;
            default:
                // 未知标签安全剥离
                break;
        }
    }

    // 解析标签名 (忽略属性)
    private static String tagName(String body) {
        int end = 0;
        while (end < body.length() && !Character.isWhitespace(body.charAt(end))) {
            end++;
        }
        return body.substring(0, end).toLowerCase(Locale.ROOT);
    }

    // 查找标签结束尖括号, 跳过引号内的内容
    private static int findTagEnd(String html, int start) {
        char quote = 0;
        for (int i = start; i < html.length(); i++) {
            char c = html.charAt(i);
            if (quote != 0) {
                if (c == quote) {
                    quote = 0;
                }
            } else if (c == '"' || c == '\'') {
                quote = c;
            } else if (c == '>') {
                return i;
            }
        }
        return -1;
    }

    // 按行去空白并丢弃空行
    private static String normalizeLines(String text) {
        String[] lines = text.split("\n", -1);
        StringBuilder sb = new StringBuilder();
        for (String line : lines) {
            String trimmed = line.replace("\r", "").trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append('\n');
            }
            sb.append(trimmed);
        }
        return sb.toString();
    }

    // 构造标题行节点
    private static Node createTitleLine(Line line) {
        if (isSinglePlain(line)) {
            Label title = new Label(line.runs.get(0).text.toString());
            title.setStyle(TITLE_STYLE);
            return title;
        }
        if (line.runs.size() == 1) {
            return createRunLabel(line.runs.get(0), true, TITLE_PADDING);
        }
        HBox container = createInlineContainer(line, true);
        container.setStyle(TITLE_PADDING);
        return container;
    }

    // 构造表格单元格节点
    private static Label createCell(String rawCell) {
        Label cell = new Label();
        cell.setMinWidth(64);
        cell.setAlignment(Pos.CENTER);
        List<Line> lines = trimLines(parseInline(rawCell));
        if (lines.isEmpty()) {
            cell.setStyle(CELL_STYLE);
            return cell;
        }
        if (lines.size() == 1) {
            Line line = lines.get(0);
            if (line.runs.size() == 1) {
                Run run = line.runs.get(0);
                if (run.style.vertical() == Vertical.NORMAL) {
                    cell.setText(run.text.toString());
                    cell.setStyle(CELL_STYLE + " " + buildRunStyle(run.style, false));
                    applyRunDecorations(cell, run.style);
                    return cell;
                }
                cell.setStyle(CELL_STYLE);
                cell.setGraphic(createRunLabel(run, false, null));
                return cell;
            }
            cell.setStyle(CELL_STYLE);
            cell.setGraphic(createInlineContainer(line, false));
            return cell;
        }
        cell.setStyle(CELL_STYLE);
        VBox content = new VBox(2);
        for (Line line : lines) {
            content.getChildren().add(createLineNode(line, false));
        }
        cell.setGraphic(content);
        return cell;
    }

    // 判断一行是否只有普通文本片段
    private static boolean isSinglePlain(Line line) {
        return line.runs.size() == 1 && line.runs.get(0).style.isPlain();
    }

    // 构造多片段行容器, 相邻同样式片段已合并
    private static HBox createInlineContainer(Line line, boolean baseBold) {
        HBox container = new HBox(0);
        container.setAlignment(Pos.BASELINE_LEFT);
        for (Run run : line.runs) {
            container.getChildren().add(createRunLabel(run, baseBold, null));
        }
        return container;
    }

    // 按片段数量构造单行节点
    private static Node createLineNode(Line line, boolean baseBold) {
        if (line.runs.size() == 1) {
            return createRunLabel(line.runs.get(0), baseBold, null);
        }
        return createInlineContainer(line, baseBold);
    }

    // 把单个合并后的文本片段渲染为 Label
    private static Label createRunLabel(Run run, boolean baseBold, String extraStyle) {
        Label label = new Label(run.text.toString());
        String style = buildRunStyle(run.style, baseBold);
        if (extraStyle != null) {
            style = style + extraStyle;
        }
        if (!style.isEmpty()) {
            label.setStyle(style);
        }
        applyRunDecorations(label, run.style);
        return label;
    }

    // 拼接片段样式 CSS
    private static String buildRunStyle(RunStyle style, boolean baseBold) {
        StringBuilder css = new StringBuilder();
        if (style.bold() || baseBold) {
            css.append("-fx-font-weight: bold; ");
        }
        if (style.italic()) {
            css.append("-fx-font-style: italic; ");
        }
        if (style.underline()) {
            css.append("-fx-underline: true; ");
        }
        if (style.vertical() != Vertical.NORMAL) {
            css.append(SMALL_FONT_STYLE).append(' ');
        }
        return css.toString();
    }

    // 应用颜色与上/下标偏移
    private static void applyRunDecorations(Label label, RunStyle style) {
        if (style.color() != null) {
            try {
                label.setTextFill(Color.web(style.color()));
            } catch (IllegalArgumentException e) {
                Log.debug(e);
            }
        }
        if (style.vertical() == Vertical.SUP) {
            label.setTranslateY(SUPERSCRIPT_OFFSET);
        } else if (style.vertical() == Vertical.SUB) {
            label.setTranslateY(SUBSCRIPT_OFFSET);
        }
    }

    // 把行内 HTML 解析为带样式的行列表
    private static List<Line> parseInline(String html) {
        InlineParser parser = new InlineParser();
        parser.parse(html);
        return parser.lines;
    }

    // 去除每行首尾空白并丢弃空行, 保持片段合并结果
    private static List<Line> trimLines(List<Line> source) {
        List<Line> result = new ArrayList<>();
        for (Line line : source) {
            Line trimmed = trimLine(line);
            if (!trimmed.runs.isEmpty()) {
                result.add(trimmed);
            }
        }
        return result;
    }

    // 复制并裁剪单行首尾空白
    private static Line trimLine(Line source) {
        List<Run> copy = new ArrayList<>();
        for (Run run : source.runs) {
            Run item = new Run(run.style);
            item.text.append(run.text);
            copy.add(item);
        }
        while (!copy.isEmpty()) {
            Run first = copy.get(0);
            int cut = 0;
            while (cut < first.text.length() && first.text.charAt(cut) <= ' ') {
                cut++;
            }
            if (cut == first.text.length()) {
                copy.remove(0);
            } else {
                if (cut > 0) {
                    first.text.delete(0, cut);
                }
                break;
            }
        }
        while (!copy.isEmpty()) {
            Run last = copy.get(copy.size() - 1);
            int cut = last.text.length();
            while (cut > 0 && last.text.charAt(cut - 1) <= ' ') {
                cut--;
            }
            if (cut == 0) {
                copy.remove(copy.size() - 1);
            } else {
                if (cut < last.text.length()) {
                    last.text.setLength(cut);
                }
                break;
            }
        }
        Line result = new Line();
        result.runs.addAll(copy);
        return result;
    }

    // 解析 color 属性或 style 中的 color 声明
    private static String extractColor(String attrs) {
        if (attrs == null || attrs.isEmpty()) {
            return null;
        }
        Matcher styleMatcher = STYLE_ATTR.matcher(attrs);
        if (styleMatcher.find()) {
            String styleValue = attrValue(styleMatcher);
            Matcher colorMatcher = COLOR_PROPERTY.matcher(styleValue);
            if (colorMatcher.find()) {
                String color = colorMatcher.group(1).trim();
                if (!color.isEmpty()) {
                    return color;
                }
            }
        }
        Matcher colorAttr = COLOR_ATTR.matcher(attrs);
        if (colorAttr.find()) {
            String color = attrValue(colorAttr).trim();
            if (!color.isEmpty()) {
                return color;
            }
        }
        return null;
    }

    // 提取带引号或不带引号的属性值
    private static String attrValue(Matcher matcher) {
        String value = matcher.group(2);
        if (value != null) {
            return value;
        }
        value = matcher.group(3);
        if (value != null) {
            return value;
        }
        return matcher.group(4) == null ? "" : matcher.group(4);
    }

    // 解码常见命名实体与十进制/十六进制数字实体
    private static String decodeEntities(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        Matcher matcher = ENTITY.matcher(text);
        StringBuilder sb = new StringBuilder();
        int lastEnd = 0;
        while (matcher.find()) {
            sb.append(text, lastEnd, matcher.start());
            sb.append(decodeEntityToken(matcher.group(1), matcher.group()));
            lastEnd = matcher.end();
        }
        sb.append(text, lastEnd, text.length());
        return sb.toString();
    }

    // 解码单个实体标记
    private static String decodeEntityToken(String token, String original) {
        if (token.startsWith("#")) {
            int radix = 10;
            String digits = token.substring(1);
            if (digits.startsWith("x") || digits.startsWith("X")) {
                radix = 16;
                digits = digits.substring(1);
            }
            try {
                int codePoint = Integer.parseInt(digits, radix);
                if (Character.isValidCodePoint(codePoint)) {
                    return new String(Character.toChars(codePoint));
                }
            } catch (NumberFormatException e) {
                // 非法数字实体保持原样
                return original;
            }
            return original;
        }
        return switch (token) {
            case "nbsp" -> " ";
            case "lt" -> "<";
            case "gt" -> ">";
            case "quot" -> "\"";
            case "amp" -> "&";
            case "apos" -> "'";
            default -> original;
        };
    }

    // 行内 HTML 解析器, 维护样式栈与行缓冲区
    private static final class InlineParser {

        // 已提交的行
        private final List<Line> lines = new ArrayList<>();
        // 样式栈 (包含标签名以便匹配闭合标签)
        private final List<StyleEntry> stack = new ArrayList<>();
        // 当前正在累积的行
        private Line current = new Line();

        // 初始化基础样式栈
        private InlineParser() {
            stack.add(new StyleEntry("", RunStyle.BASE));
        }

        // 解析行内 HTML 片段
        private void parse(String html) {
            if (html == null || html.isEmpty()) {
                commitCurrent();
                return;
            }
            int index = 0;
            int length = html.length();
            while (index < length) {
                char currentChar = html.charAt(index);
                if (currentChar == '<') {
                    if (html.startsWith("<!--", index)) {
                        int commentEnd = html.indexOf("-->", index + 4);
                        index = commentEnd < 0 ? length : commentEnd + 3;
                        continue;
                    }
                    int tagEnd = findTagEnd(html, index + 1);
                    if (tagEnd < 0) {
                        appendText(decodeEntities(html.substring(index)));
                        index = length;
                        continue;
                    }
                    handleTag(html.substring(index + 1, tagEnd));
                    index = tagEnd + 1;
                } else {
                    int nextTag = html.indexOf('<', index);
                    int textEnd = nextTag < 0 ? length : nextTag;
                    appendText(decodeEntities(html.substring(index, textEnd)));
                    index = textEnd;
                }
            }
            commitCurrent();
        }

        // 提交当前行并开始新行
        private void newLine() {
            commitCurrent();
        }

        // 把非空当前行加入结果并重置缓冲区
        private void commitCurrent() {
            if (!current.runs.isEmpty()) {
                lines.add(current);
                current = new Line();
            }
        }

        // 追加文本片段并合并相邻同样式片段
        private void appendText(String text) {
            if (text == null || text.isEmpty()) {
                return;
            }
            RunStyle style = currentStyle();
            if (!current.runs.isEmpty()) {
                Run last = current.runs.get(current.runs.size() - 1);
                if (last.style.equals(style)) {
                    last.text.append(text);
                    return;
                }
            }
            Run run = new Run(style);
            run.text.append(text);
            current.runs.add(run);
        }

        // 处理单个标签
        private void handleTag(String rawTag) {
            String body = rawTag.trim();
            if (body.isEmpty() || body.startsWith("!") || body.startsWith("?")) {
                return;
            }
            boolean closing = body.startsWith("/");
            if (closing) {
                body = body.substring(1).trim();
            }
            boolean selfClosing = body.endsWith("/");
            if (selfClosing) {
                body = body.substring(0, body.length() - 1).trim();
            }
            int nameEnd = 0;
            while (nameEnd < body.length() && !Character.isWhitespace(body.charAt(nameEnd))) {
                nameEnd++;
            }
            String name = body.substring(0, nameEnd).toLowerCase(Locale.ROOT);
            String attrs = nameEnd < body.length() ? body.substring(nameEnd) : "";
            if ("br".equals(name) || "p".equals(name)) {
                newLine();
                return;
            }
            RunStyle currentStyle = currentStyle();
            switch (name) {
                case "b":
                case "strong":
                    if (closing) {
                        popTag(name);
                    } else if (!selfClosing) {
                        pushTag(name, currentStyle.withBold(true));
                    }
                    break;
                case "i":
                case "em":
                    if (closing) {
                        popTag(name);
                    } else if (!selfClosing) {
                        pushTag(name, currentStyle.withItalic(true));
                    }
                    break;
                case "u":
                    if (closing) {
                        popTag(name);
                    } else if (!selfClosing) {
                        pushTag(name, currentStyle.withUnderline(true));
                    }
                    break;
                case "sup":
                    if (closing) {
                        popTag(name);
                    } else if (!selfClosing) {
                        pushTag(name, currentStyle.withVertical(Vertical.SUP));
                    }
                    break;
                case "sub":
                    if (closing) {
                        popTag(name);
                    } else if (!selfClosing) {
                        pushTag(name, currentStyle.withVertical(Vertical.SUB));
                    }
                    break;
                case "span":
                case "font":
                    if (closing) {
                        popTag(name);
                    } else if (!selfClosing) {
                        pushTag(name, currentStyle.withColor(extractColor(attrs)));
                    }
                    break;
                default:
                    // 未知标签安全剥离
                    break;
            }
        }

        // 读取当前样式
        private RunStyle currentStyle() {
            return stack.get(stack.size() - 1).style;
        }

        // 压入新样式
        private void pushTag(String tag, RunStyle style) {
            stack.add(new StyleEntry(tag, style));
        }

        // 弹出到匹配的起始标签, 恢复外层样式
        private void popTag(String name) {
            for (int i = stack.size() - 1; i > 0; i--) {
                if (stack.get(i).tag.equals(name)) {
                    stack.subList(i, stack.size()).clear();
                    return;
                }
            }
        }
    }

    // 上/下标位置
    private enum Vertical {
        // 正常基线
        NORMAL,
        // 上标
        SUP,
        // 下标
        SUB
    }

    // 行内片段样式
    private record RunStyle(boolean bold, boolean italic, boolean underline, Vertical vertical,
            String color) {

        // 默认样式
        private static final RunStyle BASE =
                new RunStyle(false, false, false, Vertical.NORMAL, null);

        // 生成加粗样式
        private RunStyle withBold(boolean value) {
            return new RunStyle(value, italic, underline, vertical, color);
        }

        // 生成斜体样式
        private RunStyle withItalic(boolean value) {
            return new RunStyle(bold, value, underline, vertical, color);
        }

        // 生成下划线样式
        private RunStyle withUnderline(boolean value) {
            return new RunStyle(bold, italic, value, vertical, color);
        }

        // 生成上/下标样式
        private RunStyle withVertical(Vertical value) {
            return new RunStyle(bold, italic, underline, value, color);
        }

        // 生成颜色样式
        private RunStyle withColor(String value) {
            return new RunStyle(bold, italic, underline, vertical, value);
        }

        // 判断是否为默认无修饰样式
        private boolean isPlain() {
            return !bold && !italic && !underline && vertical == Vertical.NORMAL && color == null;
        }
    }

    // 样式栈条目
    private record StyleEntry(String tag, RunStyle style) {
    }

    // 文本行
    private static final class Line {

        // 本行的文本片段
        private final List<Run> runs = new ArrayList<>();
    }

    // 合并后的文本片段
    private static final class Run {

        // 片段文本
        private final StringBuilder text = new StringBuilder();
        // 片段样式
        private final RunStyle style;

        // 构造文本片段
        private Run(RunStyle style) {
            this.style = style;
        }
    }
}
