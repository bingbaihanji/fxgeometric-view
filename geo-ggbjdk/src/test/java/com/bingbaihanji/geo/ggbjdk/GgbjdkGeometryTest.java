package com.bingbaihanji.geo.ggbjdk;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.bingbaihanji.geo.common.awt.GBasicStroke;
import com.bingbaihanji.geo.common.awt.GBufferedImage;
import com.bingbaihanji.geo.common.awt.GColor;
import com.bingbaihanji.geo.common.awt.GFont;
import com.bingbaihanji.geo.common.awt.GGraphics2D;
import com.bingbaihanji.geo.common.awt.GPathIterator;
import com.bingbaihanji.geo.common.awt.GPoint2D;
import com.bingbaihanji.geo.common.awt.GRectangle2D;
import com.bingbaihanji.geo.common.awt.GShape;
import com.bingbaihanji.geo.common.awt.font.GTextLayout;
import com.bingbaihanji.geo.ggbjdk.factories.AwtFactoryHeadless;
import com.bingbaihanji.geo.ggbjdk.factories.GgbjdkAwtFactory;
import com.bingbaihanji.geo.ggbjdk.factories.GgbjdkBufferedImage;
import com.bingbaihanji.geo.ggbjdk.factories.GgbjdkFontRenderContext;
import com.bingbaihanji.geo.ggbjdk.java.awt.DefaultBasicStroke;
import com.bingbaihanji.geo.ggbjdk.java.awt.geom.AffineTransform;
import com.bingbaihanji.geo.ggbjdk.java.awt.geom.Arc2D;
import com.bingbaihanji.geo.ggbjdk.java.awt.geom.Area;
import com.bingbaihanji.geo.ggbjdk.java.awt.geom.Ellipse2D;
import com.bingbaihanji.geo.ggbjdk.java.awt.geom.GeneralPath;
import com.bingbaihanji.geo.ggbjdk.java.awt.geom.Line2D;
import com.bingbaihanji.geo.ggbjdk.java.awt.geom.QuadCurve2D;
import com.bingbaihanji.geo.ggbjdk.java.awt.geom.Rectangle;
import com.bingbaihanji.geo.ggbjdk.java.awt.geom.RoundRectangle2D;

/**
 * ggbjdk 纯 Java 几何 API 单元测试.
 */
class GgbjdkGeometryTest {

    @Test
    void affineTransformAndGeneralPath() throws Exception {
        GeneralPath path = new GeneralPath(GPathIterator.WIND_EVEN_ODD);
        path.moveTo(0, 0);
        path.lineTo(10, 0);
        path.lineTo(10, 10);
        path.lineTo(0, 10);
        path.closePath();
        assertEquals(10.0, path.getBounds2D().getWidth(), 1e-9);
        assertTrue(path.contains(5, 5));
        assertFalse(path.contains(15, 5));

        AffineTransform tx = new AffineTransform();
        tx.translate(5, 5);
        GShape transformed = tx.createTransformedShape(path);
        assertTrue(transformed.contains(6, 6));
        assertFalse(transformed.contains(1, 1));

        AffineTransform inverse = tx.createInverse();
        GPoint2D back = inverse.transform(new GPoint2D(6, 6), null);
        assertEquals(1.0, back.getX(), 1e-9);
        assertEquals(1.0, back.getY(), 1e-9);

        GeneralPath merged = new GeneralPath(GPathIterator.WIND_NON_ZERO);
        merged.moveTo(0, 0);
        merged.lineTo(10, 0);
        merged.lineTo(10, 10);
        merged.lineTo(0, 10);
        merged.closePath();
        GeneralPath other = new GeneralPath();
        other.moveTo(20, 20);
        other.lineTo(30, 20);
        other.lineTo(30, 30);
        other.lineTo(20, 30);
        other.closePath();
        merged.append(other, false);
        assertEquals(30.0, merged.getBounds2D().getWidth(), 1e-9);
        assertEquals(30.0, merged.getBounds2D().getHeight(), 1e-9);
    }

    @Test
    void areaBooleanOperations() {
        Area union = new Area(new Rectangle(0, 0, 10, 10));
        union.add(new Area(new Rectangle(5, 5, 10, 10)));
        assertEquals(15.0, union.getBounds2D().getWidth(), 1e-6);
        assertTrue(union.contains(2, 2));
        assertTrue(union.contains(12, 12));

        Area intersection = new Area(new Rectangle(0, 0, 10, 10));
        intersection.intersect(new Area(new Rectangle(5, 5, 10, 10)));
        assertEquals(5.0, intersection.getBounds2D().getWidth(), 1e-6);
        assertTrue(intersection.contains(7, 7));
        assertFalse(intersection.contains(1, 1));

        Area subtracted = new Area(new Rectangle(0, 0, 10, 10));
        subtracted.subtract(new Area(new Rectangle(5, 5, 10, 10)));
        assertTrue(subtracted.contains(2, 2));
        assertFalse(subtracted.contains(7, 7));

        Area xor = new Area(new Rectangle(0, 0, 10, 10));
        xor.exclusiveOr(new Area(new Rectangle(5, 5,10, 10)));
        assertTrue(xor.contains(2, 2));
        assertTrue(xor.contains(12, 12));
        assertFalse(xor.contains(7, 7));

        assertTrue(new Area().isEmpty());
    }

    @Test
    void strokeAndBasicShapes() {
        DefaultBasicStroke stroke =
                new DefaultBasicStroke(4.0, GBasicStroke.CAP_ROUND, GBasicStroke.JOIN_ROUND);
        assertEquals(4.0, stroke.getLineWidth(), 1e-9);
        assertEquals(GBasicStroke.CAP_ROUND, stroke.getEndCap());
        assertEquals(GBasicStroke.JOIN_ROUND, stroke.getLineJoin());

        GeneralPath line = new GeneralPath();
        line.moveTo(0, 0);
        line.lineTo(20, 0);
        GShape stroked = stroke.createStrokedShape(line, 16);
        assertNotNull(stroked);
        GRectangle2D strokedBounds = stroked.getBounds2D();
        assertTrue(strokedBounds.getWidth() >= 20.0);
        assertTrue(strokedBounds.getHeight() > 0.0);

        Rectangle rectangle = new Rectangle(0, 0, 10, 10);
        assertTrue(rectangle.contains(5, 5));
        assertFalse(rectangle.contains(15, 5));
        assertEquals(10.0, rectangle.getBounds2D().getWidth(), 1e-9);

        Ellipse2D.Double ellipse = new Ellipse2D.Double(0, 0, 20, 10);
        assertTrue(ellipse.contains(10, 5));
        assertFalse(ellipse.contains(0, 0));
        assertEquals(20.0, ellipse.getBounds2D().getWidth(), 1e-9);
        assertEquals(10.0, ellipse.getBounds2D().getHeight(), 1e-9);

        Arc2D.Double arc = new Arc2D.Double();
        arc.setArc(0, 0, 20, 20, 0, 90, Arc2D.PIE);
        assertEquals(10.0, arc.getBounds2D().getWidth(), 1e-9);
        assertEquals(10.0, arc.getBounds2D().getHeight(), 1e-9);
        assertEquals(20.0, arc.getStartPoint().getX(), 1e-9);
        assertEquals(10.0, arc.getStartPoint().getY(), 1e-9);
        assertNotNull(arc.getEndPoint());

        RoundRectangle2D.Double roundRect = new RoundRectangle2D.Double(0, 0, 20, 20, 6, 6);
        assertTrue(roundRect.contains(10, 10));
        assertFalse(roundRect.contains(0, 0));
        assertEquals(20.0, roundRect.getBounds2D().getWidth(), 1e-9);

        Line2D.Double segment = new Line2D.Double(0, 0, 10, 10);
        assertEquals(10.0, segment.getBounds2D().getWidth(), 1e-9);
        assertTrue(segment.intersectsLine(0, 10, 10, 0));
        assertFalse(segment.intersectsLine(20, 0, 30, 20));

        QuadCurve2D.Double quad = new QuadCurve2D.Double(0, 0, 10, 20, 20, 0);
        assertTrue(quad.getBounds2D().getMaxY() > 0.0);
        assertTrue(quad.getBounds2D().getMinY() >= -1e-9);
    }

    @Test
    void headlessFactorySupportsCommonInterfaces() {
        AwtFactoryHeadless factory = new GgbjdkAwtFactory();
        assertTrue(factory.newAffineTransform() instanceof AffineTransform);
        assertTrue(factory.newGeneralPath() instanceof GeneralPath);
        assertFalse(factory.newArea(factory.newRectangle(0, 0, 10, 10)).isEmpty());
        assertTrue(factory.newEllipse2DDouble() instanceof Ellipse2D.Double);
        assertTrue(factory.newArc2D() instanceof Arc2D.Double);
        assertTrue(factory.newLine2D() instanceof Line2D.Double);
        assertTrue(factory.newQuadCurve2D() instanceof QuadCurve2D.Double);
        assertTrue(factory.newRoundRectangle2D() instanceof RoundRectangle2D.Double);

        GBasicStroke stroke = factory.newMyBasicStroke(2.0);
        assertEquals(GBasicStroke.CAP_ROUND, stroke.getEndCap());
        assertEquals(GBasicStroke.JOIN_ROUND, stroke.getLineJoin());

        GBufferedImage image = factory.createBufferedImage(4, 3, true);
        assertEquals(4, image.getWidth());
        assertEquals(3, image.getHeight());
        GGraphics2D graphics = image.createGraphics();
        graphics.setColor(GColor.RED);
        graphics.fillRect(1, 1, 2, 2);
        assertTrue(image instanceof GgbjdkBufferedImage);
        GgbjdkBufferedImage memoryImage = (GgbjdkBufferedImage) image;
        assertEquals(GColor.RED.getARGB(), memoryImage.getPixel(1, 1));
        assertEquals(0, memoryImage.getPixel(0, 0));

        GFont font = factory.newFont("serif", GFont.BOLD, 14);
        assertTrue(font.isBold());
        assertFalse(font.isItalic());
        assertEquals(14.0, font.getSize(), 1e-9);
        GTextLayout layout =
                factory.newTextLayout("Hello", font, new GgbjdkFontRenderContext());
        assertTrue(layout.getAdvance() > 0);
        assertTrue(layout.getAscent() > 0);
        assertTrue(layout.getDescent() > 0);
        assertNotNull(layout.getBounds());

        assertNotNull(factory.newAlphaComposite(0.5));
        assertNotNull(factory.newGradientPaint(0, 0, GColor.RED, 10, 10, GColor.BLUE));
        assertNotNull(factory.newTexturePaint(image, factory.newRectangle(0, 0, 4, 3)));
    }
}
