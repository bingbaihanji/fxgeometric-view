package com.himamis.retex.renderer.javafx.graphics;

import java.util.List;

import com.bingbaihanji.geo.common.awt.GAffineTransform;
import com.bingbaihanji.geo.common.awt.GPathIterator;
import com.bingbaihanji.geo.common.awt.GRectangle;
import com.bingbaihanji.geo.common.awt.GRectangle2D;
import com.bingbaihanji.geo.common.awt.GShape;

/**
 * 基于不可变路径数据的跨平台形状实现, 用于仿射变换后的形状返回.
 */
final class PathShapeFx implements GShape {

    private final PathData pathData;
    private final double minX;
    private final double minY;
    private final double maxX;
    private final double maxY;
    private final boolean hasPoints;

    PathShapeFx(PathData pathData) {
        this.pathData = pathData;
        double[] bounds = computeBounds(pathData);
        this.minX = bounds[0];
        this.minY = bounds[1];
        this.maxX = bounds[2];
        this.maxY = bounds[3];
        this.hasPoints = bounds.length == 5 && bounds[4] > 0.5;
    }

    private static double[] computeBounds(PathData data) {
        double left = Double.POSITIVE_INFINITY;
        double top = Double.POSITIVE_INFINITY;
        double right = Double.NEGATIVE_INFINITY;
        double bottom = Double.NEGATIVE_INFINITY;
        int count = 0;
        for (PathData.Segment segment : data.getSegments()) {
            double[] coords = segment.getCoordinates();
            for (int i = 0; i + 1 < coords.length; i += 2) {
                left = Math.min(left, coords[i]);
                top = Math.min(top, coords[i + 1]);
                right = Math.max(right, coords[i]);
                bottom = Math.max(bottom, coords[i + 1]);
                count++;
            }
        }
        if (count == 0) {
            return new double[] {0, 0, 0, 0, 0};
        }
        return new double[] {left, top, right, bottom, 1};
    }

    @Override
    public boolean intersects(int x, int y, int w, int h) {
        return intersects((double) x, (double) y, (double) w, (double) h);
    }

    @Override
    public boolean contains(int x, int y) {
        return contains((double) x, (double) y);
    }

    @Override
    public GRectangle getBounds() {
        return new FxRectangle2D(minX, minY, maxX - minX, maxY - minY);
    }

    @Override
    public GRectangle2D getBounds2D() {
        return new FxRectangle2D(minX, minY, maxX - minX, maxY - minY);
    }

    @Override
    public boolean contains(GRectangle2D rectangle) {
        if (rectangle == null) {
            return false;
        }
        return contains(rectangle.getX(), rectangle.getY())
                && contains(rectangle.getX() + rectangle.getWidth(), rectangle.getY())
                && contains(rectangle.getX() + rectangle.getWidth(), rectangle.getY() + rectangle.getHeight())
                && contains(rectangle.getX(), rectangle.getY() + rectangle.getHeight());
    }

    @Override
    public boolean contains(double x, double y) {
        if (!hasPoints || x < minX || x > maxX || y < minY || y > maxY) {
            return false;
        }
        List<PathData.Segment> segments = pathData.getSegments();
        double startX = 0;
        double startY = 0;
        double currentX = 0;
        double currentY = 0;
        int crossings = 0;
        for (PathData.Segment segment : segments) {
            double[] coords = segment.getCoordinates();
            switch (segment.getType()) {
                case MOVE_TO:
                    startX = coords[0];
                    startY = coords[1];
                    currentX = startX;
                    currentY = startY;
                    break;
                case LINE_TO:
                    crossings += crossingCount(currentX, currentY, coords[0], coords[1], x, y);
                    currentX = coords[0];
                    currentY = coords[1];
                    break;
                case QUAD_TO:
                    crossings += curveCrossings(
                            currentX, currentY, coords[0], coords[1], coords[0], coords[1],
                            coords[2], coords[3], x, y, 8);
                    currentX = coords[2];
                    currentY = coords[3];
                    break;
                case CUBIC_TO:
                    crossings += curveCrossings(
                            currentX, currentY, coords[0], coords[1], coords[2], coords[3],
                            coords[4], coords[5], x, y, 12);
                    currentX = coords[4];
                    currentY = coords[5];
                    break;
                case CLOSE:
                    crossings += crossingCount(currentX, currentY, startX, startY, x, y);
                    currentX = startX;
                    currentY = startY;
                    break;
                default:
                    break;
            }
        }
        if (pathData.getWindingRule() == GPathIterator.WIND_EVEN_ODD) {
            return (crossings % 2) != 0;
        }
        return crossings != 0;
    }

    private static int crossingCount(
            double x1, double y1, double x2, double y2, double px, double py) {
        if (y1 == y2) {
            return 0;
        }
        if ((y1 > py) != (y2 > py)) {
            double crossX = x1 + (py - y1) * (x2 - x1) / (y2 - y1);
            if (crossX > px) {
                return y2 > y1 ? 1 : -1;
            }
        }
        return 0;
    }

    private static int curveCrossings(
            double x0, double y0, double cx1, double cy1, double cx2, double cy2,
            double x3, double y3, double px, double py, int steps) {
        double prevX = x0;
        double prevY = y0;
        int total = 0;
        for (int i = 1; i <= steps; i++) {
            double t = (double) i / steps;
            double x = cubicCoordinate(x0, cx1, cx2, x3, t);
            double y = cubicCoordinate(y0, cy1, cy2, y3, t);
            total += crossingCount(prevX, prevY, x, y, px, py);
            prevX = x;
            prevY = y;
        }
        return total;
    }

    private static double cubicCoordinate(
            double p0, double p1, double p2, double p3, double t) {
        double inv = 1.0 - t;
        return inv * inv * inv * p0
                + 3 * inv * inv * t * p1
                + 3 * inv * t * t * p2
                + t * t * t * p3;
    }

    @Override
    public GPathIterator getPathIterator(GAffineTransform affineTransform) {
        PathData transformed = affineTransform == null
                ? pathData
                : pathData.transformed(affineTransform);
        return new PathIteratorFx(transformed);
    }

    @Override
    public boolean intersects(double x, double y, double w, double h) {
        if (!hasPoints) {
            return false;
        }
        double otherMinX = Math.min(x, x + w);
        double otherMaxX = Math.max(x, x + w);
        double otherMinY = Math.min(y, y + h);
        double otherMaxY = Math.max(y, y + h);
        return minX < otherMaxX && otherMinX < maxX && minY < otherMaxY && otherMinY < maxY;
    }

    @Override
    public boolean intersects(GRectangle2D r) {
        if (r == null) {
            return false;
        }
        return intersects(r.getX(), r.getY(), r.getWidth(), r.getHeight());
    }

    /**
     * PathData 对应的 GPathIterator 实现.
     */
    private static final class PathIteratorFx implements GPathIterator {

        private final PathData data;
        private int index;

        PathIteratorFx(PathData data) {
            this.data = data;
        }

        @Override
        public int getWindingRule() {
            return data.getWindingRule();
        }

        @Override
        public boolean isDone() {
            return index >= data.getSegments().size();
        }

        @Override
        public void next() {
            index++;
        }

        @Override
        public int currentSegment(double[] coords) {
            PathData.Segment segment = data.getSegments().get(index);
            double[] source = segment.getCoordinates();
            switch (segment.getType()) {
                case MOVE_TO:
                    copyCoordinates(source, coords);
                    return SEG_MOVETO;
                case LINE_TO:
                    copyCoordinates(source, coords);
                    return SEG_LINETO;
                case QUAD_TO:
                    copyCoordinates(source, coords);
                    return SEG_QUADTO;
                case CUBIC_TO:
                    copyCoordinates(source, coords);
                    return SEG_CUBICTO;
                case CLOSE:
                    return SEG_CLOSE;
                default:
                    return SEG_CLOSE;
            }
        }

        private static void copyCoordinates(double[] source, double[] target) {
            System.arraycopy(source, 0, target, 0, Math.min(source.length, target.length));
        }
    }
}
