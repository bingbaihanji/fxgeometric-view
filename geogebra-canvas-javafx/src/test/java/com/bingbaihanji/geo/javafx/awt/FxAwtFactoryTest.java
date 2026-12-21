package com.bingbaihanji.geo.javafx.awt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.bingbaihanji.geo.common.awt.GBasicStroke;
import com.bingbaihanji.geo.common.awt.GColor;
import com.bingbaihanji.geo.common.awt.GDimension;
import com.bingbaihanji.geo.common.awt.GFont;
import com.bingbaihanji.geo.common.awt.GGeneralPath;
import com.bingbaihanji.geo.common.awt.GRectangle;
import com.bingbaihanji.geo.common.awt.GShape;
import com.bingbaihanji.geo.common.awt.font.GTextLayout;

import javafx.scene.paint.Color;

class FxAwtFactoryTest {

    private final FxAwtFactory factory = new FxAwtFactory();

    @Test
    void affineTransformTransformsPoints() throws Exception {
        GAffineTransformFx t =
                (GAffineTransformFx) factory.newAffineTransform();
        t.translate(10, 20);
        t.scale(2, 3);
        GPoint2DValue p = new GPoint2DValue(1, 1);
        com.bingbaihanji.geo.common.awt.GPoint2D transformed = t.transform(p.point, null);
        assertEquals(12.0, transformed.getX(), 1e-9);
        assertEquals(23.0, transformed.getY(), 1e-9);

        GAffineTransformFx inv = (GAffineTransformFx) t.createInverse();
        com.bingbaihanji.geo.common.awt.GPoint2D back = inv.transform(transformed, null);
        assertEquals(1.0, back.getX(), 1e-9);
        assertEquals(1.0, back.getY(), 1e-9);
        assertFalse(t.isIdentity());
    }

    @Test
    void generalPathBoundsContainsAndTransform() {
        GGeneralPath path = factory.newGeneralPath();
        path.moveTo(0, 0);
        path.lineTo(10, 0);
        path.lineTo(10, 10);
        path.lineTo(0, 10);
        path.closePath();
        GRectangle2DFx bounds = (GRectangle2DFx) path.getBounds2D();
        assertEquals(0.0, bounds.getX(), 1e-9);
        assertEquals(10.0, bounds.getWidth(), 1e-9);
        assertTrue(path.contains(5, 5));
        assertFalse(path.contains(15, 5));

        GAffineTransformFx scale = new GAffineTransformFx();
        scale.setToTranslation(5, 5);
        GShape moved = path.createTransformedShape(scale);
        assertTrue(moved.contains(6, 6));
        assertFalse(moved.contains(1, 1));
    }

    @Test
    void rectangleAndAreaOperations() {
        GRectangle rect = factory.newRectangle(0, 0, 10, 10);
        assertTrue(rect.contains(5.0, 5.0));
        assertTrue(rect.intersects(5.0, 5.0, 3.0, 3.0));
        rect.add(20.0, 20.0);
        assertEquals(20.0, rect.getMaxX(), 1e-9);

        GGeneralPath p = factory.newGeneralPath();
        p.moveTo(0, 0);
        p.lineTo(10, 0);
        p.lineTo(10, 10);
        p.lineTo(0, 10);
        p.closePath();
        GAreaFx area = new GAreaFx(p);
        assertFalse(area.isEmpty());
        assertEquals(10.0, area.getBounds2D().getWidth(), 1e-9);
        assertEquals(10.0, area.getBounds2D().getHeight(), 1e-9);

        GAreaFx other = new GAreaFx(factory.newRectangle(5, 5, 10, 10));
        area.intersect(other);
        assertEquals(25.0, area.getBounds2D().getWidth() * area.getBounds2D().getHeight(), 1e-6);
    }

    @Test
    void strokeAndFontAndTextMetrics() {
        GBasicStroke stroke = factory.newMyBasicStroke(2.0);
        assertEquals(2.0, stroke.getLineWidth(), 1e-9);
        assertEquals(GBasicStroke.CAP_ROUND, stroke.getEndCap());
        assertEquals(GBasicStroke.JOIN_ROUND, stroke.getLineJoin());

        GBasicStroke dashed = factory.newBasicStroke(1.0, GBasicStroke.CAP_BUTT, GBasicStroke.JOIN_MITER, 10.0, new double[]{4, 2});
        assertNotNull(dashed.getDashArray());
        assertEquals(2, dashed.getDashArray().length);

        GFont font = factory.newFont("Serif", GFont.BOLD, 14);
        assertTrue(font.isBold());
        assertFalse(font.isItalic());
        assertEquals(14, font.getSize(), 1e-9);
        GFont derived = font.deriveFont(GFont.ITALIC, 20);
        assertTrue(derived.isItalic());
        assertFalse(derived.isBold());

        GTextLayout layout = factory.newTextLayout("Hello", font, GFontRenderContextFx.INSTANCE);
        assertTrue(layout.getAdvance() > 0);
        assertTrue(layout.getAscent() > 0);
        assertTrue(layout.getDescent() >= 0);
        assertNotNull(layout.getBounds());

        GDimension dim = factory.newDimension(800, 600);
        assertEquals(800, dim.getWidth());
        assertEquals(600, dim.getHeight());
    }

    @Test
    void colorConversion() {
        GColor c = GColor.newColor(10, 20, 30, 128);
        Color fx = FxColorUtil.toFxColor(c);
        assertEquals(10 / 255.0, fx.getRed(), 1e-6);
        assertEquals(20 / 255.0, fx.getGreen(), 1e-6);
        assertEquals(30 / 255.0, fx.getBlue(), 1e-6);
        assertEquals(128 / 255.0, fx.getOpacity(), 1e-6);
        GColor back = FxColorUtil.toGColor(fx);
        assertEquals(10, back.getRed());
        assertEquals(30, back.getBlue());
    }

    private static final class GPoint2DValue {
        final com.bingbaihanji.geo.common.awt.GPoint2D point;

        GPoint2DValue(double x, double y) {
            this.point = new com.bingbaihanji.geo.common.awt.GPoint2D(x, y);
        }
    }
}
