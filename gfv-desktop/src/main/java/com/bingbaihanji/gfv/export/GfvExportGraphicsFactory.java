package com.bingbaihanji.gfv.export;

import com.bingbaihanji.geo.common.awt.GShape;
import com.bingbaihanji.geo.common.export.pstricks.ExportGraphicsFactory;
import com.bingbaihanji.geo.common.export.pstricks.GeoGebraExport;
import com.bingbaihanji.geo.common.kernel.arithmetic.FunctionalNVar;
import com.bingbaihanji.geo.common.kernel.arithmetic.Inequality;
import com.bingbaihanji.geo.javafx.awt.GGraphics2DFx;

import javafx.scene.canvas.Canvas;

/**
 * GFV 的 PSTricks/PGF 导出图形工厂: 不等式填充直接委托公共导出器生成矢量代码.
 */
public final class GfvExportGraphicsFactory implements ExportGraphicsFactory {

    @Override
    public GGraphics2DFx createGraphics(FunctionalNVar ef, Inequality inequality,
            GeoGebraExport export) {
        return new GfvExportGraphics(ef, inequality, export);
    }

    /**
     * 仅覆盖 fill 的导出图形上下文, 其他绘制方法由辅助 JavaFX 画布吸收.
     */
    private static final class GfvExportGraphics extends GGraphics2DFx {

        // 当前不等式
        private final Inequality inequality;
        // 当前函数
        private final FunctionalNVar function;
        // 所属导出器
        private final GeoGebraExport exporter;

        /**
         * 构造导出图形上下文.
         *
         * @param function 函数
         * @param inequality 不等式
         * @param exporter 导出器
         */
        private GfvExportGraphics(FunctionalNVar function, Inequality inequality,
                GeoGebraExport exporter) {
            super(new Canvas(1, 1).getGraphicsContext2D(), null);
            this.function = function;
            this.inequality = inequality;
            this.exporter = exporter;
        }

        @Override
        public void fill(GShape shape) {
            exporter.fillIneq(shape, inequality, function);
        }
    }
}
