package com.bingbaihanji.gfv.plugin.api;

import java.util.List;

/**
 * 插件访问 GeoFunVis 绘图构造的宿主 API.
 * <p>
 * 所有方法均可从任意线程调用, 宿主负责同步调度到 JavaFX 线程执行.
 */
public interface GfvDrawingApi {

    /**
     * 执行 GeoGebra 代数/几何命令, 支持多行输入.
     *
     * @param command 命令文本
     * @return 命令执行结果
     */
    GfvCommandResult evalCommand(String command);

    /**
     * 获取当前构造中的对象信息快照.
     *
     * @return 对象信息列表
     */
    List<GfvObjectInfo> listObjects();

    /**
     * 删除指定标签的对象.
     *
     * @param label 对象标签
     * @return 对象存在并删除成功返回 true
     */
    boolean deleteObject(String label);

    /**
     * 清空当前构造.
     */
    void clearConstruction();

    /**
     * 设置 2D 绘图区坐标范围.
     *
     * @param xmin x 最小值
     * @param xmax x 最大值
     * @param ymin y 最小值
     * @param ymax y 最大值
     */
    void setCoordSystem(double xmin, double xmax, double ymin, double ymax);

    /**
     * 设置坐标轴显示状态.
     *
     * @param xAxisVisible x 轴是否可见
     * @param yAxisVisible y 轴是否可见
     */
    void setAxesVisible(boolean xAxisVisible, boolean yAxisVisible);

    /**
     * 设置网格显示状态.
     *
     * @param visible 是否显示网格
     */
    void setGridVisible(boolean visible);

    /**
     * 将当前 2D 绘图区导出为 PNG 并返回原始 Base64 文本.
     *
     * @param scale 导出缩放倍率
     * @return PNG 原始 Base64 文本, 不含 data URI 前缀
     */
    String exportPngBase64(double scale);
}
