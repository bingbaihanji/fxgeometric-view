package com.bingbaihanji.gfv.gui.algebra;

import java.util.List;

import com.bingbaihanji.geo.common.gui.view.algebra.AlgebraView;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.geo.common.main.settings.AlgebraStyle;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.gui.GfvGuiManager;
import com.bingbaihanji.gfv.gui.GfvIcon;
import com.bingbaihanji.gfv.gui.GfvTooltips;

import javafx.geometry.Pos;
import javafx.scene.control.MenuButton;
import javafx.scene.control.RadioMenuItem;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;

/**
 * 代数区辅助栏（对照 GeoGebra desktop 的 AlgebraHelperBar 移植）：
 * 辅助对象开关、排序方式、代数描述样式。
 */
public class GfvAlgebraHelperBar extends HBox {

    private final GfvApp app;
    private final GfvGuiManager gui;
    private final Localization loc;
    private final ToggleButton auxiliaryButton = new ToggleButton();
    private final MenuButton sortButton = new MenuButton();
    private final MenuButton descriptionButton = new MenuButton();

    public GfvAlgebraHelperBar(GfvApp app, GfvGuiManager gui) {
        this.app = app;
        this.gui = gui;
        this.loc = app.getLocalization();
        getStyleClass().add("gfv-algebra-helperbar");
        setAlignment(Pos.CENTER_LEFT);
        setSpacing(4);
        setPadding(new javafx.geometry.Insets(3, 6, 3, 6));

        auxiliaryButton.setFocusTraversable(false);
        auxiliaryButton.setGraphic(GfvIcon.stylingbarView("stylingbar_algebraview_auxiliary_objects"));
        auxiliaryButton.setTooltip(GfvTooltips.create(loc.getPlainTooltip("AuxiliaryObjects")));
        auxiliaryButton.setOnAction(e -> app.setShowAuxiliaryObjects(auxiliaryButton.isSelected()));

        sortButton.setFocusTraversable(false);
        sortButton.setGraphic(GfvIcon.stylingbarView("stylingbar_algebraview_sort_objects_by"));
        sortButton.setTooltip(GfvTooltips.create(loc.getPlainTooltip("SortObjectsBy")));
        sortButton.setOnShowing(e -> buildSortMenu());

        descriptionButton.setFocusTraversable(false);
        javafx.scene.image.ImageView formulaIcon = GfvIcon.menuView("menu-edit-view");
        if (formulaIcon != null) {
            descriptionButton.setGraphic(formulaIcon);
        } else {
            descriptionButton.setText("f(x)");
        }
        descriptionButton.setTooltip(GfvTooltips.create(loc.getMenu("AlgebraDescriptions")));
        descriptionButton.setOnShowing(e -> buildDescriptionMenu());

        getChildren().addAll(auxiliaryButton, sortButton, descriptionButton);
        updateLabels();
    }

    public void updateLabels() {
        auxiliaryButton.setTooltip(GfvTooltips.create(loc.getPlainTooltip("AuxiliaryObjects")));
        auxiliaryButton.setSelected(app.showAuxiliaryObjects());
        sortButton.setTooltip(GfvTooltips.create(loc.getPlainTooltip("SortObjectsBy")));
        descriptionButton.setTooltip(GfvTooltips.create(loc.getMenu("AlgebraDescriptions")));
    }

    private void buildSortMenu() {
        sortButton.getItems().clear();
        AlgebraView.SortMode current = app.getSettings().getAlgebra().getTreeMode();
        AlgebraView.SortMode[] modes = {AlgebraView.SortMode.DEPENDENCY, AlgebraView.SortMode.TYPE,
                AlgebraView.SortMode.LAYER, AlgebraView.SortMode.ORDER};
        ToggleGroup group = new ToggleGroup();
        for (AlgebraView.SortMode mode : modes) {
            RadioMenuItem item = new RadioMenuItem(loc.getMenu(mode.toString()));
            item.setToggleGroup(group);
            item.setSelected(mode == current);
            item.setOnAction(e -> {
                app.getSettings().getAlgebra().setTreeMode(mode);
                app.updateMenubar();
            });
            sortButton.getItems().add(item);
        }
    }

    private void buildDescriptionMenu() {
        descriptionButton.getItems().clear();
        List<AlgebraStyle> styles = AlgebraStyle.getAvailableValues(app);
        AlgebraStyle current = app.getAlgebraStyle();
        ToggleGroup group = new ToggleGroup();
        for (AlgebraStyle style : styles) {
            RadioMenuItem item = new RadioMenuItem(loc.getMenu(style.getTranslationKey()));
            item.setToggleGroup(group);
            item.setSelected(style == current);
            item.setOnAction(e -> {
                app.getSettings().getAlgebra().setStyle(style);
                app.getKernel().updateConstruction(false);
                app.updateMenubar();
            });
            descriptionButton.getItems().add(item);
        }
    }
}
