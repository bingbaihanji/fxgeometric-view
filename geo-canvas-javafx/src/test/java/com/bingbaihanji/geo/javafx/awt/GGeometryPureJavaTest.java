package com.bingbaihanji.geo.javafx.awt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;

import org.junit.jupiter.api.Test;

import com.bingbaihanji.geo.common.awt.GBasicStroke;
import com.bingbaihanji.geo.common.awt.GArc2D;
import com.bingbaihanji.geo.common.awt.GEllipse2DDouble;
import com.bingbaihanji.geo.common.awt.GLine2D;
import com.bingbaihanji.geo.common.awt.GPathIterator;
import com.bingbaihanji.geo.common.awt.GPoint2D;
import com.bingbaihanji.geo.common.awt.GQuadCurve2D;
import com.bingbaihanji.geo.common.awt.GRectangle;
import com.bingbaihanji.geo.common.awt.GRectangle2D;
import com.bingbaihanji.geo.common.awt.GRoundRectangle2D;
import com.bingbaihanji.geo.common.awt.GShape;
import com.bingbaihanji.geo.ggbjdk.java.awt.geom.Area;

/**
 * JavaFX 几何实现去除 AWT 依赖后的纯 Java 几何行为单元测试.
 */
class GGeometryPureJavaTest {

    private final FxAwtFactory factory = new FxAwtFactory();

    @Test
    void generalPathTransformAndMerge() {
        GGeneralPathFx path = new GGeneralPathFx();
        assertEquals(GPathIterator.WIND_EVEN_ODD, path.getWindingRule());
        path.moveTo(0, 0);
        path.lineTo(10, 0);
        path.lineTo(10, 10);
        path.lineTo(0, 10);
        path.closePath();
        assertEquals(10.0, path.getBounds2D().getWidth(), 1e-9);
        assertTrue(path.contains(5, 5));
        assertFalse(path.contains(15, 5));

        GAffineTransformFx translation = new GAffineTransformFx();
        translation.setToTranslation(5, 5);
        GGeneralPathFx moved = new GGeneralPathFx();
        moved.moveTo(20, 20);
        moved.lineTo(30, 20);
        moved.lineTo(30, 30);
        GShape merged = path.createTransformedShape(translation);
        assertTrue(merged.contains(6, 6));
        assertFalse(merged.contains(1, 1));
        path.append(moved, false);
        assertEquals(30.0, path.getBounds2D().getWidth(), 1e-9);
        assertTrue(path.contains(25, 25));
        assertFalse(path.contains(5, 15));

        GGeneralPathFx copy = new GGeneralPathFx(GPathIterator.WIND_NON_ZERO);
        copy.moveTo(0, 0);
        copy.lineTo(10, 0);
        copy.lineTo(10, 10);
        copy.lineTo(0, 10);
        copy.closePath();
        GShape scaled = copy.createTransformedShape(translation);
        assertEquals(5.0, scaled.getBounds2D().getMinX(), 1e-9);
        assertEquals(15.0, scaled.getBounds2D().getMaxX(), 1e-9);
    }

    @Test
    void areaBooleanOperationsAndContains() {
        GAreaFx first = new GAreaFx(factory.newRectangle(0, 0, 10, 10));
        GAreaFx second = new GAreaFx(factory.newRectangle(5, 5, 10, 10));
        assertFalse(first.isEmpty());
        assertEquals(10.0, first.getBounds2D().getWidth(), 1e-9);
        assertTrue(first.contains(2, 2));
        assertFalse(first.contains(12, 12));

        GAreaFx union = new GAreaFx(factory.newRectangle(0, 0, 10, 10));
        union.add(second);
        assertEquals(15.0, union.getBounds2D().getWidth(), 1e-6);
        assertTrue(union.contains(12, 12));

        GAreaFx intersection = new GAreaFx(factory.newRectangle(0, 0, 10, 10));
        intersection.intersect(second);
        assertEquals(5.0, intersection.getBounds2D().getWidth(), 1e-6);
        assertTrue(intersection.contains(7, 7));
        assertFalse(intersection.contains(1, 1));

        GAreaFx subtracted = new GAreaFx(factory.newRectangle(0, 0, 10, 10));
        subtracted.subtract(second);
        assertTrue(subtracted.contains(2, 2));
        assertFalse(subtracted.contains(7, 7));

        GAreaFx xor = new GAreaFx(factory.newRectangle(0, 0, 10, 10));
        xor.exclusiveOr(second);
        assertTrue(xor.contains(2, 2));
        assertTrue(xor.contains(12, 12));
        assertFalse(xor.contains(7, 7));

        assertTrue(factory.newArea().isEmpty());
    }

    @Test
    void basicStrokeCreateStrokedShape() {
        GBasicStrokeFx stroke = new GBasicStrokeFx(4.0, GBasicStroke.CAP_ROUND, GBasicStroke.JOIN_ROUND);
        assertEquals(4.0, stroke.getLineWidth(), 1e-9);
        assertEquals(GBasicStroke.CAP_ROUND, stroke.getEndCap());
        assertEquals(GBasicStroke.JOIN_ROUND, stroke.getLineJoin());

        GGeneralPathFx line = new GGeneralPathFx();
        line.moveTo(0, 0);
        line.lineTo(20, 0);
        GShape stroked = stroke.createStrokedShape(line, 16);
        assertNotNull(stroked);
        GRectangle2D bounds = stroked.getBounds2D();
        assertTrue(bounds.getWidth() >= 20.0);
        assertTrue(bounds.getHeight() > 0.0);

        GBasicStroke dashed = factory.newBasicStroke(
                2.0, GBasicStroke.CAP_BUTT, GBasicStroke.JOIN_MITER, 10.0, new double[] {4, 2});
        assertNotNull(dashed.getDashArray());
        assertEquals(2, dashed.getDashArray().length);
        assertEquals(10.0, dashed.getMiterLimit(), 1e-9);
    }

    @Test
    void rectangleEllipseArcRoundRectangleAndQuadCurve() {
        GRectangle rect = factory.newRectangle(0, 0, 10, 10);
        assertTrue(rect.contains(5.0, 5.0));
        assertTrue(rect.intersects(5.0, 5.0, 3.0, 3.0));
        assertFalse(rect.intersects(20.0, 20.0, 3.0, 3.0));
        rect.add(20.0, 20.0);
        assertEquals(20.0, rect.getMaxX(), 1e-9);
        GRectangle union = rect.union(factory.newRectangle(15, 15, 10, 10));
        assertEquals(25.0, union.getMaxX(), 1e-9);

        GRectangle2D rect2d = new GRectangle2DFx(0, 0, 10, 10);
        GRectangle2D intersection =
                rect2d.createIntersection(new GRectangle2DFx(5, 5, 10, 10));
        assertEquals(5.0, intersection.getWidth(), 1e-9);
        assertEquals(5.0, intersection.getHeight(), 1e-9);

        GEllipse2DDouble ellipse = factory.newEllipse2DDouble(0, 0, 20, 10);
        assertTrue(ellipse.contains(10, 5));
        assertFalse(ellipse.contains(0, 0));
        assertEquals(20.0, ellipse.getBounds2D().getWidth(), 1e-9);
        assertEquals(10.0, ellipse.getBounds2D().getHeight(), 1e-9);

        GArc2D arc = factory.newArc2D();
        arc.setArc(0, 0, 20, 20, 0, 90, GArc2D.PIE);
        GPoint2D start = arc.getStartPoint();
        GPoint2D end = arc.getEndPoint();
        assertEquals(20.0, start.getX(), 1e-6);
        assertEquals(10.0, start.getY(), 1e-6);
        assertNotNull(end);
        assertEquals(10.0, arc.getBounds2D().getWidth(), 1e-6);
        assertEquals(10.0, arc.getBounds2D().getHeight(), 1e-6);

        GRoundRectangle2D roundRect = factory.newRoundRectangle2D();
        roundRect.setRoundRect(0, 0, 20, 20, 6, 6);
        assertTrue(roundRect.contains(10, 10));
        assertFalse(roundRect.contains(0, 0));
        assertEquals(20.0, roundRect.getBounds2D().getWidth(), 1e-6);

        GLine2D line = factory.newLine2D();
        line.setLine(0, 0, 10, 10);
        assertEquals(10.0, line.getX2(), 1e-9);
        assertEquals(10.0, line.getY2(), 1e-9);
        assertEquals(10.0, line.getBounds2D().getWidth(), 1e-9);
        assertTrue(line.intersects(5, 5, 1, 1));
        assertFalse(line.intersects(20, 0, 5, 5));

        GQuadCurve2D quad = factory.newQuadCurve2D();
        quad.setCurve(0, 0, 10, 20, 20, 0);
        assertTrue(quad.getBounds2D().getMaxY() > 0.0);
    }

    @Test
    void graphics2dClipGeometryUsesPureJavaArea() throws Exception {
        // 仅验证裁剪几何计算, 传入 null 图形上下文避免依赖 JavaFX 渲染工具包
        GGraphics2DFx graphics = new GGraphics2DFx(null);
        graphics.translate(10, 10);
        graphics.setClip(0, 0, 10, 10);
        Area firstClip = clipOf(graphics);
        assertNotNull(firstClip);
        assertTrue(firstClip.contains(15, 15));
        assertFalse(firstClip.contains(5, 5));

        graphics.setClip(5, 0, 10, 10);
        Area secondClip = clipOf(graphics);
        assertNotNull(secondClip);
        assertEquals(5.0, secondClip.getBounds2D().getWidth(), 1e-6);
        assertEquals(10.0, secondClip.getBounds2D().getHeight(), 1e-6);
        assertTrue(secondClip.contains(17, 15));
        assertFalse(secondClip.contains(12, 15));

        graphics.resetClip();
        Area restoredClip = clipOf(graphics);
        assertNotNull(restoredClip);
        assertTrue(restoredClip.contains(12, 15));
        assertFalse(restoredClip.contains(22, 15));

        graphics.resetClip();
        assertNull(clipOf(graphics));
    }

    private static Area clipOf(GGraphics2DFx graphics) throws Exception {
        Field field = GGraphics2DFx.class.getDeclaredField("clip");
        field.setAccessible(true);
        return (Area) field.get(graphics);
    }
}
