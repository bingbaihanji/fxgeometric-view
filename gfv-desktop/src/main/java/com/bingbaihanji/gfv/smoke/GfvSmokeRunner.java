package com.bingbaihanji.gfv.smoke;

import java.io.File;

import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.GfvFrame;

import javafx.application.Platform;

/**
 * GFV 无人工干预冒烟测试执行器 (由 {@code --smokeTest=<input.ggb>} 触发).
 * <p>
 * 创建共享上下文后依次调用界面/基础交互, 多语言/偏好, 扩展视图, 2D/3D 导出,
 * 3D 绘图区与 M6 收尾检查, 最后打印 {@code GFV_SMOKE loaded=...} 汇总行以及
 * {@code GFV_SMOKE_OK} 或 {@code GFV_SMOKE_FAIL} 并退出应用.
 */
public final class GfvSmokeRunner {

    private final GfvApp app;
    private final GfvFrame frame;
    private final File input;

    /**
     * 构造冒烟执行器.
     *
     * @param app 应用
     * @param frame 主窗口
     * @param input 冒烟输入 .ggb 文件
     */
    public GfvSmokeRunner(GfvApp app, GfvFrame frame, File input) {
        this.app = app;
        this.frame = frame;
        this.input = input;
    }

    /**
     * 在 JavaFX 线程启动完整冒烟测试流程.
     */
    public void run() {
        Platform.runLater(() -> {
            GfvSmokeContext ctx = new GfvSmokeContext(app, frame, input,
                    System.out::println);
            ctx.loadInput();
            GfvSmokeUiChecks uiChecks = new GfvSmokeUiChecks(ctx);
            GfvSmokeI18nChecks i18nChecks = new GfvSmokeI18nChecks(ctx);
            GfvSmokeExportChecks exportChecks = new GfvSmokeExportChecks(ctx);
            GfvSmokeViewChecks viewChecks = new GfvSmokeViewChecks(ctx);
            GfvSmoke3DChecks checks3d = new GfvSmoke3DChecks(ctx);

            try {
                uiChecks.runBasicChecks();
            } catch (Throwable t) {
                t.printStackTrace();
            }

            ctx.saved = app.saveFile(ctx.out);
            try {
                uiChecks.runInputHelpAndToolsChecks();
                i18nChecks.runLanguageAndPreferencesChecks();
                viewChecks.runSpreadsheetCheck();
                viewChecks.runConstructionProtocolCheck();
                viewChecks.runCasCheck();
                viewChecks.runProbabilityCheck();
                viewChecks.runDataAnalysisCheck();
                viewChecks.runVirtualKeyboardCheck();
                viewChecks.runScriptCheck();
                exportChecks.run2DExportChecks();
                viewChecks.runMouseDrawCheck();
                i18nChecks.runViewLanguageSwitchCheck();
                checks3d.runRenderAndRoundtripCheck();
                checks3d.runCompatibilityExportCheck();
                try {
                    uiChecks.runM6MenuAboutPrintChecks();
                    boolean settingsDialogOpened = checks3d.runSettingsCheck();
                    if (settingsDialogOpened) {
                        exportChecks.runStlExportCheck(checks3d.getExportView());
                        exportChecks.runColladaExportCheck(checks3d.getExportView());
                        exportChecks.runTexExportCheck();
                    }
                    viewChecks.runImageAndThumbnailCheck(checks3d.getExport2dView());
                    uiChecks.runNewWindowCheck();
                } catch (Throwable t) {
                    t.printStackTrace();
                }
            } catch (Throwable t) {
                t.printStackTrace();
            }

            System.out.println("GFV_SMOKE loaded=" + ctx.loaded
                    + " objects=" + ctx.objectCount
                    + " painted=" + ctx.painted + " saved=" + ctx.saved
                    + " menus=" + ctx.menuCount
                    + " tools=" + ctx.toolCount + " algebraRows=" + ctx.algebraRows
                    + " command=" + ctx.commandOk + " undo=" + ctx.undoOk
                    + " redo=" + ctx.redoOk
                    + " mode=" + ctx.modeOk + " popup=" + ctx.popupOk
                    + " props=" + ctx.propsOk + " settings=" + ctx.settingsOk
                    + " advanced=" + ctx.advancedOk
                    + " layout=" + ctx.layoutOk + " defaults=" + ctx.defaultsOk
                    + " algebraSettings=" + ctx.algebraSettingsOk
                    + " inputDialog=" + ctx.inputDialogOk
                    + " language=" + ctx.languageOk
                    + " prefs=" + ctx.prefsOk
                    + " sheet=" + ctx.sheetOk + " consprot=" + ctx.consprotOk
                    + " cas=" + ctx.casOk
                    + " prob=" + ctx.probOk + " stats=" + ctx.statsOk
                    + " script=" + ctx.scriptOk
                    + " keyboard=" + ctx.keyboardOk + " export=" + ctx.exportOk
                    + " draw=" + ctx.drawOk
                    + " viewLang=" + ctx.viewLangOk + " slider=" + ctx.sliderOk
                    + " help=" + ctx.helpOk
                    + " view3d=" + ctx.view3dOk + " pick3d=" + ctx.pick3dOk
                    + " save3d=" + ctx.save3dOk
                    + " reload3d=" + ctx.reload3dOk
                    + " export2d=" + ctx.export2dCompatOk
                    + " export3d=" + ctx.export3dCompatOk
                    + " exportText=" + ctx.exportTextOk
                    + " about=" + ctx.aboutOk + " printDialog=" + ctx.printDialogOk
                    + " helpMenu=" + ctx.helpMenuOk + " image=" + ctx.imageOk
                    + " thumb=" + ctx.thumbnailOk
                    + " newWindow=" + ctx.newWindowOk
                    + " settings3d=" + ctx.settings3dOk
                    + " stl=" + ctx.stlOk + " tex=" + ctx.texOk
                    + " probXml=" + ctx.probXmlOk
                    + " mathField=" + ctx.mathFieldOk + " tools=" + ctx.toolsOk
                    + " stylebar=" + ctx.stylebarOk + " collada=" + ctx.colladaOk
                    + " out=" + ctx.out.getAbsolutePath());
            boolean ok = ctx.isOk();
            System.out.println(ok ? "GFV_SMOKE_OK" : "GFV_SMOKE_FAIL");
            Platform.exit();
        });
    }
}
