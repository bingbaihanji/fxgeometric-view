package com.bingbaihanji.gfv.export;

import java.util.List;

import com.bingbaihanji.geo.common.awt.GBasicStroke;
import com.bingbaihanji.geo.common.awt.GColor;
import com.bingbaihanji.geo.common.awt.GGraphics2D;
import com.bingbaihanji.geo.javafx.awt.GGeneralPathFx;

import com.himamis.retex.renderer.share.TeXIcon;
import com.himamis.retex.renderer.share.platform.graphics.HasForegroundColor;

/**
 * LaTeX 公式矢量输出入口: 先把 TeXIcon 绘制记录为路径操作, 记录成功后整体回放到矢量导出目标.
 * <p>
 * 记录失败时不写入目标, 由调用方回退到 PNG 图像渲染; 回放使用目标已有的 fill/draw(GShape)
 * 路径实现, 不嵌入图像, 并恢复目标原有颜色与描边状态.
 */
public final class GfvFormulaVectorRenderer {

    // 工具类禁止实例化
    private GfvFormulaVectorRenderer() {
    }

    /**
     * 尝试把公式以矢量路径回放到目标图形上下文.
     *
     * @param icon 已创建的公式图标
     * @param foregroundColor 公式前景色
     * @param target 矢量导出目标 (必须实现 {@link GfvVectorFormulaTarget})
     * @param x 公式在目标用户空间的 x 坐标
     * @param y 公式在目标用户空间的 y 坐标
     * @return 成功记录且回放返回 true; 记录失败或参数无效返回 false
     */
    public static boolean render(
            TeXIcon icon, GColor foregroundColor, GfvVectorFormulaTarget target, int x, int y) {
        if (icon == null || target == null) {
            return false;
        }
        GColor safeColor = foregroundColor == null ? GColor.BLACK : foregroundColor;
        GfvVectorFormulaGraphics recorder = new GfvVectorFormulaGraphics();
        try {
            HasForegroundColor foreground = () -> safeColor;
            icon.paintIcon(foreground, recorder, x, y);
        } catch (Throwable error) {
            // 记录阶段任何不支持操作或缺失字形都整体放弃矢量输出
            return false;
        }
        List<GfvVectorFormulaGraphics.Operation> operations = recorder.getOperations();
        if (operations.isEmpty()) {
            // 空公式没有可回放路径, 视为成功以减少无意义的图像嵌入
            return true;
        }
        GColor previousColor = target.getColor();
        GBasicStroke previousStroke = target.getStroke();
        try {
            for (GfvVectorFormulaGraphics.Operation operation : operations) {
                replay(operation, target);
            }
        } catch (Throwable error) {
            return false;
        } finally {
            if (previousColor != null) {
                target.setColor(previousColor);
            }
            if (previousStroke != null) {
                target.setStroke(previousStroke);
            }
        }
        return true;
    }

    // 回放单个操作到目标上下文
    private static void replay(
            GfvVectorFormulaGraphics.Operation operation, GGraphics2D target) {
        if (operation.getColor() != null) {
            target.setColor(operation.getColor());
        }
        GGeneralPathFx path = operation.getPath();
        if (path == null) {
            return;
        }
        switch (operation.getKind()) {
            case FILL:
                target.fill(path);
                break;
            case STROKE:
                if (operation.getStroke() != null) {
                    target.setStroke(operation.getStroke());
                }
                target.draw(path);
                break;
            default:
                break;
        }
    }
}
