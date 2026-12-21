package com.bingbaihanji.gfv.gui.view;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * 统计结果 HTML 转纯文本/节点渲染工具单元测试.
 */
class GfvStatisticsHtmlRendererTest {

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
}
