package com.himamis.retex.renderer.javafx;

import java.util.logging.Level;
import java.util.logging.Logger;

import com.bingbaihanji.geo.common.awt.GColor;

import com.himamis.retex.renderer.javafx.graphics.ImageFx;
import com.himamis.retex.renderer.share.TeXIcon;
import com.himamis.retex.renderer.share.platform.graphics.Graphics2DInterface;
import com.himamis.retex.renderer.share.platform.graphics.HasForegroundColor;
import com.himamis.retex.renderer.share.platform.graphics.Image;

import javafx.scene.image.WritableImage;

/**
 * JavaFX 公式图标绘制辅助类: 将 TeXIcon 绘制到 JavaFX Canvas 并输出 WritableImage.
 */
public final class IconHelperFx {

    private static final Logger LOGGER = Logger.getLogger(IconHelperFx.class.getName());

    private IconHelperFx() {
    }

    /**
     * 按图标自身尺寸渲染 TeXIcon 为离屏图像.
     *
     * @param icon TeXIcon
     * @param foregroundColor 前景色, 可为 null 表示使用图标自身颜色
     * @return ImageFx, 工具包不可用或失败时返回同尺寸空图
     */
    public static ImageFx renderIcon(TeXIcon icon, GColor foregroundColor) {
        if (icon == null) {
            return new ImageFx(1, 1, Image.TYPE_INT_ARGB);
        }
        return renderIcon(icon, foregroundColor, icon.getIconWidth(), icon.getIconHeight());
    }

    /**
     * 渲染 TeXIcon 为指定尺寸的离屏图像.
     *
     * @param icon TeXIcon
     * @param foregroundColor 前景色, 可为 null 表示使用图标自身颜色
     * @param width 图像宽度
     * @param height 图像高度
     * @return ImageFx, 工具包不可用或失败时返回同尺寸空图
     */
    public static ImageFx renderIcon(TeXIcon icon, GColor foregroundColor, int width, int height) {
        int safeWidth = Math.max(1, width);
        int safeHeight = Math.max(1, height);
        if (icon == null) {
            return new ImageFx(safeWidth, safeHeight, Image.TYPE_INT_ARGB);
        }
        ImageFx result = FxPlatform.callOnFx(
                () -> renderIconOnFx(icon, foregroundColor, safeWidth, safeHeight), null);
        if (result == null) {
            LOGGER.fine("JavaFX 公式渲染失败或超时, 返回降级空图");
            return new ImageFx(safeWidth, safeHeight, Image.TYPE_INT_ARGB);
        }
        return result;
    }

    /**
     * 渲染 TeXIcon 并返回 JavaFX WritableImage.
     *
     * @param icon TeXIcon
     * @param foregroundColor 前景色
     * @return WritableImage 快照
     */
    public static WritableImage renderIconImage(TeXIcon icon, GColor foregroundColor) {
        return renderIcon(icon, foregroundColor).getWritableImage();
    }

    /**
     * 渲染 TeXIcon 为指定尺寸并返回 JavaFX WritableImage.
     *
     * @param icon TeXIcon
     * @param foregroundColor 前景色
     * @param width 图像宽度
     * @param height 图像高度
     * @return WritableImage 快照
     */
    public static WritableImage renderIconImage(
            TeXIcon icon, GColor foregroundColor, int width, int height) {
        return renderIcon(icon, foregroundColor, width, height).getWritableImage();
    }

    /**
     * 在当前图形上下文绘制 TeXIcon.
     *
     * @param icon TeXIcon
     * @param foregroundColor 前景色
     * @param graphics 目标图形上下文
     * @param x x 坐标
     * @param y y 坐标
     */
    public static void paintIcon(
            TeXIcon icon, GColor foregroundColor, Graphics2DInterface graphics, double x, double y) {
        if (icon == null || graphics == null) {
            return;
        }
        HasForegroundColor foreground = () -> foregroundColor;
        icon.paintIcon(foreground, graphics, x, y);
    }

    /**
     * 在 JavaFX 应用线程直接完成图标绘制并生成快照.
     *
     * @param icon TeXIcon
     * @param foregroundColor 前景色
     * @param width 图像宽度
     * @param height 图像高度
     * @return 已缓存快照的 ImageFx
     */
    private static ImageFx renderIconOnFx(
            TeXIcon icon, GColor foregroundColor, int width, int height) {
        ImageFx image = new ImageFx(width, height, Image.TYPE_INT_ARGB);
        Graphics2DInterface graphics = image.createGraphics2D();
        try {
            HasForegroundColor foreground = () -> foregroundColor;
            icon.paintIcon(foreground, graphics, 0, 0);
        } finally {
            graphics.dispose();
        }
        image.flushAndSnapshotOnFx();
        return image;
    }
}
