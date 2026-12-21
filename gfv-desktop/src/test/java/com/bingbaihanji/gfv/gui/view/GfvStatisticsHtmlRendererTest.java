package com.bingbaihanji.gfv.gui.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.paint.Color;

/**
 * 统计结果 HTML 转纯文本/节点渲染工具单元测试.
 */
class GfvStatisticsHtmlRendererTest {

    // 是否由本测试类启动了 JavaFX 工具包
    private static boolean fxStarted;

    // 渲染节点测试前启动 JavaFX 工具包
    @BeforeAll
    static void startJavaFxToolkit() {
        try {
            CountDownLatch latch = new CountDownLatch(1);
            Platform.startup(latch::countDown);
            fxStarted = latch.await(10, TimeUnit.SECONDS);
        } catch (IllegalStateException e) {
            // 工具包已初始化, 无需重复启动
            fxStarted = true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    // 测试结束后关闭由本测试类启动的 JavaFX 工具包
    @AfterAll
    static void stopJavaFxToolkit() {
        if (fxStarted) {
            Platform.exit();
        }
    }

    @Test
    void convertsTableToTabSeparatedLines() {
        String html = "ZMeanTest<br/><br/><table> <tr><td>Mean</td><td>0</td></tr>"
                + "<tr><td>ZStatistic</td><td>1.25</td></tr></table> ";
        String text = GfvStatisticsHtmlRenderer.toPlainText(html);
        assertEquals("ZMeanTest\nMean\t0\nZStatistic\t1.25", text);
    }

    @Test
    void decodesEntitiesAndDropsEmptyLines() {
        String html = "TMeanInterval<br/><br/><table><tr><td>Interval</td>"
                + "<td>2&nbsp;±&nbsp;1</td></tr><tr><td>&nbsp;</td><td></td></tr></table>";
        String text = GfvStatisticsHtmlRenderer.toPlainText(html);
        assertEquals("TMeanInterval\nInterval\t2 ± 1", text);
    }

    @Test
    void handlesNullAndEmptyInput() {
        assertEquals("", GfvStatisticsHtmlRenderer.toPlainText(null));
        assertEquals("", GfvStatisticsHtmlRenderer.toPlainText(""));
    }

    @Test
    void decodesNumericAndNamedEntities() {
        String html = "&#x4E2D;&#25991; &lt;a&gt; &quot;q&quot; &amp; &apos;x&apos;";
        assertEquals("中文 <a> \"q\" & 'x'", GfvStatisticsHtmlRenderer.toPlainText(html));
    }

    @Test
    void stripsInlineTagsAndSplitsParagraphsInPlainText() {
        String html = "<p><b>Bold</b> and <strong>strong</strong> and <i>italic</i></p>"
                + "<p>x<sup>2</sup> + y<sub>1</sub> <u>under</u> <span>span</span> "
                + "<font color=\"red\">font</font> <foo>unknown</foo></p>";
        assertEquals("Bold and strong and italic\nx2 + y1 under span font unknown",
                GfvStatisticsHtmlRenderer.toPlainText(html));
    }

    @Test
    void keepsInlineTagTextInsideTableCells() {
        String html = "<table><tr><td><b>A</b><sup>2</sup></td><td><span>B</span></td></tr>"
                + "<tr><td>1&amp;2</td><td>&#177;</td></tr></table>";
        assertEquals("A2\tB\n1&2\t±", GfvStatisticsHtmlRenderer.toPlainText(html));
    }

    @Test
    void rendersInlineStylesAndEntitiesAsJavaFxNodes() {
        String html = "<p><b>Bold</b> <i>Italic</i> <u>Under</u></p>"
                + "<p>x<sup>2</sup> y<sub>n</sub> "
                + "<span style=\"color: #ff0000\">Red</span></p>";
        Node node = GfvStatisticsHtmlRenderer.render(html);
        List<Label> labels = labelsIn(node);
        Label bold = findLabel(labels, "Bold");
        assertTrue(bold.getStyle().contains("-fx-font-weight: bold;"));
        Label italic = findLabel(labels, "Italic");
        assertTrue(italic.getStyle().contains("-fx-font-style: italic;"));
        Label underline = findLabel(labels, "Under");
        assertTrue(underline.getStyle().contains("-fx-underline: true;"));
        Label superscript = findLabel(labels, "2");
        assertTrue(superscript.getStyle().contains("-fx-font-size: 10px;"));
        assertTrue(superscript.getTranslateY() < 0);
        Label subscript = findLabel(labels, "n");
        assertTrue(subscript.getStyle().contains("-fx-font-size: 10px;"));
        assertTrue(subscript.getTranslateY() > 0);
        Label red = findLabel(labels, "Red");
        assertEquals(Color.web("#ff0000"), red.getTextFill());
    }

    @Test
    void mergesAdjacentTextFragmentsAndStripsUnknownTags() {
        Node merged = GfvStatisticsHtmlRenderer.render("<b>ab</b><b>cd</b>");
        List<Label> mergedLabels = labelsIn(merged);
        assertEquals(1, mergedLabels.size());
        assertEquals("abcd", mergedLabels.get(0).getText());
        assertTrue(mergedLabels.get(0).getStyle().contains("-fx-font-weight: bold;"));

        Node plain = GfvStatisticsHtmlRenderer.render("<foo>keep &#177; &amp; x</foo>");
        List<Label> plainLabels = labelsIn(plain);
        assertEquals(1, plainLabels.size());
        assertEquals("keep ± & x", plainLabels.get(0).getText());
    }

    @Test
    void rendersStyledTableCellsWithGrid() {
        String html = "Title<br/><table><tr><td><b>Mean</b></td><td>2<sup>2</sup></td></tr>"
                + "</table>";
        Node node = GfvStatisticsHtmlRenderer.render(html);
        GridPane grid = findGrid(node);
        assertNotNull(grid);
        assertEquals(2, grid.getChildren().size());
        Label meanCell = (Label) grid.getChildren().get(0);
        assertEquals("Mean", meanCell.getText());
        assertTrue(meanCell.getStyle().contains("-fx-font-weight: bold;"));
        Label powerCell = (Label) grid.getChildren().get(1);
        List<Label> powerLabels = labelsIn(powerCell);
        powerLabels.removeIf(label -> label.getText() == null || label.getText().isEmpty());
        assertEquals(2, powerLabels.size());
        assertEquals("2", powerLabels.get(0).getText());
        assertEquals("2", powerLabels.get(1).getText());
        assertTrue(powerLabels.get(1).getStyle().contains("-fx-font-size: 10px;"));
    }

    // 查找指定文本的标签
    private static Label findLabel(List<Label> labels, String text) {
        for (Label label : labels) {
            if (text.equals(label.getText())) {
                return label;
            }
        }
        throw new AssertionError("未找到文本为 " + text + " 的标签");
    }

    // 查找节点树中的 GridPane
    private static GridPane findGrid(Node node) {
        if (node instanceof GridPane grid) {
            return grid;
        }
        if (node instanceof Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()) {
                GridPane found = findGrid(child);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    // 收集节点树中的全部标签
    private static List<Label> labelsIn(Node node) {
        List<Label> labels = new ArrayList<>();
        collectLabels(node, labels);
        return labels;
    }

    // 递归收集标签节点
    private static void collectLabels(Node node, List<Label> labels) {
        if (node instanceof Label label) {
            labels.add(label);
            Node graphic = label.getGraphic();
            if (graphic != null) {
                collectLabels(graphic, labels);
            }
        }
        if (node instanceof Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()) {
                collectLabels(child, labels);
            }
        }
    }
}
