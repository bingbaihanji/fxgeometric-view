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
import com.bingbaihanji.geo.common.main.GeoGebraColorConstants;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.geo.common.plugin.EuclidianStyleConstants;
import com.bingbaihanji.geo.common.properties.PropertyResource;
import com.bingbaihanji.geo.common.util.debug.Log;
import com.bingbaihanji.geo.javafx.awt.FxColorUtil;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.euclidian.EuclidianViewFx;
import com.bingbaihanji.gfv.gui.GfvGuiManager;
import com.bingbaihanji.gfv.gui.GfvIcon;
import com.bingbaihanji.gfv.gui.GfvTooltips;
import com.bingbaihanji.gfv.gui.property.GfvPropertyIcons;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.CheckMenuItem;
import javafx.scene.control.CustomMenuItem;
import javafx.scene.control.Label;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;
import javafx.scene.control.RadioMenuItem;
import javafx.scene.control.Slider;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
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

    // 桌面端标准色板每行九色, 填充滑块按百分比显示.
    private static final int PALETTE_COLUMNS = 9;
    private static final int FULL_OPACITY = 100;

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

    // 点型顺序与公共绘图区一致, 图标复用属性面板的绘制逻辑.
    private static final List<Integer> POINT_STYLES = List.of(EuclidianView.getPointStyles());
    private static final List<PropertyResource> POINT_ICONS = List.of(
            PropertyResource.ICON_POINT_STYLE_DOT, PropertyResource.ICON_POINT_STYLE_CROSS,
            PropertyResource.ICON_POINT_STYLE_CIRCLE, PropertyResource.ICON_POINT_STYLE_PLUS,
            PropertyResource.ICON_POINT_STYLE_FILLED_DIAMOND, PropertyResource.ICON_POINT_STYLE_EMPTY_DIAMOND,
            PropertyResource.ICON_POINT_STYLE_TRIANGLE_NORTH, PropertyResource.ICON_POINT_STYLE_TRIANGLE_SOUTH,
            PropertyResource.ICON_POINT_STYLE_TRIANGLE_EAST, PropertyResource.ICON_POINT_STYLE_TRIANGLE_WEST,
            PropertyResource.ICON_POINT_STYLE_NO_OUTLINE);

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
        colorSwatch.setStroke(Color.DARKGRAY);
        colorButton.setGraphic(colorSwatch);
        colorButton.setTooltip(GfvTooltips.create());
        colorButton.setOnShowing(e -> buildColorMenu());

        lineButton.setFocusTraversable(false);
        lineButton.setOnShowing(e -> buildStyleMenu(false));

        pointButton.setFocusTraversable(false);
        pointButton.setOnShowing(e -> buildStyleMenu(true));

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
        styleBox.getChildren().forEach(button -> button.managedProperty().bind(button.visibleProperty()));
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

    // 提示可填充对象额外支持调整透明度.
    private void updateColorTooltip() {
        String key = activeGeoList.stream().anyMatch(GeoElement::isFillable)
                ? "stylebar.ColorTransparency" : "stylebar.Color";
        colorButton.getTooltip().setText(loc.getMenu(key));
    }

    // 打开时固定本次操作的目标, 避免重绘刷新样式栏后误改其他对象.
    private void buildColorMenu() {
        List<GeoElement> targets = List.copyOf(activeGeoList);
        GridPane palette = new GridPane();
        palette.setHgap(2);
        palette.setVgap(2);
        GColor[] colors = GeoGebraColorConstants.getPopupArray(GeoGebraColorConstants.COLORSET_STANDARD);
        for (int i = 0; i < colors.length; i++) {
            GColor color = colors[i];
            Circle swatch = new Circle(8, FxColorUtil.toFxColor(color));
            swatch.setStroke(Color.DARKGRAY);
            Button button = new Button(null, swatch);
            button.setPadding(new Insets(3));
            if (!targets.isEmpty() && color.equals(targets.get(0).getObjectColor())) {
                button.setStyle("-fx-border-color: #3689dc; -fx-border-width: 1;");
            }
            String name = GeoGebraColorConstants.getGeogebraColorName(app, color);
            button.setTooltip(GfvTooltips.create(name));
            button.setAccessibleText(name);
            button.setOnAction(e -> {
                applyColor(targets, color);
                colorButton.hide();
            });
            palette.add(button, i % PALETTE_COLUMNS, i / PALETTE_COLUMNS);
        }
        VBox content = new VBox(8, palette);
        content.setPadding(new Insets(5));
        List<GeoElement> fillable = targets.stream().filter(GeoElement::isFillable).toList();
        if (!fillable.isEmpty()) {
            content.getChildren().add(buildFillControls(fillable));
        }
        colorButton.getItems().setAll(new CustomMenuItem(content, false));
    }

    // 拖动时预览填充, 松开时只记录一次撤销. 透明按钮也能清空混合选区的填充.
    private HBox buildFillControls(List<GeoElement> fillable) {
        double initial = Math.max(0, fillable.get(0).getAlphaValue());
        Slider slider = new Slider(0, FULL_OPACITY, Math.round(initial * FULL_OPACITY));
        slider.setBlockIncrement(1);
        slider.setPrefWidth(100);
        HBox.setHgrow(slider, Priority.ALWAYS);
        Label value = new Label();
        value.textProperty().bind(slider.valueProperty().asString("%.0f%%"));
        Label label = new Label(loc.getMenu("Filling"));
        label.setLabelFor(slider);
        Button transparent = new Button(loc.getMenu("Transparent"));
        transparent.setOnAction(e -> {
            if (slider.getValue() == 0) {
                applyFill(fillable, 0, true);
            } else {
                slider.setValue(0);
            }
        });
        slider.valueProperty().addListener((obs, oldValue, newValue) -> {
            double alpha = Math.round(newValue.doubleValue()) / (double) FULL_OPACITY;
            applyFill(fillable, alpha, !slider.isValueChanging());
        });
        slider.valueChangingProperty().addListener((obs, wasChanging, changing) -> {
            if (!changing) {
                app.storeUndoInfo();
            }
        });
        HBox controls = new HBox(5, label, slider, value, transparent);
        controls.setAlignment(Pos.CENTER_LEFT);
        return controls;
    }

    // 线型和点型独立于尺寸, 打开菜单后固定目标, 不覆盖混合选区的其他属性.
    private void buildStyleMenu(boolean points) {
        if (activeGeoList.isEmpty()) {
            return;
        }
        List<GeoElement> targets = List.copyOf(activeGeoList);
        GeoElement first = targets.get(0);
        MenuButton button = points ? pointButton : lineButton;
        List<Integer> styles = points ? POINT_STYLES : EuclidianStyleConstants.lineStyleList;
        List<PropertyResource> icons = points ? POINT_ICONS : EuclidianStyleConstants.lineStyleIcons;
        int current = points ? ((PointProperties) first).getPointStyle() : first.getLineType();
        int size = points ? ((PointProperties) first).getPointSize() : first.getLineThickness();
        int min = points ? 1 : targets.stream().mapToInt(GeoElement::getMinimumLineThickness).max().orElse(1);
        int max = points ? EuclidianStyleConstants.MAX_POINT_SIZE : GeoElement.MAX_LINE_WIDTH;
        GridPane grid = new GridPane();
        grid.setHgap(2);
        grid.setVgap(2);
        int columns = points ? 6 : 5;
        for (int i = 0; i < styles.size(); i++) {
            int style = styles.get(i);
            ToggleButton choice = new ToggleButton(null, GfvPropertyIcons.create(icons.get(i)));
            choice.setSelected(style == current);
            choice.setAccessibleText(button.getTooltip().getText() + " " + (i + 1));
            choice.setOnAction(e -> {
                if (applyStyle(targets, points, false, style)) {
                    app.storeUndoInfo();
                }
                button.hide();
            });
            grid.add(choice, i % columns, i / columns);
        }
        Slider slider = new Slider(min, max, size);
        slider.setBlockIncrement(1);
        slider.setMajorTickUnit(1);
        slider.setMinorTickCount(0);
        slider.setSnapToTicks(true);
        Label value = new Label();
        value.textProperty().bind(slider.valueProperty().asString("%.0f"));
        Label label = new Label(loc.getMenu(points ? "PointSize" : "Thickness"));
        label.setLabelFor(slider);
        slider.valueProperty().addListener((obs, oldValue, newValue) -> {
            int next = (int) Math.round(newValue.doubleValue());
            if (next != Math.round(oldValue.doubleValue()) && applyStyle(targets, points, true, next)
                    && !slider.isValueChanging()) {
                app.storeUndoInfo();
            }
        });
        slider.valueChangingProperty().addListener((obs, wasChanging, changing) -> {
            if (!changing) {
                app.storeUndoInfo();
            }
        });
        HBox controls = new HBox(6, label, slider, value);
        controls.setAlignment(Pos.CENTER_LEFT);
        VBox content = new VBox(8, grid, controls);
        content.setPadding(new Insets(5));
        button.getItems().setAll(new CustomMenuItem(content, false));
    }

    // 使用公共标签索引处理绘图默认对象与已创建对象的不同标签模式.
    private void buildLabelMenu() {
        labelButton.getItems().clear();
        GeoElement geo = EuclidianStyleBarStatic.checkGeosForCaptionStyle(activeGeoList);
        if (geo == null) {
            return;
        }
        int selected = EuclidianStyleBarStatic.getIndexForLabelMode(geo, app);
        String[] keys = {"stylebar.Hidden", "Name", "NameAndValue", "Value", "Caption"};
        ToggleGroup group = new ToggleGroup();
        for (int i = 0; i < keys.length; i++) {
            int index = i;
            RadioMenuItem item = new RadioMenuItem(loc.getMenu(keys[i]));
            item.setToggleGroup(group);
            item.setSelected(selected == i);
            item.setOnAction(e -> {
                if (!activeGeoList.isEmpty()
                        && EuclidianStyleBarStatic.applyCaptionStyle(List.copyOf(activeGeoList), mode, index)) {
                    app.storeUndoInfo();
                }
            });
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

    // setObjColor 会保留各对象自身的填充比例, 不用首个对象的比例覆盖整个选区.
    private void applyColor(List<GeoElement> targets, GColor color) {
        boolean changed = false;
        for (GeoElement geo : targets) {
            if (!geo.isGeoImage() && !color.equals(geo.getObjectColor())) {
                geo.setObjColor(color);
                geo.updateVisualStyle(GProperty.COLOR);
                changed = true;
            }
        }
        if (changed) {
            app.getKernel().notifyRepaint();
            app.storeUndoInfo();
            updateStyleBar();
        }
    }

    // 仅修改可填充对象的透明通道, 不改变边框颜色和其他对象的样式.
    private void applyFill(List<GeoElement> fillable, double alpha, boolean commit) {
        boolean changed = false;
        for (GeoElement geo : fillable) {
            if (geo.getAlphaValue() != alpha) {
                geo.setAlphaValue(alpha);
                geo.updateVisualStyle(GProperty.COLOR);
                changed = true;
            }
        }
        if (changed) {
            app.getKernel().notifyRepaint();
            if (commit) {
                app.storeUndoInfo();
            }
        }
    }

    // 只写入用户操作的属性, 批量修改后通知一次画布重绘.
    private boolean applyStyle(List<GeoElement> targets, boolean points, boolean resize, int value) {
        boolean changed = false;
        for (GeoElement geo : targets) {
            if (points) {
                PointProperties point = (PointProperties) geo;
                if ((resize ? point.getPointSize() : point.getPointStyle()) == value) {
                    continue;
                }
                if (resize) {
                    point.setPointSize(value);
                } else {
                    point.setPointStyle(value);
                }
            } else {
                if ((resize ? geo.getLineThickness() : geo.getLineType()) == value) {
                    continue;
                }
                if (resize) {
                    geo.setLineThickness(value);
                } else {
                    geo.setLineType(value);
                }
            }
            geo.updateVisualStyle(points ? GProperty.POINT_STYLE : GProperty.LINE_STYLE);
            changed = true;
        }
        if (changed) {
            app.getKernel().notifyRepaint();
            updateStyleBar();
        }
        return changed;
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

    // 工具的默认对象与预览对象不属于用户选择, 不能删除.
    private boolean canDeleteSelection() {
        return EuclidianConstants.isMoveOrSelectionMode(mode) && !activeGeoList.isEmpty()
                && activeGeoList.stream().noneMatch(GeoElement::isDefaultGeo);
    }

    // 删除选中的非受保护对象并记录单次撤销.
    private void deleteSelected() {
        if (!canDeleteSelection()) {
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
        tableBracketButton.setVisible(tableAvailable);
        tableLinesVButton.setVisible(tableAvailable);
        tableLinesHButton.setVisible(tableAvailable);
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
        if (this.mode != mode) {
            hidePopups();
            this.mode = mode;
        }
        updateStyleBar();
    }

    @Override
    public void setLabels() {
        axesButton.setTooltip(GfvTooltips.create(loc.getMenu("ShowAxes")));
        gridButton.setTooltip(GfvTooltips.create(loc.getMenu("ShowGrid")));
        standardViewButton.setTooltip(GfvTooltips.create(loc.getMenu("StandardView")));
        pointCaptureButton.setTooltip(GfvTooltips.create(loc.getMenu("stylebar.Capture")));
        updateColorTooltip();
        lineButton.setTooltip(GfvTooltips.create(loc.getMenu("LineStyle")));
        pointButton.setTooltip(GfvTooltips.create(loc.getMenu("PointStyle")));
        labelButton.setTooltip(GfvTooltips.create(loc.getMenu("LabelStyle")));
        fixButton.setTooltip(GfvTooltips.create(loc.getMenu("FixObject")));
        deleteButton.setTooltip(GfvTooltips.create(loc.getMenu("Delete")));
        textSizeButton.setTooltip(GfvTooltips.create(loc.getMenu("FontSize")));
        angleButton.setTooltip(GfvTooltips.create(loc.getMenu("AngleBetween")));
        textAlignButton.setTooltip(GfvTooltips.create(loc.getMenu("stylebar.Align")));
        tableJustifyButton.setTooltip(GfvTooltips.create(loc.getMenu("stylebar.Align")));
        tableBracketButton.setTooltip(GfvTooltips.create(loc.getMenu("stylebar.Bracket")));
        tableLinesVButton.setTooltip(GfvTooltips.create(loc.getMenu("stylebar.VerticalLine")));
        tableLinesHButton.setTooltip(GfvTooltips.create(loc.getMenu("stylebar.HorizontalLine")));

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

    // 切换工具时不能沿用前一个工具的默认对象, 点工具还需跟随新点的依赖类型.
    private List<GeoElement> styleTargets() {
        if (EuclidianConstants.isMoveOrSelectionMode(mode)) {
            List<GeoElement> targets = selection.getGeos();
            boolean visible = targets.stream().anyMatch(geo -> geo.isVisibleInView(view.getViewID())
                    && geo.isEuclidianVisible() && !geo.isAxis());
            return visible ? targets : List.of();
        }
        if (!selection.getDefaultMap().containsKey(mode) && !EuclidianView.isPenMode(mode)) {
            return List.of();
        }
        selection.updateDefaultsForMode(mode);
        return selection.getGeos();
    }

    @Override
    public void updateStyleBar() {
        if (!Platform.isFxApplicationThread()) {
            Platform.runLater(this::updateStyleBar);
            return;
        }
        try {
            activeGeoList = styleTargets();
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
        updateColorTooltip();
        colorSwatch.setFill(FxColorUtil.toFxColor(first.getObjectColor()));
        colorButton.setVisible(activeGeoList.stream().anyMatch(geo -> !geo.isGeoImage()));
        lineButton.setVisible(activeGeoList.stream()
                .allMatch(geo -> geo.getGeoElementForPropertiesDialog().showLineProperties()));
        if (lineButton.isVisible()) {
            int index = EuclidianStyleConstants.lineStyleList.indexOf(first.getLineType());
            updatePreview(lineButton, EuclidianStyleConstants.lineStyleIcons.get(Math.max(0, index)),
                    first.getLineThickness());
        }
        pointButton.setVisible(activeGeoList.stream()
                .allMatch(geo -> geo instanceof PointProperties point && point.showPointProperties()));
        if (pointButton.isVisible() && first instanceof PointProperties point) {
            int index = POINT_STYLES.indexOf(point.getPointStyle());
            updatePreview(pointButton, POINT_ICONS.get(Math.max(0, index)), point.getPointSize());
        }
        labelButton.setVisible(EuclidianStyleBarStatic.checkGeosForCaptionStyle(activeGeoList) != null);
        fixButton.setVisible(EuclidianStyleBarStatic.checkGeosForFixObject(activeGeoList));
        boolean locked = activeGeoList.stream().allMatch(GeoElement::isLocked);
        fixButton.setSelected(locked);
        if (!Boolean.valueOf(locked).equals(fixButton.getUserData())) {
            fixButton.setUserData(locked);
            fixButton.setGraphic(GfvIcon.stylingbarView(
                    locked ? "stylingbar_object_fixed" : "stylingbar_object_unfixed"));
        }
        boolean textAvailable = activeGeoList.stream().allMatch(geo -> !geo.isGeoInputBox()
                && geo.getGeoElementForPropertiesDialog() instanceof TextProperties);
        boldButton.setVisible(textAvailable);
        italicButton.setVisible(textAvailable);
        textSizeButton.setVisible(textAvailable);
        int fontStyle = EuclidianStyleBarStatic.getFontStyle(activeGeoList);
        boldButton.setSelected((fontStyle & GFont.BOLD) != 0);
        italicButton.setSelected((fontStyle & GFont.ITALIC) != 0);

        updateAngleIntervalControls();
        updateTextAlignmentControls();
        updateTableTextControls();

        deleteButton.setVisible(canDeleteSelection());
        deleteButton.setDisable(activeGeoList.stream().allMatch(
                geo -> geo.isProtected(com.bingbaihanji.geo.common.plugin.EventType.REMOVE)));
    }

    private void updateAngleIntervalControls() {
        GeoElement angleGeo = EuclidianStyleBarStatic.checkGeosForAngleInterval(activeGeoList);
        boolean angleAvailable = angleGeo != null;
        angleButton.setVisible(angleAvailable);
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

    // 尺寸变化只更新数字, 避免重复创建图标和画布.
    private static void updatePreview(MenuButton button, PropertyResource icon, int size) {
        if (button.getUserData() != icon) {
            button.setUserData(icon);
            button.setGraphic(GfvPropertyIcons.create(icon));
        }
        button.setText(Integer.toString(size));
    }
}
