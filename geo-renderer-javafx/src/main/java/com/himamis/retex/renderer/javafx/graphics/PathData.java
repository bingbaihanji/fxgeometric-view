package com.himamis.retex.renderer.javafx.graphics;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.bingbaihanji.geo.common.awt.GAffineTransform;
import com.bingbaihanji.geo.common.awt.GPathIterator;
import com.bingbaihanji.geo.common.awt.GShape;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.shape.FillRule;

/**
 * 不可变路径数据: 通过 GPathIterator 把跨平台形状转换为 JavaFX 路径命令, 支持变换与裁剪.
 */
final class PathData {

    /**
     * 路径段类型.
     */
    enum SegmentType {
        MOVE_TO,
        LINE_TO,
        QUAD_TO,
        CUBIC_TO,
        CLOSE
    }

    /**
     * 单个路径段, 坐标以不可变数组保存.
     */
    static final class Segment {

        private final SegmentType type;
        private final double[] coordinates;

        Segment(SegmentType type, double[] coordinates) {
            this.type = type;
            this.coordinates = coordinates;
        }

        SegmentType getType() {
            return type;
        }

        double[] getCoordinates() {
            return coordinates;
        }
    }

    private final List<Segment> segments;
    private final int windingRule;

    private PathData(List<Segment> segments, int windingRule) {
        this.segments = Collections.unmodifiableList(segments);
        this.windingRule = windingRule;
    }

    /**
     * 从跨平台形状读取路径数据.
     *
     * @param shape 跨平台形状
     * @return 路径数据, 形状为空时返回空路径
     */
    static PathData fromShape(GShape shape) {
        List<Segment> segments = new ArrayList<>();
        if (shape == null) {
            return new PathData(segments, GPathIterator.WIND_NON_ZERO);
        }
        GPathIterator iterator = shape.getPathIterator(null);
        int rule = iterator.getWindingRule();
        double[] coords = new double[6];
        while (!iterator.isDone()) {
            int type = iterator.currentSegment(coords);
            switch (type) {
                case GPathIterator.SEG_MOVETO:
                    segments.add(new Segment(SegmentType.MOVE_TO, new double[] {coords[0], coords[1]}));
                    break;
                case GPathIterator.SEG_LINETO:
                    segments.add(new Segment(SegmentType.LINE_TO, new double[] {coords[0], coords[1]}));
                    break;
                case GPathIterator.SEG_QUADTO:
                    segments.add(new Segment(
                            SegmentType.QUAD_TO, new double[] {coords[0], coords[1], coords[2], coords[3]}));
                    break;
                case GPathIterator.SEG_CUBICTO:
                    segments.add(new Segment(
                            SegmentType.CUBIC_TO,
                            new double[] {coords[0], coords[1], coords[2], coords[3], coords[4], coords[5]}));
                    break;
                case GPathIterator.SEG_CLOSE:
                    segments.add(new Segment(SegmentType.CLOSE, new double[0]));
                    break;
                default:
                    break;
            }
            iterator.next();
        }
        return new PathData(segments, rule);
    }

    /**
     * 用跨平台仿射变换生成新的路径数据.
     *
     * @param transform 仿射变换, 可为 null
     * @return 变换后的路径数据
     */
    PathData transformed(GAffineTransform transform) {
        if (transform == null || segments.isEmpty()) {
            return this;
        }
        List<Segment> result = new ArrayList<>(segments.size());
        for (Segment segment : segments) {
            double[] source = segment.getCoordinates();
            if (source.length == 0) {
                result.add(new Segment(segment.getType(), new double[0]));
                continue;
            }
            double[] target = new double[source.length];
            transform.transform(source, 0, target, 0, source.length / 2);
            result.add(new Segment(segment.getType(), target));
        }
        return new PathData(result, windingRule);
    }

    boolean isEmpty() {
        return segments.isEmpty();
    }

    int getWindingRule() {
        return windingRule;
    }

    List<Segment> getSegments() {
        return segments;
    }

    /**
     * 把路径命令追加到 JavaFX 图形上下文.
     *
     * @param graphics 图形上下文
     */
    void appendTo(GraphicsContext graphics) {
        for (Segment segment : segments) {
            double[] coords = segment.getCoordinates();
            switch (segment.getType()) {
                case MOVE_TO:
                    graphics.moveTo(coords[0], coords[1]);
                    break;
                case LINE_TO:
                    graphics.lineTo(coords[0], coords[1]);
                    break;
                case QUAD_TO:
                    graphics.quadraticCurveTo(coords[0], coords[1], coords[2], coords[3]);
                    break;
                case CUBIC_TO:
                    graphics.bezierCurveTo(
                            coords[0], coords[1], coords[2], coords[3], coords[4], coords[5]);
                    break;
                case CLOSE:
                    graphics.closePath();
                    break;
                default:
                    break;
            }
        }
    }

    /**
     * 获取与路径数据对应的 JavaFX 填充规则.
     *
     * @return 填充规则
     */
    FillRule getFillRule() {
        return windingRule == GPathIterator.WIND_EVEN_ODD ? FillRule.EVEN_ODD : FillRule.NON_ZERO;
    }
}
