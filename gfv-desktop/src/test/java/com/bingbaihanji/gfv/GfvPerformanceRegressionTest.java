package com.bingbaihanji.gfv;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.bingbaihanji.geo.common.awt.GBasicStroke;
import com.bingbaihanji.geo.common.awt.GColor;
import com.bingbaihanji.geo.common.awt.GFont;
import com.bingbaihanji.geo.common.io.XMLStringBuilder;
import com.bingbaihanji.geo.common.jre.headless.AppCommon;
import com.bingbaihanji.geo.common.jre.headless.LocalizationCommon;
import com.bingbaihanji.geo.common.jre.headless.Utf8Control;
import com.bingbaihanji.geo.common.kernel.Construction;
import com.bingbaihanji.geo.common.kernel.geos.GeoNumeric;
import com.bingbaihanji.geo.common.main.settings.ProbabilityCalculatorSettings;
import com.bingbaihanji.geo.common.main.settings.ProbabilityCalculatorSettings.Dist;
import com.bingbaihanji.geo.common.main.settings.config.AppConfigDefault;
import com.bingbaihanji.geo.ggbjdk.factories.GgbjdkAwtFactory;
import com.bingbaihanji.geo.javafx.awt.GBasicStrokeFx;
import com.bingbaihanji.geo.javafx.awt.GFontFx;
import com.bingbaihanji.geo.javafx.awt.GGeneralPathFx;
import com.bingbaihanji.gfv.euclidian3d.Gfv3DSceneSnapshot;
import com.bingbaihanji.gfv.export.GfvColladaExporter;
import com.bingbaihanji.gfv.export.GfvPdfGraphics2D;
import com.bingbaihanji.gfv.export.GfvSvgGraphics2D;
import com.bingbaihanji.gfv.gui.dialog.GfvToolbarConfigModel;
import com.bingbaihanji.gfv.gui.view.GfvProbabilityCalculatorXml;
import com.bingbaihanji.zonem.api.structure.PrimitiveTopology;

import com.itextpdf.text.pdf.PdfReader;
import com.itextpdf.text.pdf.parser.PdfTextExtractor;

/**
 * GFV 性能回归测试: 验证 SVG/PDF 矢量导出与 COLLADA/概率 XML/工具栏配置等纯逻辑
 * 在重复执行下稳定完成且输出关键内容非空, 不依赖 JavaFX 工具包, GL 或网络.
 */
class GfvPerformanceRegressionTest {

    // 无界面测试应用, 用于构造 GeoNumeric 等内核对象
    private static AppCommon app;

    // 测试应用的内核构造
    private static Construction construction;

    /**
     * 创建一次无界面测试应用, 供各纯逻辑用例共享.
     */
    @BeforeAll
    static void initHeadlessApp() {
        LocalizationCommon localization = new LocalizationCommon(2);
        localization.setResourceBundleControl(new Utf8Control());
        app = new AppCommon(localization, new GgbjdkAwtFactory(), new AppConfigDefault());
        construction = app.getKernel().getConstruction();
    }

    /**
     * 连续构造 SVG 图形上下文并绘制路径, 矩形与文字, 校验每次输出稳定且包含关键元素.
     */
    @Test
    void svgExportRepeatedlyRendersPathsRectsAndText() {
        assertTimeoutPreemptively(Duration.ofSeconds(20), () -> {
            for (int i = 0; i < 30; i++) {
                GfvSvgGraphics2D g = new GfvSvgGraphics2D(640, 480);
                g.setStroke(new GBasicStrokeFx(2.0, GBasicStroke.CAP_ROUND,
                        GBasicStroke.JOIN_BEVEL, 4.0, new double[] {4.0, 2.0}));
                g.setFont(new GFontFx("SansSerif", GFont.BOLD, 14));
                g.translate(10, 10);
                for (int p = 0; p < 24; p++) {
                    double x = 4 + (p % 8) * 65;
                    double y = 10 + (p / 8) * 70;
                    GGeneralPathFx path = new GGeneralPathFx();
                    path.moveTo(x, y);
                    path.lineTo(x + 40, y + 5);
                    path.quadTo(x + 48, y + 30, x + 18, y + 44);
                    path.curveTo(x + 8, y + 40, x, y + 25, x, y);
                    path.closePath();
                    g.setColor(GColor.newColor((i * 17 + p * 9) % 256, (p * 31) % 256,
                            (i * 23) % 256, 180));
                    g.fill(path);
                    g.draw(path);
                }
                for (int r = 0; r < 12; r++) {
                    g.setColor(GColor.newColor(40, (i * 7 + r * 19) % 256, 180));
                    int y = 300 + (r % 3) * 15;
                    g.fillRect(40 + r * 20, y, 30, 18);
                    g.drawRect(40 + r * 20, y, 30, 18);
                }
                g.setColor(GColor.BLACK);
                for (int t = 0; t < 8; t++) {
                    g.drawString("Perf SVG " + i + " #" + t, 30 + t * 55, 430);
                }
                String svg = g.toSvg();
                assertNotNull(svg, "SVG 输出不应为空");
                assertTrue(svg.startsWith("<?xml version=\"1.0\" encoding=\"UTF-8\"?>"));
                assertTrue(svg.contains("<svg xmlns=\"http://www.w3.org/2000/svg\""));
                assertTrue(svg.contains("<path "));
                assertTrue(svg.contains("<text "));
                assertTrue(svg.contains("Perf SVG " + i + " #7"));
                assertTrue(svg.endsWith("</svg>\n"));
            }
        });
    }

    /**
     * 连续构造 PDF 图形上下文并绘制路径, 矩形与文字, 校验输出为完整 PDF 文档.
     */
    @Test
    void pdfExportRepeatedlyRendersPathsRectsAndText() {
        assertTimeoutPreemptively(Duration.ofSeconds(20), () -> {
            int iterations = 20;
            for (int i = 0; i < iterations; i++) {
                ByteArrayOutputStream out = new ByteArrayOutputStream(16384);
                GfvPdfGraphics2D g = new GfvPdfGraphics2D(480, 320, out);
                g.setStroke(new GBasicStrokeFx(2.0, GBasicStroke.CAP_ROUND,
                        GBasicStroke.JOIN_BEVEL, 4.0, new double[] {3.0, 1.0}));
                g.setFont(new GFontFx("SansSerif", GFont.PLAIN, 10));
                g.translate(8, 8);
                for (int p = 0; p < 12; p++) {
                    double x = 4 + (p % 4) * 110;
                    double y = 10 + (p / 4) * 80;
                    GGeneralPathFx path = new GGeneralPathFx();
                    path.moveTo(x, y);
                    path.lineTo(x + 60, y + 8);
                    path.quadTo(x + 72, y + 40, x + 30, y + 60);
                    path.lineTo(x, y);
                    path.closePath();
                    g.setColor(GColor.newColor((i * 19 + p * 11) % 256, (p * 29) % 256,
                            (i * 13) % 256, 200));
                    g.fill(path);
                    g.draw(path);
                }
                for (int r = 0; r < 8; r++) {
                    g.setColor(GColor.newColor(60, (i * 5 + r * 23) % 256, 200));
                    int y = 210 + (r % 2) * 18;
                    g.fillRect(20 + r * 50, y, 36, 14);
                    g.drawRect(20 + r * 50, y, 36, 14);
                }
                g.setColor(GColor.BLACK);
                for (int t = 0; t < 5; t++) {
                    g.drawString("Perf PDF " + i + " #" + t, 20 + t * 80, 285);
                }
                g.finish();
                byte[] bytes = out.toByteArray();
                assertTrue(bytes.length > 256, "PDF 输出长度过短: " + bytes.length);
                String header = new String(bytes, 0, Math.min(8, bytes.length),
                        StandardCharsets.ISO_8859_1);
                assertTrue(header.startsWith("%PDF-"), "PDF 文件头无效: " + header);
                int tailLength = Math.min(64, bytes.length);
                String tail = new String(bytes, bytes.length - tailLength, tailLength,
                        StandardCharsets.ISO_8859_1);
                assertTrue(tail.contains("%%EOF"), "PDF 文件尾缺少 %%EOF");
                if (i == iterations - 1) {
                    PdfReader reader = new PdfReader(bytes);
                    try {
                        String content = new String(reader.getPageContent(1),
                                StandardCharsets.ISO_8859_1);
                        assertTrue(content.contains("BT"), "PDF 内容流应包含文本绘制");
                        String text = PdfTextExtractor.getTextFromPage(reader, 1);
                        assertTrue(text.contains("Perf PDF " + i + " #4"),
                                "PDF 文本提取缺失关键内容: " + text);
                    } finally {
                        reader.close();
                    }
                }
            }
        });
    }

    /**
     * 连续导出 COLLADA 文档, 校验每次输出非空, 包含关键节点且结果稳定一致.
     */
    @Test
    void colladaExportRepeatedlyProducesStableDocument() {
        GeoNumeric geo = new GeoNumeric(construction, 1.0);
        geo.setLabelSimple("perfTri");
        geo.setObjColor(GColor.newColor(255, 0, 0));
        geo.setAlphaValue(1.0);
        Gfv3DSceneSnapshot.FloatList vertices = new Gfv3DSceneSnapshot.FloatList();
        Gfv3DSceneSnapshot.appendVertex(vertices, 0f, 0f, 0f, 0f, 1f, 0f, 255, 0, 0);
        Gfv3DSceneSnapshot.appendVertex(vertices, 1f, 0f, 0f, 0f, 1f, 0f, 255, 0, 0);
        Gfv3DSceneSnapshot.appendVertex(vertices, 0f, 1f, 0f, 0f, 1f, 0f, 255, 0, 0);
        Gfv3DSceneSnapshot.MeshBatch batch = new Gfv3DSceneSnapshot.MeshBatch(
                PrimitiveTopology.TRIANGLES, vertices.toArray(), 0.75f, true);
        Gfv3DSceneSnapshot.Builder builder = new Gfv3DSceneSnapshot.Builder();
        int pickId = builder.nextPickId();
        builder.addObject(new Gfv3DSceneSnapshot.SceneObject(
                "geo:perf#" + pickId, pickId, geo, List.of(batch)));
        Gfv3DSceneSnapshot snapshot = builder.build();

        assertTimeoutPreemptively(Duration.ofSeconds(20), () -> {
            String reference = null;
            for (int i = 0; i < 40; i++) {
                String xml = GfvColladaExporter.toCollada(snapshot, 2.0);
                assertNotNull(xml, "COLLADA 输出不应为空");
                assertTrue(xml.startsWith("<?xml version=\"1.0\" encoding=\"utf-8\"?>"));
                assertTrue(xml.contains(
                        "<COLLADA xmlns=\"http://www.collada.org/2005/11/COLLADASchema\""));
                assertTrue(xml.contains("<library_geometries>"));
                assertTrue(xml.contains("<triangles count=\"1\""));
                assertTrue(xml.contains("<color>1 0 0 1</color>"));
                assertTrue(xml.contains("name=\"perfTri\""));
                assertTrue(xml.endsWith("</COLLADA>"));
                if (reference == null) {
                    reference = xml;
                } else {
                    assertEquals(reference, xml, "重复导出的 COLLADA 应保持一致");
                }
            }
        });
    }

    /**
     * 连续写出概率计算器 XML, 校验每次输出非空, 包含关键属性且结果稳定一致.
     */
    @Test
    void probabilityCalculatorXmlRepeatedlyProducesStableDocument() {
        ProbabilityCalculatorSettings settings = new ProbabilityCalculatorSettings();
        settings.setDistributionType(Dist.BINOMIAL);
        settings.setParameters(new GeoNumeric[] {
                new GeoNumeric(construction, 20), new GeoNumeric(construction, 0.25)
        });
        settings.setCumulative(true);
        settings.setProbInterval(0, new GeoNumeric(construction, 2),
                new GeoNumeric(construction, 5));

        assertTimeoutPreemptively(Duration.ofSeconds(20), () -> {
            String reference = null;
            for (int i = 0; i < 50; i++) {
                XMLStringBuilder sb = new XMLStringBuilder();
                GfvProbabilityCalculatorXml.write(sb, settings, true);
                String xml = sb.toString();
                assertNotNull(xml, "概率计算器 XML 不应为空");
                assertTrue(xml.contains("<probabilityCalculator>"));
                assertTrue(xml.contains("<distribution"));
                assertTrue(xml.contains("type=\"" + Dist.BINOMIAL.ordinal() + "\""));
                assertTrue(xml.contains("parameters=\"20.0,0.25\""));
                assertTrue(xml.contains("low=\"2\""));
                assertTrue(xml.contains("high=\"5\""));
                assertTrue(xml.contains("active=\"true\""));
                assertTrue(xml.contains("</probabilityCalculator>"));
                if (reference == null) {
                    reference = xml;
                } else {
                    assertEquals(reference, xml, "重复写出的概率计算器 XML 应保持一致");
                }
            }
        });
    }

    /**
     * 连续执行工具栏定义校验, 规范化, 提取与移除操作, 校验输出非空且结果稳定.
     */
    @Test
    void toolbarConfigModelRepeatedOperationsAreStable() {
        assertTimeoutPreemptively(Duration.ofSeconds(20), () -> {
            String definition = "0 1 10 11 | 100001 100002";
            String reference = null;
            for (int i = 0; i < 60; i++) {
                assertNull(GfvToolbarConfigModel.validate(definition, null));
                assertTrue(GfvToolbarConfigModel.isValidDefinition(definition));
                assertTrue(GfvToolbarConfigModel.isValidDefinition(definition, null));

                String normalized = GfvToolbarConfigModel.normalize("  0   1 |2 3||4,5 ", null);
                assertFalse(normalized.isEmpty());
                assertEquals("0 1 | 2 3 || 4 , 5", normalized);

                List<Integer> modes = GfvToolbarConfigModel.extractModes(definition);
                assertFalse(modes.isEmpty());
                assertEquals(List.of(0, 1, 10, 11, 100001, 100002), modes);

                String removed = GfvToolbarConfigModel.removeMode(definition, 1);
                assertFalse(removed.isEmpty());
                assertEquals("0 10 11 | 100001 100002", removed);
                assertFalse(GfvToolbarConfigModel.normalize(removed, null).isEmpty());

                String combined = normalized + " | " + removed;
                if (reference == null) {
                    reference = combined;
                } else {
                    assertEquals(reference, combined, "重复执行的工具栏配置结果应保持一致");
                }
            }
        });
    }
}
