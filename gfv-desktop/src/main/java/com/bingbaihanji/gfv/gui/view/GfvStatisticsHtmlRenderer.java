package com.bingbaihanji.gfv.gui.view;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

/**
 * 把公共 {@code StatisticsCalculatorHTML} 生成的简单 HTML 结果转换为 JavaFX 节点与纯文本.
 */
final class GfvStatisticsHtmlRenderer {

    // 表格整体
    private static final Pattern TABLE = Pattern.compile("(?is)<table>(.*?)</table>");
    // 表格行
    private static final Pattern ROW = Pattern.compile("(?is)<tr>(.*?)</tr>");
    // 表格单元格
    private static final Pattern CELL = Pattern.compile("(?is)<td>(.*?)</td>");
    // 换行标签
    private static final Pattern BREAK = Pattern.compile("(?i)<br\\s*/?>");
    // 任意 HTML 标签
    private static final Pattern TAG = Pattern.compile("<[^>]*>");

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
        String text = BREAK.matcher(html).replaceAll("\n");
        text = text.replaceAll("(?i)</tr>", "\n").replaceAll("(?i)</td>", "\t");
        text = TAG.matcher(text).replaceAll("");
        text = decode(text);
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

    /**
     * 把统计结果 HTML 渲染为 JavaFX 节点 (标题标签 + 结果表格).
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
        String[] pieces = BREAK.split(titlePart);
        for (String piece : pieces) {
            String text = decode(TAG.matcher(piece).replaceAll("")).trim();
            if (!text.isEmpty()) {
                Label title = new Label(text);
                title.setStyle("-fx-font-weight: bold; -fx-padding: 0 0 4 0;");
                box.getChildren().add(title);
            }
        }
        if (tablePart != null) {
            GridPane grid = new GridPane();
            Matcher rowMatcher = ROW.matcher(tablePart);
            int rowIndex = 0;
            while (rowMatcher.find()) {
                Matcher cellMatcher = CELL.matcher(rowMatcher.group(1));
                int colIndex = 0;
                while (cellMatcher.find()) {
                    String text = decode(TAG.matcher(cellMatcher.group(1)).replaceAll("")).trim();
                    Label cell = new Label(text);
                    cell.setMinWidth(64);
                    cell.setAlignment(Pos.CENTER);
                    cell.setStyle("-fx-border-color: #808080; -fx-padding: 3 10 3 10;"
                            + " -fx-background-color: white;");
                    grid.add(cell, colIndex, rowIndex);
                    colIndex++;
                }
                rowIndex++;
            }
            box.getChildren().add(grid);
        }
        return box;
    }

    // 解码结果 HTML 中出现的常见实体
    private static String decode(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("&nbsp;", " ")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&quot;", "\"")
                .replace("&amp;", "&");
    }
}
