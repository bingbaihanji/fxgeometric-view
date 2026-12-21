package com.bingbaihanji.gfv.gui.inputbar;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import com.bingbaihanji.geo.common.gui.inputbar.InputBarHelpPanel;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.geo.common.util.debug.Log;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.gui.GfvGuiManager;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeView;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * GFV 输入帮助面板 (对照 GeoGebra desktop 的 InputBarHelpPanelD 移植).
 * <p>
 * 基于公共 {@link InputBarHelpPanel} 的命令分类数据, 以 JavaFX TreeView 展示;
 * 双击或回车插入命令到输入栏, 支持按命令名定位.
 */
public class GfvInputHelpPanel extends VBox {

    private final GfvApp app;
    private final GfvGuiManager gui;
    private final Localization loc;
    private final Label titleLabel = new Label();
    private final TextField filterField = new TextField();
    private final TreeView<String> tree = new TreeView<>();
    private InputBarHelpPanel model;

    public GfvInputHelpPanel(GfvApp app, GfvGuiManager gui) {
        this.app = app;
        this.gui = gui;
        this.loc = app.getLocalization();
        getStyleClass().add("gfv-input-help-panel");
        setPrefWidth(240);
        setMinWidth(200);
        setPadding(new Insets(6));

        titleLabel.getStyleClass().add("gfv-input-help-title");
        HBox titleBox = new HBox(titleLabel);
        titleBox.setAlignment(Pos.CENTER_LEFT);
        titleBox.setPadding(new Insets(0, 0, 4, 2));

        filterField.setPromptText(loc.getMenu("InputLabel"));
        filterField.textProperty().addListener((obs, oldV, newV) -> filterTree(newV));

        tree.setShowRoot(false);
        tree.setRoot(new TreeItem<>(""));
        tree.setFocusTraversable(true);
        VBox.setVgrow(tree, Priority.ALWAYS);

        tree.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2) {
                insertSelected();
            }
        });
        tree.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER) {
                insertSelected();
                e.consume();
            }
        });

        getChildren().addAll(titleBox, filterField, tree);
        updateLabels();
    }

    public void updateLabels() {
        titleLabel.setText(loc.getMenu("InputHelp"));
        filterField.setPromptText(loc.getMenu("InputLabel"));
        buildTree();
    }

    private void buildTree() {
        buildTree(null);
    }

    private void buildTree(String filter) {
        String q = filter == null ? "" : filter.trim().toLowerCase();
        TreeItem<String> root = new TreeItem<>("");
        try {
            if (model == null) {
                model = new InputBarHelpPanel(app);
            }
            addCategory(root, model.getAllCommandsTitle(), model.getAllCommands(), q);
            addCategory(root, model.getMathFunctionsTitle(), model.getMathFunc(), q);
            for (String category : model.getCategories().keySet()) {
                Collection<String> cmds = model.getCommandsFromCategory(category);
                if (cmds != null && !cmds.isEmpty()) {
                    addCategory(root, category, cmds, q);
                }
            }
        } catch (RuntimeException e) {
            // 命令字典不可用时显示空树并记录调试日志
            Log.debug(e);
        }
        root.setExpanded(true);
        tree.setRoot(root);
    }

    private void addCategory(TreeItem<String> root, String title, Collection<String> commands, String filter) {
        if (commands == null || commands.isEmpty()) {
            return;
        }
        List<String> matching = new ArrayList<>();
        boolean categoryMatches = filter.isEmpty() || (title != null && title.toLowerCase().contains(filter));
        for (String cmd : commands) {
            if (cmd == null || cmd.isEmpty()) {
                continue;
            }
            if (categoryMatches || cmd.toLowerCase().contains(filter)) {
                matching.add(cmd);
            }
        }
        if (matching.isEmpty()) {
            return;
        }
        matching.sort(String::compareToIgnoreCase);
        TreeItem<String> categoryItem = new TreeItem<>(title);
        for (String cmd : matching) {
            categoryItem.getChildren().add(new TreeItem<>(cmd));
        }
        if (!filter.isEmpty()) {
            categoryItem.setExpanded(true);
        }
        root.getChildren().add(categoryItem);
    }

    private void insertSelected() {
        TreeItem<String> selected = tree.getSelectionModel().getSelectedItem();
        if (selected == null || selected.getParent() == null || selected.getParent().getParent() == null) {
            return;
        }
        String value = selected.getValue();
        if (value != null && !value.isEmpty()) {
            if (gui.getAlgebraInput() != null) {
                gui.getAlgebraInput().insertCommand(value);
            }
        }
    }

    private void filterTree(String query) {
        buildTree(query);
    }

    /**
     * @return 顶层分类数量 (用于诊断/冒烟测试)
     */
    public int getCategoryCount() {
        TreeItem<String> root = tree.getRoot();
        return root == null ? 0 : root.getChildren().size();
    }

    /**
     * 展开并选中指定命令 (用于错误定位).
     */
    public void focusCommand(String commandName) {
        if (commandName == null) {
            return;
        }
        TreeItem<String> root = tree.getRoot();
        if (root == null) {
            return;
        }
        for (TreeItem<String> category : root.getChildren()) {
            for (TreeItem<String> child : category.getChildren()) {
                if (commandName.equalsIgnoreCase(child.getValue())) {
                    category.setExpanded(true);
                    tree.getSelectionModel().select(child);
                    int row = tree.getRow(child);
                    if (row >= 0) {
                        tree.scrollTo(Math.max(0, row - 3));
                    }
                    return;
                }
            }
        }
    }
}
