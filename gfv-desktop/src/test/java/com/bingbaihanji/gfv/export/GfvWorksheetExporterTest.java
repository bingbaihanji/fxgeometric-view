package com.bingbaihanji.gfv.export;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.bingbaihanji.geo.common.awt.GBufferedImage;
import com.bingbaihanji.geo.common.awt.GColor;
import com.bingbaihanji.geo.common.awt.GDimension;
import com.bingbaihanji.geo.common.awt.GFont;
import com.bingbaihanji.geo.common.awt.GGraphics2D;
import com.bingbaihanji.geo.common.euclidian.CoordSystemAnimation;
import com.bingbaihanji.geo.common.euclidian.EuclidianController;
import com.bingbaihanji.geo.common.euclidian.EuclidianCursor;
import com.bingbaihanji.geo.common.euclidian.EuclidianStyleBar;
import com.bingbaihanji.geo.common.euclidian.EuclidianView;
import com.bingbaihanji.geo.common.jre.headless.AppCommon;
import com.bingbaihanji.geo.common.jre.headless.LocalizationCommon;
import com.bingbaihanji.geo.common.jre.headless.Utf8Control;
import com.bingbaihanji.geo.common.main.settings.EuclidianSettings;
import com.bingbaihanji.geo.common.main.settings.config.AppConfigDefault;
import com.bingbaihanji.geo.javafx.awt.FxAwtFactory;
import com.bingbaihanji.gfv.GfvApp;

/**
 * 动态练习网页导出与说明文本插入工具单元测试.
 */
class GfvWorksheetExporterTest {

    // 测试应用宽高
    private static final int TEST_WIDTH = 800;
    private static final int TEST_HEIGHT = 600;

    // 最小 HTML5 模板样例
    private static final String SAMPLE_HTML =
            "<!DOCTYPE html>\n<html>\n<body>\n<div id=\"ggbApplet\"></div>\n\n"
            + "<script>\nvar applet = new GGBApplet(parameters, '5.0', views);\n"
            + "</script>\n</body>\n</html>\n";

    // 轻量测试应用
    private static WorksheetTestApp app;

    @BeforeAll
    static void createApp() {
        app = new WorksheetTestApp();
    }

    @Test
    void insertTextPlacesAboveBeforeAppletAndBelowAfter() {
        String html = GfvWorksheetExporter.insertTextAboveBelow(SAMPLE_HTML, "上方说明", "底部说明");
        int body = html.indexOf("<body>");
        int above = html.indexOf("上方说明");
        int applet = html.indexOf("<div id=\"ggbApplet\"></div>");
        int below = html.indexOf("底部说明");
        assertTrue(body >= 0 && body < above, "上方文本应位于 body 内");
        assertTrue(above < applet, "上方文本应位于 ggbApplet 之前");
        assertTrue(applet < below, "底部文本应位于 ggbApplet 之后");
        assertTrue(html.contains("class=\"gfv-worksheet-above\""));
        assertTrue(html.contains("class=\"gfv-worksheet-below\""));
        assertTrue(html.contains("new GGBApplet(parameters"), "原脚本应保持不变");
    }

    @Test
    void insertTextSupportsSingleSideInsertion() {
        String onlyAbove = GfvWorksheetExporter.insertTextAboveBelow(SAMPLE_HTML, "仅上方", null);
        assertTrue(onlyAbove.contains("gfv-worksheet-above"));
        assertFalse(onlyAbove.contains("gfv-worksheet-below"));
        assertTrue(onlyAbove.indexOf("仅上方") < onlyAbove.indexOf("<div id=\"ggbApplet\"></div>"));

        String onlyBelow = GfvWorksheetExporter.insertTextAboveBelow(SAMPLE_HTML, null, "仅下方");
        assertFalse(onlyBelow.contains("gfv-worksheet-above"));
        assertTrue(onlyBelow.contains("gfv-worksheet-below"));
        assertTrue(onlyBelow.indexOf("<div id=\"ggbApplet\"></div>") < onlyBelow.indexOf("仅下方"));
    }

    @Test
    void insertTextEscapesHtmlAndPreservesNewlines() {
        String html = GfvWorksheetExporter.insertTextAboveBelow(SAMPLE_HTML,
                "<b>A&B</b>\n\"x\" 'y'", null);
        assertTrue(html.contains("&lt;b&gt;A&amp;B&lt;/b&gt;\n&quot;x&quot; &#39;y&#39;"));
        assertFalse(html.contains("<b>A&B</b>"), "原始标签不应直接插入");
        assertTrue(html.contains("white-space: pre-wrap"), "应保留换行显示样式");
    }

    @Test
    void insertTextHandlesNullAndEmptyInputs() {
        assertNull(GfvWorksheetExporter.insertTextAboveBelow(null, "a", "b"));
        assertEquals("", GfvWorksheetExporter.insertTextAboveBelow("", "a", "b"));
        assertEquals(SAMPLE_HTML, GfvWorksheetExporter.insertTextAboveBelow(SAMPLE_HTML, null, null));
        assertEquals(SAMPLE_HTML,
                GfvWorksheetExporter.insertTextAboveBelow(SAMPLE_HTML, "", "   "));
    }

    @Test
    void insertTextFallsBackToBodyWhenAppletMissing() {
        String source = "<html><body class=\"ws\">\n<p>内容</p>\n</body></html>";
        String result = GfvWorksheetExporter.insertTextAboveBelow(source, "A", "B");
        int body = result.indexOf("<body class=\"ws\">");
        int above = result.indexOf("A");
        int below = result.indexOf("B");
        int content = result.indexOf("<p>");
        assertTrue(body >= 0 && body < above, "回退插入应在 body 内");
        assertTrue(above < below && below < content, "说明应位于正文内容之前");
        assertTrue(result.contains("gfv-worksheet-above"));
        assertTrue(result.contains("gfv-worksheet-below"));
    }

    @Test
    void applyExportDimensionsReplacesZeroAndExistingValues() {
        String zeroTemplate = "\"width\":0,\n\"height\":0,\n\"showMenuBar\":true,\n";
        String result = GfvWorksheetExporter.applyExportDimensions(zeroTemplate, 1200, 800);
        assertTrue(result.contains("\"width\":1200,"));
        assertTrue(result.contains("\"height\":800,"));
        assertFalse(result.contains("\"width\":0,"));
        assertFalse(result.contains("\"height\":0,"));
        assertTrue(result.contains("\"showMenuBar\":true,"));

        String existing = "\"width\":640,\n\"height\":480,\n";
        String replaced = GfvWorksheetExporter.applyExportDimensions(existing, 1024, 720);
        assertTrue(replaced.contains("\"width\":1024,"));
        assertTrue(replaced.contains("\"height\":720,"));
        assertFalse(replaced.contains("\"width\":640,"));

        assertEquals(zeroTemplate, GfvWorksheetExporter.applyExportDimensions(zeroTemplate, 0, -1));
    }

    @Test
    void generatedHtmlContainsAppletTemplateFragments() {
        String html = GfvWorksheetExporter.generateHtml(app, "课堂提示", "课后练习");
        assertNotNull(html);
        assertTrue(html.contains("deployggb.js"), "应包含 deployggb.js 脚本");
        assertTrue(html.contains("GGBApplet"), "应包含 GGBApplet 初始化代码");
        assertTrue(html.contains("\"id\": \"ggbApplet\""));
        assertTrue(html.contains("\"width\":" + TEST_WIDTH + ","));
        assertTrue(html.contains("\"height\":" + TEST_HEIGHT + ","));

        String base64Prefix = "\"ggbBase64\":\"";
        int base64Start = html.indexOf(base64Prefix);
        assertTrue(base64Start >= 0, "应包含 ggbBase64 参数");
        int base64End = html.indexOf('"', base64Start + base64Prefix.length());
        assertTrue(base64End > base64Start + base64Prefix.length());
        String base64 = html.substring(base64Start + base64Prefix.length(), base64End);
        assertFalse(base64.isEmpty());
        assertFalse("null".equals(base64), "ggbBase64 不应为 null");
        byte[] zip = Base64.getDecoder().decode(base64);
        assertTrue(zip.length > 2);
        assertEquals('P', (char) zip[0]);
        assertEquals('K', (char) zip[1]);

        assertTrue(html.contains("setPreviewImage('data:image/png;base64,AAAA'"));

        int appletMarker = html.indexOf("<div id=\"ggbApplet\"></div>");
        int above = html.indexOf("课堂提示");
        int below = html.indexOf("课后练习");
        assertTrue(appletMarker > 0 && above > 0 && above < appletMarker);
        assertTrue(below > appletMarker);
    }

    @Test
    void generatedHtmlUsesCustomDimensions() {
        String html = GfvWorksheetExporter.generateHtml(app, null, null, 1024, 768);
        assertNotNull(html);
        assertTrue(html.contains("\"width\":1024,"));
        assertTrue(html.contains("\"height\":768,"));
        assertFalse(html.contains("\"width\":0,"));
        assertFalse(html.contains("\"height\":0,"));
    }

    @Test
    void appSupportResolvesDimensionsAndFallsBackForNull() {
        assertEquals(TEST_WIDTH, GfvWorksheetAppSupport.resolveExportWidth(app));
        assertEquals(TEST_HEIGHT, GfvWorksheetAppSupport.resolveExportHeight(app));
        assertEquals(GfvWorksheetAppSupport.DEFAULT_WIDTH,
                GfvWorksheetAppSupport.resolveExportWidth(null));
        assertEquals(GfvWorksheetAppSupport.DEFAULT_HEIGHT,
                GfvWorksheetAppSupport.resolveExportHeight(null));
    }

    @Test
    void exportHtmlWritesUtf8File(@TempDir Path tempDir) throws IOException {
        File file = tempDir.resolve("worksheet.html").toFile();
        boolean ok = GfvWorksheetExporter.exportHtml(app, file, "上方: 函数 & 图像", "底部练习",
                TEST_WIDTH, TEST_HEIGHT);
        assertTrue(ok);
        assertTrue(file.exists());
        String content = Files.readString(file.toPath(), StandardCharsets.UTF_8);
        assertTrue(content.contains("上方: 函数 &amp; 图像"));
        assertTrue(content.contains("底部练习"));
        assertTrue(content.contains("deployggb.js"));
    }

    @Test
    void exportHtmlRejectsNullArguments() {
        assertThrows(IllegalArgumentException.class,
                () -> GfvWorksheetExporter.exportHtml((GfvApp) null, new File("worksheet.html"),
                        "a", "b"));
        assertThrows(IllegalArgumentException.class,
                () -> GfvWorksheetExporter.exportHtml(app, null, "a", "b", TEST_WIDTH, TEST_HEIGHT));
    }

    /**
     * 最小 AppCommon 测试替身: 固定导出宽高并提供桩绘图区快照.
     */
    private static final class WorksheetTestApp extends AppCommon {

        WorksheetTestApp() {
            super(createLocalization(), new FxAwtFactory(), new AppConfigDefault());
        }

        private static LocalizationCommon createLocalization() {
            LocalizationCommon localization = new LocalizationCommon(2);
            localization.setResourceBundleControl(new Utf8Control());
            return localization;
        }

        @Override
        protected EuclidianView newEuclidianView(boolean[] showAxes1, boolean showGrid1) {
            return new StubEuclidianView(getEuclidianController(), 1,
                    getSettings().getEuclidian(1));
        }

        @Override
        public double getWidth() {
            return TEST_WIDTH;
        }

        @Override
        public double getHeight() {
            return TEST_HEIGHT;
        }
    }

    /**
     * 桩绘图区: 返回固定 PNG data URI 预览图, 避免测试依赖 JavaFX 工具包.
     */
    private static final class StubEuclidianView extends EuclidianView {

        private final EuclidianController controller;

        StubEuclidianView(EuclidianController controller, int viewNo, EuclidianSettings settings) {
            super(controller, viewNo, settings);
            this.controller = controller;
            setAxesColor(GColor.BLACK);
            setGridColor(GColor.GRAY);
            settingsChanged(settings);
        }

        @Override
        public GBufferedImage getExportImage(double scale) {
            return new StubBufferedImage();
        }

        @Override
        public GGraphics2D getTempGraphics2D(GFont fontForGraphics) {
            return null;
        }

        @Override
        public GFont getFont() {
            return null;
        }

        @Override
        protected void initCursor() {
            // 测试桩无需光标
        }

        @Override
        protected void setStyleBarMode(int mode) {
            // 测试桩无需样式栏
        }

        @Override
        protected void updateSizeKeepDrawables() {
            // 测试桩无需尺寸更新
        }

        @Override
        public boolean requestFocusInWindow() {
            return false;
        }

        @Override
        public boolean hitAnimationButton(int x, int y) {
            return false;
        }

        @Override
        public void setCursor(EuclidianCursor cursor) {
            // 测试桩无需光标
        }

        @Override
        public void setToolTipText(String plainTooltip) {
            // 测试桩无需提示
        }

        @Override
        public boolean hasFocus() {
            return false;
        }

        @Override
        public void requestFocus() {
            // 测试桩无需焦点
        }

        @Override
        public boolean isShowing() {
            return false;
        }

        @Override
        public void closeDropdowns() {
            // 测试桩无需下拉框处理
        }

        @Override
        public void paintBackground(GGraphics2D g2) {
            // 测试桩无需绘制
        }

        @Override
        protected void drawResetIcon(GGraphics2D g) {
            // 测试桩无需绘制
        }

        @Override
        public void setBackground(GColor bgColor) {
            // 测试桩无需背景设置
        }

        @Override
        public GColor getBackgroundCommon() {
            return GColor.WHITE;
        }

        @Override
        public void repaint() {
            // 测试桩无需重绘
        }

        @Override
        public int getWidth() {
            return TEST_WIDTH;
        }

        @Override
        public int getHeight() {
            return TEST_HEIGHT;
        }

        @Override
        public EuclidianController getEuclidianController() {
            return controller;
        }

        @Override
        public void clearView() {
            // 测试桩无需清理
        }

        @Override
        public boolean suggestRepaint() {
            return false;
        }

        @Override
        public void setPreferredSize(GDimension preferredSize) {
            // 测试桩无需尺寸设置
        }

        @Override
        protected CoordSystemAnimation newZoomer() {
            return null;
        }

        @Override
        protected EuclidianStyleBar newEuclidianStyleBar() {
            return null;
        }

        @Override
        protected void addDynamicStylebarToEV(EuclidianStyleBar dynamicStylebar) {
            // 测试桩无需样式栏
        }

        @Override
        protected EuclidianStyleBar newDynamicStyleBar() {
            return null;
        }
    }

    /**
     * 桩缓冲图像: 仅提供 HTML5Export 预览图所需的 Base64 数据.
     */
    private static final class StubBufferedImage implements GBufferedImage {

        @Override
        public int getWidth() {
            return 1;
        }

        @Override
        public int getHeight() {
            return 1;
        }

        @Override
        public GGraphics2D createGraphics() {
            return null;
        }

        @Override
        public GBufferedImage getSubimage(int x, int y, int w, int h) {
            return this;
        }

        @Override
        public void flush() {
            // 测试桩不持有资源
        }

        @Override
        public String getBase64() {
            return "data:image/png;base64,AAAA";
        }
    }
}
