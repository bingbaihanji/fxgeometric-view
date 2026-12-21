package com.bingbaihanji.gfv.smoke;

import java.io.File;
import java.nio.file.Files;

import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.GfvFrame;
import com.bingbaihanji.gfv.GfvPreferences;
import com.bingbaihanji.gfv.gui.GfvGuiManager;
import com.bingbaihanji.gfv.i18n.I18nUtil;

/**
 * GFV 冒烟测试的多语言与偏好设置检查.
 * <p>
 * 覆盖中英文切换, 偏好设置保存与加载往返, 以及扩展视图打开状态下的页签标题与
 * 状态栏文案刷新检查.
 */
final class GfvSmokeI18nChecks {

    private final GfvSmokeContext ctx;
    private final GfvApp app;
    private final GfvFrame frame;
    private final GfvGuiManager gui;
    private final File input;

    /**
     * 构造多语言与偏好检查器.
     *
     * @param ctx 冒烟共享上下文
     */
    GfvSmokeI18nChecks(GfvSmokeContext ctx) {
        this.ctx = ctx;
        this.app = ctx.app;
        this.frame = ctx.frame;
        this.gui = ctx.gui;
        this.input = ctx.input;
    }

    /**
     * 执行多语言切换与偏好设置保存/加载往返检查.
     */
    void runLanguageAndPreferencesChecks() {
        // 多语言切换与偏好设置往返
        app.setLanguage("zh-CN");
        boolean langToZh = ctx.loaded && "文件".equals(app.getLocalization().getMenu("File"))
                && gui.getGfvMenuBar().getMenus().size() == 7;
        boolean prefsSaved = GfvPreferences.save(app);
        boolean prefsFilesExist = Files.exists(GfvPreferences.getPreferencesXmlFile())
                && Files.exists(GfvPreferences.getPropertiesFile());
        app.setLanguage("en");
        boolean backEn = "File".equals(app.getLocalization().getMenu("File"))
                && "Ready".equals(I18nUtil.getString("status.ready"));
        ctx.languageOk = ctx.defaultZh && langToZh && backEn;
        boolean prefsLoaded = GfvPreferences.load(app);
        boolean langRestored = app.getLocalization().getLanguageTag().startsWith("zh");
        ctx.prefsOk = prefsSaved && prefsFilesExist && prefsLoaded && langRestored;
        app.setLanguage("en");
    }

    /**
     * 执行扩展视图打开状态下切换语言与页签标题刷新检查.
     *
     * @throws Exception 快照保存失败
     */
    void runViewLanguageSwitchCheck() throws Exception {
        // 扩展视图打开状态下切换语言, 校验页签标题刷新与文案更新不抛异常
        gui.setShowView(true, GfvApp.VIEW_SPREADSHEET);
        gui.setShowView(true, GfvApp.VIEW_CONSTRUCTION_PROTOCOL);
        gui.setShowView(true, GfvApp.VIEW_CAS);
        gui.setShowView(true, GfvApp.VIEW_PROBABILITY_CALCULATOR);
        gui.setShowView(true, GfvApp.VIEW_DATA_ANALYSIS);
        gui.setShowView(true, GfvApp.VIEW_EUCLIDIAN3D);
        app.setLanguage("zh-CN");
        frame.getRoot().applyCss();
        frame.getRoot().layout();
        ctx.viewLangOk = "数据区".equals(
                gui.getGfvLayout().getExtraViewTitle(GfvApp.VIEW_SPREADSHEET))
                && "作图过程".equals(gui.getGfvLayout()
                        .getExtraViewTitle(GfvApp.VIEW_CONSTRUCTION_PROTOCOL))
                && "CAS 计算器".equals(
                        gui.getGfvLayout().getExtraViewTitle(GfvApp.VIEW_CAS))
                && "概率计算器".equals(gui.getGfvLayout()
                        .getExtraViewTitle(GfvApp.VIEW_PROBABILITY_CALCULATOR))
                && "数据分析".equals(gui.getGfvLayout()
                        .getExtraViewTitle(GfvApp.VIEW_DATA_ANALYSIS))
                && "3D绘图区".equals(gui.getGfvLayout()
                        .getExtraViewTitle(GfvApp.VIEW_EUCLIDIAN3D))
                && "就绪".equals(gui.getGfvLayout().getStatusLabel().getText());
        File i18nPng = new File(input.getAbsolutePath() + ".i18n-window.png");
        ctx.saveSceneSnapshot(frame.getScene(), i18nPng);
        ctx.log("GFV_SMOKE_I18N_PNG " + i18nPng.getAbsolutePath());
        app.setLanguage("en");
    }
}
