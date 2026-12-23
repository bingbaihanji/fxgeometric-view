package com.bingbaihanji.gfv.export;

import com.bingbaihanji.geo.common.awt.GBasicStroke;
import com.bingbaihanji.geo.common.awt.GGraphics2D;

/**
 * 支持 LaTeX 公式矢量路径回放的矢量导出目标标记接口.
 * <p>
 * 仅由 {@link GfvSvgGraphics2D} 与 {@link GfvPdfGraphics2D} 实现; 公式渲染在目标实现该接口时
 * 优先输出矢量路径, 避免 SVG/PDF 中嵌入公式位图.
 */
public interface GfvVectorFormulaTarget extends GGraphics2D {

    /**
     * 获取当前描边状态, 供公式矢量回放前保存并在回放后恢复目标上下文状态.
     *
     * @return 当前描边
     */
    GBasicStroke getStroke();
}
