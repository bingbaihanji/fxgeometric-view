package com.bingbaihanji.gfv.plugin.api;

import com.bingbaihanji.sunsen.api.annotation.ExtensionPoint;
import javafx.scene.Node;

/**
 * GFV 插件视图扩展点.
 * <p>
 * 插件声明一个唯一视图标识并提供 JavaFX 内容节点, 宿主通过 {@link GfvHostApi#showView(String)} 打开视图.
 * 视图内容节点在首次打开时创建并缓存, 重复打开复用同一个节点.
 */
@ExtensionPoint(id = "gfv.view", description = "为 GFV 提供可打开的自定义视图")
public interface GfvViewExtension {

    /**
     * 获取视图唯一标识, 用于 {@link GfvHostApi#showView(String)} 查找.
     *
     * @return 视图标识
     */
    String getViewId();

    /**
     * 获取视图标题, 用于页签或窗口标题.
     *
     * @return 视图标题
     */
    String getViewTitle();

    /**
     * 获取视图呈现方式, 默认停靠到主窗口扩展视图区.
     *
     * @return 呈现方式
     */
    default GfvViewPresentation getPresentation() {
        return GfvViewPresentation.EXTRA_TAB;
    }

    /**
     * 创建视图内容节点, 由宿主在 JavaFX 线程上调用.
     *
     * @param host 宿主能力入口
     * @return JavaFX 内容节点
     */
    Node createView(GfvHostApi host);
}
