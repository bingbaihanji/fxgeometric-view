package com.bingbaihanji.gfv.gui;

import java.io.File;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.bingbaihanji.geo.common.euclidian.EuclidianConstants;
import com.bingbaihanji.geo.common.gui.view.algebra.AlgebraView;
import com.bingbaihanji.geo.common.main.App;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.geo.common.main.OptionType;
import com.bingbaihanji.geo.common.main.SelectionManager;
import com.bingbaihanji.geo.common.main.settings.LabelVisibility;
import com.bingbaihanji.geo.common.main.settings.AlgebraStyle;
import com.bingbaihanji.geo.common.properties.impl.general.RoundingIndexProperty;
import com.bingbaihanji.geo.common.util.CopyPaste;
import com.bingbaihanji.geo.common.util.Util;
import com.bingbaihanji.geo.common.util.lang.Language;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.i18n.I18nUtil;
import com.bingbaihanji.gfv.plugin.api.GfvMenuIds;
import com.bingbaihanji.gfv.plugin.runtime.GfvPluginRuntime;

import javafx.scene.control.CheckMenuItem;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuBar;
import javafx.scene.control.MenuItem;
import javafx.scene.control.RadioMenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.ToggleGroup;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;

/**
 * GFV 菜单栏（对照 GeoGebra desktop 的 GeoGebraMenuBar 及其 File/Edit/View/Options/Tools/Window/Help 菜单移植）。
 * <p>
 * 文案全部走 {@link Localization#getMenu(String)}；GFV 自有提示走 {@link I18nUtil}。
 */
public class GfvMenuBar extends MenuBar {

    private final GfvApp app;
    private final GfvGuiManager gui;
    private final Localization loc;

    private MenuItem undoItem;
    private MenuItem redoItem;
    private MenuItem cutItem;
    private MenuItem copyItem;
    private MenuItem pasteItem;
    private MenuItem propertiesItem;
    private MenuItem deleteItem;
    private MenuItem selectAllItem;
    private MenuItem selectCurrentLayerItem;
    private MenuItem selectAncestorsItem;
    private MenuItem selectDescendantsItem;
    private MenuItem invertItem;
    private MenuItem showHideItem;
    private MenuItem showHideLabelsItem;
    private CheckMenuItem algebraViewItem;
    private CheckMenuItem styleBarItem;
    private CheckMenuItem inputBarItem;
    private CheckMenuItem spreadsheetItem;
    private CheckMenuItem casItem;
    private CheckMenuItem constructionProtocolItem;
    private CheckMenuItem probabilityItem;
    private CheckMenuItem dataAnalysisItem;
    private CheckMenuItem euclidian3DItem;
    private CheckMenuItem virtualKeyboardItem;
    private MenuItem newItem;
    private RadioMenuItem roundingSelection;
    private ToggleGroup roundingGroup;
    private RadioMenuItem labelingSelection;
    private ToggleGroup labelingGroup;
    private RadioMenuItem fontSizeSelection;
    private ToggleGroup fontSizeGroup;
    private RadioMenuItem algebraStyleSelection;
    private ToggleGroup algebraStyleGroup;
    private ToggleGroup languageGroup;
    private final RoundingIndexProperty roundingProperty;
    private boolean rebuilding;

    public GfvMenuBar(GfvApp app, GfvGuiManager gui) {
        this.app = app;
        this.gui = gui;
        this.loc = app.getLocalization();
        this.roundingProperty = new RoundingIndexProperty(app, loc);
        getStyleClass().add("gfv-menubar");
        updateMenubar();
    }

    public Localization getLocalization() {
        return loc;
    }

    // ------------------------------------------------------------------
    // 菜单构建与刷新
    // ------------------------------------------------------------------

    /**
     * 重建全部菜单（语言/状态变化时调用）。
     */
    public void updateMenubar() {
        rebuilding = true;
        try {
            getMenus().clear();
            Menu file = buildFileMenu();
            file.setId(GfvMenuIds.FILE);
            Menu edit = buildEditMenu();
            edit.setId(GfvMenuIds.EDIT);
            Menu view = buildViewMenu();
            view.setId(GfvMenuIds.VIEW);
            Menu options = buildOptionsMenu();
            options.setId(GfvMenuIds.OPTIONS);
            Menu tools = buildToolsMenu();
            tools.setId(GfvMenuIds.TOOLS);
            Menu window = buildWindowMenu();
            window.setId(GfvMenuIds.WINDOW);
            Menu help = buildHelpMenu();
            help.setId(GfvMenuIds.HELP);
            getMenus().addAll(file, edit, view, options, tools, window, help);
            Map<String, Menu> standardMenus = new LinkedHashMap<>();
            standardMenus.put(GfvMenuIds.FILE, file);
            standardMenus.put(GfvMenuIds.EDIT, edit);
            standardMenus.put(GfvMenuIds.VIEW, view);
            standardMenus.put(GfvMenuIds.OPTIONS, options);
            standardMenus.put(GfvMenuIds.TOOLS, tools);
            standardMenus.put(GfvMenuIds.WINDOW, window);
            standardMenus.put(GfvMenuIds.HELP, help);
            GfvPluginRuntime.current().ifPresent(runtime ->
                    runtime.applyMenuExtensions(this, standardMenus, () -> {
                        if (!rebuilding && javafx.application.Platform.isFxApplicationThread()) {
                            updateMenubar();
                        }
                    }));
            updateSelection();
            updateActions();
        } finally {
            rebuilding = false;
        }
    }

    private Menu buildFileMenu() {
        Menu file = menu("File");
        MenuItem newWindow = item("NewWindow", "Shortcut+N", "menu-file-new", gui::openNewWindow);
        newItem = item("New", null, "menu-file-new", gui::newFile);
        MenuItem open = item("Open", "Shortcut+O", "menu-file-open", gui::openFileDialog);
        Menu recent = menu("Recent");
        List<File> recentFiles = gui.getRecentFiles();
        if (recentFiles.isEmpty()) {
            recent.setDisable(true);
        } else {
            for (File f : recentFiles) {
                MenuItem ri = new MenuItem(f.getName());
                ri.setOnAction(e -> gui.openRecent(f));
                recent.getItems().add(ri);
            }
        }

        MenuItem save = item("Save", "Shortcut+S", "menu-file-save", gui::save);
        MenuItem saveAs = item("SaveAs", null, null, gui::saveAs);
        Menu export = menu("Export");
        export.getItems().addAll(
                item("DrawingPadAsPicture", null, "menu-file-export", gui::showGraphicExport),
                item("DynamicWorksheetAsWebpage", null, "menu-file-export", gui::showWebpageExport),
                item("Download.3DPrint", null, null, gui::show3DStlExport),
                item("Download.ColladaDae", null, null, gui::show3DColladaExport),
                new SeparatorMenuItem(),
                item("DrawingPadAsPSTricks", null, null, gui::showPSTricksExport),
                item("DrawingPadAsPGF", null, null, gui::showPGFExport));
        MenuItem printPreview = item("PrintPreview", "Shortcut+P", null, gui::showPrintPreview);
        MenuItem close = item("Exit", null, null, gui::exitApplication);

        file.getItems().addAll(
                newWindow, newItem, open, recent, new SeparatorMenuItem(),
                save, saveAs, new SeparatorMenuItem(),
                export, new SeparatorMenuItem(),
                printPreview, new SeparatorMenuItem(), close);
        return file;
    }

    private Menu buildEditMenu() {
        Menu edit = menu("Edit");
        undoItem = item("Undo", "Shortcut+Z", "menu-edit-undo", () -> {
            gui.undo();
            updateActions();
        });
        redoItem = item("Redo", "Shortcut+Y", "menu-edit-redo", () -> {
            gui.redo();
            updateActions();
        });

        cutItem = item("Cut", "Shortcut+X", "menu-edit-cut", () -> CutPasteUtil.cut(app));
        copyItem = item("Copy", "Shortcut+C", "menu-edit-copy", () -> CutPasteUtil.copy(app));
        pasteItem = item("Paste", "Shortcut+V", "menu-edit-paste", () -> CutPasteUtil.paste(app));
        MenuItem copyToClipboard = item("DrawingPadToClipboard", "Shortcut+Shift+C", null,
                app::copyGraphicsViewToClipboard);

        propertiesItem = item("Properties", "Shortcut+E", "menu-edit-view", gui::showPropertiesForSelection);

        selectAllItem = item("SelectAll", "Shortcut+A", "menu-edit-select-all", () -> {
            app.getSelectionManager().selectAll(-1);
        });
        selectCurrentLayerItem = item("SelectCurrentLayer", "Shortcut+L", null, () -> {
            int layer = app.getSelectionManager().getSelectedLayer();
            if (layer != -1) {
                app.getSelectionManager().selectAll(layer);
            }
        });
        selectAncestorsItem = item("SelectAncestors", "Shortcut+J", null, () -> {
            app.getSelectionManager().selectAllPredecessors();
        });
        selectDescendantsItem = item("SelectDescendants", "Shortcut+Shift+J", null, () -> {
            app.getSelectionManager().selectAllDescendants();
        });
        invertItem = item("InvertSelection", "Shortcut+I", null, () -> {
            app.getSelectionManager().invertSelection();
        });
        showHideItem = item("ShowHide", "Shortcut+G", null, () -> {
            app.getSelectionManager().showHideSelection();
        });
        showHideLabelsItem = item("ShowHideLabels", "Shortcut+Shift+G", null, () -> {
            app.getSelectionManager().showHideSelectionLabels();
        });
        deleteItem = item("Delete", null, "menu-edit-delete", () -> app.deleteSelectedObjects(false));
        deleteItem.setAccelerator(new KeyCodeCombination(KeyCode.DELETE));

        // 插入图片: 文件选择或系统剪贴板
        Menu insertImage = menu("InsertImageFrom");
        insertImage.getItems().addAll(
                item("File", null, null, () -> gui.loadImage(null, null, false,
                        app.getActiveEuclidianView())),
                item("Clipboard", null, null, () -> gui.loadImage(null, null, true,
                        app.getActiveEuclidianView())));

        edit.setOnShowing(e -> {
            updateSelection();
            updateActions();
        });
        edit.getItems().addAll(
                undoItem, redoItem, new SeparatorMenuItem(),
                cutItem, copyItem, pasteItem, copyToClipboard, new SeparatorMenuItem(),
                insertImage, new SeparatorMenuItem(),
                propertiesItem, new SeparatorMenuItem(),
                selectAllItem, selectCurrentLayerItem, selectAncestorsItem, selectDescendantsItem,
                new SeparatorMenuItem(),
                invertItem, showHideItem, showHideLabelsItem, new SeparatorMenuItem(),
                deleteItem);
        return edit;
    }

    private Menu buildViewMenu() {
        Menu view = menu("View");
        algebraViewItem = new CheckMenuItem(loc.getMenu("AlgebraWindow"));
        algebraViewItem.setAccelerator(KeyCombination.keyCombination("Shortcut+Shift+A"));
        algebraViewItem.setOnAction(e -> gui.setAlgebraViewVisible(algebraViewItem.isSelected()));

        styleBarItem = new CheckMenuItem(loc.getMenu("AllowStyleBar"));
        styleBarItem.setOnAction(e -> gui.setStyleBarVisible(styleBarItem.isSelected()));

        inputBarItem = new CheckMenuItem(loc.getMenu("InputField"));
        inputBarItem.setOnAction(e -> gui.setInputBarVisible(inputBarItem.isSelected()));

        spreadsheetItem = new CheckMenuItem(loc.getMenu("Spreadsheet"));
        spreadsheetItem.setOnAction(e ->
                gui.setShowView(spreadsheetItem.isSelected(), App.VIEW_SPREADSHEET));
        casItem = new CheckMenuItem(loc.getMenu("CAS"));
        casItem.setOnAction(e -> gui.setShowView(casItem.isSelected(), App.VIEW_CAS));
        constructionProtocolItem = new CheckMenuItem(loc.getMenu("ConstructionProtocol"));
        constructionProtocolItem.setOnAction(e ->
                gui.setShowView(constructionProtocolItem.isSelected(), App.VIEW_CONSTRUCTION_PROTOCOL));
        probabilityItem = new CheckMenuItem(loc.getMenu("ProbabilityCalculator"));
        probabilityItem.setOnAction(e ->
                gui.setShowView(probabilityItem.isSelected(), App.VIEW_PROBABILITY_CALCULATOR));
        dataAnalysisItem = new CheckMenuItem(loc.getMenu("DataAnalysis"));
        dataAnalysisItem.setOnAction(e ->
                gui.setShowView(dataAnalysisItem.isSelected(), App.VIEW_DATA_ANALYSIS));
        euclidian3DItem = new CheckMenuItem(loc.getMenu("GraphicsView3D"));
        euclidian3DItem.setOnAction(e ->
                gui.setShowView(euclidian3DItem.isSelected(), App.VIEW_EUCLIDIAN3D));
        virtualKeyboardItem = new CheckMenuItem(loc.getMenu("VirtualKeyboard"));
        virtualKeyboardItem.setOnAction(e -> gui.setVirtualKeyboardVisible(virtualKeyboardItem.isSelected()));

        MenuItem refresh = item("Refresh", "Shortcut+F", "menu-view-refresh-views", () -> {
            app.refreshViews();
            gui.updateStyleBar();
        });
        MenuItem recompute = item("RecomputeAllViews", "Shortcut+R", null, () -> {
            app.getKernel().updateConstruction(true);
            app.setUnsaved();
        });
        MenuItem layout = item("Layout", null, "menu-edit-view", gui::showLayoutDialog);

        view.getItems().addAll(
                algebraViewItem, styleBarItem, inputBarItem, new SeparatorMenuItem(),
                euclidian3DItem, spreadsheetItem, casItem, constructionProtocolItem, probabilityItem,
                dataAnalysisItem,
                new SeparatorMenuItem(), virtualKeyboardItem, new SeparatorMenuItem(),
                refresh, recompute, new SeparatorMenuItem(), layout);
        view.setOnShowing(e -> syncViewChecks());
        return view;
    }

    private Menu buildOptionsMenu() {
        Menu options = menu("Options");

        // 小数位数（舍入）
        Menu roundingMenu = new Menu(loc.getMenu("Rounding"));
        roundingGroup = new ToggleGroup();
        String[] roundingNames = loc.getRoundingMenu();
        for (int i = 0; i < roundingNames.length; i++) {
            if (Localization.ROUNDING_MENU_SEPARATOR.equals(roundingNames[i])) {
                roundingMenu.getItems().add(new SeparatorMenuItem());
                continue;
            }
            final int index = i;
            RadioMenuItem ri = new RadioMenuItem(roundingNames[i]);
            ri.setToggleGroup(roundingGroup);
            ri.setUserData(index);
            ri.setOnAction(e -> processRounding(index));
            roundingMenu.getItems().add(ri);
        }
        options.getItems().add(roundingMenu);

        // 标签
        Menu labelingMenu = new Menu(loc.getMenu("Labeling"));
        labelingGroup = new ToggleGroup();
        String[] labelingKeys = {"Labeling.automatic", "Labeling.on", "Labeling.off", "Labeling.pointsOnly"};
        for (int i = 0; i < labelingKeys.length; i++) {
            final int index = i;
            RadioMenuItem ri = new RadioMenuItem(loc.getMenu(labelingKeys[i]));
            ri.setToggleGroup(labelingGroup);
            ri.setUserData(index);
            ri.setOnAction(e -> {
                app.setLabelingStyle(index);
                app.setUnsaved();
            });
            labelingMenu.getItems().add(ri);
        }
        options.getItems().add(labelingMenu);

        // 字号
        Menu fontSizeMenu = new Menu(loc.getMenu("FontSize"));
        fontSizeGroup = new ToggleGroup();
        for (int i = 0; i < Util.menuFontSizesLength(); i++) {
            final int index = i;
            RadioMenuItem ri = new RadioMenuItem(loc.getPlain("Apt", Util.menuFontSizes(i) + ""));
            ri.setToggleGroup(fontSizeGroup);
            ri.setUserData(Util.menuFontSizes(i));
            ri.setOnAction(e -> {
                app.setFontSize(Util.menuFontSizes(index), true);
                app.setUnsaved();
            });
            fontSizeMenu.getItems().add(ri);
        }
        options.getItems().add(fontSizeMenu);

        // 代数描述样式
        Menu algebraStyleMenu = new Menu(loc.getMenu("AlgebraDescriptions"));
        algebraStyleGroup = new ToggleGroup();
        for (AlgebraStyle style : AlgebraStyle.getAvailableValues(app)) {
            RadioMenuItem ri = new RadioMenuItem(loc.getMenu(style.getTranslationKey()));
            ri.setToggleGroup(algebraStyleGroup);
            ri.setUserData(style);
            ri.setOnAction(e -> {
                app.getSettings().getAlgebra().setStyle(style);
                app.getKernel().updateConstruction(false);
                app.updateMenubar();
            });
            algebraStyleMenu.getItems().add(ri);
        }
        options.getItems().add(algebraStyleMenu);

        // 语言：列出受支持语言，切换后即时刷新界面
        Menu languageMenu = new Menu(loc.getMenu("Language"));
        languageMenu.setGraphic(GfvIcon.menuView("menu-options-language"));
        languageGroup = new ToggleGroup();
        String currentTag = loc.getPreferredLanguageTag();
        for (Language language : loc.getSupportedLanguages(false)) {
            RadioMenuItem ri = new RadioMenuItem(language.name);
            ri.setToggleGroup(languageGroup);
            ri.setUserData(language.toLanguageTag());
            ri.setOnAction(e -> app.setLanguage(language.toLanguageTag()));
            if (currentTag != null && currentTag.equalsIgnoreCase(language.toLanguageTag())) {
                ri.setSelected(true);
            }
            languageMenu.getItems().add(ri);
        }
        if (languageMenu.getItems().isEmpty()) {
            languageMenu.getItems().add(disabled("Language"));
        }

        options.getItems().addAll(new SeparatorMenuItem(), languageMenu, new SeparatorMenuItem(),
                item("Advanced", null, "menu-options", () -> gui.showSettingsDialog(OptionType.GLOBAL)),
                new SeparatorMenuItem(),
                item("Settings.Save", null, "menu-file-save", app::saveSettings),
                item("Settings.ResetDefault", null, null, gui::confirmRestoreDefaultSettings));
        options.setOnShowing(e -> syncOptionsChecks());
        return options;
    }

    private Menu buildToolsMenu() {
        Menu tools = menu("Tools");
        tools.getItems().addAll(
                item("Toolbar.Customize", null, "menu-tools-customize",
                        gui::showToolbarConfigDialog),
                item("Tool.CreateNew", null, "menu-tools-new", gui::showToolCreationDialog),
                item("Tool.Manage", null, "menu-tools", gui::showToolManagerDialog));
        return tools;
    }

    private Menu buildWindowMenu() {
        Menu window = menu("Window");
        window.getItems().add(item("NewWindow", null, null, gui::openNewWindow));
        return window;
    }

    private Menu buildHelpMenu() {
        Menu help = menu("Help");
        MenuItem about = item("About", null, "menu-help-about", gui::showAbout);
        help.getItems().add(about);
        return help;
    }

    // ------------------------------------------------------------------
    // 动态状态
    // ------------------------------------------------------------------

    private void syncViewChecks() {
        if (algebraViewItem != null) {
            algebraViewItem.setSelected(gui.isAlgebraViewVisible());
        }
        if (styleBarItem != null) {
            styleBarItem.setSelected(gui.isStyleBarVisible());
        }
        if (inputBarItem != null) {
            inputBarItem.setSelected(app.showAlgebraInput());
        }
        if (spreadsheetItem != null) {
            spreadsheetItem.setSelected(gui.showView(App.VIEW_SPREADSHEET));
        }
        if (casItem != null) {
            casItem.setSelected(gui.showView(App.VIEW_CAS));
        }
        if (constructionProtocolItem != null) {
            constructionProtocolItem.setSelected(gui.showView(App.VIEW_CONSTRUCTION_PROTOCOL));
        }
        if (probabilityItem != null) {
            probabilityItem.setSelected(gui.showView(App.VIEW_PROBABILITY_CALCULATOR));
        }
        if (dataAnalysisItem != null) {
            dataAnalysisItem.setSelected(gui.showView(App.VIEW_DATA_ANALYSIS));
        }
        if (euclidian3DItem != null) {
            euclidian3DItem.setSelected(gui.showView(App.VIEW_EUCLIDIAN3D));
        }
        if (virtualKeyboardItem != null) {
            virtualKeyboardItem.setSelected(gui.isVirtualKeyboardVisible());
        }
    }

    private void syncOptionsChecks() {
        int pos = roundingProperty.getMenuDecimalPosition(app.getKernel(), false);
        for (javafx.scene.control.Toggle t : roundingGroup.getToggles()) {
            RadioMenuItem ri = (RadioMenuItem) t;
            ri.setSelected(Integer.valueOf(pos).equals(ri.getUserData()));
        }
        LabelVisibility visibility = app.getSettings().getLabelSettings().getLabelVisibilityForMenu();
        int labelValue = visibility == null ? 0 : visibility.getValue();
        for (javafx.scene.control.Toggle t : labelingGroup.getToggles()) {
            RadioMenuItem ri = (RadioMenuItem) t;
            ri.setSelected(Integer.valueOf(labelValue).equals(ri.getUserData()));
        }
        int fontSize = app.getFontSize();
        for (javafx.scene.control.Toggle t : fontSizeGroup.getToggles()) {
            RadioMenuItem ri = (RadioMenuItem) t;
            ri.setSelected(Integer.valueOf(fontSize).equals(ri.getUserData()));
        }
        AlgebraStyle currentStyle = app.getAlgebraStyle();
        for (javafx.scene.control.Toggle t : algebraStyleGroup.getToggles()) {
            RadioMenuItem ri = (RadioMenuItem) t;
            ri.setSelected(currentStyle == ri.getUserData());
        }
        if (languageGroup != null) {
            String tag = loc.getPreferredLanguageTag();
            for (javafx.scene.control.Toggle t : languageGroup.getToggles()) {
                RadioMenuItem ri = (RadioMenuItem) t;
                ri.setSelected(tag != null && tag.equalsIgnoreCase(String.valueOf(ri.getUserData())));
            }
        }
    }

    private void processRounding(int index) {
        int decimalCount = loc.getDecimalPlaces().length;
        roundingProperty.setIndex(index > decimalCount ? index - 1 : index);
        app.setUnsaved();
    }

    /**
     * 选区变化时刷新编辑菜单可用状态。
     */
    public void updateSelection() {
        if (undoItem == null) {
            return;
        }
        SelectionManager selection = app.getSelectionManager();
        boolean hasSelection = !selection.getSelectedGeos().isEmpty();
        int layer = selection.getSelectedLayer();
        boolean justCreated = !app.getActiveEuclidianView()
                .getEuclidianController().getJustCreatedGeos().isEmpty();

        copyItem.setDisable(!hasSelection);
        cutItem.setDisable(!hasSelection);
        pasteItem.setDisable(!CutPasteUtil.canPaste(app));
        deleteItem.setDisable(!(layer != -1 || justCreated));
        showHideItem.setDisable(!hasSelection);
        showHideLabelsItem.setDisable(!hasSelection);
        selectCurrentLayerItem.setDisable(layer < 0);
        invertItem.setDisable(!hasSelection);
        selectAncestorsItem.setDisable(!hasSelection);
        selectDescendantsItem.setDisable(!hasSelection);
        propertiesItem.setDisable(app.getKernel().isEmpty());
        selectAllItem.setDisable(app.getKernel().isEmpty());
    }

    /**
     * 撤销/重做可用状态刷新。
     */
    public void updateActions() {
        if (undoItem == null) {
            return;
        }
        boolean active = app.isUndoActive();
        undoItem.setDisable(!(active && app.getKernel().undoPossible()));
        redoItem.setDisable(!(active && app.getKernel().redoPossible()));
    }

    // ------------------------------------------------------------------
    // 工具方法
    // ------------------------------------------------------------------

    private Menu menu(String key) {
        return new Menu(loc.getMenu(key));
    }

    private MenuItem item(String key, String accelerator, String icon, Runnable action) {
        return item(key, accelerator, icon, action, false);
    }

    private MenuItem item(String key, String accelerator, String icon, Runnable action, boolean disabled) {
        MenuItem item = new MenuItem(loc.getMenu(key));
        if (icon != null) {
            item.setGraphic(GfvIcon.menuView(icon));
        }
        if (accelerator != null) {
            item.setAccelerator(KeyCombination.keyCombination(accelerator));
        }
        if (disabled || action == null) {
            item.setDisable(true);
        } else {
            item.setOnAction(e -> action.run());
        }
        return item;
    }

    private MenuItem disabled(String key) {
        MenuItem item = new MenuItem(loc.getMenu(key));
        item.setDisable(true);
        return item;
    }

    private MenuItem disabledWithIcon(String key, String accelerator, String icon) {
        return item(key, accelerator, icon, null, true);
    }

    /**
     * 复制/粘贴工具（供菜单与快捷键共用）。
     */
    public static final class CutPasteUtil {
        private CutPasteUtil() {
        }

        public static void copy(GfvApp app) {
            if (app.getSelectionManager().getSelectedGeos().isEmpty()) {
                return;
            }
            app.setWaitCursor();
            app.getCopyPaste().copyToXML(app, app.getSelectionManager().getSelectedGeos());
            app.updateMenubar();
            app.setDefaultCursor();
        }

        public static void cut(GfvApp app) {
            if (app.getSelectionManager().getSelectedGeos().isEmpty()) {
                return;
            }
            CopyPaste.handleCutCopy(app, true);
        }

        public static void paste(GfvApp app) {
            app.setWaitCursor();
            app.getCopyPaste().pasteFromXML(app);
            app.setDefaultCursor();
        }

        public static boolean canPaste(App app) {
            CopyPaste cp = app.getCopyPaste();
            return cp instanceof com.bingbaihanji.gfv.util.GfvCopyPaste
                    && !((com.bingbaihanji.gfv.util.GfvCopyPaste) cp).isEmpty();
        }
    }
}
