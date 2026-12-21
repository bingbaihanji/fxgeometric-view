package com.bingbaihanji.geo.javafx.awt;

import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Point2D;

import com.bingbaihanji.geo.common.awt.GAffineTransform;
import com.bingbaihanji.geo.common.awt.GPoint2D;
import com.bingbaihanji.geo.common.awt.GShape;

import javafx.scene.transform.Affine;

/**
 * JavaFX 平台仿射变换实现：几何运算基于 {@link AffineTransform}，可转换为 JavaFX {@link Affine}。
 */
public class GAffineTransformFx implements GAffineTransform {

    private final AffineTransform impl;

    public GAffineTransformFx() {
        this.impl = new AffineTransform();
    }

    public GAffineTransformFx(AffineTransform impl) {
        this.impl = impl;
    }

    AffineTransform getImpl() {
        return impl;
    }

    /**
     * @param t 跨平台变换（可为 null）
     * @return 原生 AWT 变换
     */
    static AffineTransform getImpl(GAffineTransform t) {
        return t instanceof GAffineTransformFx ? ((GAffineTransformFx) t).impl : null;
    }

    /**
     * @return 等价的 JavaFX 变换
     */
    public Affine toFxAffine() {
        return new Affine(
                impl.getScaleX(), impl.getShearX(), 0, impl.getTranslateX(),
                impl.getShearY(), impl.getScaleY(), 0, impl.getTranslateY(),
                0, 0, 1, 0);
    }

    @Override
    public void setTransform(GAffineTransform tx) {
        this.impl.setTransform(getImpl(tx));
    }

    @Override
    public void setTransform(double m00, double m10, double m01, double m11, double m02, double m12) {
        this.impl.setTransform(m00, m10, m01, m11, m02, m12);
    }

    @Override
    public void concatenate(GAffineTransform tx) {
        this.impl.concatenate(getImpl(tx));
    }

    @Override
    public double getScaleX() {
        return impl.getScaleX();
    }

    @Override
    public double getScaleY() {
        return impl.getScaleY();
    }

    @Override
    public double getShearX() {
        return impl.getShearX();
    }

    @Override
    public double getShearY() {
        return impl.getShearY();
    }

    @Override
    public GShape createTransformedShape(GShape pSrc) {
        Shape shape = impl.createTransformedShape(GShapeFx.toAwtShape(pSrc));
        return new GShapeFx(shape);
    }

    @Override
    public GPoint2D transform(GPoint2D src, GPoint2D dest) {
        Point2D.Double result = new Point2D.Double();
        impl.transform(new Point2D.Double(src.getX(), src.getY()), result);
        if (dest != null) {
            dest.setLocation(result.getX(), result.getY());
            return dest;
        }
        return new GPoint2D(result.getX(), result.getY());
    }

    @Override
    public void transform(
            double[] srcCoordinates,
            int srcOffset,
            double[] destCoordinates,
            int destOffset,
            int nPoints) {
        impl.transform(srcCoordinates, srcOffset, destCoordinates, destOffset, nPoints);
    }

    @Override
    public GAffineTransform createInverse() throws Exception {
        return new GAffineTransformFx(impl.createInverse());
    }

    @Override
    public void scale(double sx, double sy) {
        impl.scale(sx, sy);
    }

    @Override
    public void translate(double tx, double ty) {
        impl.translate(tx, ty);
    }

    @Override
    public double getTranslateX() {
        return impl.getTranslateX();
    }

    @Override
    public double getTranslateY() {
        return impl.getTranslateY();
    }

    @Override
    public void rotate(double theta) {
        impl.rotate(theta);
    }

    @Override
    public boolean isIdentity() {
        return impl.isIdentity();
    }

    @Override
    public void setToTranslation(double tx, double ty) {
        impl.setToTranslation(tx, ty);
    }

    @Override
    public void setToScale(double sx, double sy) {
        impl.setToScale(sx, sy);
    }

    @Override
    public void getMatrix(double[] flatmatrix) {
        impl.getMatrix(flatmatrix);
    }

    @Override
    public void setToRotation(double theta) {
        impl.setToRotation(theta);
    }

    @Override
    public void setToRotation(double theta, double anchorx, double anchory) {
        impl.setToRotation(theta, anchorx, anchory);
    }

    @Override
    public GAffineTransform duplicate() {
        return new GAffineTransformFx(new AffineTransform(impl));
    }

    @Override
    public void rotate(double theta, double x, double y) {
        impl.rotate(theta, x, y);
    }
}
