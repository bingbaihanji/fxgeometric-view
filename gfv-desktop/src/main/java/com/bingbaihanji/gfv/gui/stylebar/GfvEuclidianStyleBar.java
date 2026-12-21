package com.bingbaihanji.gfv.gui.stylebar;

import java.util.ArrayList;
import java.util.List;

import com.bingbaihanji.geo.common.awt.GColor;
import com.bingbaihanji.geo.common.awt.GFont;
import com.bingbaihanji.geo.common.euclidian.EuclidianConstants;
import com.bingbaihanji.geo.common.euclidian.EuclidianStyleBar;
import com.bingbaihanji.geo.common.euclidian.EuclidianStyleBarSelection;
import com.bingbaihanji.geo.common.euclidian.EuclidianStyleBarStatic;
import com.bingbaihanji.geo.common.euclidian.EuclidianView;
import com.bingbaihanji.geo.common.kernel.algos.AlgoTableText;
import com.bingbaihanji.geo.common.kernel.geos.AngleProperties;
import com.bingbaihanji.geo.common.kernel.geos.GProperty;
import com.bingbaihanji.geo.common.kernel.geos.GeoAngle.AngleStyle;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.GeoText;
import com.bingbaihanji.geo.common.kernel.geos.PointProperties;
import com.bingbaihanji.geo.common.kernel.geos.TextProperties;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.geo.common.plugin.EuclidianStyleConstants;
import com.bingbaihanji.geo.common.util.debug.Log;
import com.bingbaihanji.geo.javafx.awt.FxColorUtil;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.euclidian.EuclidianViewFx;
import com.bingbaihanji.gfv.gui.GfvGuiManager;
import com.bingbaihanji.gfv.gui.GfvIcon;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.CheckMenuItem;
import javafx.scene.control.Label;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Line;

/**
 * GFV 绘图区样式栏 (对照 GeoGebra desktop 的 EuclidianStyleBarD 移植).
 * <p>
 * 无选中对象时显示视图按钮 (坐标轴, 网格, 标准视图, 点捕捉模式); 选中对象或绘图默认对象时显示样式按钮
 * (颜色, 线型/线宽, 点样式, 标签, 固定, 删除, 文字样式, 角度间隔, 文本对齐, 表格文字格式).
 * 动作调用公共 {@link EuclidianStyleBarStatic} 以保持与 GeoGebra 一致.
 */
public class GfvEuclidianStyleBar extends HBox implements EuclidianStyleBar {

    /**
     * 文本水平对齐值, 与 AlignDrawText 消费的 -1/0/1 保持一致.
     */
    static final int HORIZONTAL_ALIGN_LEFT = -1;
    static final int HORIZONTAL_ALIGN_CENTER = 0;
    static final int HORIZONTAL_ALIGN_RIGHT = 1;

    private static final int[] HORIZONTAL_ALIGNMENTS = {
        HORIZONTAL_ALIGN_LEFT, HORIZONTAL_ALIGN_CENTER, HORIZONTAL_ALIGN_RIGHT
    };

    private static final int[] POINT_CAPTURE_MODES = {
        EuclidianStyleConstants.POINT_CAPTURING_AUTOMATIC,
        EuclidianStyleConstants.POINT_CAPTURING_ON,
        EuclidianStyleConstants.POINT_CAPTURING_ON_GRID,
        EuclidianStyleConstants.POINT_CAPTURING_OFF
    };

    private static final String[] POINT_CAPTURE_KEYS = {
        "Labeling.automatic", "SnapToGrid", "FixedToGrid", "Off"
    };

    private static final String[] ALIGN_KEYS = {
        "stylebar.AlignLeft", "stylebar.AlignCenter", "stylebar.AlignRight"
    };

    private static final String[] TABLE_JUSTIFICATION = {"l", "c", "r"};

    private static final String[] TABLE_ALIGN_ICON_KEYS = {
        "stylingbar_spreadsheet_align_left",
        "stylingbar_spreadsheet_align_center",
        "stylingbar_spreadsheet_align_right"
    };

    private final GfvApp app;
    private final GfvGuiManager gui;
    private final EuclidianViewFx view;
    private final Localization loc;
    private final EuclidianStyleBarSelection selection;

    private final HBox viewBox = new HBox(2);
    private final HBox styleBox = new HBox(2);

    private final ToggleButton axesButton = new ToggleButton();
    private final ToggleButton gridButton = new ToggleButton();
    private final Button standardViewButton = new Button();
    private final MenuButton pointCaptureButton = new MenuButton();

    private final MenuButton colorButton = new MenuButton();
    private final Circle colorSwatch = new Circle(6);
    private final MenuButton lineButton = new MenuButton();
    private final MenuButton pointButton = new MenuButton();
    private final MenuButton labelButton = new MenuButton();
    private final ToggleButton fixButton = new ToggleButton();
    private final Button deleteButton = new Button();
    private final ToggleButton boldButton = new ToggleButton("B");
    private final ToggleButton italicButton = new ToggleButton("I");
    private final MenuButton textSizeButton = new MenuButton("A");
    private final MenuButton angleButton = new MenuButton();
    private final MenuButton textAlignButton = new MenuButton();
    private final MenuButton tableJustifyButton = new MenuButton();
    private final MenuButton tableBracketButton = new MenuButton();
    private final ToggleButton tableLinesVButton = new ToggleButton();
    private final ToggleButton tableLinesHButton = new ToggleButton();

    private final List<CheckMenuItem> pointCaptureItems = new ArrayList<>();
    private final List<CheckMenuItem> angleIntervalItems = new ArrayList<>();
    private final List<CheckMenuItem> textAlignItems = new ArrayList<>();
    private final List<CheckMenuItem> tableJustifyItems = new ArrayList<>();
    private final List<CheckMenuItem> tableBracketItems = new ArrayList<>();

    private int mode = -1;
    /** 当前点捕捉菜单选中索引, 对应菜单顺序 0=自动, 1=吸附网格, 2=固定网格, 3=关闭. */
    private int pointCaptureIndex;
    private List<GeoElement> activeGeoList = new ArrayList<>();
    private String tableSpecialJustification;
    private int tableJustifyIndex;
    private int tableBracketSelectedIndex;

    public GfvEuclidianStyleBar(GfvApp app, GfvGuiManager gui, EuclidianViewFx view) {
        this.app = app;
        this.gui = gui;
        this.view = view;
        this.loc = app.getLocalization();
        this.selection = new EuclidianStyleBarSelection(app, view.getEuclidianController());

        getStyleClass().add("gfv-stylebar");
        setAlignment(Pos.CENTER_RIGHT);
        setSpacing(2);
        setPadding(new Insets(1, 2, 1, 2));

        buildViewButtons();
        buildStyleButtons();
        viewBox.setAlignment(Pos.CENTER_RIGHT);
        styleBox.setAlignment(Pos.CENTER_RIGHT);
        getChildren().addAll(viewBox, styleBox);

        updateButtonPointCapture(view.getPointCapturingMode());
        setMode(app.getMode());
        setLabels();
    }

    /**
     * 将点捕捉模式常量转换为菜单选中索引.
     *
     * @param mode 点捕捉模式常量
     * @return 菜单选中索引
     */
    static int modeToPointCaptureIndex(int mode) {
        switch (mode) {
            case EuclidianStyleConstants.POINT_CAPTURING_ON:
                return 1;
            case EuclidianStyleConstants.POINT_CAPTURING_ON_GRID:
                return 2;
            case EuclidianStyleConstants.POINT_CAPTURING_OFF:
                return 3;
            case EuclidianStyleConstants.POINT_CAPTURING_AUTOMATIC:
            default:
                return 0;
        }
    }

    /**
     * 将点捕捉菜单选中索引转换为模式常量.
     *
     * @param index 菜单选中索引
     * @return 点捕捉模式常量
     */
    static int pointCaptureIndexToMode(int index) {
        switch (index) {
            case 1:
                return EuclidianStyleConstants.POINT_CAPTURING_ON;
            case 2:
                return EuclidianStyleConstants.POINT_CAPTURING_ON_GRID;
            case 3:
                return EuclidianStyleConstants.POINT_CAPTURING_OFF;
            case 0:
            default:
                return EuclidianStyleConstants.POINT_CAPTURING_AUTOMATIC;
        }
    }

    /**
     * @return 角度间隔菜单项数量, 不含 UNBOUNDED.
     */
    static int angleIntervalCount() {
        return AngleStyle.values().length - 1;
    }

    /**
     * 根据菜单索引获取角度样式.
     *
     * @param index 菜单索引
     * @return 角度样式
     */
    static AngleStyle angleIntervalStyle(int index) {
        AngleStyle[] styles = AngleStyle.values();
        if (index < 0 || index >= styles.length - 1) {
            return AngleStyle.ANTICLOCKWISE;
        }
        return styles[index];
    }

    /**
     * 计算表格文字当前括号样式索引, 参照 desktop 用开闭符号拼接后匹配 bracketArray.
     *
     * @param table 表格文字算法
     * @return 括号样式索引, 0 表示无括号
     */
    static int tableBracketIndex(AlgoTableText table) {
        if (table == null) {
            return 0;
        }
        String symbol = table.getOpenSymbol() + " " + table.getCloseSymbol();
        for (int i = 0; i < EuclidianStyleBarStatic.bracketArray.length; i++) {
            if (symbol.equals(EuclidianStyleBarStatic.bracketArray[i])) {
                return i;
            }
        }
        return 0;
    }

    /**
     * 获取表格文字对齐字符, 默认左对齐.
     *
     * @param table 表格文字算法
     * @return 对齐字符串
     */
    static String getTableJustification(AlgoTableText table) {
        if (table == null) {
            return "l";
        }
        String justification = table.getJustification();
        return justification == null || justification.isEmpty() ? "l" : justification;
    }

    /**
     * 对选中 GeoText 应用水平对齐.
     *
     * @param geos 选中对象
     * @param alignment 水平对齐值 -1/0/1
     * @return 是否有对象发生变化
     */
    static boolean applyHorizontalAlignment(List<GeoElement> geos, int alignment) {
        boolean changed = false;
        for (int i = 0; i < geos.size(); i++) {
            GeoElement geo = geos.get(i);
            if (!(geo instanceof GeoText)) {
                continue;
            }
            GeoText text = (GeoText) geo;
            Integer current = text.getHorizontalAlignment();
            if (current == null || current.intValue() != alignment) {
                text.setHorizontalAlignment(alignment);
                text.updateVisualStyleRepaint(GProperty.FONT);
                changed = true;
            }
        }
        return changed;
    }

    private void buildViewButtons() {
        axesButton.setFocusTraversable(false);
        axesButton.setGraphic(GfvIcon.stylingbarView("stylingbar_graphicsview_show_or_hide_the_axes"));
        axesButton.setOnAction(e -> {
            boolean changed = EuclidianStyleBarStatic.processAxes(view);
            if (changed) {
                app.storeUndoInfo();
            }
            updateStyleBar();
        });

        gridButton.setFocusTraversable(false);
        gridButton.setGraphic(GfvIcon.stylingbarView("stylingbar_graphicsview_show_or_hide_the_grid"));
        gridButton.setOnAction(e -> {
            boolean changed = EuclidianStyleBarStatic.processGrid(view);
            if (changed) {
                app.storeUndoInfo();
            }
            updateStyleBar();
        });

        standardViewButton.setFocusTraversable(false);
        standardViewButton.setGraphic(GfvIcon.stylingbarView("stylingbar_graphicsview_standardview"));
        standardViewButton.setOnAction(e -> {
            app.setStandardView();
            app.storeUndoInfo();
            updateStyleBar();
        });

        buildPointCaptureMenu();
        viewBox.getChildren().addAll(axesButton, gridButton, standardViewButton, pointCaptureButton);
    }

    private void buildPointCaptureMenu() {
        pointCaptureButton.setFocusTraversable(false);
        setMenuIcon(pointCaptureButton, "stylingbar_graphicsview_point_capturing", "PC");
        pointCaptureButton.setOnShowing(e -> updatePointCaptureMenu());
        for (int i = 0; i < POINT_CAPTURE_MODES.length; i++) {
            final int captureMode = POINT_CAPTURE_MODES[i];
            CheckMenuItem item = new CheckMenuItem();
            item.setOnAction(e -> applyPointCaptureMode(captureMode));
            pointCaptureButton.getItems().add(item);
            pointCaptureItems.add(item);
        }
    }

    private void buildStyleButtons() {
        colorButton.setFocusTraversable(false);
        colorButton.setGraphic(colorSwatch);
        colorButton.setOnShowing(e -> buildColorMenu());

        lineButton.setFocusTraversable(false);
        lineButton.setGraphic(new Line(0, 0, 24, 0));
        lineButton.setOnShowing(e -> buildLineMenu());

        pointButton.setFocusTraversable(false);
        pointButton.setText("●");
        pointButton.setOnShowing(e -> buildPointMenu());

        labelButton.setFocusTraversable(false);
        labelButton.setGraphic(GfvIcon.menuView("menu-options-labeling"));
        if (labelButton.getGraphic() == null) {
            labelButton.setText("L");
        }
        labelButton.setOnShowing(e -> buildLabelMenu());

        fixButton.setFocusTraversable(false);
        fixButton.setGraphic(GfvIcon.stylingbarView("stylingbar_object_unfixed"));
        fixButton.setOnAction(e -> toggleFixed());

        deleteButton.setFocusTraversable(false);
        deleteButton.setGraphic(GfvIcon.menuView("menu-edit-delete"));
        deleteButton.setOnAction(e -> deleteSelected());

        boldButton.setFocusTraversable(false);
        boldButton.setStyle("-fx-font-weight: bold;");
        boldButton.setOnAction(e -> toggleFontStyle(GFont.BOLD, boldButton.isSelected()));

        italicButton.setFocusTraversable(false);
        italicButton.setStyle("-fx-font-style: italic;");
        italicButton.setOnAction(e -> toggleFontStyle(GFont.ITALIC, italicButton.isSelected()));

        textSizeButton.setFocusTraversable(false);
        textSizeButton.setOnShowing(e -> buildTextSizeMenu());

        buildAngleIntervalMenu();
        buildTextAlignmentMenu();
        buildTableTextMenus();

        styleBox.getChildren().addAll(colorButton, lineButton, pointButton, labelButton,
                fixButton, boldButton, italicButton, textSizeButton, angleButton,
                textAlignButton, tableJustifyButton, tableLinesVButton, tableLinesHButton,
                tableBracketButton, deleteButton);
    }

    private void buildAngleIntervalMenu() {
        angleButton.setFocusTraversable(false);
        setMenuIcon(angleButton, "stylebar_angle_interval", "∠");
        angleButton.setOnShowing(e -> updateAngleIntervalMenuSelection());
        for (int i = 0; i < angleIntervalCount(); i++) {
            final int styleIndex = angleIntervalStyle(i).getXmlVal();
            CheckMenuItem item = new CheckMenuItem();
            item.setOnAction(e -> applyAngleInterval(styleIndex));
            angleButton.getItems().add(item);
            angleIntervalItems.add(item);
        }
    }

    private void buildTextAlignmentMenu() {
        textAlignButton.setFocusTraversable(false);
        setMenuIcon(textAlignButton, "stylingbar_spreadsheet_align_left", "≡");
        textAlignButton.setOnShowing(e -> updateTextAlignmentMenuSelection());
        for (int i = 0; i < HORIZONTAL_ALIGNMENTS.length; i++) {
            final int alignment = HORIZONTAL_ALIGNMENTS[i];
            CheckMenuItem item = new CheckMenuItem();
            item.setGraphic(GfvIcon.stylingbarView(TABLE_ALIGN_ICON_KEYS[i]));
            item.setOnAction(e -> applyTextAlignment(alignment));
            textAlignButton.getItems().add(item);
            textAlignItems.add(item);
        }
    }

    private void buildTableTextMenus() {
        tableJustifyButton.setFocusTraversable(false);
        setMenuIcon(tableJustifyButton, "stylingbar_spreadsheet_align_left", "≡");
        for (int i = 0; i < TABLE_JUSTIFICATION.length; i++) {
            final int index = i;
            CheckMenuItem item = new CheckMenuItem();
            item.setGraphic(GfvIcon.stylingbarView(TABLE_ALIGN_ICON_KEYS[i]));
            item.setOnAction(e -> {
                tableSpecialJustification = null;
                tableJustifyIndex = index;
                applyTableTextFormat();
            });
            tableJustifyButton.getItems().add(item);
            tableJustifyItems.add(item);
        }

        tableBracketButton.setFocusTraversable(false);
        tableBracketButton.setText("{}");
        for (int i = 0; i < EuclidianStyleBarStatic.bracketArray.length; i++) {
            final int index = i;
            CheckMenuItem item = new CheckMenuItem(EuclidianStyleBarStatic.bracketArray[i]);
            item.setOnAction(e -> {
                tableBracketSelectedIndex = index;
                applyTableTextFormat();
            });
            tableBracketButton.getItems().add(item);
            tableBracketItems.add(item);
        }

        tableLinesVButton.setFocusTraversable(false);
        tableLinesVButton.setGraphic(new Line(0, 0, 0, 14));
        tableLinesVButton.setOnAction(e -> applyTableTextFormat());

        tableLinesHButton.setFocusTraversable(false);
        tableLinesHButton.setGraphic(new Line(0, 0, 14, 0));
        tableLinesHButton.setOnAction(e -> applyTableTextFormat());
    }

    private void buildColorMenu() {
        colorButton.getItems().clear();
        GColor[] palette = {GColor.BLACK, GColor.GRAY, GColor.LIGHT_GRAY, GColor.WHITE,
                GColor.RED, GColor.ORANGE, GColor.YELLOW, GColor.GREEN, GColor.DARK_GREEN,
                GColor.BLUE, GColor.PURPLE, GColor.MAGENTA, GColor.CYAN, GColor.DARK_CYAN};
        for (GColor color : palette) {
            Circle swatch = new Circle(6, FxColorUtil.toFxColor(color));
            swatch.setStroke(Color.DARKGRAY);
            MenuItem item = new MenuItem("", swatch);
            item.setOnAction(e -> applyColor(color));
            colorButton.getItems().add(item);
        }
    }

    private void buildLineMenu() {
        lineButton.getItems().clear();
        for (int width = 1; width <= 5; width++) {
            final int w = width;
            Line preview = new Line(0, 0, 26, 0);
            preview.setStrokeWidth(width);
            MenuItem item = new MenuItem(String.valueOf(width), preview);
            item.setOnAction(e -> applyLineStyle(w));
            lineButton.getItems().add(item);
        }
    }

    private void buildPointMenu() {
        pointButton.getItems().clear();
        int[] sizes = {2, 3, 4, 5, 6};
        for (int i = 0; i < sizes.length; i++) {
            final int size = sizes[i];
            final int styleIndex = i % EquidViewStatics.pointStyleCount();
            Circle dot = new Circle(size / 2.0 + 1, Color.BLACK);
            MenuItem item = new MenuItem(String.valueOf(size), dot);
            item.setOnAction(e -> applyPointStyle(styleIndex, size));
            pointButton.getItems().add(item);
        }
    }

    private void buildLabelMenu() {
        labelButton.getItems().clear();
        String[] keys = {"Labeling.off", "Name", "NameAndValue", "Value", "Caption"};
        int[] modes = {-1, 0, 1, 2, 3};
        for (int i = 0; i < modes.length; i++) {
            final int labelMode = modes[i];
            String text = loc.getMenu(keys[i]);
            CheckMenuItem item = new CheckMenuItem(text);
            if (i == 0) {
                item.setSelected(activeGeoList.stream().noneMatch(GeoElement::isLabelVisible));
            } else if (!activeGeoList.isEmpty()) {
                GeoElement first = activeGeoList.get(0);
                item.setSelected(first.isLabelVisible() && first.getLabelMode() == labelMode);
            }
            item.setOnAction(e -> applyLabelMode(labelMode));
            labelButton.getItems().add(item);
        }
    }

    private void buildTextSizeMenu() {
        textSizeButton.getItems().clear();
        for (int index = -2; index <= 4; index++) {
            final int sizeIndex = index;
            String text = index > 0 ? "+" + index : String.valueOf(index);
            MenuItem item = new MenuItem(text);
            item.setOnAction(e -> applyTextSize(sizeIndex));
            textSizeButton.getItems().add(item);
        }
    }

    // ------------------------------------------------------------------
    // 应用动作
    // ------------------------------------------------------------------

    private void applyPointCaptureMode(int captureMode) {
        view.setPointCapturing(captureMode);
        updateButtonPointCapture(captureMode);
        app.updateStyleBars();
    }

    private void applyAngleInterval(int styleIndex) {
        if (activeGeoList.isEmpty()) {
            return;
        }
        boolean changed = EuclidianStyleBarStatic.applyAngleInterval(activeGeoList, styleIndex);
        if (changed) {
            app.storeUndoInfo();
        }
        updateStyleBar();
    }

    private void applyTextAlignment(int alignment) {
        if (activeGeoList.isEmpty()) {
            return;
        }
        boolean changed = applyHorizontalAlignment(activeGeoList, alignment);
        if (changed) {
            app.storeUndoInfo();
        }
        updateStyleBar();
    }

    private void applyTableTextFormat() {
        if (activeGeoList.isEmpty()
                || EuclidianStyleBarStatic.updateTableText(activeGeoList, mode) == null) {
            return;
        }
        String justification = tableSpecialJustification != null
                ? tableSpecialJustification
                : TABLE_JUSTIFICATION[tableJustifyIndex];
        EuclidianStyleBarStatic.applyTableTextFormat(activeGeoList, justification,
                tableLinesHButton.isSelected(), tableLinesVButton.isSelected(),
                tableBracketSelectedIndex, app);
        app.storeUndoInfo();
        updateStyleBar();
    }

    private void applyColor(GColor color) {
        if (activeGeoList.isEmpty()) {
            return;
        }
        boolean changed = EuclidianStyleBarStatic.applyColor(color, 1.0, activeGeoList);
        if (changed) {
            app.storeUndoInfo();
        }
        updateStyleBar();
    }

    private void applyLineStyle(int width) {
        if (activeGeoList.isEmpty()) {
            return;
        }
        boolean changed = EuclidianStyleBarStatic.applyLineStyle(0, width, app, activeGeoList);
        if (changed) {
            app.storeUndoInfo();
        }
        updateStyleBar();
    }

    private void applyPointStyle(int styleIndex, int size) {
        if (activeGeoList.isEmpty()) {
            return;
        }
        boolean changed = EuclidianStyleBarStatic.applyPointStyle(activeGeoList, styleIndex, size);
        if (changed) {
            app.storeUndoInfo();
        }
        updateStyleBar();
    }

    private void applyLabelMode(int labelMode) {
        if (activeGeoList.isEmpty()) {
            return;
        }
        for (GeoElement geo : activeGeoList) {
            if (labelMode < 0) {
                geo.setLabelVisible(false);
            } else {
                geo.setLabelVisible(true);
                geo.setLabelMode(labelMode);
            }
            geo.updateVisualStyleRepaint(GProperty.LABEL_STYLE);
        }
        app.storeUndoInfo();
        updateStyleBar();
    }

    private void toggleFixed() {
        if (activeGeoList.isEmpty()) {
            return;
        }
        boolean allLocked = activeGeoList.stream().allMatch(GeoElement::isLocked);
        for (GeoElement geo : activeGeoList) {
            if (geo.isFixable()) {
                geo.setFixed(!allLocked);
                geo.updateVisualStyle(GProperty.COMBINED);
            }
        }
        app.storeUndoInfo();
        updateStyleBar();
    }

    private void toggleFontStyle(int mask, boolean add) {
        if (activeGeoList.isEmpty()) {
            return;
        }
        boolean changed = EuclidianStyleBarStatic.applyFontStyle(activeGeoList, mask, add);
        if (changed) {
            app.storeUndoInfo();
        }
        updateStyleBar();
    }

    private void applyTextSize(int index) {
        if (activeGeoList.isEmpty()) {
            return;
        }
        boolean changed = EuclidianStyleBarStatic.applyTextSize(activeGeoList, index);
        if (changed) {
            app.storeUndoInfo();
        }
        updateStyleBar();
    }

    private void deleteSelected() {
        if (activeGeoList.isEmpty()) {
            return;
        }
        List<GeoElement> copy = new ArrayList<>(activeGeoList);
        for (GeoElement geo : copy) {
            if (!geo.isProtected(com.bingbaihanji.geo.common.plugin.EventType.REMOVE)) {
                geo.removeOrSetUndefinedIfHasFixedDescendent();
            }
        }
        app.storeUndoInfo();
        updateStyleBar();
    }

    // ------------------------------------------------------------------
    // 菜单状态同步
    // ------------------------------------------------------------------

    private void updatePointCaptureMenu() {
        for (int i = 0; i < pointCaptureItems.size(); i++) {
            pointCaptureItems.get(i).setSelected(i == pointCaptureIndex);
        }
    }

    private void updateAngleIntervalMenuSelection() {
        if (angleIntervalItems.isEmpty()) {
            return;
        }
        GeoElement angleGeo = EuclidianStyleBarStatic.checkGeosForAngleInterval(activeGeoList);
        if (!(angleGeo instanceof AngleProperties)) {
            for (int i = 0; i < angleIntervalItems.size(); i++) {
                angleIntervalItems.get(i).setSelected(false);
            }
            return;
        }
        int selectedStyle = ((AngleProperties) angleGeo).getAngleStyle().getXmlVal();
        for (int i = 0; i < angleIntervalItems.size(); i++) {
            angleIntervalItems.get(i).setSelected(angleIntervalStyle(i).getXmlVal() == selectedStyle);
        }
    }

    private void updateTextAlignmentMenuSelection() {
        if (textAlignItems.isEmpty()) {
            return;
        }
        int current = HORIZONTAL_ALIGN_RIGHT;
        if (!activeGeoList.isEmpty() && activeGeoList.get(0) instanceof GeoText) {
            Integer alignment = ((GeoText) activeGeoList.get(0)).getHorizontalAlignment();
            current = alignment == null ? HORIZONTAL_ALIGN_RIGHT : alignment.intValue();
        }
        for (int i = 0; i < textAlignItems.size(); i++) {
            textAlignItems.get(i).setSelected(HORIZONTAL_ALIGNMENTS[i] == current);
        }
        setMenuIcon(textAlignButton, alignmentIconName(current), "≡");
    }

    private void updateTableTextControls() {
        AlgoTableText tableText = EuclidianStyleBarStatic.updateTableText(activeGeoList, mode);
        boolean tableAvailable = tableText != null;
        tableJustifyButton.setVisible(tableAvailable);
        tableJustifyButton.setManaged(tableAvailable);
        tableBracketButton.setVisible(tableAvailable);
        tableBracketButton.setManaged(tableAvailable);
        tableLinesVButton.setVisible(tableAvailable);
        tableLinesVButton.setManaged(tableAvailable);
        tableLinesHButton.setVisible(tableAvailable);
        tableLinesHButton.setManaged(tableAvailable);
        if (!tableAvailable) {
            tableSpecialJustification = null;
            tableJustifyIndex = 0;
            tableBracketSelectedIndex = 0;
            return;
        }
        String justification = getTableJustification(tableText);
        if ("c".equals(justification)) {
            tableJustifyIndex = 1;
            tableSpecialJustification = null;
        } else if ("r".equals(justification)) {
            tableJustifyIndex = 2;
            tableSpecialJustification = null;
        } else if ("l".equals(justification)) {
            tableJustifyIndex = 0;
            tableSpecialJustification = null;
        } else {
            tableJustifyIndex = 0;
            tableSpecialJustification = justification;
        }
        tableBracketSelectedIndex = tableBracketIndex(tableText);
        for (int i = 0; i < tableJustifyItems.size(); i++) {
            tableJustifyItems.get(i).setSelected(i == tableJustifyIndex);
        }
        for (int i = 0; i < tableBracketItems.size(); i++) {
            tableBracketItems.get(i).setSelected(i == tableBracketSelectedIndex);
        }
        tableLinesVButton.setSelected(tableText.isVerticalLines());
        tableLinesHButton.setSelected(tableText.isHorizontalLines());
        setMenuIcon(tableJustifyButton, TABLE_ALIGN_ICON_KEYS[tableJustifyIndex], "≡");
    }

    private static String alignmentIconName(int alignment) {
        switch (alignment) {
            case HORIZONTAL_ALIGN_CENTER:
                return TABLE_ALIGN_ICON_KEYS[1];
            case HORIZONTAL_ALIGN_RIGHT:
                return TABLE_ALIGN_ICON_KEYS[2];
            case HORIZONTAL_ALIGN_LEFT:
            default:
                return TABLE_ALIGN_ICON_KEYS[0];
        }
    }

    private static void setMenuIcon(MenuButton button, String iconName, String fallbackText) {
        button.setGraphic(GfvIcon.stylingbarView(iconName));
        if (button.getGraphic() == null) {
            button.setText(fallbackText);
        }
    }

    // ------------------------------------------------------------------
    // EuclidianStyleBar 接口实现
    // ------------------------------------------------------------------

    @Override
    public void setMode(int mode) {
        this.mode = mode;
        if (mode >= 0 && selection.getDefaultMap().containsKey(mode)) {
            selection.updateDefaultsForMode(mode);
        }
        updateStyleBar();
    }

    @Override
    public void setLabels() {
        axesButton.setTooltip(new Tooltip(loc.getMenu("ShowAxes")));
        gridButton.setTooltip(new Tooltip(loc.getMenu("ShowGrid")));
        standardViewButton.setTooltip(new Tooltip(loc.getMenu("StandardView")));
        pointCaptureButton.setTooltip(new Tooltip(loc.getMenu("stylebar.Capture")));
        colorButton.setTooltip(new Tooltip(loc.getPlain("Color")));
        lineButton.setTooltip(new Tooltip(loc.getMenu("LineStyle")));
        pointButton.setTooltip(new Tooltip(loc.getMenu("PointStyle")));
        labelButton.setTooltip(new Tooltip(loc.getMenu("LabelStyle")));
        fixButton.setTooltip(new Tooltip(loc.getMenu("FixObject")));
        deleteButton.setTooltip(new Tooltip(loc.getMenu("Delete")));
        textSizeButton.setTooltip(new Tooltip(loc.getMenu("FontSize")));
        angleButton.setTooltip(new Tooltip(loc.getMenu("AngleBetween")));
        textAlignButton.setTooltip(new Tooltip(loc.getMenu("stylebar.Align")));
        tableJustifyButton.setTooltip(new Tooltip(loc.getMenu("stylebar.Align")));
        tableBracketButton.setTooltip(new Tooltip(loc.getMenu("stylebar.Bracket")));
        tableLinesVButton.setTooltip(new Tooltip(loc.getMenu("stylebar.VerticalLine")));
        tableLinesHButton.setTooltip(new Tooltip(loc.getMenu("stylebar.HorizontalLine")));

        for (int i = 0; i < pointCaptureItems.size() && i < POINT_CAPTURE_KEYS.length; i++) {
            pointCaptureItems.get(i).setText(loc.getMenu(POINT_CAPTURE_KEYS[i]));
        }
        for (int i = 0; i < angleIntervalItems.size() && i < angleIntervalCount(); i++) {
            AngleStyle style = angleIntervalStyle(i);
            angleIntervalItems.get(i).setText(loc.getPlainDefault(
                    "AngleBetweenAB.short", "%0 to %1", style.getMin(), style.getMax()));
        }
        for (int i = 0; i < textAlignItems.size() && i < ALIGN_KEYS.length; i++) {
            textAlignItems.get(i).setText(loc.getMenu(ALIGN_KEYS[i]));
        }
        for (int i = 0; i < tableJustifyItems.size() && i < ALIGN_KEYS.length; i++) {
            tableJustifyItems.get(i).setText(loc.getMenu(ALIGN_KEYS[i]));
        }
    }

    @Override
    public void restoreDefaultGeo() {
        selection.restoreConstructionDefaults();
        updateStyleBar();
    }

    @Override
    public void updateStyleBar() {
        if (!Platform.isFxApplicationThread()) {
            Platform.runLater(this::updateStyleBar);
            return;
        }
        try {
            activeGeoList = new ArrayList<>(selection.getGeos());
        } catch (RuntimeException e) {
            Log.debug(e);
            activeGeoList = new ArrayList<>();
        }
        pointCaptureIndex = modeToPointCaptureIndex(view.getPointCapturingMode());
        updatePointCaptureMenu();
        boolean captureAvailable = !EuclidianView.isPenMode(mode)
                && mode != EuclidianConstants.MODE_DELETE
                && mode != EuclidianConstants.MODE_ERASER;
        pointCaptureButton.setVisible(captureAvailable);
        pointCaptureButton.setManaged(captureAvailable);

        axesButton.setSelected(view.getShowAxis(0) || view.getShowAxis(1));
        gridButton.setSelected(view.getShowGrid());

        boolean hasStyleTarget = !activeGeoList.isEmpty();
        viewBox.setVisible(!hasStyleTarget);
        viewBox.setManaged(!hasStyleTarget);
        styleBox.setVisible(hasStyleTarget);
        styleBox.setManaged(hasStyleTarget);

        if (!hasStyleTarget) {
            return;
        }
        GeoElement first = activeGeoList.get(0);
        colorSwatch.setFill(FxColorUtil.toFxColor(first.getObjectColor()));
        colorSwatch.setStroke(Color.DARKGRAY);
        Label linePreview = new Label();
        linePreview.setGraphic(new Line(0, 0, 20, 0));
        ((Line) linePreview.getGraphic()).setStrokeWidth(Math.max(1, first.getLineThickness()));
        lineButton.setGraphic(linePreview.getGraphic());
        lineButton.setText(first.getLineThickness() + "");

        pointButton.setDisable(!(first instanceof PointProperties)
                && !(first.getGeoElementForPropertiesDialog() instanceof PointProperties));
        labelButton.setDisable(!first.isLabelShowable() && !first.isGeoAngle());
        fixButton.setSelected(first.isLocked());
        fixButton.setGraphic(GfvIcon.stylingbarView(
                first.isLocked() ? "stylingbar_object_fixed" : "stylingbar_object_unfixed"));

        boolean textAvailable = first.getGeoElementForPropertiesDialog() instanceof TextProperties;
        boldButton.setDisable(!textAvailable);
        italicButton.setDisable(!textAvailable);
        textSizeButton.setDisable(!textAvailable);
        int fontStyle = EuclidianStyleBarStatic.getFontStyle(activeGeoList);
        boldButton.setSelected((fontStyle & GFont.BOLD) != 0);
        italicButton.setSelected((fontStyle & GFont.ITALIC) != 0);

        updateAngleIntervalControls();
        updateTextAlignmentControls();
        updateTableTextControls();

        deleteButton.setDisable(first.isProtected(com.bingbaihanji.geo.common.plugin.EventType.REMOVE));
    }

    private void updateAngleIntervalControls() {
        GeoElement angleGeo = EuclidianStyleBarStatic.checkGeosForAngleInterval(activeGeoList);
        boolean angleAvailable = angleGeo != null;
        angleButton.setVisible(angleAvailable);
        angleButton.setManaged(angleAvailable);
        if (angleAvailable) {
            updateAngleIntervalMenuSelection();
        }
    }

    private void updateTextAlignmentControls() {
        boolean textAvailable = !activeGeoList.isEmpty();
        for (GeoElement geo : activeGeoList) {
            if (!(geo instanceof GeoText)) {
                textAvailable = false;
                break;
            }
        }
        textAlignButton.setVisible(textAvailable);
        textAlignButton.setManaged(textAvailable);
        if (textAvailable) {
            updateTextAlignmentMenuSelection();
        }
    }

    @Override
    public void updateButtonPointCapture(int mode) {
        this.pointCaptureIndex = modeToPointCaptureIndex(mode);
        if (Platform.isFxApplicationThread()) {
            updatePointCaptureMenu();
        } else {
            Platform.runLater(this::updatePointCaptureMenu);
        }
    }

    @Override
    public void updateVisualStyle(GeoElement geo) {
        if (activeGeoList.contains(geo)) {
            updateStyleBar();
        }
    }

    @Override
    public int getPointCaptureSelectedIndex() {
        return pointCaptureIndex;
    }

    @Override
    public void updateGUI() {
        updateStyleBar();
    }

    @Override
    public void hidePopups() {
        pointCaptureButton.hide();
        colorButton.hide();
        lineButton.hide();
        pointButton.hide();
        labelButton.hide();
        textSizeButton.hide();
        angleButton.hide();
        textAlignButton.hide();
        tableJustifyButton.hide();
        tableBracketButton.hide();
    }

    @Override
    public void resetFirstPaint() {
        // 无缓存状态
    }

    @Override
    public void reinit() {
        setLabels();
        updateStyleBar();
    }

    /**
     * 内部辅助: 点样式数量, 避免直接依赖 EuclidianView 静态方法时引入未用变量.
     */
    private static final class EquidViewStatics {
        static int pointStyleCount() {
            return EuclidianView.getPointStyleLength();
        }
    }
}
