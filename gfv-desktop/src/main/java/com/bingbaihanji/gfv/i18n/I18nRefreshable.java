package com.bingbaihanji.gfv.i18n;

/**
 * GFV 国际化可刷新组件接口, 参照原 FXGeometricView 的 I18nRefreshable.
 * 实现此接口的组件在语言切换后会自动收到回调, 用于刷新界面文案.
 */
@FunctionalInterface
public interface I18nRefreshable {

    /**
     * 语言切换后刷新组件上依赖国际化的文本.
     */
    void refreshI18n();
}
