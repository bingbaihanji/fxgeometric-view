package com.bingbaihanji.gfv.export;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.xml.parsers.DocumentBuilderFactory;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

import com.bingbaihanji.geo.common.awt.GColor;
import com.bingbaihanji.geo.common.jre.headless.AppCommon;
import com.bingbaihanji.geo.common.jre.headless.LocalizationCommon;
import com.bingbaihanji.geo.common.jre.headless.Utf8Control;
import com.bingbaihanji.geo.common.kernel.Construction;
import com.bingbaihanji.geo.common.kernel.geos.GeoNumeric;
import com.bingbaihanji.geo.common.main.settings.config.AppConfigDefault;
import com.bingbaihanji.geo.ggbjdk.factories.GgbjdkAwtFactory;
import com.bingbaihanji.gfv.euclidian3d.Gfv3DSceneSnapshot;
import com.bingbaihanji.zonem.api.structure.PrimitiveTopology;

/**
 * GfvColladaExporter 导出格式, 坐标转换与 XML 合法性单元测试.
 */
class GfvColladaExporterTest {

    private static final String XML_HEADER = "<?xml version=\"1.0\" encoding=\"utf-8\"?>";

    private static final String COLLADA_OPEN =
            "<COLLADA xmlns=\"http://www.collada.org/2005/11/COLLADASchema\" version=\"1.5\">";

    private static final Pattern ID_PATTERN =
            Pattern.compile("(?<![A-Za-z0-9_-])id=\"([^\"]+)\"");
    private static final Pattern REF_PATTERN = Pattern.compile("(?:url|target|source)=\"#([^\"]+)\"");

    @Test
    void exportsTrianglesLinesWithMaterialsAndSkipsDecorations() throws Exception {
        AppCommon app = newApp();
        GeoNumeric triangleGeo = newGeo(app, "tri", 255, 0, 0);
        GeoNumeric lineGeo = newGeo(app, "seg", 0, 255, 0);

        // 三角形批次: 渲染空间 (0,0,0), (1,0,0), (0,1,0) 对应 GeoGebra (0,0,0), (1,0,0), (0,0,1)
        Gfv3DSceneSnapshot.FloatList triangle = new Gfv3DSceneSnapshot.FloatList();
        Gfv3DSceneSnapshot.appendVertex(triangle, 0f, 0f, 0f, 0f, 1f, 0f, 255, 0, 0);
        Gfv3DSceneSnapshot.appendVertex(triangle, 1f, 0f, 0f, 0f, 1f, 0f, 255, 0, 0);
        Gfv3DSceneSnapshot.appendVertex(triangle, 0f, 1f, 0f, 0f, 1f, 0f, 255, 0, 0);
        Gfv3DSceneSnapshot.MeshBatch triangleBatch = new Gfv3DSceneSnapshot.MeshBatch(
                PrimitiveTopology.TRIANGLES, triangle.toArray(), 0.5f, true);

        // 线段批次: 渲染空间 (2,0,0), (2,1,0) 对应 GeoGebra (2,0,0), (2,0,1)
        Gfv3DSceneSnapshot.FloatList line = new Gfv3DSceneSnapshot.FloatList();
        Gfv3DSceneSnapshot.appendVertex(line, 2f, 0f, 0f, 1f, 0f, 0f, 0, 255, 0);
        Gfv3DSceneSnapshot.appendVertex(line, 2f, 1f, 0f, 1f, 0f, 0f, 0, 255, 0);
        Gfv3DSceneSnapshot.MeshBatch lineBatch = new Gfv3DSceneSnapshot.MeshBatch(
                PrimitiveTopology.LINES, line.toArray(), 1.0f, false);

        // 装饰对象: geo 为 null, 应完全跳过
        Gfv3DSceneSnapshot.FloatList decoration = new Gfv3DSceneSnapshot.FloatList();
        Gfv3DSceneSnapshot.appendVertex(decoration, 9f, 0f, 0f, 0f, 1f, 0f, 0, 0, 255);
        Gfv3DSceneSnapshot.appendVertex(decoration, 9f, 1f, 0f, 0f, 1f, 0f, 0, 0, 255);
        Gfv3DSceneSnapshot.MeshBatch decorationBatch = new Gfv3DSceneSnapshot.MeshBatch(
                PrimitiveTopology.TRIANGLES, decoration.toArray(), 1.0f, true);

        Gfv3DSceneSnapshot.Builder builder = new Gfv3DSceneSnapshot.Builder();
        int trianglePick = builder.nextPickId();
        builder.addObject(new Gfv3DSceneSnapshot.SceneObject(
                "geo:tri#" + trianglePick, trianglePick, triangleGeo, List.of(triangleBatch)));
        int linePick = builder.nextPickId();
        builder.addObject(new Gfv3DSceneSnapshot.SceneObject(
                "geo:seg#" + linePick, linePick, lineGeo, List.of(lineBatch)));
        builder.addObject(new Gfv3DSceneSnapshot.SceneObject(
                "decoration:axes", 0, null, List.of(decorationBatch)));
        Gfv3DSceneSnapshot snapshot = builder.build();

        String xml = GfvColladaExporter.toCollada(snapshot, 2.0);
        assertTrue(xml.startsWith(XML_HEADER), "应以 XML 声明开头");
        assertTrue(xml.contains(COLLADA_OPEN), "应包含 COLLADA 1.5 根节点与命名空间");
        assertTrue(xml.endsWith("</COLLADA>"), "应正确闭合 COLLADA 根节点");
        assertTrue(xml.contains("<asset>"), "应包含 asset 节点");
        assertTrue(xml.contains("<library_geometries>"), "应包含几何库");
        assertTrue(xml.contains("</library_geometries>"), "应闭合几何库");
        assertTrue(xml.contains("<library_effects>"), "应包含效果库");
        assertTrue(xml.contains("<library_materials>"), "应包含材质库");
        assertTrue(xml.contains("<library_visual_scenes>"), "应包含可视场景库");
        assertTrue(xml.contains("<visual_scene id=\"gfv_visual_scene\""), "应包含可视场景");
        assertTrue(xml.contains("<scene>"), "应包含 scene 节点");
        assertTrue(xml.contains(
                "<instance_visual_scene url=\"#gfv_visual_scene\"/>"), "应实例化可视场景");

        // 仅导出三角形与线段两个对象
        assertEquals(2, countOccurrences(xml, "<geometry "), "应导出两个 geometry");
        assertEquals(1, countOccurrences(xml, "<triangles "), "应导出一个三角形图元");
        assertEquals(1, countOccurrences(xml, "<lines "), "应导出一个线段图元");
        assertEquals(0, countOccurrences(xml, "<points "), "不应生成点图元");
        assertEquals(2, countOccurrences(xml, "<effect "), "应为两个对象生成 effect");
        assertEquals(2, countOccurrences(xml, "<material "), "应为两个对象生成 material");
        assertEquals(2, countOccurrences(xml, "<node "), "应生成两个场景节点");

        // 顶点坐标应还原到 GeoGebra 空间并乘以 scale
        assertTrue(xml.contains(">0 0 0 2 0 0 0 0 2</float_array>"),
                "三角形顶点应还原为 GeoGebra 坐标并缩放 2 倍");
        assertTrue(xml.contains(">4 0 0 4 0 2</float_array>"),
                "线段顶点应还原为 GeoGebra 坐标并缩放 2 倍");

        // 法向量应转换空间并单位化
        assertTrue(xml.contains(">0 0 1 0 0 1 0 0 1</float_array>"),
                "三角形法向量应转换到 GeoGebra 空间");
        assertTrue(xml.contains(">1 0 0 1 0 0</float_array>"),
                "线段法向量应单位化");
        assertTrue(xml.contains("<triangles count=\"1\" material=\"material_1\">"),
                "三角形图元应声明数量与材质符号");
        assertTrue(xml.contains("<lines count=\"1\" material=\"material_2\">"),
                "线段图元应声明数量与材质符号");
        assertTrue(xml.contains("<p>0 0 1 1 2 2</p>"), "三角形索引应对应顶点与法线输入");
        assertTrue(xml.contains("<p>0 0 1 1</p>"), "线段索引应对应顶点与法线输入");

        // 材质 diffuse 颜色与透明度
        assertTrue(xml.contains("<color>1 0 0 1</color>"), "三角形材质应为红色");
        assertTrue(xml.contains("<color>0 1 0 1</color>"), "线段材质应为绿色");
        assertTrue(xml.contains("<float>0.5</float>"), "三角形材质透明度应为 0.5");
        assertEquals(2, countOccurrences(xml, "<instance_material "), "应为每个几何实例绑定材质");

        // 装饰对象不应出现在导出结果中
        assertFalse(xml.contains("decoration:axes"), "不应导出装饰对象键");
        assertFalse(xml.contains("18 0 0"), "不应导出装饰对象坐标");

        Document doc = parseXml(xml);
        assertNotNull(doc);
        assertReferencesResolve(xml);
        assertIdsAreLegalAndUnique(xml);
        assertPrimitiveIndicesValid(doc);

        // 输出应稳定可复现
        assertEquals(xml, GfvColladaExporter.toCollada(snapshot, 2.0), "相同快照应生成相同文档");
    }

    @Test
    void exportsPointsTopology() throws Exception {
        AppCommon app = newApp();
        GeoNumeric pointGeo = newGeo(app, "pts", 0, 0, 255);
        Gfv3DSceneSnapshot.FloatList points = new Gfv3DSceneSnapshot.FloatList();
        Gfv3DSceneSnapshot.appendVertex(points, 0f, 0f, 0f, 0f, 1f, 0f, 0, 0, 255);
        Gfv3DSceneSnapshot.appendVertex(points, 1f, 0f, 0f, 0f, 1f, 0f, 0, 0, 255);
        Gfv3DSceneSnapshot.MeshBatch pointBatch = new Gfv3DSceneSnapshot.MeshBatch(
                PrimitiveTopology.POINTS, points.toArray(), 1.0f, true);
        Gfv3DSceneSnapshot.Builder builder = new Gfv3DSceneSnapshot.Builder();
        int pickId = builder.nextPickId();
        builder.addObject(new Gfv3DSceneSnapshot.SceneObject(
                "geo:pts#" + pickId, pickId, pointGeo, List.of(pointBatch)));
        String xml = GfvColladaExporter.toCollada(builder.build(), 1.0);

        assertTrue(xml.contains("<points count=\"2\" material=\"material_1\">"),
                "点图元应声明点数量");
        assertTrue(xml.contains("<p>0 0 1 1</p>"), "点索引应对应顶点与法线输入");
        assertTrue(xml.contains(">0 0 0 1 0 0</float_array>"), "点坐标应输出在位置数组");
        assertTrue(xml.contains("<color>0 0 1 1</color>"), "点材质应为蓝色");
        Document doc = parseXml(xml);
        assertNotNull(doc);
        assertReferencesResolve(xml);
        assertPrimitiveIndicesValid(doc);
    }

    @Test
    void emptyAndNullSnapshotsProduceClosedCollada() throws Exception {
        Gfv3DSceneSnapshot empty = new Gfv3DSceneSnapshot.Builder().build();
        String xml = GfvColladaExporter.toCollada(empty, 1.0);

        assertTrue(xml.startsWith(XML_HEADER));
        assertTrue(xml.contains(COLLADA_OPEN));
        assertTrue(xml.endsWith("</COLLADA>"));
        assertTrue(xml.contains("<asset>"));
        assertTrue(xml.contains("<library_effects>"));
        assertTrue(xml.contains("</library_effects>"));
        assertTrue(xml.contains("<library_materials>"));
        assertTrue(xml.contains("</library_materials>"));
        assertTrue(xml.contains("<library_geometries>"));
        assertTrue(xml.contains("</library_geometries>"));
        assertTrue(xml.contains("<library_visual_scenes>"));
        assertTrue(xml.contains("<visual_scene id=\"gfv_visual_scene\""));
        assertTrue(xml.contains("<scene>"));
        assertTrue(xml.contains("<instance_visual_scene url=\"#gfv_visual_scene\"/>"));
        assertTrue(xml.contains("</scene>"));
        assertFalse(xml.contains("<geometry "), "空快照不应生成 geometry");
        assertFalse(xml.contains("<effect "), "空快照不应生成 effect");
        assertFalse(xml.contains("<material "), "空快照不应生成 material");
        assertFalse(xml.contains("<node "), "空快照不应生成节点");
        assertNotNull(parseXml(xml));

        assertEquals(xml, GfvColladaExporter.toCollada(null, 1.0),
                "null 快照应输出同等合法空文档");

        // 无有效批次的对象也不应生成几何
        AppCommon app = newApp();
        GeoNumeric geo = newGeo(app, "empty", 255, 0, 0);
        Gfv3DSceneSnapshot.Builder builder = new Gfv3DSceneSnapshot.Builder();
        int pickId = builder.nextPickId();
        builder.addObject(new Gfv3DSceneSnapshot.SceneObject(
                "geo:empty#" + pickId, pickId, geo, List.of()));
        String noBatchXml = GfvColladaExporter.toCollada(builder.build(), 1.0);
        assertFalse(noBatchXml.contains("<geometry "), "无批次对象不应生成 geometry");
        assertFalse(noBatchXml.contains("<node "), "无批次对象不应生成节点");
        assertNotNull(parseXml(noBatchXml));
    }

    @Test
    void exportWritesUtf8FileAndRejectsInvalidArguments(@TempDir Path tempDir)
            throws Exception {
        AppCommon app = newApp();
        GeoNumeric geo = newGeo(app, "tri", 255, 0, 0);
        Gfv3DSceneSnapshot.FloatList triangle = new Gfv3DSceneSnapshot.FloatList();
        Gfv3DSceneSnapshot.appendVertex(triangle, 0f, 0f, 0f, 0f, 1f, 0f, 255, 0, 0);
        Gfv3DSceneSnapshot.appendVertex(triangle, 1f, 0f, 0f, 0f, 1f, 0f, 255, 0, 0);
        Gfv3DSceneSnapshot.appendVertex(triangle, 0f, 1f, 0f, 0f, 1f, 0f, 255, 0, 0);
        Gfv3DSceneSnapshot.MeshBatch batch = new Gfv3DSceneSnapshot.MeshBatch(
                PrimitiveTopology.TRIANGLES, triangle.toArray(), 1.0f, true);
        Gfv3DSceneSnapshot.Builder builder = new Gfv3DSceneSnapshot.Builder();
        int pickId = builder.nextPickId();
        builder.addObject(new Gfv3DSceneSnapshot.SceneObject(
                "geo:tri#" + pickId, pickId, geo, List.of(batch)));
        Gfv3DSceneSnapshot snapshot = builder.build();

        File target = tempDir.resolve("model.dae").toFile();
        assertTrue(GfvColladaExporter.export(snapshot, target, 3.0), "合法参数应导出成功");
        assertTrue(target.isFile(), "应生成目标文件");
        String content = Files.readString(target.toPath(), StandardCharsets.UTF_8);
        assertEquals(GfvColladaExporter.toCollada(snapshot, 3.0), content,
                "文件内容应与 toCollada 一致");
        assertTrue(content.contains(">0 0 0 3 0 0 0 0 3</float_array>"),
                "写入文件应包含缩放后的坐标");

        // 空场景导出应生成合法空文档
        Gfv3DSceneSnapshot empty = new Gfv3DSceneSnapshot.Builder().build();
        File emptyFile = tempDir.resolve("empty.dae").toFile();
        assertTrue(GfvColladaExporter.export(empty, emptyFile, 1.0));
        String emptyContent = Files.readString(emptyFile.toPath(), StandardCharsets.UTF_8);
        assertEquals(GfvColladaExporter.toCollada(empty, 1.0), emptyContent);
        assertTrue(emptyContent.endsWith("</COLLADA>"));

        // null 参数返回 false
        assertFalse(GfvColladaExporter.export(null, target, 1.0), "null 快照应返回 false");
        assertFalse(GfvColladaExporter.export(snapshot, null, 1.0), "null 文件应返回 false");
        assertFalse(GfvColladaExporter.export(null, null, 1.0), "均为 null 应返回 false");

        // 目标路径为目录时抛出 IOException
        Path directory = Files.createDirectory(tempDir.resolve("not-a-file"));
        assertThrows(IOException.class,
                () -> GfvColladaExporter.export(empty, directory.toFile(), 1.0),
                "写入目录路径应抛出 IOException");

        // 非法 scale 回退为 1.0
        assertEquals(GfvColladaExporter.toCollada(snapshot, 1.0),
                GfvColladaExporter.toCollada(snapshot, 0.0));
        assertEquals(GfvColladaExporter.toCollada(snapshot, 1.0),
                GfvColladaExporter.toCollada(snapshot, -2.0));
        assertEquals(GfvColladaExporter.toCollada(snapshot, 1.0),
                GfvColladaExporter.toCollada(snapshot, Double.NaN));
        assertEquals(GfvColladaExporter.toCollada(snapshot, 1.0),
                GfvColladaExporter.toCollada(snapshot, Double.POSITIVE_INFINITY));
    }

    @Test
    void escapesSpecialCharactersInKeyAndLabel() throws Exception {
        AppCommon app = newApp();
        String label = "tri<&\"'>";
        String key = "geo:key<&\"'>#1";
        GeoNumeric geo = newGeo(app, label, 255, 0, 0);
        Gfv3DSceneSnapshot.FloatList triangle = new Gfv3DSceneSnapshot.FloatList();
        Gfv3DSceneSnapshot.appendVertex(triangle, 0f, 0f, 0f, 0f, 1f, 0f, 255, 0, 0);
        Gfv3DSceneSnapshot.appendVertex(triangle, 1f, 0f, 0f, 0f, 1f, 0f, 255, 0, 0);
        Gfv3DSceneSnapshot.appendVertex(triangle, 0f, 1f, 0f, 0f, 1f, 0f, 255, 0, 0);
        Gfv3DSceneSnapshot.MeshBatch batch = new Gfv3DSceneSnapshot.MeshBatch(
                PrimitiveTopology.TRIANGLES, triangle.toArray(), 1.0f, true);
        Gfv3DSceneSnapshot.Builder builder = new Gfv3DSceneSnapshot.Builder();
        int pickId = builder.nextPickId();
        builder.addObject(new Gfv3DSceneSnapshot.SceneObject(
                key, pickId, geo, List.of(batch)));
        String xml = GfvColladaExporter.toCollada(builder.build(), 1.0);

        String escapedLabel = "tri&lt;&amp;&quot;&apos;&gt;";
        String escapedKey = "geo:key&lt;&amp;&quot;&apos;&gt;#1";
        assertTrue(xml.contains(escapedLabel), "标签中的特殊字符应被转义");
        assertTrue(xml.contains(escapedKey), "键中的特殊字符应被转义");
        assertFalse(xml.contains("<&"), "不应残留未转义的特殊字符序列");

        Document doc = parseXml(xml);
        assertNotNull(doc);
        NodeList nodes = doc.getElementsByTagName("node");
        assertEquals(1, nodes.getLength());
        Element node = (Element) nodes.item(0);
        assertEquals(label, node.getAttribute("name"), "节点名解析后应与原始标签一致");
        Element geometry = (Element) doc.getElementsByTagName("geometry").item(0);
        assertEquals(key, geometry.getAttribute("name"), "几何名解析后应与原始键一致");
        Element material = (Element) doc.getElementsByTagName("material").item(0);
        assertEquals(label, material.getAttribute("name"), "材质名解析后应与原始标签一致");
    }

    /**
     * 解析 XML 文本, 用于验证文档格式正确闭合.
     */
    private static Document parseXml(String xml) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        return factory.newDocumentBuilder().parse(new InputSource(new StringReader(xml)));
    }

    /**
     * 校验文档中所有 url/target/source 引用均指向已声明的 id.
     */
    private static void assertReferencesResolve(String xml) {
        Set<String> ids = new HashSet<>();
        Matcher idMatcher = ID_PATTERN.matcher(xml);
        while (idMatcher.find()) {
            ids.add(idMatcher.group(1));
        }
        Matcher refMatcher = REF_PATTERN.matcher(xml);
        int refCount = 0;
        while (refMatcher.find()) {
            refCount++;
            assertTrue(ids.contains(refMatcher.group(1)),
                    "引用应指向已存在的 id: " + refMatcher.group(1));
        }
        assertTrue(refCount > 0, "应存在内部引用");
    }

    /**
     * 校验所有 id 为合法 XML NCName 且不重复.
     */
    private static void assertIdsAreLegalAndUnique(String xml) {
        Pattern ncName = Pattern.compile("[A-Za-z_][A-Za-z0-9_.-]*");
        Set<String> seen = new HashSet<>();
        Matcher matcher = ID_PATTERN.matcher(xml);
        while (matcher.find()) {
            String id = matcher.group(1);
            assertTrue(ncName.matcher(id).matches(), "id 应为合法 XML ID 且不以数字开头: " + id);
            assertTrue(seen.add(id), "id 不应重复: " + id);
        }
        assertFalse(seen.isEmpty(), "应生成 XML id");
    }

    /**
     * 校验各网格图元索引数量匹配且不越界.
     */
    private static void assertPrimitiveIndicesValid(Document doc) {
        String[] primitiveTags = {"triangles", "lines", "points"};
        for (String tag : primitiveTags) {
            NodeList primitives = doc.getElementsByTagName(tag);
            for (int i = 0; i < primitives.getLength(); i++) {
                Element primitive = (Element) primitives.item(i);
                Element mesh = (Element) primitive.getParentNode();
                Element accessor = (Element) mesh.getElementsByTagName("accessor").item(0);
                int vertexCount = Integer.parseInt(accessor.getAttribute("count"));
                int count = Integer.parseInt(primitive.getAttribute("count"));
                int verticesPerPrimitive;
                if ("triangles".equals(tag)) {
                    verticesPerPrimitive = 3;
                } else if ("lines".equals(tag)) {
                    verticesPerPrimitive = 2;
                } else {
                    verticesPerPrimitive = 1;
                }
                int inputCount = primitive.getElementsByTagName("input").getLength();
                Element p = (Element) primitive.getElementsByTagName("p").item(0);
                String text = p.getTextContent().trim();
                String[] tokens = text.split("\\s+");
                assertEquals(count * verticesPerPrimitive * inputCount, tokens.length,
                        "索引数量应与图元数量及输入数量匹配");
                for (String token : tokens) {
                    int index = Integer.parseInt(token);
                    assertTrue(index >= 0 && index < vertexCount,
                            "索引应位于顶点数量范围内");
                }
            }
        }
    }

    /**
     * 构造带标签与颜色的 GeoNumeric 测试对象.
     */
    private static GeoNumeric newGeo(AppCommon app, String label, int r, int g, int b) {
        Construction cons = app.getKernel().getConstruction();
        GeoNumeric geo = new GeoNumeric(cons, 1.0);
        geo.setLabelSimple(label);
        geo.setObjColor(GColor.newColor(r, g, b));
        geo.setAlphaValue(1.0);
        return geo;
    }

    /**
     * 创建无界面测试应用以构造 GeoNumeric 对象.
     */
    private static AppCommon newApp() {
        LocalizationCommon localization = new LocalizationCommon(2);
        localization.setResourceBundleControl(new Utf8Control());
        return new AppCommon(localization, new GgbjdkAwtFactory(), new AppConfigDefault());
    }

    /**
     * 统计子串出现次数.
     */
    private static int countOccurrences(String text, String sub) {
        int count = 0;
        int index = 0;
        while ((index = text.indexOf(sub, index)) >= 0) {
            count++;
            index += sub.length();
        }
        return count;
    }
}
