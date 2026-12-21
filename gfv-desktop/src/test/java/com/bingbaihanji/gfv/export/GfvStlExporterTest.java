package com.bingbaihanji.gfv.export;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.bingbaihanji.gfv.euclidian3d.Gfv3DSceneSnapshot;
import com.bingbaihanji.zonem.api.structure.PrimitiveTopology;

/**
 * GfvStlExporter 导出格式与坐标转换单元测试.
 */
class GfvStlExporterTest {

    /**
     * 构造包含一个三角形与一个装饰三角形的快照.
     */
    private static Gfv3DSceneSnapshot triangleSnapshot() {
        Gfv3DSceneSnapshot.FloatList triangle = new Gfv3DSceneSnapshot.FloatList();
        // 渲染空间三点 (0,0,0), (1,0,0), (0,1,0) 对应 GeoGebra (0,0,0), (1,0,0), (0,0,1)
        Gfv3DSceneSnapshot.appendVertex(triangle, 0f, 0f, 0f, 0f, 1f, 0f, 255, 0, 0);
        Gfv3DSceneSnapshot.appendVertex(triangle, 1f, 0f, 0f, 0f, 1f, 0f, 255, 0, 0);
        Gfv3DSceneSnapshot.appendVertex(triangle, 0f, 1f, 0f, 0f, 1f, 0f, 255, 0, 0);
        Gfv3DSceneSnapshot.MeshBatch batch = new Gfv3DSceneSnapshot.MeshBatch(
                PrimitiveTopology.TRIANGLES, triangle.toArray(), 1.0f, true);
        Gfv3DSceneSnapshot.SceneObject geometry = new Gfv3DSceneSnapshot.SceneObject(
                "test:triangle", 0, null, List.of(batch));

        Gfv3DSceneSnapshot.FloatList decoration = new Gfv3DSceneSnapshot.FloatList();
        Gfv3DSceneSnapshot.appendVertex(decoration, 5f, 5f, 5f, 0f, 1f, 0f, 0, 0, 0);
        Gfv3DSceneSnapshot.appendVertex(decoration, 6f, 5f, 5f, 0f, 1f, 0f, 0, 0, 0);
        Gfv3DSceneSnapshot.appendVertex(decoration, 5f, 6f, 5f, 0f, 1f, 0f, 0, 0, 0);
        Gfv3DSceneSnapshot.SceneObject deco = new Gfv3DSceneSnapshot.SceneObject(
                "decoration:axes", 0, null, List.of(new Gfv3DSceneSnapshot.MeshBatch(
                        PrimitiveTopology.TRIANGLES, decoration.toArray(), 1.0f, true)));

        Gfv3DSceneSnapshot.Builder builder = new Gfv3DSceneSnapshot.Builder();
        builder.addObject(geometry);
        builder.addObject(deco);
        return builder.build();
    }

    @Test
    void asciiStlContainsOneFacetWithConvertedGeoCoordinates() {
        String stl = GfvStlExporter.toAscii(triangleSnapshot(), 2.0);
        assertTrue(stl.startsWith("solid geogebra\n"));
        assertTrue(stl.endsWith("endsolid geogebra\n"));
        assertTrue(stl.contains("facet normal"));
        assertTrue(stl.contains("vertex 0 0 0"));
        assertTrue(stl.contains("vertex 2 0 0"));
        assertTrue(stl.contains("vertex 0 0 2"));
        // 装饰对象不应导出
        assertFalse(stl.contains("vertex 10 10 10"));
        assertEquals(1, countOccurrences(stl, "facet normal"));
    }

    @Test
    void emptySnapshotOnlyContainsHeaderAndFooter() throws Exception {
        Gfv3DSceneSnapshot snapshot = new Gfv3DSceneSnapshot.Builder().build();
        String stl = GfvStlExporter.toAscii(snapshot, 1.0);
        assertEquals("solid geogebra\nendsolid geogebra\n", stl);
        assertFalse(GfvStlExporter.export(snapshot, null, 1.0));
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
