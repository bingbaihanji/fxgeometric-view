package com.bingbaihanji.gfv.euclidian3d;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import org.junit.jupiter.api.Test;

/**
 * Gfv3DSceneSnapshot 坐标映射与顶点布局单元测试.
 */
class Gfv3DMathTest {

    @Test
    void renderSpaceMappingIsRightHandedAndInvertible() {
        float[] render = Gfv3DSceneSnapshot.toRenderSpace(1.0, 2.0, 3.0);
        assertArrayEquals(new float[] {1.0f, 3.0f, -2.0f}, render, 1e-6f);
        double[] geo = Gfv3DSceneSnapshot.toGeoSpace(render[0], render[1], render[2]);
        assertArrayEquals(new double[] {1.0, 2.0, 3.0}, geo, 1e-6);
    }

    @Test
    void linearizedColorMatchesGammaCurve() {
        assertEquals(0.0f, Gfv3DSceneSnapshot.linearizeColor(0), 1e-6f);
        assertEquals(1.0f, Gfv3DSceneSnapshot.linearizeColor(255), 1e-6f);
        float expected = (float) Math.pow(128.0 / 255.0, 2.2);
        assertEquals(expected, Gfv3DSceneSnapshot.linearizeColor(128), 1e-6f);
        assertEquals(0.0f, Gfv3DSceneSnapshot.linearizeColor(-10), 1e-6f);
        assertEquals(1.0f, Gfv3DSceneSnapshot.linearizeColor(300), 1e-6f);
    }

    @Test
    void geoGebraOrientationMatchesViewDirectionAndUpVector() {
        double angleA = -50.851568019857325;
        double angleB = 26.0;
        Quaternionf q = Gfv3DViewport.geoGebraOrientation(angleA, angleB);
        Vector3f eye = q.transform(new Vector3f(0f, 0f, 1f));
        Vector3f up = q.transform(new Vector3f(0f, 1f, 0f));
        double a = Math.toRadians(angleA);
        double b = Math.toRadians(angleB);
        // GeoGebra (x, y, z) -> 渲染空间 (x, z, -y)
        Vector3f expectedEye = new Vector3f((float) (Math.cos(b) * Math.cos(a)),
                (float) Math.sin(b), (float) (-Math.cos(b) * Math.sin(a))).normalize();
        Vector3f expectedUp = new Vector3f((float) (-Math.sin(b) * Math.cos(a)),
                (float) Math.cos(b), (float) (Math.sin(b) * Math.sin(a))).normalize();
        assertEquals(expectedEye.x, eye.x, 1e-4f);
        assertEquals(expectedEye.y, eye.y, 1e-4f);
        assertEquals(expectedEye.z, eye.z, 1e-4f);
        assertEquals(expectedUp.x, up.x, 1e-4f);
        assertEquals(expectedUp.y, up.y, 1e-4f);
        assertEquals(expectedUp.z, up.z, 1e-4f);
    }

    @Test
    void appendedVertexUsesStandardZonemLayout() {
        Gfv3DSceneSnapshot.FloatList data = new Gfv3DSceneSnapshot.FloatList();
        Gfv3DSceneSnapshot.appendVertex(data, 1.0f, 2.0f, 3.0f, 0.0f, 1.0f, 0.0f, 255, 128, 0);
        assertEquals(Gfv3DSceneSnapshot.VERTEX_FLOATS, data.size());
        float[] v = data.toArray();
        // position
        assertEquals(1.0f, v[0], 1e-6f);
        assertEquals(2.0f, v[1], 1e-6f);
        assertEquals(3.0f, v[2], 1e-6f);
        // normal
        assertEquals(1.0f, v[4], 1e-6f);
        // uv
        assertEquals(0.0f, v[6], 1e-6f);
        assertEquals(0.0f, v[7], 1e-6f);
        // linearized color rgb + alpha 1
        assertEquals(1.0f, v[8], 1e-6f);
        assertEquals((float) Math.pow(128.0 / 255.0, 2.2), v[9], 1e-6f);
        assertEquals(0.0f, v[10], 1e-6f);
        assertEquals(1.0f, v[11], 1e-6f);
        // tangent 占位
        assertEquals(1.0f, v[12], 1e-6f);
        assertEquals(1.0f, v[15], 1e-6f);
    }
}
