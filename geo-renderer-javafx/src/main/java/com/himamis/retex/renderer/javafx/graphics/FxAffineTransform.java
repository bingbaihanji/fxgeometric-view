package com.himamis.retex.renderer.javafx.graphics;

import com.bingbaihanji.geo.common.awt.GAffineTransform;
import com.bingbaihanji.geo.common.awt.GPoint2D;
import com.bingbaihanji.geo.common.awt.GShape;

/**
 * 仿射变换实现: 采用与 AWT AffineTransform 相同的矩阵布局, 仅做纯数值计算.
 */
public class FxAffineTransform implements GAffineTransform {

    private static final double EPSILON = 1e-12;

    private double m00;
    private double m01;
    private double m02;
    private double m10;
    private double m11;
    private double m12;

    /**
     * 创建单位变换.
     */
    public FxAffineTransform() {
        setToIdentity();
    }

    /**
     * 按矩阵元素创建变换.
     *
     * @param m00 x 缩放
     * @param m10 y 切变
     * @param m01 x 切变
     * @param m11 y 缩放
     * @param m02 x 平移
     * @param m12 y 平移
     */
    public FxAffineTransform(
            double m00, double m10, double m01, double m11, double m02, double m12) {
        this.m00 = m00;
        this.m10 = m10;
        this.m01 = m01;
        this.m11 = m11;
        this.m02 = m02;
        this.m12 = m12;
    }

    private void setToIdentity() {
        m00 = 1.0;
        m01 = 0.0;
        m02 = 0.0;
        m10 = 0.0;
        m11 = 1.0;
        m12 = 0.0;
    }

    @Override
    public void setTransform(GAffineTransform tx) {
        if (tx == null) {
            return;
        }
        if (tx instanceof FxAffineTransform other) {
            m00 = other.m00;
            m01 = other.m01;
            m02 = other.m02;
            m10 = other.m10;
            m11 = other.m11;
            m12 = other.m12;
            return;
        }
        m00 = tx.getScaleX();
        m10 = tx.getShearY();
        m01 = tx.getShearX();
        m11 = tx.getScaleY();
        m02 = tx.getTranslateX();
        m12 = tx.getTranslateY();
    }

    @Override
    public void setTransform(
            double m00, double m10, double m01, double m11, double m02, double m12) {
        this.m00 = m00;
        this.m10 = m10;
        this.m01 = m01;
        this.m11 = m11;
        this.m02 = m02;
        this.m12 = m12;
    }

    @Override
    public void concatenate(GAffineTransform tx) {
        if (tx == null) {
            return;
        }
        double t00 = tx.getScaleX();
        double t10 = tx.getShearY();
        double t01 = tx.getShearX();
        double t11 = tx.getScaleY();
        double t02 = tx.getTranslateX();
        double t12 = tx.getTranslateY();
        double n00 = m00 * t00 + m01 * t10;
        double n01 = m00 * t01 + m01 * t11;
        double n02 = m00 * t02 + m01 * t12 + m02;
        double n10 = m10 * t00 + m11 * t10;
        double n11 = m10 * t01 + m11 * t11;
        double n12 = m10 * t02 + m11 * t12 + m12;
        m00 = n00;
        m01 = n01;
        m02 = n02;
        m10 = n10;
        m11 = n11;
        m12 = n12;
    }

    @Override
    public double getScaleX() {
        return m00;
    }

    @Override
    public double getScaleY() {
        return m11;
    }

    @Override
    public double getShearX() {
        return m01;
    }

    @Override
    public double getShearY() {
        return m10;
    }

    @Override
    public double getTranslateX() {
        return m02;
    }

    @Override
    public double getTranslateY() {
        return m12;
    }

    @Override
    public GShape createTransformedShape(GShape pSrc) {
        if (pSrc == null) {
            return null;
        }
        return new PathShapeFx(PathData.fromShape(pSrc).transformed(this));
    }

    @Override
    public GPoint2D transform(GPoint2D src, GPoint2D dest) {
        if (src == null) {
            return null;
        }
        double x = m00 * src.getX() + m01 * src.getY() + m02;
        double y = m10 * src.getX() + m11 * src.getY() + m12;
        if (dest == null) {
            return new GPoint2D(x, y);
        }
        dest.setLocation(x, y);
        return dest;
    }

    @Override
    public void transform(
            double[] srcCoordinates,
            int srcOffset,
            double[] destCoordinates,
            int destOffset,
            int nPoints) {
        if (srcCoordinates == null || destCoordinates == null) {
            return;
        }
        for (int i = 0; i < nPoints; i++) {
            double x = srcCoordinates[srcOffset + i * 2];
            double y = srcCoordinates[srcOffset + i * 2 + 1];
            destCoordinates[destOffset + i * 2] = m00 * x + m01 * y + m02;
            destCoordinates[destOffset + i * 2 + 1] = m10 * x + m11 * y + m12;
        }
    }

    /**
     * 变换单个点并写入结果数组.
     *
     * @param x 输入 x
     * @param y 输入 y
     * @param out 输出数组, 至少两个元素
     */
    void transformPoint(double x, double y, double[] out) {
        out[0] = m00 * x + m01 * y + m02;
        out[1] = m10 * x + m11 * y + m12;
    }

    @Override
    public GAffineTransform createInverse() throws Exception {
        double det = m00 * m11 - m01 * m10;
        if (Math.abs(det) < EPSILON) {
            throw new Exception("变换矩阵不可逆");
        }
        double n00 = m11 / det;
        double n01 = -m01 / det;
        double n02 = (m01 * m12 - m11 * m02) / det;
        double n10 = -m10 / det;
        double n11 = m00 / det;
        double n12 = (m10 * m02 - m00 * m12) / det;
        return new FxAffineTransform(n00, n10, n01, n11, n02, n12);
    }

    @Override
    public void scale(double sx, double sy) {
        m00 *= sx;
        m01 *= sy;
        m10 *= sx;
        m11 *= sy;
    }

    @Override
    public void translate(double tx, double ty) {
        m02 += m00 * tx + m01 * ty;
        m12 += m10 * tx + m11 * ty;
    }

    @Override
    public void rotate(double theta) {
        double cos = Math.cos(theta);
        double sin = Math.sin(theta);
        double n00 = m00 * cos + m01 * sin;
        double n01 = -m00 * sin + m01 * cos;
        double n10 = m10 * cos + m11 * sin;
        double n11 = -m10 * sin + m11 * cos;
        m00 = n00;
        m01 = n01;
        m10 = n10;
        m11 = n11;
    }

    @Override
    public void rotate(double theta, double x, double y) {
        translate(x, y);
        rotate(theta);
        translate(-x, -y);
    }

    @Override
    public boolean isIdentity() {
        return m00 == 1.0 && m01 == 0.0 && m02 == 0.0 && m10 == 0.0 && m11 == 1.0 && m12 == 0.0;
    }

    @Override
    public void setToTranslation(double tx, double ty) {
        m00 = 1.0;
        m01 = 0.0;
        m02 = tx;
        m10 = 0.0;
        m11 = 1.0;
        m12 = ty;
    }

    @Override
    public void setToScale(double sx, double sy) {
        m00 = sx;
        m01 = 0.0;
        m02 = 0.0;
        m10 = 0.0;
        m11 = sy;
        m12 = 0.0;
    }

    @Override
    public void getMatrix(double[] flatmatrix) {
        if (flatmatrix == null) {
            return;
        }
        if (flatmatrix.length >= 2) {
            flatmatrix[0] = m00;
            flatmatrix[1] = m10;
        }
        if (flatmatrix.length >= 4) {
            flatmatrix[2] = m01;
            flatmatrix[3] = m11;
        }
        if (flatmatrix.length >= 6) {
            flatmatrix[4] = m02;
            flatmatrix[5] = m12;
        }
    }

    @Override
    public void setToRotation(double theta) {
        double cos = Math.cos(theta);
        double sin = Math.sin(theta);
        m00 = cos;
        m01 = -sin;
        m02 = 0.0;
        m10 = sin;
        m11 = cos;
        m12 = 0.0;
    }

    @Override
    public void setToRotation(double theta, double anchorx, double anchory) {
        setToTranslation(anchorx, anchory);
        rotate(theta);
        translate(-anchorx, -anchory);
    }

    @Override
    public GAffineTransform duplicate() {
        return copy();
    }

    /**
     * @return 当前变换的副本
     */
    public FxAffineTransform copy() {
        return new FxAffineTransform(m00, m10, m01, m11, m02, m12);
    }

    @Override
    public String toString() {
        return "FxAffineTransform[" + m00 + ", " + m01 + ", " + m02 + ", "
                + m10 + ", " + m11 + ", " + m12 + "]";
    }
}
