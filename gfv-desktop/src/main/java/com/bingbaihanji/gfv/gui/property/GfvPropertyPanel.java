package com.bingbaihanji.gfv.gui.property;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import com.bingbaihanji.geo.common.awt.GColor;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.geo.common.properties.PropertyResource;
import com.bingbaihanji.geo.common.properties.PropertyView;
import com.bingbaihanji.geo.common.util.debug.Log;
import com.bingbaihanji.geo.javafx.awt.MyImageFx;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.gui.GfvIcon;
import com.bingbaihanji.gfv.gui.GfvTooltips;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ColorPicker;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Slider;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.FileChooser;
import javafx.stage.Window;

/**
 * 把 geo-common 的 UI 无关属性树 ({@link PropertyView})渲染为 JavaFX 控件.
 * <p>
 * 每个属性视图都绑定配置刷新委托与可见性委托; 写回模型时通过 guard 标志避免
 * 控件事件与模型刷新互相递归.
 */
public final class GfvPropertyPanel {

    private final GfvApp app;
    private final Window owner;

    public GfvPropertyPanel(GfvApp app, Window owner) {
        this.app = app;
        this.owner = owner;
    }

    public Node render(PropertyView view) {
        return build(view);
    }

    private Node build(PropertyView view) {
        if (view == null) {
            return null;
        }
        if (view instanceof PropertyView.TabbedPageSelector selector) {
            return buildTabbedPageSelector(selector, false);
        }
        if (view instanceof PropertyView.TabList tabList) {
            return buildTabList(tabList);
        }
        if (view instanceof PropertyView.ExpandableList expandable) {
            return buildExpandableList(expandable);
        }
        if (view instanceof PropertyView.RelatedPropertyViewCollection related) {
            return buildRelatedCollection(related);
        }
        if (view instanceof PropertyView.HorizontalSplitView split) {
            return buildHorizontalSplit(split);
        }
        if (view instanceof PropertyView.GroupedIconButtonRow grouped) {
            return buildGroupedIconRows(grouped);
        }
        if (view instanceof PropertyView.MultiSelectionIconRow multi) {
            return buildMultiSelectionIconRow(multi);
        }
        if (view instanceof PropertyView.DimensionRatioEditor ratioEditor) {
            return buildDimensionRatioEditor(ratioEditor);
        }
        if (view instanceof PropertyView.Checkbox checkbox) {
            return buildCheckbox(checkbox);
        }
        if (view instanceof PropertyView.Dropdown dropdown) {
            return buildDropdown(dropdown);
        }
        if (view instanceof PropertyView.PropertyViewWithSuggestions suggestions) {
            return buildEditableComboBox(suggestions);
        }
        if (view instanceof PropertyView.TextField textField) {
            return buildTextField(textField);
        }
        if (view instanceof PropertyView.TextArea textArea) {
            return buildTextArea(textArea);
        }
        if (view instanceof PropertyView.SingleSelectionIconRow iconRow) {
            return buildSingleSelectionIconRow(iconRow);
        }
        if (view instanceof PropertyView.ColorSelectorRow colorRow) {
            return buildColorSelectorRow(colorRow);
        }
        if (view instanceof PropertyView.Slider slider) {
            return buildSlider(slider);
        }
        if (view instanceof PropertyView.ButtonWithIcon button) {
            return buildButtonWithIcon(button);
        }
        if (view instanceof PropertyView.ActionableButtonRow buttonRow) {
            return buildActionableButtonRow(buttonRow);
        }
        if (view instanceof PropertyView.ConnectedButtonGroup group) {
            return buildConnectedButtonGroup(group);
        }
        if (view instanceof PropertyView.IconButtonRow iconButtons) {
            return buildIconButtonRow(iconButtons);
        }
        if (view instanceof PropertyView.ImagePicker imagePicker) {
            return buildImagePicker(imagePicker);
        }
        if (view instanceof PropertyView.ProbabilityResultRow probabilityRow) {
            return buildProbabilityResultRow(probabilityRow);
        }
        return null;
    }

    // ------------------------------------------------------------------
    // 容器
    // ------------------------------------------------------------------

    // 停靠区设置与对象属性统一使用桌面端分区布局与页签样式.
    TabPane renderSettings(PropertyView.TabbedPageSelector selector) {
        TabPane pane = buildTabbedPageSelector(selector, true);
        pane.getStyleClass().add("gfv-settings");
        pane.setMinWidth(0);
        return pane;
    }

    // 渲染设置选择器中的单个设置页, 供停靠设置视图按选项类型切换.
    Node renderSettingsPage(PropertyView.TabbedPageSelector selector, int pageIndex) {
        StackPane wrapper = new StackPane();
        wrapper.getStyleClass().addAll("gfv-settings", "gfv-settings-page");
        if (selector == null) {
            return wrapper;
        }
        List<String> titles = selector.getTabTitles();
        if (pageIndex < 0 || pageIndex >= titles.size()) {
            return wrapper;
        }
        Node page = buildSettingsPage(titles.get(pageIndex), selector.getPageContents(pageIndex));
        if (page != null) {
            wrapper.getChildren().add(page);
        }
        return wrapper;
    }

    // 保持界面选中页和公共属性模型双向同步.
    private TabPane buildTabbedPageSelector(PropertyView.TabbedPageSelector selector, boolean settings) {
        TabPane pane = new TabPane();
        pane.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        pane.getStyleClass().add("gfv-prop-tabs");
        List<String> titles = selector.getTabTitles();
        for (int i = 0; i < titles.size(); i++) {
            Tab tab = new Tab(titles.get(i));
            List<PropertyView> page = selector.getPageContents(i);
            tab.setContent(settings ? buildSettingsPage(tab.getText(), page) : scrollWrap(buildList(page)));
            pane.getTabs().add(tab);
        }
        boolean[] guard = {false};
        pane.getSelectionModel().selectedIndexProperty().addListener((obs, oldV, newV) -> {
            if (guard[0]) {
                return;
            }
            int idx = newV.intValue();
            if (idx >= 0) {
                selector.setSelectedTabIndex(idx);
            }
        });
        Runnable refresh = () -> withGuard(guard, () -> {
            int idx = selector.getSelectedTabIndex();
            if (idx >= 0 && idx < pane.getTabs().size()
                    && pane.getSelectionModel().getSelectedIndex() != idx) {
                pane.getSelectionModel().select(idx);
            }
        });
        selector.setConfigurationUpdateDelegate(() -> refresh.run());
        bindVisibility(selector, pane);
        refresh.run();
        return pane;
    }

    // 绘图区使用基础, 各坐标轴和网格子页, 其他设置直接展示所有分区.
    private Node buildSettingsPage(String title, List<PropertyView> page) {
        Localization loc = app.getLocalization();
        if (!title.equals(loc.getMenu("DrawingPad")) && !title.equals(loc.getMenu("DrawingPad2"))) {
            if (title.equals(loc.getMenu("Algebra"))) {
                // 代数区设置按 desktop 顺序先显示辅助对象开关, 再显示排序方式与代数描述.
                List<PropertyView> ordered = new ArrayList<>(page);
                ordered.sort((left, right) -> Boolean.compare(
                        !(left instanceof PropertyView.Checkbox),
                        !(right instanceof PropertyView.Checkbox)));
                return settingsPage(ordered, title);
            }
            return settingsPage(page, title);
        }
        List<String> subTitles = List.of(loc.getMenu("xAxis"), loc.getMenu("yAxis"), loc.getMenu("Grid"));
        List<PropertyView> basic = new ArrayList<>();
        TabPane tabs = new TabPane();
        tabs.getStyleClass().add("gfv-prop-subtabs");
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        for (PropertyView view : page) {
            if (view instanceof PropertyView.ExpandableList group && subTitles.contains(group.getTitle())) {
                tabs.getTabs().add(new Tab(group.getTitle(), settingsPage(List.of(group), title)));
            } else if (view instanceof PropertyView.ExpandableList group
                    && group.getTitle().equals(loc.getMenu("Dimensions"))) {
                basic.add(0, view);
            } else {
                basic.add(view);
            }
        }
        tabs.getTabs().sort((left, right) -> Integer.compare(
                subTitles.indexOf(left.getText()), subTitles.indexOf(right.getText())));
        tabs.getTabs().add(0, new Tab(loc.getMenu("Properties.Basic"), settingsPage(basic, title)));
        tabs.getSelectionModel().selectFirst();
        return tabs;
    }

    // 以静态分区代替折叠标题, 浏览设置不会切换网格或坐标轴的可见性.
    private Node settingsPage(List<PropertyView> views, String pageTitle) {
        VBox page = new VBox(8);
        page.getStyleClass().add("gfv-prop-page");
        page.setPadding(new Insets(10));
        for (PropertyView view : views) {
            if (view instanceof PropertyView.ExpandableList group) {
                addSettingsGroup(page, group);
            } else {
                Node control = buildSettingsItem(view, pageTitle);
                if (control != null) {
                    page.getChildren().add(control);
                }
            }
        }
        ScrollPane scroll = scrollWrap(page);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        return scroll;
    }

    // 代数区设置页沿用 desktop 的"代数描述"标签, 其余控件保持通用构建.
    private Node buildSettingsItem(PropertyView view, String pageTitle) {
        Localization loc = app.getLocalization();
        if (view instanceof PropertyView.Dropdown dropdown && pageTitle != null
                && pageTitle.equals(loc.getMenu("Algebra"))
                && loc.getMenu("Display").equals(dropdown.getLabel())) {
            return buildDropdown(dropdown, loc.getMenu("AlgebraDescriptions"));
        }
        return build(view);
    }

    // 范围编辑器自带标题, 导航栏从公共高级组中单独提取到其他设置之前.
    private void addSettingsGroup(VBox page, PropertyView.ExpandableList group) {
        Localization loc = app.getLocalization();
        List<PropertyView> items = new ArrayList<>(group.getItems());
        String title = group.getTitle();
        if (title.equals(loc.getMenu("Dimensions"))) {
            items.sort((left, right) -> Boolean.compare(left instanceof PropertyView.DimensionRatioEditor,
                    right instanceof PropertyView.DimensionRatioEditor));
            title = "";
        } else if (title.equals(loc.getMenu("Advanced"))) {
            for (PropertyView item : group.getItems()) {
                if (item instanceof PropertyView.RelatedPropertyViewCollection related
                        && related.getPropertyViews().stream().anyMatch(child ->
                                child instanceof PropertyView.Checkbox box
                                        && loc.getMenu("ConstructionProtocolNavigation").equals(box.getLabel()))) {
                    page.getChildren().add(buildRelatedCollection(related));
                    items.remove(item);
                }
            }
            title = loc.getMenu("Other");
        }
        VBox section = new VBox(6);
        section.getStyleClass().add("gfv-settings-section");
        if (!title.isEmpty()) {
            Label heading = new Label(title);
            heading.getStyleClass().add("gfv-prop-subtitle");
            section.getChildren().add(heading);
        }
        if (group.getCheckbox() != null) {
            section.getChildren().add(buildCheckbox(group.getCheckbox()));
        }
        for (PropertyView item : items) {
            if (item instanceof PropertyView.ExpandableList nested) {
                addSettingsGroup(section, nested);
                continue;
            }
            Node node = build(item);
            if (node != null) {
                section.getChildren().add(node);
            }
        }
        bindVisibility(group, section);
        page.getChildren().add(section);
    }

    private Node buildTabList(PropertyView.TabList tabList) {
        TabPane pane = new TabPane();
        pane.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        pane.getStyleClass().add("gfv-prop-subtabs");
        List<String> titles = tabList.getTabTitles();
        for (int i = 0; i < titles.size(); i++) {
            Tab tab = new Tab(titles.get(i));
            tab.setContent(buildList(tabList.getTabContents().get(i)));
            pane.getTabs().add(tab);
        }
        boolean[] guard = {false};
        pane.getSelectionModel().selectedIndexProperty().addListener((obs, oldV, newV) -> {
            if (guard[0]) {
                return;
            }
            int idx = newV.intValue();
            if (idx >= 0) {
                tabList.setSelectedTabIndex(idx);
            }
        });
        Runnable refresh = () -> withGuard(guard, () -> {
            int idx = tabList.getSelectedTabIndex();
            if (idx >= 0 && idx < pane.getTabs().size()
                    && pane.getSelectionModel().getSelectedIndex() != idx) {
                pane.getSelectionModel().select(idx);
            }
            pane.setDisable(!tabList.isEnabled());
        });
        tabList.setConfigurationUpdateDelegate(() -> refresh.run());
        bindVisibility(tabList, pane);
        refresh.run();
        return pane;
    }

    private Node buildExpandableList(PropertyView.ExpandableList expandable) {
        VBox group = new VBox(4);
        group.getStyleClass().add("gfv-prop-group");
        HBox header = new HBox(6);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("gfv-prop-group-header");
        Label arrow = new Label("▸");
        arrow.getStyleClass().add("gfv-prop-group-arrow");
        header.getChildren().add(arrow);

        PropertyView.Checkbox lead = expandable.getCheckbox();
        CheckBox leadBox = null;
        if (lead != null) {
            leadBox = new CheckBox();
            leadBox.setSelected(lead.isSelected());
            leadBox.setDisable(!lead.isEnabled());
            header.getChildren().add(leadBox);
        }
        Label title = new Label(expandable.getTitle());
        title.getStyleClass().add("gfv-prop-group-title");
        header.getChildren().add(title);
        group.getChildren().add(header);

        VBox content = new VBox(6);
        content.setPadding(new Insets(2, 0, 2, 18));
        for (PropertyView item : expandable.getItems()) {
            Node node = build(item);
            if (node != null) {
                content.getChildren().add(node);
            }
        }
        group.getChildren().add(content);

        boolean[] guard = {false};
        final CheckBox leadBoxRef = leadBox;
        Runnable refresh = () -> withGuard(guard, () -> {
            if (lead != null && leadBoxRef != null) {
                if (leadBoxRef.isSelected() != lead.isSelected()) {
                    leadBoxRef.setSelected(lead.isSelected());
                }
                leadBoxRef.setDisable(!lead.isEnabled());
                leadBoxRef.setVisible(lead.isVisible());
                leadBoxRef.setManaged(lead.isVisible());
            }
            boolean expanded = expandable.isExpanded();
            arrow.setText(expanded ? "▾" : "▸");
            content.setVisible(expanded);
            content.setManaged(expanded);
        });
        if (leadBoxRef != null && lead != null) {
            final CheckBox box = leadBoxRef;
            leadBoxRef.setOnAction(e -> {
                if (guard[0]) {
                    return;
                }
                lead.setSelected(box.isSelected());
                refresh.run();
            });
        }
        header.setOnMouseClicked(e -> {
            if (leadBoxRef != null && isDescendantOf(e.getTarget(), leadBoxRef)) {
                return;
            }
            expandable.onExpandPressed();
            refresh.run();
        });
        expandable.setConfigurationUpdateDelegate(() -> refresh.run());
        bindVisibility(expandable, group);
        refresh.run();
        return group;
    }

    private boolean isDescendantOf(Object target, Node ancestor) {
        if (!(target instanceof Node node)) {
            return false;
        }
        Node current = node;
        while (current != null) {
            if (current == ancestor) {
                return true;
            }
            current = current.getParent();
        }
        return false;
    }

    private Node buildRelatedCollection(PropertyView.RelatedPropertyViewCollection related) {
        VBox box = new VBox();
        box.getStyleClass().add("gfv-prop-related");
        int spacing = Math.max(2, Math.min(14, related.getContentSpacing() / 2));
        box.setSpacing(spacing);
        String title = related.getTitle();
        if (title != null && !title.isEmpty()) {
            Label titleLabel = new Label(title);
            titleLabel.getStyleClass().add("gfv-prop-subtitle");
            box.getChildren().add(titleLabel);
        }
        for (PropertyView item : related.getPropertyViews()) {
            Node node = build(item);
            if (node != null) {
                box.getChildren().add(node);
            }
        }
        bindVisibility(related, box);
        return box;
    }

    private Node buildHorizontalSplit(PropertyView.HorizontalSplitView split) {
        HBox box = new HBox(8);
        box.setAlignment(Pos.CENTER_LEFT);
        Node leading = build(split.getLeadingPropertyView());
        Node trailing = build(split.getTrailingPropertyView());
        if (leading != null) {
            HBox.setHgrow(leading, Priority.ALWAYS);
            if (leading instanceof Region r) {
                r.setMaxWidth(Double.MAX_VALUE);
            }
            box.getChildren().add(leading);
        }
        if (trailing != null) {
            HBox.setHgrow(trailing, Priority.ALWAYS);
            if (trailing instanceof Region r) {
                r.setMaxWidth(Double.MAX_VALUE);
            }
            box.getChildren().add(trailing);
        }
        bindVisibility(split, box);
        return box;
    }

    private Node buildGroupedIconRows(PropertyView.GroupedIconButtonRow grouped) {
        VBox box = new VBox(6);
        Label title = new Label(grouped.getLabel());
        title.getStyleClass().add("gfv-prop-subtitle");
        box.getChildren().add(title);
        for (PropertyView.SingleSelectionIconRow row : grouped.getIconRowList()) {
            box.getChildren().add(buildSingleSelectionIconRow(row));
        }
        bindVisibility(grouped, box);
        return box;
    }

    private Node buildMultiSelectionIconRow(PropertyView.MultiSelectionIconRow multi) {
        VBox box = new VBox(4);
        Label label = new Label(multi.getLabel());
        label.getStyleClass().add("gfv-prop-label");
        FlowPane icons = new FlowPane(4, 4);
        box.getChildren().addAll(label, icons);
        for (PropertyView.MultiSelectionIconRow.ToggleableIcon icon : multi.getToggleableIcons()) {
            ToggleButton button = new ToggleButton();
            button.setGraphic(GfvPropertyIcons.create(icon.getIcon()));
            button.setTooltip(GfvTooltips.create(icon.getTooltipLabel()));
            button.getStyleClass().add("gfv-prop-icon-toggle");
            boolean[] guard = {false};
            Runnable refresh = () -> withGuard(guard, () -> {
                button.setSelected(icon.isSelected());
                button.setDisable(!icon.isEnabled());
            });
            button.setOnAction(e -> {
                if (guard[0]) {
                    return;
                }
                icon.setSelected(button.isSelected());
            });
            icon.setConfigurationUpdateDelegate(() -> refresh.run());
            bindVisibility(icon, button);
            refresh.run();
            icons.getChildren().add(button);
        }
        bindVisibility(multi, box);
        return box;
    }

    // 使用现有锁定图标反馈坐标轴比例的实际状态.
    private Node buildDimensionRatioEditor(PropertyView.DimensionRatioEditor editor) {
        VBox box = new VBox(4);
        Label label = new Label(editor.getLabel());
        label.getStyleClass().add("gfv-prop-label");
        HBox row = new HBox(6);
        row.setAlignment(Pos.CENTER_LEFT);
        Node leading = build(editor.getLeadingTextField());
        Node trailing = build(editor.getTrailingTextField());
        Label colon = new Label(":");
        ToggleButton lock = new ToggleButton();
        lock.getStyleClass().add("gfv-prop-icon-toggle");
        boolean[] guard = {false};
        Runnable refresh = () -> withGuard(guard, () -> {
            lock.setSelected(editor.isLocked());
            lock.setGraphic(GfvIcon.stylingbarView(
                    editor.isLocked() ? "stylingbar_object_fixed" : "stylingbar_object_unfixed"));
            String lockAction = editor.isLocked() ? "UnlockRatio" : "LockRatio";
            lock.setTooltip(GfvTooltips.create(app.getLocalization().getMenu(lockAction)));
            lock.setDisable(!editor.isEnabled());
        });
        lock.setOnAction(e -> {
            if (guard[0]) {
                return;
            }
            editor.setLocked(lock.isSelected());
            refresh.run();
        });
        editor.setConfigurationUpdateDelegate(() -> refresh.run());
        if (leading != null) {
            HBox.setHgrow(leading, Priority.ALWAYS);
            row.getChildren().add(leading);
        }
        row.getChildren().add(colon);
        if (trailing != null) {
            HBox.setHgrow(trailing, Priority.ALWAYS);
            row.getChildren().add(trailing);
        }
        row.getChildren().add(lock);
        box.getChildren().addAll(label, row);
        bindVisibility(editor, box);
        refresh.run();
        return box;
    }

    private Node buildList(List<PropertyView> views) {
        VBox box = new VBox(8);
        box.getStyleClass().add("gfv-prop-page");
        box.setPadding(new Insets(12));
        for (PropertyView view : views) {
            Node node = build(view);
            if (node != null) {
                box.getChildren().add(node);
            }
        }
        return box;
    }

    // 将属性页装入随面板宽度调整的滚动容器.
    private ScrollPane scrollWrap(Node content) {
        ScrollPane pane = new ScrollPane(content);
        pane.setFitToWidth(true);
        pane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        pane.getStyleClass().add("gfv-prop-scroll");
        return pane;
    }

    // ------------------------------------------------------------------
    // 基础控件
    // ------------------------------------------------------------------

    private Node buildCheckbox(PropertyView.Checkbox view) {
        CheckBox box = new CheckBox(view.getLabel());
        box.getStyleClass().add("gfv-prop-checkbox");
        boolean[] guard = {false};
        Runnable refresh = () -> withGuard(guard, () -> {
            if (box.isSelected() != view.isSelected()) {
                box.setSelected(view.isSelected());
            }
            box.setDisable(!view.isEnabled());
        });
        box.setOnAction(e -> {
            if (guard[0]) {
                return;
            }
            view.setSelected(box.isSelected());
            refresh.run();
        });
        view.setConfigurationUpdateDelegate(() -> refresh.run());
        bindVisibility(view, box);
        refresh.run();
        return box;
    }

    private Node buildDropdown(PropertyView.Dropdown view) {
        return buildDropdown(view, view.getLabel());
    }

    private Node buildDropdown(PropertyView.Dropdown view, String labelText) {
        ComboBox<String> combo = new ComboBox<>();
        combo.setMaxWidth(Double.MAX_VALUE);
        combo.getStyleClass().add("gfv-prop-combo");
        boolean[] guard = {false};
        Runnable refresh = () -> withGuard(guard, () -> {
            List<String> items = view.getItems();
            if (!combo.getItems().equals(items)) {
                combo.getItems().setAll(items);
            }
            Integer selected = view.getSelectedItemIndex();
            if (selected != null && selected >= 0 && selected < combo.getItems().size()) {
                if (!Integer.valueOf(selected).equals(combo.getSelectionModel().getSelectedIndex())) {
                    combo.getSelectionModel().select(selected.intValue());
                }
            } else if (combo.getSelectionModel().getSelectedIndex() != -1) {
                combo.getSelectionModel().clearSelection();
            }
            combo.setDisable(!view.isEnabled());
        });
        combo.setOnAction(e -> {
            if (guard[0]) {
                return;
            }
            int index = combo.getSelectionModel().getSelectedIndex();
            if (index >= 0) {
                view.setSelectedItemIndex(index);
            }
        });
        view.setConfigurationUpdateDelegate(() -> refresh.run());
        HBox row = labeledRow(labelText, combo);
        bindVisibility(view, row);
        refresh.run();
        return row;
    }

    private Node buildEditableComboBox(PropertyView.PropertyViewWithSuggestions view) {
        ComboBox<String> combo = new ComboBox<>();
        combo.setEditable(true);
        combo.setMaxWidth(Double.MAX_VALUE);
        combo.getStyleClass().add("gfv-prop-combo");
        combo.getItems().setAll(view.getItems());
        TextField editor = combo.getEditor();
        Label error = new Label();
        error.getStyleClass().add("gfv-prop-error");
        error.setVisible(false);
        error.setManaged(false);
        VBox control = new VBox(2, combo, error);
        control.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(control, Priority.ALWAYS);

        boolean[] guard = {false};
        boolean[] editing = {false};
        Runnable refresh = () -> withGuard(guard, () -> {
            List<String> items = view.getItems();
            if (!combo.getItems().equals(items)) {
                combo.getItems().setAll(items);
            }
            String value = view.getValue() == null ? "" : view.getValue();
            if (!Objects.equals(editor.getText(), value)) {
                editor.setText(value);
            }
            String message = view.getErrorMessage();
            boolean hasError = message != null && !message.isEmpty();
            error.setText(hasError ? message : "");
            error.setVisible(hasError);
            error.setManaged(hasError);
            if (hasError) {
                if (!combo.getStyleClass().contains("gfv-prop-invalid")) {
                    combo.getStyleClass().add("gfv-prop-invalid");
                }
            } else {
                combo.getStyleClass().remove("gfv-prop-invalid");
            }
            combo.setDisable(!view.isEnabled());
        });
        Runnable commit = () -> {
            if (guard[0]) {
                return;
            }
            if (editing[0]) {
                editing[0] = false;
                view.stopEditing();
                refresh.run();
            }
        };
        editor.textProperty().addListener((obs, oldV, newV) -> {
            if (guard[0]) {
                return;
            }
            if (!editing[0]) {
                editing[0] = true;
                view.startEditing();
            }
            view.setValue(newV);
            refresh.run();
        });
        editor.setOnAction(e -> commit.run());
        combo.setOnAction(e -> commit.run());
        editor.focusedProperty().addListener((obs, was, now) -> {
            if (was && !now) {
                commit.run();
            }
        });
        view.setConfigurationUpdateDelegate(() -> refresh.run());
        HBox row = labeledRow(view.getLabel(), control);
        bindVisibility(view, row);
        refresh.run();
        return row;
    }

    private Node buildTextField(PropertyView.TextField view) {
        TextField field = new TextField();
        field.getStyleClass().add("gfv-prop-input");
        Label error = new Label();
        error.getStyleClass().add("gfv-prop-error");
        error.setVisible(false);
        error.setManaged(false);
        VBox control = new VBox(2, field, error);
        control.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(control, Priority.ALWAYS);

        boolean[] guard = {false};
        boolean[] editing = {false};
        Runnable refresh = () -> withGuard(guard, () -> {
            String value = view.getValue() == null ? "" : view.getValue();
            if (!Objects.equals(field.getText(), value)) {
                field.setText(value);
            }
            String message = view.getErrorMessage();
            boolean hasError = message != null && !message.isEmpty();
            error.setText(hasError ? message : "");
            error.setVisible(hasError);
            error.setManaged(hasError);
            field.setDisable(!view.isEnabled());
        });
        Runnable commit = () -> {
            if (guard[0]) {
                return;
            }
            if (editing[0]) {
                editing[0] = false;
                view.stopEditing();
                refresh.run();
            }
        };
        field.textProperty().addListener((obs, oldV, newV) -> {
            if (guard[0]) {
                return;
            }
            if (!editing[0]) {
                editing[0] = true;
                view.startEditing();
            }
            view.setValue(newV);
            refresh.run();
        });
        field.setOnAction(e -> commit.run());
        field.focusedProperty().addListener((obs, was, now) -> {
            if (was && !now) {
                commit.run();
            }
        });
        view.setConfigurationUpdateDelegate(() -> refresh.run());
        HBox row = labeledRow(view.getLabel(), control);
        bindVisibility(view, row);
        refresh.run();
        return row;
    }

    private Node buildTextArea(PropertyView.TextArea view) {
        TextArea area = new TextArea();
        area.setPrefRowCount(4);
        area.setWrapText(true);
        area.getStyleClass().add("gfv-prop-textarea");
        Label error = new Label();
        error.getStyleClass().add("gfv-prop-error");
        error.setVisible(false);
        error.setManaged(false);
        VBox control = new VBox(2, area, error);
        control.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(control, Priority.ALWAYS);

        boolean[] guard = {false};
        boolean[] editing = {false};
        Runnable refresh = () -> withGuard(guard, () -> {
            String value = view.getValue() == null ? "" : view.getValue();
            if (!Objects.equals(area.getText(), value)) {
                area.setText(value);
            }
            String message = view.getErrorMessage();
            boolean hasError = message != null && !message.isEmpty();
            error.setText(hasError ? message : "");
            error.setVisible(hasError);
            error.setManaged(hasError);
            area.setDisable(!view.isEnabled());
        });
        Runnable commit = () -> {
            if (guard[0]) {
                return;
            }
            if (editing[0]) {
                editing[0] = false;
                view.stopEditing();
                refresh.run();
            }
        };
        area.textProperty().addListener((obs, oldV, newV) -> {
            if (guard[0]) {
                return;
            }
            if (!editing[0]) {
                editing[0] = true;
                view.startEditing();
            }
            view.setValue(newV);
            refresh.run();
        });
        area.focusedProperty().addListener((obs, was, now) -> {
            if (was && !now) {
                commit.run();
            }
        });
        view.setConfigurationUpdateDelegate(() -> refresh.run());
        HBox row = labeledRow(view.getLabel(), control);
        bindVisibility(view, row);
        refresh.run();
        return row;
    }

    private Node buildSingleSelectionIconRow(PropertyView.SingleSelectionIconRow view) {
        VBox box = new VBox(4);
        String labelText = view.getLabel();
        if (labelText != null && !labelText.isEmpty()) {
            Label label = new Label(labelText);
            label.getStyleClass().add("gfv-prop-label");
            box.getChildren().add(label);
        }
        FlowPane icons = new FlowPane(4, 4);
        icons.setAlignment(Pos.CENTER_LEFT);
        ToggleGroup group = new ToggleGroup();
        List<ToggleButton> buttons = new ArrayList<>();
        List<PropertyResource> resources = view.getIcons();
        String[] tooltips = view.getToolTipLabels();
        boolean[] guard = {false};
        Runnable[] refreshRef = new Runnable[1];
        Runnable refresh = () -> withGuard(guard, () -> {
            Integer selected = view.getSelectedIconIndex();
            for (int i = 0; i < buttons.size(); i++) {
                ToggleButton button = buttons.get(i);
                button.setSelected(selected != null && selected == i);
                button.setDisable(!view.isEnabled());
            }
        });
        refreshRef[0] = refresh;
        for (int i = 0; i < resources.size(); i++) {
            final int index = i;
            ToggleButton button = new ToggleButton();
            button.setToggleGroup(group);
            button.setGraphic(GfvPropertyIcons.create(resources.get(i)));
            if (tooltips != null && i < tooltips.length && tooltips[i] != null) {
                button.setTooltip(GfvTooltips.create(app.getLocalization().getMenu(tooltips[i])));
            }
            button.getStyleClass().add("gfv-prop-icon-toggle");
            button.setOnAction(e -> {
                if (guard[0]) {
                    return;
                }
                if (button.isSelected()) {
                    view.setSelectedIconIndex(index);
                    refreshRef[0].run();
                } else {
                    button.setSelected(true);
                }
            });
            buttons.add(button);
            icons.getChildren().add(button);
        }
        box.getChildren().add(icons);
        view.setConfigurationUpdateDelegate(() -> refresh.run());
        bindVisibility(view, box);
        refresh.run();
        return box;
    }

    private Node buildColorSelectorRow(PropertyView.ColorSelectorRow view) {
        VBox box = new VBox(4);
        Label label = new Label(view.getLabel());
        label.getStyleClass().add("gfv-prop-label");
        FlowPane swatches = new FlowPane(3, 3);
        swatches.setPrefWrapLength(360);
        List<GColor> colors = view.getColors();
        List<Button> buttons = new ArrayList<>();
        boolean[] guard = {false};
        Runnable refresh = () -> withGuard(guard, () -> {
            Integer selected = view.getSelectedColorIndex();
            for (int i = 0; i < buttons.size(); i++) {
                boolean isSelected = selected != null && selected == i;
                Button button = buttons.get(i);
                GColor color = colors.get(i);
                String border = isSelected ? "#000000" : "rgba(0,0,0,0.20)";
                double width = isSelected ? 2.0 : 1.0;
                button.setStyle("-fx-background-color: rgb(" + color.getRed() + "," + color.getGreen()
                        + "," + color.getBlue() + "); -fx-background-radius: 10; -fx-border-radius: 10;"
                        + " -fx-border-color: " + border + "; -fx-border-width: " + width + "; -fx-padding: 0;");
                button.setDisable(!view.isEnabled());
            }
        });
        for (int i = 0; i < colors.size(); i++) {
            final int index = i;
            GColor color = colors.get(i);
            Button button = new Button();
            button.setMinSize(20, 20);
            button.setPrefSize(20, 20);
            button.getStyleClass().add("gfv-prop-swatch");
            button.setTooltip(GfvTooltips.create(String.format("#%02X%02X%02X",
                    color.getRed(), color.getGreen(), color.getBlue())));
            button.setOnAction(e -> {
                if (guard[0]) {
                    return;
                }
                view.setSelectedColorIndex(index);
                refresh.run();
            });
            buttons.add(button);
            swatches.getChildren().add(button);
        }
        ColorPicker picker = new ColorPicker();
        picker.getStyleClass().add("gfv-prop-colorpicker");
        picker.setPrefWidth(120);
        picker.valueProperty().addListener((obs, oldV, newV) -> {
            if (guard[0] || newV == null) {
                return;
            }
            GColor color = GColor.newColor((int) Math.round(newV.getRed() * 255),
                    (int) Math.round(newV.getGreen() * 255),
                    (int) Math.round(newV.getBlue() * 255));
            view.setCustomColor(color);
        });
        Runnable refreshAll = () -> {
            refresh.run();
            withGuard(guard, () -> {
                GColor current = view.getColorProperty().getValue();
                if (current != null) {
                    picker.setValue(Color.rgb(current.getRed(), current.getGreen(), current.getBlue()));
                }
                picker.setDisable(!view.isEnabled());
            });
        };
        // 颜色选择器变化时也需刷新选中态与可用性
        view.setConfigurationUpdateDelegate(() -> refreshAll.run());
        box.getChildren().addAll(label, swatches, new HBox(6, new Label(app.getLocalization().getMenu("Custom")),
                picker));
        bindVisibility(view, box);
        refreshAll.run();
        return box;
    }

    private Node buildSlider(PropertyView.Slider view) {
        Slider slider = new Slider(view.getMin(), view.getMax(), view.getValue());
        slider.setBlockIncrement(Math.max(1, view.getStep()));
        slider.setMaxWidth(Double.MAX_VALUE);
        slider.getStyleClass().add("gfv-prop-slider");
        Label valueLabel = new Label(view.getDisplayValue());
        valueLabel.setMinWidth(44);
        valueLabel.getStyleClass().add("gfv-prop-slider-value");
        HBox control = new HBox(8, slider, valueLabel);
        control.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(slider, Priority.ALWAYS);

        boolean[] guard = {false};
        boolean[] dragging = {false};
        Runnable refresh = () -> withGuard(guard, () -> {
            double min = view.getMin();
            double max = view.getMax();
            if (slider.getMin() != min) {
                slider.setMin(min);
            }
            if (slider.getMax() != max) {
                slider.setMax(max);
            }
            if (!dragging[0] && Math.round(slider.getValue()) != view.getValue()) {
                slider.setValue(view.getValue());
            }
            valueLabel.setText(view.getDisplayValue());
            slider.setDisable(!view.isEnabled());
        });
        slider.valueProperty().addListener((obs, oldV, newV) -> {
            if (guard[0]) {
                return;
            }
            int value = (int) Math.round(newV.doubleValue());
            if (value != view.getValue()) {
                try {
                    view.setValue(value);
                } catch (RuntimeException e) {
                    // 超出范围时忽略, 滑块自身已被 min/max 约束
                    Log.debug(e);
                }
            }
        });
        slider.setOnMousePressed(e -> {
            dragging[0] = true;
            view.onDragStarted();
        });
        slider.setOnMouseReleased(e -> {
            if (dragging[0]) {
                dragging[0] = false;
                view.onDragStopped();
            }
        });
        view.setConfigurationUpdateDelegate(() -> refresh.run());
        HBox row = labeledRow(view.getLabel(), control);
        bindVisibility(view, row);
        refresh.run();
        return row;
    }

    private Node buildButtonWithIcon(PropertyView.ButtonWithIcon view) {
        Button button = new Button(view.getLabel());
        if (view.getIcon() != null) {
            button.setGraphic(GfvPropertyIcons.create(view.getIcon()));
        }
        button.getStyleClass().add(view.getStyle() == PropertyView.ButtonWithIcon.Style.OUTLINED
                ? "gfv-prop-button-outlined" : "gfv-prop-button-borderless");
        boolean[] guard = {false};
        Runnable refresh = () -> withGuard(guard, () -> {
            button.setText(view.getLabel());
            button.setDisable(!view.isEnabled());
        });
        button.setOnAction(e -> {
            if (guard[0]) {
                return;
            }
            view.performAction();
            refresh.run();
        });
        view.setConfigurationUpdateDelegate(() -> refresh.run());
        bindVisibility(view, button);
        refresh.run();
        return button;
    }

    private Node buildActionableButtonRow(PropertyView.ActionableButtonRow view) {
        FlowPane box = new FlowPane(8, 6);
        List<Button> buttons = new ArrayList<>();
        boolean[] guard = {false};
        Runnable refresh = () -> withGuard(guard, () -> {
            for (int i = 0; i < buttons.size(); i++) {
                buttons.get(i).setText(view.getLabel(i));
                buttons.get(i).setDisable(!view.isEnabled());
            }
        });
        for (int i = 0; i < view.count(); i++) {
            final int index = i;
            Button button = new Button(view.getLabel(index));
            String style = view.getStyleName(index);
            if ("materialFilledButton".equals(style)) {
                button.getStyleClass().add("gfv-prop-button-filled");
            } else if ("materialOutlinedButton".equals(style)) {
                button.getStyleClass().add("gfv-prop-button-outlined");
            } else {
                button.getStyleClass().add("gfv-prop-button-outlined");
            }
            button.setOnAction(e -> {
                if (guard[0]) {
                    return;
                }
                view.performAction(index);
            });
            buttons.add(button);
            box.getChildren().add(button);
        }
        view.setConfigurationUpdateDelegate(() -> refresh.run());
        bindVisibility(view, box);
        refresh.run();
        return box;
    }

    private Node buildConnectedButtonGroup(PropertyView.ConnectedButtonGroup view) {
        FlowPane box = new FlowPane(4, 4);
        ToggleGroup group = new ToggleGroup();
        List<ToggleButton> buttons = new ArrayList<>();
        boolean[] guard = {false};
        Runnable refresh = () -> withGuard(guard, () -> {
            Integer selected = view.getSelectedButtonIndex();
            for (int i = 0; i < buttons.size(); i++) {
                buttons.get(i).setSelected(selected != null && selected == i);
                buttons.get(i).setDisable(!view.isEnabled());
            }
        });
        List<String> labels = view.getButtonLabels();
        for (int i = 0; i < labels.size(); i++) {
            final int index = i;
            ToggleButton button = new ToggleButton(labels.get(i));
            button.setToggleGroup(group);
            button.getStyleClass().add("gfv-prop-toggle-button");
            button.setOnAction(e -> {
                if (guard[0]) {
                    return;
                }
                if (button.isSelected()) {
                    view.setSelectedButtonIndex(index);
                    refresh.run();
                } else {
                    button.setSelected(true);
                }
            });
            buttons.add(button);
            box.getChildren().add(button);
        }
        view.setConfigurationUpdateDelegate(() -> refresh.run());
        bindVisibility(view, box);
        refresh.run();
        return box;
    }

    private Node buildIconButtonRow(PropertyView.IconButtonRow view) {
        FlowPane box = new FlowPane(4, 4);
        List<Button> buttons = new ArrayList<>();
        boolean[] guard = {false};
        for (int i = 0; i < view.count(); i++) {
            final int index = i;
            Button button = new Button();
            PropertyResource resource = view.getIcon(index);
            if (resource != null) {
                button.setGraphic(GfvPropertyIcons.create(resource));
            }
            button.setTooltip(GfvTooltips.create(view.getTitle(index)));
            button.getStyleClass().add("gfv-prop-icon-button");
            button.setOnAction(e -> {
                if (guard[0]) {
                    return;
                }
                view.selectButton(index);
            });
            buttons.add(button);
            box.getChildren().add(button);
        }
        Runnable refresh = () -> withGuard(guard, () -> {
            for (Button button : buttons) {
                button.setDisable(!view.isEnabled());
            }
        });
        view.setConfigurationUpdateDelegate(() -> refresh.run());
        bindVisibility(view, box);
        refresh.run();
        return box;
    }

    private Node buildImagePicker(PropertyView.ImagePicker view) {
        VBox box = new VBox(4);
        Label fileName = new Label();
        fileName.getStyleClass().add("gfv-prop-label");
        Button choose = new Button(view.getChooseFromFileLabel());
        choose.getStyleClass().add("gfv-prop-button-outlined");
        Button clear = new Button(app.getLocalization().getMenu("Clear"));
        clear.getStyleClass().add("gfv-prop-button-outlined");
        HBox row = new HBox(6, choose, clear);
        row.setAlignment(Pos.CENTER_LEFT);
        boolean[] guard = {false};
        Runnable refresh = () -> withGuard(guard, () -> {
            String name = view.getFileName();
            boolean hasFile = name != null && !name.isEmpty();
            fileName.setText(hasFile ? name : "");
            fileName.setVisible(hasFile);
            fileName.setManaged(hasFile);
            clear.setVisible(hasFile);
            clear.setManaged(hasFile);
            choose.setDisable(!view.isEnabled());
            clear.setDisable(!view.isEnabled());
        });
        choose.setOnAction(e -> {
            if (guard[0]) {
                return;
            }
            FileChooser chooser = new FileChooser();
            chooser.setTitle(view.getChooseFromFileLabel());
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter(
                    "Images", "*.png", "*.jpg", "*.jpeg", "*.gif", "*.bmp"));
            File file = owner == null ? chooser.showOpenDialog(null) : chooser.showOpenDialog(owner);
            if (file != null) {
                Image image = new Image(file.toURI().toString());
                if (!image.isError()) {
                    view.setImage(new MyImageFx(image), file.getAbsolutePath());
                    refresh.run();
                }
            }
        });
        clear.setOnAction(e -> {
            if (guard[0]) {
                return;
            }
            view.clearImage();
            refresh.run();
        });
        view.setConfigurationUpdateDelegate(() -> refresh.run());
        box.getChildren().addAll(fileName, row);
        bindVisibility(view, box);
        refresh.run();
        return box;
    }

    private Node buildProbabilityResultRow(PropertyView.ProbabilityResultRow view) {
        FlowPane row = new FlowPane(4, 4);
        row.setAlignment(Pos.CENTER_LEFT);
        boolean[] guard = {false};
        List<Runnable> refreshers = new ArrayList<>();
        for (PropertyView.ProbabilityResultRow.Item item : view.getItems()) {
            if (item instanceof PropertyView.ProbabilityResultRow.Item.Text text) {
                row.getChildren().add(new Label(text.text()));
            } else if (item instanceof PropertyView.ProbabilityResultRow.Item.InputField inputField) {
                TextField field = new TextField();
                field.setPrefWidth(70);
                field.getStyleClass().add("gfv-prop-input");
                boolean[] editing = {false};
                Runnable refreshField = () -> withGuard(guard, () -> {
                    String value = inputField.getValue() == null ? "" : inputField.getValue();
                    if (!Objects.equals(field.getText(), value)) {
                        field.setText(value);
                    }
                    field.setDisable(!inputField.isEnabled());
                });
                Runnable commit = () -> {
                    if (guard[0]) {
                        return;
                    }
                    if (editing[0]) {
                        editing[0] = false;
                        inputField.stopEditing();
                        refreshField.run();
                    }
                };
                field.textProperty().addListener((obs, oldV, newV) -> {
                    if (guard[0]) {
                        return;
                    }
                    if (!editing[0]) {
                        editing[0] = true;
                        inputField.startEditing();
                    }
                    inputField.setValue(newV);
                    refreshField.run();
                });
                field.setOnAction(e -> commit.run());
                field.focusedProperty().addListener((obs, was, now) -> {
                    if (was && !now) {
                        commit.run();
                    }
                });
                inputField.setConfigurationUpdateDelegate(() -> refreshField.run());
                bindVisibility(inputField, field);
                refreshField.run();
                refreshers.add(refreshField);
                row.getChildren().add(field);
            }
        }
        Runnable refresh = () -> {
            for (Runnable r : refreshers) {
                r.run();
            }
        };
        view.setConfigurationUpdateDelegate(() -> refresh.run());
        bindVisibility(view, row);
        return row;
    }

    // ------------------------------------------------------------------
    // 工具方法
    // ------------------------------------------------------------------

    // 允许标签在窄面板内换行, 为对应输入框保留空间.
    private HBox labeledRow(String labelText, Node control) {
        Label label = new Label(labelText == null ? "" : labelText);
        label.getStyleClass().add("gfv-prop-label");
        double labelWidth = label.getText().isBlank() ? 0 : 140;
        label.setMinWidth(0);
        label.setPrefWidth(labelWidth);
        label.setMaxWidth(labelWidth);
        label.setWrapText(true);
        label.setAlignment(Pos.TOP_LEFT);
        if (control instanceof Region region) {
            region.setMaxWidth(Double.MAX_VALUE);
        }
        HBox.setHgrow(control, Priority.ALWAYS);
        HBox row = new HBox(8, label, control);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private void bindVisibility(PropertyView view, Node node) {
        Runnable apply = () -> {
            boolean visible = view.isVisible();
            node.setVisible(visible);
            node.setManaged(visible);
        };
        view.setVisibilityUpdateDelegate(() -> apply.run());
        apply.run();
    }

    private static void withGuard(boolean[] guard, Runnable action) {
        boolean previous = guard[0];
        guard[0] = true;
        try {
            action.run();
        } finally {
            guard[0] = previous;
        }
    }
}
