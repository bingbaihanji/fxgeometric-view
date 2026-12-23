package com.bingbaihanji.gfv;

import java.io.File;
import java.io.FileInputStream;
import java.util.LinkedList;
import java.util.Locale;
import java.util.Map;

import com.bingbaihanji.geo.common.awt.AwtFactory;
import com.bingbaihanji.geo.common.awt.MyImage;
import com.bingbaihanji.geo.common.euclidian.DrawEquation;
import com.bingbaihanji.geo.common.euclidian.EuclidianController;
import com.bingbaihanji.geo.common.euclidian.EuclidianView;
import com.bingbaihanji.geo.common.euclidian.EuclidianViewInterfaceSlim;
import com.bingbaihanji.geo.common.geogebra3D.euclidianForPlane.EuclidianViewForPlaneCompanion;
import com.bingbaihanji.geo.common.gui.Layout;
import com.bingbaihanji.geo.common.jre.kernel.commands.CommandDispatcher3DJre;
import com.bingbaihanji.geo.common.io.XMLStringBuilder;
import com.bingbaihanji.geo.common.gui.view.algebra.AlgebraView;
import com.bingbaihanji.geo.common.jre.headless.AppCommon;
import com.bingbaihanji.geo.common.jre.headless.AppDI;
import com.bingbaihanji.geo.common.jre.headless.GgbAPIHeadless;
import com.bingbaihanji.geo.common.jre.headless.LocalizationCommon;
import com.bingbaihanji.geo.common.jre.headless.Utf8Control;
import com.bingbaihanji.geo.common.jre.io.MyXMLioJre;
import com.bingbaihanji.geo.common.kernel.Construction;
import com.bingbaihanji.geo.common.kernel.Kernel;
import com.bingbaihanji.geo.common.kernel.commands.CommandDispatcher;
import com.bingbaihanji.geo.common.main.App;
import com.bingbaihanji.geo.common.main.AppCompanion;
import com.bingbaihanji.geo.common.main.DialogManager;
import com.bingbaihanji.geo.common.main.GlobalKeyDispatcher;
import com.bingbaihanji.geo.common.main.GuiManagerInterface;
import com.bingbaihanji.geo.common.plugin.GgbAPI;
import com.bingbaihanji.geo.common.plugin.ScriptManager;
import com.bingbaihanji.geo.common.jre.main.LocalizationJre;
import com.bingbaihanji.geo.common.main.settings.AbstractSettings;
import com.bingbaihanji.geo.common.main.settings.EuclidianSettings;
import com.bingbaihanji.geo.common.main.settings.EuclidianSettings3D;
import com.bingbaihanji.geo.common.main.settings.LabelVisibility;
import com.bingbaihanji.geo.common.main.settings.SettingListener;
import com.bingbaihanji.geo.common.ownership.GlobalScope;
import com.bingbaihanji.geo.common.ownership.SuiteScope;
import com.bingbaihanji.geo.common.util.CopyPaste;
import com.bingbaihanji.geo.common.util.ImageManager;
import com.bingbaihanji.geo.common.util.debug.Log;
import com.bingbaihanji.geo.common.util.lang.Language;
import com.bingbaihanji.geo.javafx.awt.FxAwtFactory;
import com.bingbaihanji.geo.javafx.awt.MyImageFx;
import com.bingbaihanji.gfv.cas.GfvCASFactory;
import com.bingbaihanji.gfv.euclidian.DrawEquationFx;
import com.bingbaihanji.gfv.euclidian.EuclidianControllerFx;
import com.bingbaihanji.gfv.euclidian.EuclidianViewFx;
import com.bingbaihanji.gfv.export.GfvExportService;
import com.bingbaihanji.gfv.gui.GfvGuiManager;
import com.bingbaihanji.gfv.gui.GfvTooltips;
import com.bingbaihanji.gfv.gui.dialog.GfvDialogManager;
import com.bingbaihanji.gfv.i18n.I18nUtil;
import com.bingbaihanji.gfv.io.GFileHandler;
import com.bingbaihanji.gfv.io.GfvXmlio;
import com.bingbaihanji.gfv.main.GfvKeyDispatcher;
import com.bingbaihanji.gfv.script.GfvApiDelegate;
import com.bingbaihanji.gfv.script.GfvScriptManager;
import com.bingbaihanji.gfv.util.GfvCopyPaste;
import com.bingbaihanji.gfv.util.GfvFontManager;
import com.bingbaihanji.gfv.util.ImageManagerFx;

import javafx.application.HostServices;
import javafx.application.Platform;
import javafx.scene.image.Image;
import javafx.scene.image.WritableImage;

/**
 * GFV 桌面版应用对象（对照 GeoGebra desktop 的 AppD，基于 AppCommon 扩展）。
 * <p>
 * 提供 JavaFX 视图/控制器/绘图上下文/公式渲染/图片管理/.ggb 读写/GUI 管理器/快捷键分发等平台实现。
 */
public class GfvApp extends AppCommon implements AppDI {

    /** 默认界面语言: 简体中文. */
    private static final Locale DEFAULT_LOCALE = Locale.SIMPLIFIED_CHINESE;

    /** 默认窗口宽度. */
    public static final int DEFAULT_WINDOW_WIDTH = 1260;

    /** 默认窗口高度. */
    public static final int DEFAULT_WINDOW_HEIGHT = 920;

    /** 工具栏位置: 北(顶部). */
    public static final int TOOLBAR_POSITION_NORTH = 1;
    /** 工具栏位置: 东(右侧). */
    public static final int TOOLBAR_POSITION_EAST = 3;
    /** 工具栏位置: 南(底部). */
    public static final int TOOLBAR_POSITION_SOUTH = 5;
    /** 工具栏位置: 西(左侧). */
    public static final int TOOLBAR_POSITION_WEST = 7;
    /** 默认工具栏位置. */
    public static final int TOOLBAR_POSITION_DEFAULT = TOOLBAR_POSITION_NORTH;

    private DrawEquationFx drawEquation;
    private int activeViewId = App.VIEW_EUCLIDIAN;
    private ImageManagerFx imageManager;
    private GfvFontManager fontManager;
    private File currentFile;
    private GfvGuiManager guiManager;
    private GfvDialogManager dialogManager;
    private GfvCopyPaste copyPaste;
    private GfvKeyDispatcher keyDispatcher;
    private HostServices hostServices;
    private SuiteScope suiteScope;
    private GgbAPIHeadless ggbApi;
    // 工具提示自动隐藏秒数, 负数表示不自动隐藏.
    private int tooltipTimeout = 5;

    public GfvApp() {
        super(createLocalization(), new FxAwtFactory(), new GfvAppConfig());
        // 首次启动默认简体中文, 之后由偏好文件中的语言设置覆盖
        setLocale(DEFAULT_LOCALE);
        I18nUtil.switchLocale(DEFAULT_LOCALE);
        syncLocaleState();
        setCASFactory(new GfvCASFactory());
        suiteScope = GlobalScope.registerNewSuiteScope();
        suiteScope.registerApp(this);
        useFullGui = true;
        setUndoActive(true);
        initGuiManager();
        startGeoScriptRunner();
    }

    @Override
    public GgbAPI getGgbApi() {
        if (ggbApi == null) {
            ggbApi = new GgbAPIHeadless(this);
            ggbApi.setImageExporter(new GfvApiDelegate(this));
        }
        return ggbApi;
    }

    @Override
    public ScriptManager newScriptManager() {
        return new GfvScriptManager(this);
    }

    @Override
    public void evalJavaScript(App app, String script, String arg) {
        if (getScriptManager() instanceof GfvScriptManager manager) {
            manager.evalJavaScript(script, arg);
        }
    }

    public SuiteScope getSuiteScope() {
        return suiteScope;
    }

    @Override
    public com.bingbaihanji.geo.common.GeoGebraConstants.Platform getPlatform() {
        return com.bingbaihanji.geo.common.GeoGebraConstants.Platform.DESKTOP;
    }

    @Override
    protected int getWindowWidth() {
        return guiManager == null ? DEFAULT_WINDOW_WIDTH : guiManager.getPreferredWindowWidth();
    }

    @Override
    protected int getWindowHeight() {
        return guiManager == null ? DEFAULT_WINDOW_HEIGHT : guiManager.getPreferredWindowHeight();
    }

    // 返回当前窗口宽度, 供网页导出等公共流程使用
    @Override
    public double getWidth() {
        return getWindowWidth();
    }

    // 返回当前窗口高度, 供网页导出等公共流程使用
    @Override
    public double getHeight() {
        return getWindowHeight();
    }

    @Override
    public CommandDispatcher newCommandDispatcher(Kernel cmdKernel) {
        // 启用 3D 命令处理器工厂（Segment/Line/Plane/Sphere/Cube 等）
        return new CommandDispatcher3DJre(cmdKernel);
    }

    @Override
    protected AppCompanion newAppCompanion() {
        return new GfvApp3DCompanion(this);
    }

    @Override
    public boolean is3D() {
        // GFV 使用 Kernel3D 以支持 3D 对象与命令
        return true;
    }

    @Override
    public void getCompleteUserInterfaceXML(boolean asPreference, XMLStringBuilder sb) {
        // 保存 2D 视图与布局设置
        super.getCompleteUserInterfaceXML(asPreference, sb);
        // 保存 3D 视图设置, 由 MyXMLHandler3D 读取
        EuclidianSettings settings = getSettings().getEuclidian(-1);
        if (settings instanceof EuclidianSettings3D settings3D) {
            settings3D.getXML(sb, asPreference);
        }
    }

    @Override
    protected void getViewsXML(XMLStringBuilder sb, boolean asPreference) {
        // 保存表格与代数区等公共视图设置
        super.getViewsXML(sb, asPreference);
        // 保存概率计算器与统计设置
        if (getGfvGuiManager() != null) {
            getGfvGuiManager().getProbabilityCalculatorXML(sb);
        }
    }

    private static LocalizationCommon createLocalization() {
        LocalizationCommon localization = new LocalizationCommon(2);
        localization.setResourceBundleControl(new Utf8Control());
        return localization;
    }

    // ------------------------------------------------------------------
    // 平台钩子
    // ------------------------------------------------------------------

    @Override
    public EuclidianController newEuclidianController(Kernel kernel1) {
        return new EuclidianControllerFx(this, kernel1);
    }

    @Override
    protected EuclidianView newEuclidianView(boolean[] showAxes1, boolean showGrid1) {
        getSettings().getEuclidian(1).setPreferredSize(
                AwtFactory.getPrototype().newDimension(800, 600));
        return new EuclidianViewFx(
                getEuclidianController(), showAxes1, showGrid1, 1, getSettings().getEuclidian(1));
    }

    @Override
    public DrawEquation getDrawEquation() {
        if (drawEquation == null) {
            drawEquation = new DrawEquationFx();
        }
        return drawEquation;
    }

    @Override
    public MyXMLioJre createXMLio(Construction cons) {
        return new GfvXmlio(cons.getKernel(), cons);
    }

    @Override
    public ImageManager getImageManager() {
        return imageManagerFx();
    }

    @Override
    public com.bingbaihanji.geo.common.main.FontManager getFontManager() {
        if (fontManager == null) {
            fontManager = new GfvFontManager();
        }
        return fontManager;
    }

    // 获取 JavaFX 图片管理器实例
    public ImageManagerFx imageManagerFx() {
        if (imageManager == null) {
            imageManager = new ImageManagerFx();
        }
        return imageManager;
    }

    // 外部图片适配: 返回 JavaFX 图片, 未找到返回 null 由 GeoImage 判定不可见
    @Override
    public MyImage getExternalImageAdapter(String filename, int width, int height) {
        return getExternalImage(filename);
    }

    @Override
    public void invokeLater(Runnable runnable) {
        if (Platform.isFxApplicationThread()) {
            runnable.run();
        } else {
            Platform.runLater(runnable);
        }
    }

    @Override
    public LabelVisibility getCurrentLabelingStyle() {
        LabelVisibility visibility = getSettings().getLabelSettings().getLabelVisibilityForMenu();
        return visibility == null ? LabelVisibility.UseDefaults : visibility;
    }

    // ------------------------------------------------------------------
    // GUI 管理器 / 对话框 / 快捷键 / 剪贴板
    // ------------------------------------------------------------------

    @Override
    protected void initGuiManager() {
        if (guiManager == null) {
            guiManager = new GfvGuiManager(this);
            setGuiManager(guiManager);
            guiManager.initialize();
        }
    }

    @Override
    public GuiManagerInterface getGuiManager() {
        return guiManager;
    }

    @Override
    public AlgebraView getAlgebraView() {
        return guiManager == null ? null : guiManager.getAlgebraView();
    }

    @Override
    public DialogManager getDialogManager() {
        if (guiManager != null) {
            return guiManager.getGfvDialogManager();
        }
        if (dialogManager == null) {
            dialogManager = new GfvDialogManager(this, null);
        }
        return dialogManager;
    }

    @Override
    public void initDialogManager(boolean clear, String... inputs) {
        // 由 GfvApp 自行管理对话框
    }

    /**
     * 关闭所有已打开窗口; 任一窗口取消保存时停止后续关闭, 无窗口时安全退出应用.
     */
    @Override
    public void exitAll() {
        if (guiManager != null) {
            guiManager.exitAllApplication();
        } else {
            Platform.exit();
        }
    }

    @Override
    public GlobalKeyDispatcher getGlobalKeyDispatcher() {
        if (keyDispatcher == null) {
            keyDispatcher = new GfvKeyDispatcher(this, guiManager);
        }
        return keyDispatcher;
    }

    public GfvKeyDispatcher getGfvKeyDispatcher() {
        getGlobalKeyDispatcher();
        return keyDispatcher;
    }

    @Override
    public CopyPaste getCopyPaste() {
        if (copyPaste == null) {
            copyPaste = new GfvCopyPaste();
        }
        return copyPaste;
    }

    public GfvGuiManager getGfvGuiManager() {
        return guiManager;
    }

    @Override
    public Layout getLayout() {
        return guiManager == null ? super.getLayout() : guiManager.getLayout();
    }

    @Override
    public boolean showAlgebraInput() {
        return showAlgebraInput;
    }

    @Override
    public void updateMenubar() {
        if (guiManager != null) {
            guiManager.updateMenubar();
        }
    }

    @Override
    public void closePopups() {
        if (guiManager != null) {
            guiManager.closePopups();
        }
    }

    @Override
    public void updateApplicationLayout() {
        if (guiManager != null) {
            guiManager.updateApplicationLayout();
        }
    }

    @Override
    public void updateStyleBars() {
        if (guiManager != null) {
            guiManager.updateStyleBar();
        }
    }

    @Override
    public void updateDynamicStyleBars() {
        if (guiManager != null) {
            guiManager.updateStyleBar();
        }
    }

    // ------------------------------------------------------------------
    // 语言 / 字号 / 设置持久化
    // ------------------------------------------------------------------

    @Override
    public void setLanguage(String lang) {
        if (lang == null || lang.trim().isEmpty()) {
            return;
        }
        Locale locale;
        try {
            Language language = Language.fromLanguageTagOrLocaleString(lang.trim());
            locale = Locale.forLanguageTag(language.toLanguageTag());
        } catch (RuntimeException e) {
            locale = Locale.forLanguageTag(lang.trim().replace('_', '-'));
        }
        if (locale == null) {
            return;
        }
        String currentTag = getLocalization().getLanguageTag();
        boolean geoChanged = !(currentTag != null
                && currentTag.equalsIgnoreCase(locale.toLanguageTag()));
        boolean i18nChanged = !locale.getLanguage()
                .equalsIgnoreCase(I18nUtil.getCurrentLocale().getLanguage());
        if (!geoChanged && !i18nChanged) {
            return;
        }
        // 先同步 GFV 自身文案语言, 再刷新界面文案
        if (i18nChanged) {
            I18nUtil.switchLocale(locale);
        }
        if (geoChanged) {
            setLocale(locale);
            syncLocaleState();
            if (guiManager != null) {
                guiManager.onLanguageChanged();
            }
            updateMenubar();
            updateFontsFromSettings();
            if (guiManager != null) {
                guiManager.updateToolbar();
                guiManager.updateStyleBar();
            }
            refreshViews();
            getKernel().notifyRepaint();
        } else if (guiManager != null) {
            guiManager.onLanguageChanged();
        }
    }

    /**
     * 语言切换后同步解析器/命令字典/构造文案.
     */
    private void syncLocaleState() {
        try {
            getParserFunctions().updateLocale(getLocalization());
            getParserFunctions(true).updateLocale(getLocalization());
        } catch (RuntimeException e) {
            Log.debug(e);
        }
        resetCommandDict();
        updateCommandDictionary();
        getKernel().updateConstructionLanguage();
    }

    @Override
    public void updateUI() {
        super.updateUI();
        updateFontsFromSettings();
    }

    private void updateFontsFromSettings() {
        if (guiManager != null) {
            guiManager.updateFonts();
        }
        if (getEuclidianView1() != null) {
            try {
                getEuclidianView1().updateFonts();
            } catch (RuntimeException e) {
                Log.debug(e);
            }
        }
    }

    @Override
    public void saveSettings() {
        boolean ok = GfvPreferences.save(this);
        if (guiManager != null) {
            guiManager.notifySettingsSaved(ok);
        }
    }

    @Override
    public void restoreSettings() {
        try {
            getSettings().resetSettings(this);
            GfvPreferences.clearFiles();
            if (getEuclidianView1() != null) {
                getEuclidianView1().updateBackground();
            }
            if (guiManager != null) {
                guiManager.onSettingsRestored();
            }
            updateUI();
            getKernel().notifyRepaint();
            if (guiManager != null) {
                guiManager.notifySettingsSaved(true);
            }
        } catch (RuntimeException e) {
            Log.debug(e);
        }
    }

    @Override
    public boolean showView(int view) {
        if (guiManager != null) {
            return guiManager.showView(view);
        }
        return view == App.VIEW_EUCLIDIAN;
    }

    // ------------------------------------------------------------------
    // 虚拟键盘与工具提示设置
    // ------------------------------------------------------------------

    /**
     * 创建或复用虚拟键盘设置容器, 对照 GeoGebra desktop 的 KeyboardSettings 生命周期.
     *
     * @param keyboardSettings 旧设置容器, 首次创建时为 null
     * @return 虚拟键盘设置容器
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    @Override
    public AbstractSettings getKeyboardSettings(AbstractSettings keyboardSettings) {
        if (keyboardSettings == null) {
            return new GfvKeyboardSettings();
        }
        return createKeyboardSettingsFromListeners(keyboardSettings.getListeners());
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static GfvKeyboardSettings createKeyboardSettingsFromListeners(
            LinkedList rawListeners) {
        LinkedList<SettingListener<GfvKeyboardSettings>> listeners = new LinkedList<>();
        if (rawListeners != null) {
            for (Object listener : rawListeners) {
                if (listener instanceof SettingListener<?>) {
                    listeners.add((SettingListener<GfvKeyboardSettings>) listener);
                }
            }
        }
        return new GfvKeyboardSettings(listeners);
    }

    /**
     * 获取当前虚拟键盘设置.
     *
     * @return 虚拟键盘设置, 不可用时返回 null
     */
    public GfvKeyboardSettings getGfvKeyboardSettings() {
        if (getSettings() == null) {
            return null;
        }
        Object keyboard = getSettings().getKeyboard();
        return keyboard instanceof GfvKeyboardSettings settings ? settings : null;
    }

    @Override
    public void getKeyboardXML(XMLStringBuilder sb) {
        GfvKeyboardSettings keyboard = getGfvKeyboardSettings();
        if (keyboard == null) {
            return;
        }
        sb.startTag("keyboard", 0)
                .attr("width", keyboard.getKeyboardWidth())
                .attr("height", keyboard.getKeyboardHeight())
                .attr("opacity", keyboard.getKeyboardOpacity())
                .attr("language", keyboard.getKeyboardLocale())
                .attr("show", keyboard.isShowKeyboardOnStart())
                .endTag();
    }

    @Override
    public void updateKeyboardSettings(Map<String, String> attrs) {
        if (attrs == null) {
            return;
        }
        try {
            GfvKeyboardSettings keyboard = getGfvKeyboardSettings();
            if (keyboard == null) {
                return;
            }
            keyboard.setKeyboardWidth(Integer.parseInt(attrs.get("width")));
            keyboard.setKeyboardHeight(Integer.parseInt(attrs.get("height")));
            keyboard.setKeyboardOpacity(Double.parseDouble(attrs.get("opacity")));
            keyboard.setShowKeyboardOnStart(Boolean.parseBoolean(attrs.get("show")));
            keyboard.setKeyboardLocale(attrs.get("language"));
        } catch (RuntimeException e) {
            Log.debug(e);
        }
    }

    @Override
    public int getTooltipTimeout() {
        return tooltipTimeout;
    }

    @Override
    public void setTooltipTimeout(int seconds) {
        tooltipTimeout = seconds;
        GfvTooltips.setGlobalTimeout(seconds);
    }

    @Override
    public void setTooltipLanguage(String language) {
        LocalizationJre localization = getLocalization();
        if (language == null || language.trim().isEmpty()) {
            localization.setTooltipLanguage(null);
            return;
        }
        try {
            Language lang = Language.fromLanguageTagOrLocaleString(language.trim());
            localization.setTooltipLanguage(lang);
        } catch (RuntimeException e) {
            Log.debug(e);
        }
    }

    /**
     * 获取第二 2D 绘图区; idx 为 1 时懒创建并返回 EV2.
     *
     * @param idx 第二视图索引
     * @return EV2, 索引无效或未初始化 GUI 时返回 null
     */
    @Override
    public EuclidianView getEuclidianView2(int idx) {
        if (idx != 1 || guiManager == null) {
            return null;
        }
        return guiManager.getEuclidianView2(idx);
    }

    private static boolean isPlaneViewId(int viewId) {
        return viewId >= App.VIEW_EUCLIDIAN_FOR_PLANE_START
                && viewId <= App.VIEW_EUCLIDIAN_FOR_PLANE_END;
    }

    /**
     * 获取指定编号的平面视图.
     *
     * @param viewId 平面视图编号
     * @return 平面视图, 不存在时返回 null
     */
    private EuclidianView getPlaneEuclidianView(int viewId) {
        if (getCompanion() instanceof GfvApp3DCompanion companion3D) {
            EuclidianViewForPlaneCompanion companion = companion3D.getPlaneView(viewId);
            if (companion != null) {
                return companion.getView();
            }
        }
        return null;
    }

    /**
     * @param viewId 视图编号
     * @return 当前活动视图是否为该编号
     */
    public boolean isActiveView(int viewId) {
        return activeViewId == viewId;
    }

    @Override
    public EuclidianView getActiveEuclidianView() {
        if (isPlaneViewId(activeViewId)) {
            EuclidianView planeView = getPlaneEuclidianView(activeViewId);
            if (planeView != null) {
                return planeView;
            }
        }
        if (activeViewId == App.VIEW_EUCLIDIAN2 && guiManager != null
                && guiManager.hasEuclidianView2EitherShowingOrNot(1)) {
            EuclidianView ev2 = guiManager.getEuclidianView2(1);
            if (ev2 != null) {
                return ev2;
            }
        }
        return getEuclidianView1();
    }

    @Override
    public EuclidianViewInterfaceSlim getEuclidianViewById(int viewID) {
        if (isPlaneViewId(viewID)) {
            return getPlaneEuclidianView(viewID);
        }
        return super.getEuclidianViewById(viewID);
    }

    /**
     * 切换活动视图, 支持 EV1, EV2 与平面视图.
     *
     * @param evID 视图编号
     */
    @Override
    public void setActiveView(int evID) {
        if (isPlaneViewId(evID)) {
            if (getPlaneEuclidianView(evID) == null) {
                return;
            }
            activeViewId = evID;
            if (guiManager != null) {
                guiManager.onActiveViewChanged(evID);
            }
            return;
        }
        if (evID == App.VIEW_EUCLIDIAN || evID == App.VIEW_EUCLIDIAN2) {
            activeViewId = evID;
            if (guiManager != null) {
                guiManager.onActiveViewChanged(evID);
            }
            return;
        }
        super.setActiveView(evID);
    }

    @Override
    public boolean hasEuclidianView2EitherShowingOrNot(int idx) {
        return idx == 1 && guiManager != null
                && guiManager.hasEuclidianView2EitherShowingOrNot(idx);
    }

    @Override
    public boolean isShowingEuclidianView2(int idx) {
        return idx == 1 && guiManager != null && guiManager.hasEuclidianView2(idx);
    }

    /**
     * @return 是否显示工具栏帮助文本
     */
    public boolean isShowToolBarHelp() {
        return showToolBarHelp;
    }

    /**
     * 校验工具栏位置数值是否为合法的罗盘方向常量.
     *
     * @param position 位置数值
     * @return 合法时返回 true
     */
    public static boolean isValidToolbarPosition(int position) {
        return position == TOOLBAR_POSITION_NORTH
                || position == TOOLBAR_POSITION_EAST
                || position == TOOLBAR_POSITION_SOUTH
                || position == TOOLBAR_POSITION_WEST;
    }

    /**
     * 更新工具栏位置并刷新布局.
     *
     * @param position 位置数值
     * @param update 是否立即刷新界面
     */
    @Override
    public void setToolbarPosition(int position, boolean update) {
        if (!isValidToolbarPosition(position)) {
            return;
        }
        this.toolbarPosition = position;
        if (update && guiManager != null) {
            guiManager.updateApplicationLayout();
        }
    }

    @Override
    public boolean isDesktop() {
        return true;
    }

    @Override
    public void showError(String localizedError) {
        if (guiManager != null) {
            guiManager.showError(localizedError);
        } else {
            Log.debug("Error: " + localizedError);
        }
    }

    @Override
    public void showError(String string, String str) {
        if (guiManager != null) {
            guiManager.showError(string + (str == null ? "" : ": " + str));
        } else {
            Log.debug("Error: " + string + " " + str);
        }
    }

    @Override
    public void showURLinBrowser(String string) {
        if (hostServices != null) {
            try {
                hostServices.showDocument(string);
                return;
            } catch (RuntimeException e) {
                Log.debug(e);
            }
        }
        Log.debug("Open URL: " + string);
    }

    public void setHostServices(HostServices hostServices) {
        this.hostServices = hostServices;
    }

    /**
     * @return JavaFX HostServices, 未注入时为 null
     */
    public HostServices getHostServices() {
        return hostServices;
    }

    // ------------------------------------------------------------------
    // AppDI
    // ------------------------------------------------------------------

    @Override
    public void addExternalImage(String name, MyImage img) {
        if (name != null && img != null) {
            imageManagerFx().addExternalImage(img, name);
        }
    }

    /**
     * 登记用户图片并返回 md5/文件名 存储路径.
     *
     * @param image JavaFX 图像
     * @param fileName 原始文件名
     * @return 存储路径, 失败返回 null
     */
    public String registerImage(Image image, String fileName) {
        return imageManagerFx().createExternalImage(image, fileName);
    }

    @Override
    public MyImage getExportImage(double thumbnailPixelsX, double thumbnailPixelsY) {
        if (guiManager == null || !(getEuclidianView1() instanceof EuclidianViewFx view)) {
            return null;
        }
        try {
            WritableImage image = GfvExportService.snapshotFitted(view, thumbnailPixelsX,
                    thumbnailPixelsY);
            return image == null ? null : new MyImageFx(image);
        } catch (RuntimeException e) {
            Log.debug(e);
            return null;
        }
    }

    @Override
    public MyImage getExternalImage(String fileName) {
        return fileName == null ? null : imageManagerFx().getExternalImage(fileName);
    }

    // 复制当前 2D 绘图区图像到系统剪贴板
    @Override
    public void copyGraphicsViewToClipboard() {
        if (guiManager != null) {
            guiManager.copyGraphicsViewToClipboard();
        }
    }

    // ------------------------------------------------------------------
    // 文件读写（.ggb）
    // ------------------------------------------------------------------

    /**
     * 加载 .ggb/.ggt 文件。
     *
     * @param file 文件
     * @return 是否成功
     */
    public boolean loadFile(File file) {
        if (file == null || !file.exists()) {
            return false;
        }
        try (FileInputStream fis = new FileInputStream(file)) {
            boolean ok = GFileHandler.loadXML(this, fis, false);
            if (ok) {
                setCurrentFile(file);
            }
            return ok;
        } catch (Exception e) {
            Log.debug(e);
            resetCurrentFile();
            return false;
        }
    }

    /**
     * 保存 .ggb 文件。
     *
     * @param file 目标文件
     * @return 是否成功
     */
    public boolean saveFile(File file) {
        if (file == null) {
            return false;
        }
        try {
            ((MyXMLioJre) getXMLio()).writeGeoGebraFile(file);
            setSaved();
            setCurrentFile(file);
            return true;
        } catch (Exception e) {
            Log.debug(e);
            return false;
        }
    }

    public File getCurrentFile() {
        return currentFile;
    }

    public void setCurrentFile(File file) {
        this.currentFile = file;
    }

    @Override
    public void resetCurrentFile() {
        currentFile = null;
    }
}
