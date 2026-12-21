package com.himamis.retex.renderer.javafx.graphics;

import com.bingbaihanji.geo.common.awt.GAffineTransform;
import com.bingbaihanji.geo.common.awt.GPathIterator;
import com.bingbaihanji.geo.common.awt.GPoint2D;
import com.bingbaihanji.geo.common.awt.GRectangle;
import com.bingbaihanji.geo.common.awt.GRectangle2D;

/**
 * 双精度矩形实现: 纯 Java 数值运算, 不依赖 AWT 几何类.
 */
public class FxRectangle2D implements GRectangle {

    private double x;
    private double y;
    private double width;
    private double height;

    /**
     * 创建空矩形.
     */
    public FxRectangle2D() {
        this(0, 0, 0, 0);
    }

    /**
     * 创建矩形.
     *
     * @param x 左上角 x 坐标
     * @param y 左上角 y 坐标
     * @param width 宽度
     * @param height 高度
     */
    public FxRectangle2D(double x, double y, double width, double height) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
    }

    @Override
    public double getY() {
        return y;
    }

    @Override
    public double getX() {
        return x;
    }

    @Override
    public double getWidth() {
        return width;
    }

    @Override
    public double getHeight() {
        return height;
    }

    @Override
    public void setRect(double x, double y, double width, double height) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
    }

    @Override
    public void setFrame(double x, double y, double width, double height) {
        setRect(x, y, width, height);
    }

    @Override
    public void setBounds(int x, int y, int width, int height) {
        setRect(x, y, width, height);
    }

    @Override
    public void setLocation(int x, int y) {
        this.x = x;
        this.y = y;
    }

    @Override
    public void setBounds(GRectangle rectangle) {
        if (rectangle == null) {
            return;
        }
        setRect(rectangle.getX(), rectangle.getY(), rectangle.getWidth(), rectangle.getHeight());
    }

    @Override
    public void setSize(int width, int height) {
        this.width = width;
        this.height = height;
    }

    @Override
    public void add(GRectangle r) {
        if (r == null || r.getWidth() < 0 || r.getHeight() < 0) {
            return;
        }
        add(r.getX(), r.getY());
        add(r.getX() + r.getWidth(), r.getY() + r.getHeight());
    }

    @Override
    public void add(double px, double py) {
        if (width < 0 || height < 0) {
            x = px;
            y = py;
            width = 0;
            height = 0;
            return;
        }
        double minX = Math.min(x, px);
        double minY = Math.min(y, py);
        double maxX = Math.max(x + width, px);
        double maxY = Math.max(y + height, py);
        x = minX;
        y = minY;
        width = maxX - minX;
        height = maxY - minY;
    }

    @Override
    public boolean contains(GPoint2D p1) {
        return p1 != null && contains(p1.getX(), p1.getY());
    }

    @Override
    public boolean intersects(double minX, double minY, double lengthX, double lengthY) {
        return intersectsBounds(minX, minY, minX + lengthX, minY + lengthY);
    }

    @Override
    public boolean intersects(GRectangle2D viewRect) {
        if (viewRect == null) {
            return false;
        }
        return intersectsBounds(
                viewRect.getX(),
                viewRect.getY(),
                viewRect.getX() + viewRect.getWidth(),
                viewRect.getY() + viewRect.getHeight());
    }

    @Override
    public GRectangle2D createIntersection(GRectangle2D r) {
        if (r == null) {
            return new FxRectangle2D();
        }
        double minX = Math.max(Math.min(x, x + width), Math.min(r.getX(), r.getX() + r.getWidth()));
        double maxX = Math.min(Math.max(x, x + width), Math.max(r.getX(), r.getX() + r.getWidth()));
        double minY = Math.max(Math.min(y, y + height), Math.min(r.getY(), r.getY() + r.getHeight()));
        double maxY = Math.min(Math.max(y, y + height), Math.max(r.getY(), r.getY() + r.getHeight()));
        if (maxX <= minX || maxY <= minY) {
            return new FxRectangle2D(minX, minY, 0, 0);
        }
        return new FxRectangle2D(minX, minY, maxX - minX, maxY - minY);
    }

    @Override
    public double getMinX() {
        return Math.min(x, x + width);
    }

    @Override
    public double getMaxX() {
        return Math.max(x, x + width);
    }

    @Override
    public double getMinY() {
        return Math.min(y, y + height);
    }

    @Override
    public double getMaxY() {
        return Math.max(y, y + height);
    }

    @Override
    public boolean intersectsLine(double xc, double yc, double xe, double ye) {
        double minX = getMinX();
        double maxX = getMaxX();
        double minY = getMinY();
        double maxY = getMaxY();
        if ((xc >= minX && xc <= maxX && yc >= minY && yc <= maxY)
                || (xe >= minX && xe <= maxX && ye >= minY && ye <= maxY)) {
            return true;
        }
        double dx = xe - xc;
        double dy = ye - yc;
        double[] t = {0.0, 1.0};
        if (!clipTest(-dx, xc - minX, t) || !clipTest(dx, maxX - xc, t)) {
            return false;
        }
        if (!clipTest(-dy, yc - minY, t) || !clipTest(dy, maxY - yc, t)) {
            return false;
        }
        return t[0] <= t[1];
    }

    private static boolean clipTest(double p, double q, double[] t) {
        if (Math.abs(p) < 1e-12) {
            return q >= 0;
        }
        double r = q / p;
        if (p < 0) {
            if (r > t[1]) {
                return false;
            }
            if (r > t[0]) {
                t[0] = r;
            }
        } else {
            if (r < t[0]) {
                return false;
            }
            if (r < t[1]) {
                t[1] = r;
            }
        }
        return true;
    }

    @Override
    public boolean contains(int px, int py) {
        return contains((double) px, (double) py);
    }

    @Override
    public boolean contains(double px, double py) {
        double minX = getMinX();
        double maxX = getMaxX();
        double minY = getMinY();
        double maxY = getMaxY();
        return px >= minX && px < maxX && py >= minY && py < maxY;
    }

    @Override
    public boolean contains(GRectangle2D r) {
        if (r == null) {
            return false;
        }
        double minX = getMinX();
        double maxX = getMaxX();
        double minY = getMinY();
        double maxY = getMaxY();
        double rMinX = Math.min(r.getX(), r.getX() + r.getWidth());
        double rMaxX = Math.max(r.getX(), r.getX() + r.getWidth());
        double rMinY = Math.min(r.getY(), r.getY() + r.getHeight());
        double rMaxY = Math.max(r.getY(), r.getY() + r.getHeight());
        return rMinX >= minX && rMaxX <= maxX && rMinY >= minY && rMaxY <= maxY;
    }

    @Override
    public boolean intersects(int px, int py, int w, int h) {
        return intersects((double) px, (double) py, (double) w, (double) h);
    }

    @Override
    public GRectangle getBounds() {
        return new FxRectangle2D(x, y, width, height);
    }

    @Override
    public GRectangle2D getBounds2D() {
        return new FxRectangle2D(x, y, width, height);
    }

    @Override
    public GRectangle union(GRectangle r) {
        if (r == null) {
            return new FxRectangle2D(x, y, width, height);
        }
        FxRectangle2D result = new FxRectangle2D(x, y, width, height);
        result.add(r);
        return result;
    }

    @Override
    public GPathIterator getPathIterator(GAffineTransform affineTransform) {
        return new FxPathIterator(this, affineTransform);
    }

    private boolean intersectsBounds(double otherMinX, double otherMinY, double otherMaxX, double otherMaxY) {
        return getMinX() < otherMaxX && otherMinX < getMaxX()
                && getMinY() < otherMaxY && otherMinY < getMaxY();
    }

    /**
     * 矩形路径迭代器: 输出 MOVETO, 四条 LINETO 与 CLOSE.
     */
    private static final class FxPathIterator implements GPathIterator {

        private static final int SEGMENT_COUNT = 6;

        private final double[] xs;
        private final double[] ys;
        private int index;

        FxPathIterator(FxRectangle2D rectangle, GAffineTransform affineTransform) {
            double x0 = rectangle.getX();
            double y0 = rectangle.getY();
            double x1 = x0 + rectangle.getWidth();
            double y1 = y0 + rectangle.getHeight();
            double[] rawX = {x0, x1, x1, x0, x0, x0};
            double[] rawY = {y0, y0, y1, y1, y0, y0};
            xs = new double[SEGMENT_COUNT];
            ys = new double[SEGMENT_COUNT];
            if (affineTransform != null) {
                double[] source = new double[SEGMENT_COUNT * 2];
                double[] target = new double[SEGMENT_COUNT * 2];
                for (int i = 0; i < SEGMENT_COUNT; i++) {
                    source[i * 2] = rawX[i];
                    source[i * 2 + 1] = rawY[i];
                }
                affineTransform.transform(source, 0, target, 0, SEGMENT_COUNT);
                for (int i = 0; i < SEGMENT_COUNT; i++) {
                    xs[i] = target[i * 2];
                    ys[i] = target[i * 2 + 1];
                }
            } else {
                System.arraycopy(rawX, 0, xs, 0, SEGMENT_COUNT);
                System.arraycopy(rawY, 0, ys, 0, SEGMENT_COUNT);
            }
        }

        @Override
        public int getWindingRule() {
            return WIND_NON_ZERO;
        }

        @Override
        public boolean isDone() {
            return index >= SEGMENT_COUNT;
        }

        @Override
        public void next() {
            index++;
        }

        @Override
        public int currentSegment(double[] coords) {
            if (index == 0) {
                coords[0] = xs[0];
                coords[1] = ys[0];
                return SEG_MOVETO;
            }
            if (index < SEGMENT_COUNT - 1) {
                coords[0] = xs[index];
                coords[1] = ys[index];
                return SEG_LINETO;
            }
            return SEG_CLOSE;
        }
    }
}
