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
import com.bingbaihanji.geo.common.kernel.geos.GProperty;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.PointProperties;
import com.bingbaihanji.geo.common.kernel.geos.TextProperties;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.geo.common.util.debug.Log;
import com.bingbaihanji.geo.javafx.awt.FxColorUtil;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.euclidian.EuclidianViewFx;
import com.bingbaihanji.gfv.gui.GfvGuiManager;
import com.bingbaihanji.gfv.gui.GfvIcon;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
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
 * GFV 绘图区样式栏（对照 GeoGebra desktop 的 EuclidianStyleBarD 移植）。
 * <p>
 * 无选中对象时显示视图按钮（坐标轴、网格、标准视图）；选中对象或绘图默认对象时显示样式按钮
 * （颜色、线型/线宽、点样式、标签、固定、删除、文字样式）。动作调用公共
 * {@link EuclidianStyleBarStatic} 以保持与 GeoGebra 一致。
 */
public class GfvEuclidianStyleBar extends HBox implements EuclidianStyleBar {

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

    private int mode = -1;
    private int pointCaptureIndex;
    private List<GeoElement> activeGeoList = new ArrayList<>();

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

        pointCaptureIndex = view.getPointCapturingMode();
        setMode(app.getMode());
        setLabels();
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

        viewBox.getChildren().addAll(axesButton, gridButton, standardViewButton);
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

        styleBox.getChildren().addAll(colorButton, lineButton, pointButton, labelButton,
                fixButton, boldButton, italicButton, textSizeButton, deleteButton);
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
        colorButton.setTooltip(new Tooltip(loc.getPlain("Color")));
        lineButton.setTooltip(new Tooltip(loc.getMenu("LineStyle")));
        pointButton.setTooltip(new Tooltip(loc.getMenu("PointStyle")));
        labelButton.setTooltip(new Tooltip(loc.getMenu("LabelStyle")));
        fixButton.setTooltip(new Tooltip(loc.getMenu("FixObject")));
        deleteButton.setTooltip(new Tooltip(loc.getMenu("Delete")));
        textSizeButton.setTooltip(new Tooltip(loc.getMenu("FontSize")));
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
        deleteButton.setDisable(first.isProtected(com.bingbaihanji.geo.common.plugin.EventType.REMOVE));
    }

    @Override
    public void updateButtonPointCapture(int mode) {
        this.pointCaptureIndex = mode;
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
        colorButton.hide();
        lineButton.hide();
        pointButton.hide();
        labelButton.hide();
        textSizeButton.hide();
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
     * 内部辅助：点样式数量（避免直接依赖 EuclidianView 静态方法时引入未用变量）。
     */
    private static final class EquidViewStatics {
        static int pointStyleCount() {
            return EuclidianView.getPointStyleLength();
        }
    }
}
