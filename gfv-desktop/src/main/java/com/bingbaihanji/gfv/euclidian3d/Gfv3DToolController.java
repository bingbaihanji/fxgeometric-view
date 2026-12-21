package com.bingbaihanji.gfv.euclidian3d;

import java.util.ArrayList;
import java.util.List;

/**
 * 3D 交互构造工具控制器: 管理点/线段/直线/平面/球的点击序列与命令派发.
 */
final class Gfv3DToolController {

    /**
     * 3D 工具类型.
     */
    enum Tool {
        NONE(0),
        POINT(1),
        SEGMENT(2),
        LINE(2),
        PLANE(3),
        SPHERE(2);

        // 完成构造需要的点数
        final int requiredPoints;

        // 构造工具类型
        Tool(int requiredPoints) {
            this.requiredPoints = requiredPoints;
        }
    }

    /**
     * 工具执行上下文 (由视图提供内核调用).
     */
    interface Context {

        /**
         * 在 xOy 平面坐标处创建点并返回标签.
         *
         * @param x GeoGebra x
         * @param y GeoGebra y
         * @return 新建对象标签, 失败返回 null
         */
        String createPoint(double x, double y);

        /**
         * 执行 3D 构造命令.
         *
         * @param command 命令文本
         */
        void executeCommand(String command);
    }

    // 内核调用上下文
    private final Context context;
    // 当前工具已选中的点标签
    private final List<String> points = new ArrayList<>();
    // 当前激活工具
    private Tool activeTool = Tool.NONE;

    /**
     * 构造 3D 工具控制器.
     *
     * @param context 内核调用上下文
     */
    Gfv3DToolController(Context context) {
        this.context = context;
    }

    /**
     * 切换当前工具并清空已选点.
     *
     * @param tool 工具类型, null 表示不激活工具
     */
    void setTool(Tool tool) {
        activeTool = tool == null ? Tool.NONE : tool;
        points.clear();
    }

    /**
     * @return 当前激活工具
     */
    Tool getActiveTool() {
        return activeTool;
    }

    /**
     * @return 是否有工具处于激活状态
     */
    boolean isActive() {
        return activeTool != Tool.NONE;
    }

    /**
     * 取消当前构造序列 (保留工具激活状态).
     */
    void cancelPending() {
        points.clear();
    }

    /**
     * @return 当前已选中的点数
     */
    int getPendingPointCount() {
        return points.size();
    }

    /**
     * 处理一次点击: 优先复用拾取到的已有点, 否则在落点创建新点.
     *
     * @param gx 落点 GeoGebra x
     * @param gy 落点 GeoGebra y
     * @param existingPointLabel 拾取到的已有点标签, 无则 null
     * @return 是否消费了本次点击
     */
    boolean handleClick(double gx, double gy, String existingPointLabel) {
        if (!isActive()) {
            return false;
        }
        boolean hasExisting = existingPointLabel != null && !existingPointLabel.isEmpty();
        if (activeTool == Tool.POINT) {
            // 点工具点击已有点时不重复创建
            if (hasExisting) {
                return true;
            }
            return context.createPoint(gx, gy) != null;
        }
        String label = hasExisting ? existingPointLabel : context.createPoint(gx, gy);
        if (label == null) {
            // 创建失败时放弃本次序列
            points.clear();
            return true;
        }
        if (!points.contains(label)) {
            points.add(label);
        }
        if (points.size() >= activeTool.requiredPoints) {
            String command = buildCommand();
            points.clear();
            if (command != null) {
                context.executeCommand(command);
            }
        }
        return true;
    }

    /**
     * 按当前工具与已选点生成构造命令.
     *
     * @return 命令文本, 无对应命令返回 null
     */
    private String buildCommand() {
        switch (activeTool) {
            case SEGMENT:
                return "Segment(" + points.get(0) + "," + points.get(1) + ")";
            case LINE:
                return "Line(" + points.get(0) + "," + points.get(1) + ")";
            case PLANE:
                return "Plane(" + points.get(0) + "," + points.get(1) + "," + points.get(2) + ")";
            case SPHERE:
                return "Sphere(" + points.get(0) + "," + points.get(1) + ")";
            default:
                return null;
        }
    }
}
