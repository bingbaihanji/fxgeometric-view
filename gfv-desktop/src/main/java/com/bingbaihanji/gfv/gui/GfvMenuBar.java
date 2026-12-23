package com.bingbaihanji.gfv.gui;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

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
import com.bingbaihanji.gfv.GfvFrame;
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
    private SeparatorMenuItem selectionSeparator;
    private SeparatorMenuItem deleteSeparator;
    private CheckMenuItem algebraViewItem;
    private CheckMenuItem graphicsViewItem;
    private CheckMenuItem graphics2ViewItem;
    private CheckMenuItem styleBarItem;
    private CheckMenuItem inputBarItem;
    private CheckMenuItem spreadsheetItem;
    private CheckMenuItem casItem;
    private CheckMenuItem constructionProtocolItem;
    private CheckMenuItem probabilityItem;
    private CheckMenuItem dataAnalysisItem;
    private CheckMenuItem euclidian3DItem;
    private CheckMenuItem keyboardItem;
    private SeparatorMenuItem windowListSeparator;
    private MenuItem closeAllItem;
    private final List<MenuItem> windowListItems = new ArrayList<>();
    private ToggleGroup roundingGroup;
    private ToggleGroup labelingGroup;
    private ToggleGroup fontSizeGroup;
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
            windowListItems.clear();
            windowListSeparator = null;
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
        MenuItem newItem = item("New", null, null, gui::newFile);
        MenuItem open = itemText(ellipsis(loc.getMenu("Load")), "Shortcut+O",
                "menu-file-open", gui::openFileDialog);
        Menu recent = menu("Recent");
        List<File> recentFiles = gui.getRecentFiles();
        if (recentFiles.isEmpty()) {
            recent.setDisable(true);
        } else {
            for (File f : recentFiles) {
                MenuItem ri = new MenuItem(f.getName());
                ri.setGraphic(GfvIcon.menuView("menu-file-geogebra"));
                ri.setOnAction(e -> gui.openRecent(f));
                recent.getItems().add(ri);
            }
        }

        MenuItem save = item("Save", "Shortcut+S", "menu-file-save", gui::save);
        MenuItem saveAs = itemText(ellipsis(loc.getMenu("SaveAs")), null, null, gui::saveAs);
        Menu export = menu("Export", "menu-file-export");
        export.getItems().addAll(
                itemText(ellipsis(loc.getMenu("DrawingPadAsPicture") + " (PNG, SVG, PDF)"), null,
                        "menu-file-export-image", gui::showGraphicExport),
                item("DrawingPadToClipboard", null, "menu-file-export-clipboard",
                        app::copyGraphicsViewToClipboard),
                new SeparatorMenuItem(),
                itemText(ellipsis(loc.getMenu("DrawingPadAsPSTricks")), null, null,
                        gui::showPSTricksExport),
                itemText(ellipsis(loc.getMenu("DrawingPadAsPGF")), null, null, gui::showPGFExport),
                itemText(ellipsis(loc.getMenu("Download.3DPrint")), null, null,
                        gui::show3DStlExport),
                itemText(ellipsis(loc.getMenu("Download.ColladaDae")), null, null,
                        gui::show3DColladaExport));
        MenuItem printPreview = item("PrintPreview", "Shortcut+P", "menu-file-print-preview",
                gui::showPrintPreview);
        MenuItem close = item("Close", null, "menu-file-exit", gui::exitApplication);
        close.setAccelerator(closeWindowAccelerator());
        closeAllItem = new MenuItem(loc.getMenu("CloseAll"));
        closeAllItem.setOnAction(e -> gui.exitAllApplication());

        file.getItems().addAll(
                newWindow, newItem, open, recent, new SeparatorMenuItem(),
                save, saveAs, new SeparatorMenuItem(),
                export, new SeparatorMenuItem(),
                printPreview, new SeparatorMenuItem(), close, closeAllItem);
        file.setOnShowing(e -> updateCloseAllVisibility());
        updateCloseAllVisibility();
        return file;
    }

    /**
     * 判断当前平台是否为 macOS.
     *
     * @return macOS 返回 true
     */
    static boolean isMacPlatform() {
        return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("mac");
    }

    /**
     * 获取关闭当前窗口的菜单加速键: macOS 为 Cmd+W, 其他平台为 Alt+F4.
     *
     * @return 关闭窗口加速键
     */
    static KeyCombination closeWindowAccelerator() {
        if (isMacPlatform()) {
            return new KeyCodeCombination(KeyCode.W, KeyCombination.SHORTCUT_DOWN);
        }
        return new KeyCodeCombination(KeyCode.F4, KeyCombination.ALT_DOWN);
    }

    /**
     * 判断是否显示全部关闭菜单项.
     *
     * @param openFrameCount 当前已打开窗口数
     * @return 窗口数大于 1 时返回 true
     */
    static boolean shouldShowCloseAll(int openFrameCount) {
        return openFrameCount > 1;
    }

    // 按当前打开窗口数量刷新全部关闭菜单项, 不重建 File 菜单以保留插件追加项
    private void updateCloseAllVisibility() {
        if (closeAllItem == null) {
            return;
        }
        boolean multiple = shouldShowCloseAll(GfvFrame.getOpenFrames().size());
        closeAllItem.setVisible(multiple);
        closeAllItem.setDisable(!multiple);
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
        MenuItem copyToClipboard = item("DrawingPadToClipboard", "Shortcut+Shift+C",
                "menu-edit-copy", app::copyGraphicsViewToClipboard);

        propertiesItem = itemText(ellipsis(loc.getMenu("Properties")), "Shortcut+E",
                "menu-view-properties", gui::showPropertiesForSelection);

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

        selectionSeparator = new SeparatorMenuItem();
        deleteSeparator = new SeparatorMenuItem();
        edit.setOnShowing(e -> {
            updateSelection();
            updateActions();
        });
        edit.getItems().addAll(
                undoItem, redoItem, new SeparatorMenuItem(),
                cutItem, copyItem, pasteItem, copyToClipboard, new SeparatorMenuItem(),
                insertImage, new SeparatorMenuItem(),
                propertiesItem, new SeparatorMenuItem(),
                selectAllItem, selectCurrentLayerItem, selectDescendantsItem, selectAncestorsItem,
                selectionSeparator,
                invertItem, showHideItem, showHideLabelsItem, deleteSeparator, deleteItem);
        return edit;
    }

    private Menu buildViewMenu() {
        Menu view = menu("View");
        algebraViewItem = new CheckMenuItem(loc.getMenu("AlgebraWindow"));
        algebraViewItem.setGraphic(GfvIcon.menuView("menu_view_algebra"));
        algebraViewItem.setAccelerator(KeyCombination.keyCombination("Shortcut+Shift+A"));
        algebraViewItem.setOnAction(e -> gui.setAlgebraViewVisible(algebraViewItem.isSelected()));

        graphicsViewItem = new CheckMenuItem(loc.getMenu("DrawingPad"));
        graphicsViewItem.setGraphic(GfvIcon.menuView("menu_view_graphics"));
        graphicsViewItem.setAccelerator(KeyCombination.keyCombination("Shortcut+Shift+1"));
        graphicsViewItem.setOnAction(e ->
                gui.setShowView(graphicsViewItem.isSelected(), App.VIEW_EUCLIDIAN));

        graphics2ViewItem = new CheckMenuItem(loc.getMenu("DrawingPad2"));
        graphics2ViewItem.setGraphic(GfvIcon.menuView("menu_view_graphics2"));
        graphics2ViewItem.setAccelerator(KeyCombination.keyCombination("Shortcut+Shift+2"));
        graphics2ViewItem.setOnAction(e ->
                gui.setShowView(graphics2ViewItem.isSelected(), App.VIEW_EUCLIDIAN2));

        spreadsheetItem = new CheckMenuItem(loc.getMenu("Spreadsheet"));
        spreadsheetItem.setGraphic(GfvIcon.menuView("menu_view_spreadsheet"));
        spreadsheetItem.setAccelerator(KeyCombination.keyCombination("Shortcut+Shift+S"));
        spreadsheetItem.setOnAction(e ->
                gui.setShowView(spreadsheetItem.isSelected(), App.VIEW_SPREADSHEET));
        casItem = new CheckMenuItem(loc.getMenu("CAS"));
        casItem.setGraphic(GfvIcon.menuView("menu_view_cas"));
        casItem.setAccelerator(KeyCombination.keyCombination("Shortcut+Shift+K"));
        casItem.setOnAction(e -> gui.setShowView(casItem.isSelected(), App.VIEW_CAS));
        euclidian3DItem = new CheckMenuItem(loc.getMenu("GraphicsView3D"));
        euclidian3DItem.setGraphic(GfvIcon.menuView("menu_view_graphics3D"));
        euclidian3DItem.setAccelerator(KeyCombination.keyCombination("Shortcut+Shift+3"));
        euclidian3DItem.setOnAction(e ->
                gui.setShowView(euclidian3DItem.isSelected(), App.VIEW_EUCLIDIAN3D));
        constructionProtocolItem = new CheckMenuItem(loc.getMenu("ConstructionProtocol"));
        constructionProtocolItem.setGraphic(GfvIcon.menuView("menu_view_construction_protocol"));
        constructionProtocolItem.setAccelerator(KeyCombination.keyCombination("Shortcut+Shift+L"));
        constructionProtocolItem.setOnAction(e ->
                gui.setShowView(constructionProtocolItem.isSelected(), App.VIEW_CONSTRUCTION_PROTOCOL));
        probabilityItem = new CheckMenuItem(loc.getMenu("ProbabilityCalculator"));
        probabilityItem.setGraphic(GfvIcon.menuView("menu_view_probability"));
        probabilityItem.setAccelerator(KeyCombination.keyCombination("Shortcut+Shift+P"));
        probabilityItem.setOnAction(e ->
                gui.setShowView(probabilityItem.isSelected(), App.VIEW_PROBABILITY_CALCULATOR));
        dataAnalysisItem = new CheckMenuItem(loc.getMenu("DataAnalysis"));
        dataAnalysisItem.setAccelerator(KeyCombination.keyCombination("Shortcut+Shift+D"));
        dataAnalysisItem.setOnAction(e ->
                gui.setShowView(dataAnalysisItem.isSelected(), App.VIEW_DATA_ANALYSIS));

        styleBarItem = new CheckMenuItem(loc.getMenu("AllowStyleBar"));
        styleBarItem.setOnAction(e -> gui.setStyleBarVisible(styleBarItem.isSelected()));

        keyboardItem = new CheckMenuItem(loc.getMenu("Keyboard"));
        keyboardItem.setGraphic(GfvIcon.menuView("menu_view_keyboard"));
        keyboardItem.setOnAction(e -> gui.setVirtualKeyboardVisible(keyboardItem.isSelected()));

        inputBarItem = new CheckMenuItem(loc.getMenu("InputField"));
        inputBarItem.setGraphic(GfvIcon.menuView("menu_view_input_bar"));
        inputBarItem.setOnAction(e -> gui.setInputBarVisible(inputBarItem.isSelected()));

        MenuItem layout = itemText(ellipsis(loc.getMenu("Layout")), null,
                "menu-view-properties", gui::showLayoutDialog);
        MenuItem refresh = item("Refresh", "Shortcut+F", "menu-view-refresh-views", () -> {
            app.refreshViews();
            gui.updateStyleBar();
        });
        MenuItem recompute = item("RecomputeAllViews", "Shortcut+R", null, () -> {
            app.getKernel().updateConstruction(true);
            app.setUnsaved();
        });

        view.getItems().addAll(
                algebraViewItem, spreadsheetItem, casItem, graphicsViewItem, graphics2ViewItem,
                euclidian3DItem, constructionProtocolItem, probabilityItem, dataAnalysisItem,
                styleBarItem, keyboardItem, inputBarItem, new SeparatorMenuItem(),
                layout, new SeparatorMenuItem(), refresh, recompute);
        syncViewChecks();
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

        // 标签
        Menu labelingMenu = menu("Labeling", "menu-options-labeling");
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

        // 字号
        Menu fontSizeMenu = menu("FontSize", "menu-options-font-size");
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

        // 语言：列出受支持语言，切换后即时刷新界面
        Menu languageMenu = menu("Language", "menu-options-language");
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

        MenuItem advanced = itemText(ellipsis(loc.getMenu("Advanced")), null,
                "menu-view-properties", () -> gui.showSettingsDialog(OptionType.GLOBAL));
        options.getItems().addAll(
                roundingMenu, new SeparatorMenuItem(),
                labelingMenu, new SeparatorMenuItem(),
                fontSizeMenu, algebraStyleMenu, languageMenu, new SeparatorMenuItem(),
                advanced, new SeparatorMenuItem(),
                item("Settings.Save", null, "menu-file-save", app::saveSettings),
                item("Settings.ResetDefault", null, null, gui::confirmRestoreDefaultSettings));
        options.setOnShowing(e -> syncOptionsChecks());
        return options;
    }

    private Menu buildToolsMenu() {
        Menu tools = menu("Tools");
        tools.getItems().addAll(
                itemText(ellipsis(loc.getMenu("Toolbar.Customize")), null, "menu-tools-customize",
                        gui::showToolbarConfigDialog),
                new SeparatorMenuItem(),
                itemText(ellipsis(loc.getMenu("Tool.CreateNew")), null, "menu-tools-new",
                        gui::showToolCreationDialog),
                itemText(ellipsis(loc.getMenu("Tool.Manage")), null, "menu-tools",
                        gui::showToolManagerDialog));
        return tools;
    }

    private Menu buildWindowMenu() {
        Menu window = menu("Window");
        window.getItems().add(item("NewWindow", null, "menu-file-new", gui::openNewWindow));
        windowListSeparator = new SeparatorMenuItem();
        windowListSeparator.setVisible(false);
        window.getItems().add(windowListSeparator);
        window.setOnShowing(e -> refreshWindowItems(window));
        return window;
    }

    /**
     * 刷新 Window 菜单中的已打开窗口列表, 保留插件追加的菜单项不受影响.
     *
     * @param window Window 菜单
     */
    private void refreshWindowItems(Menu window) {
        if (windowListSeparator == null) {
            return;
        }
        window.getItems().removeAll(windowListItems);
        windowListItems.clear();
        List<GfvFrame> frames = GfvFrame.getOpenFrames();
        boolean multiple = frames.size() > 1;
        windowListSeparator.setVisible(multiple);
        if (!multiple) {
            return;
        }
        int insertIndex = window.getItems().indexOf(windowListSeparator) + 1;
        ToggleGroup group = new ToggleGroup();
        GfvFrame current = gui.getFrame();
        for (int i = 0; i < frames.size(); i++) {
            GfvFrame frame = frames.get(i);
            StringBuilder label = new StringBuilder();
            label.append(i + 1);
            File file = frame.getApp().getCurrentFile();
            if (file != null) {
                label.append(' ').append(file.getName());
            }
            RadioMenuItem item = new RadioMenuItem(label.toString());
            item.setToggleGroup(group);
            item.setSelected(frame == current);
            item.setOnAction(e -> {
                frame.getStage().toFront();
                frame.getStage().requestFocus();
            });
            window.getItems().add(insertIndex++, item);
            windowListItems.add(item);
        }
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
        if (graphicsViewItem != null) {
            graphicsViewItem.setSelected(gui.showView(App.VIEW_EUCLIDIAN));
        }
        if (graphics2ViewItem != null) {
            graphics2ViewItem.setSelected(gui.showView(App.VIEW_EUCLIDIAN2));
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
        if (styleBarItem != null) {
            styleBarItem.setSelected(gui.isStyleBarVisible());
        }
        if (keyboardItem != null) {
            keyboardItem.setSelected(gui.isVirtualKeyboardVisible());
        }
        if (inputBarItem != null) {
            inputBarItem.setSelected(app.showAlgebraInput());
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
        boolean hasLayer = layer != -1;
        boolean justCreated = !app.getActiveEuclidianView()
                .getEuclidianController().getJustCreatedGeos().isEmpty();

        boolean deleteAllowed = hasLayer || justCreated;
        boolean singleLayer = layer >= 0;
        copyItem.setDisable(!hasSelection);
        cutItem.setDisable(!hasSelection);
        pasteItem.setDisable(!CutPasteUtil.canPaste(app));
        deleteItem.setDisable(!deleteAllowed);
        deleteItem.setVisible(deleteAllowed);
        deleteSeparator.setVisible(deleteAllowed);
        showHideItem.setDisable(!hasLayer);
        showHideItem.setVisible(hasLayer);
        showHideLabelsItem.setDisable(!hasLayer);
        showHideLabelsItem.setVisible(hasLayer);
        selectCurrentLayerItem.setDisable(!singleLayer);
        selectCurrentLayerItem.setVisible(singleLayer);
        invertItem.setDisable(!hasSelection);
        invertItem.setVisible(hasSelection);
        selectAncestorsItem.setDisable(!hasSelection);
        selectAncestorsItem.setVisible(hasSelection);
        selectDescendantsItem.setDisable(!hasSelection);
        selectDescendantsItem.setVisible(hasSelection);
        selectionSeparator.setVisible(hasSelection);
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

    /**
     * 创建带图标的子菜单.
     *
     * @param key 本地化键
     * @param icon 菜单图标逻辑名称
     * @return 子菜单
     */
    private Menu menu(String key, String icon) {
        Menu menu = menu(key);
        if (icon != null) {
            menu.setGraphic(GfvIcon.menuView(icon));
        }
        return menu;
    }

    /**
     * 为菜单文案追加省略号, 表示点击后会打开对话框.
     *
     * @param text 原始文案
     * @return 追加省略号后的文案
     */
    private String ellipsis(String text) {
        return text + "...";
    }

    private MenuItem item(String key, String accelerator, String icon, Runnable action) {
        return item(key, accelerator, icon, action, false);
    }

    private MenuItem item(String key, String accelerator, String icon, Runnable action, boolean disabled) {
        return itemText(loc.getMenu(key), accelerator, icon, action, disabled);
    }

    /**
     * 创建使用完整文案的菜单项.
     *
     * @param text 菜单文案
     * @param accelerator 快捷键描述, 可为 null
     * @param icon 菜单图标逻辑名称, 可为 null
     * @param action 点击动作, 可为 null
     * @return 菜单项
     */
    private MenuItem itemText(String text, String accelerator, String icon, Runnable action) {
        return itemText(text, accelerator, icon, action, false);
    }

    /**
     * 创建使用完整文案的菜单项.
     *
     * @param text 菜单文案
     * @param accelerator 快捷键描述, 可为 null
     * @param icon 菜单图标逻辑名称, 可为 null
     * @param action 点击动作, 可为 null
     * @param disabled 是否强制禁用
     * @return 菜单项
     */
    private MenuItem itemText(String text, String accelerator, String icon, Runnable action,
            boolean disabled) {
        MenuItem item = new MenuItem(text);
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
