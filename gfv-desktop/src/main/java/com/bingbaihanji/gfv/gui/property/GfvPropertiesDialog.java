package com.bingbaihanji.gfv.gui.property;

import java.net.URL;
import java.util.ArrayList;
import java.util.List;

import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.geo.common.main.OptionType;
import com.bingbaihanji.geo.common.properties.ObjectSettingsSession;
import com.bingbaihanji.geo.common.properties.PropertyView;
import com.bingbaihanji.geo.common.properties.PropertyViewFactory;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.GfvInfo;
import com.bingbaihanji.gfv.gui.GfvGuiManager;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

/**
 * JavaFX 属性/设置对话框（对照 GeoGebra desktop 的 PropertiesDialog/OptionsDialog）。
 * <p>
 * 内容来自 geo-common 的属性树：对象属性用 {@code PropertyViewFactory.propertyViewOfObjectSettings}，
 * 应用设置用 {@code propertyViewOfAppSettings}。对话框非模态，修改即时生效并记录撤销点。
 */
public final class GfvPropertiesDialog {

    private final GfvApp app;
    private final GfvGuiManager gui;
    private final PropertyView.TabbedPageSelector selector;
    private final Stage stage;
    private final Runnable onClosed;
    private boolean closed;

    private GfvPropertiesDialog(GfvApp app, GfvGuiManager gui,
            PropertyView.TabbedPageSelector selector, Runnable onClosed) {
        this.app = app;
        this.gui = gui;
        this.selector = selector;
        this.onClosed = onClosed;
        this.stage = new Stage();
        GfvInfo.applyIcon(stage);
        Localization loc = app.getLocalization();
        stage.setTitle(selector.getTitle());
        Stage owner = gui.getStage();
        if (owner != null) {
            stage.initOwner(owner);
        }
        stage.initModality(Modality.NONE);
        stage.setResizable(true);
        stage.setMinWidth(520);
        stage.setMinHeight(440);

        GfvPropertyPanel panel = new GfvPropertyPanel(app, stage);
        Node content = panel.render(selector);

        Button closeButton = new Button(loc.getMenu("Close"));
        closeButton.getStyleClass().add("gfv-prop-close-button");
        closeButton.setOnAction(e -> close());
        HBox bottom = new HBox(closeButton);
        bottom.setAlignment(Pos.CENTER_RIGHT);
        bottom.setPadding(new Insets(8, 12, 10, 12));
        bottom.getStyleClass().add("gfv-prop-footer");

        BorderPane root = new BorderPane();
        root.getStyleClass().add("gfv-prop-root");
        root.setCenter(content);
        root.setBottom(bottom);

        Scene scene = new Scene(root, 560, 560);
        URL css = GfvPropertiesDialog.class.getResource("/gfv/gfv.css");
        if (css != null) {
            scene.getStylesheets().add(css.toExternalForm());
        }
        stage.setScene(scene);
        stage.setOnCloseRequest(e -> cleanup());
        stage.setOnHidden(e -> cleanup());
    }

    /**
     * 打开对象属性对话框。
     *
     * @param app         应用
     * @param gui         GUI 管理器
     * @param geos        目标对象列表
     * @param initialType 初始页签类型，可为 null
     * @return 打开的对话框；无法构造时返回 null
     */
    public static GfvPropertiesDialog openForObjects(GfvApp app, GfvGuiManager gui,
            List<GeoElement> geos, OptionType initialType) {
        if (geos == null || geos.isEmpty()) {
            return null;
        }
        ArrayList<GeoElement> elements = new ArrayList<>(geos);
        PropertyView.TabbedPageSelector selector = PropertyViewFactory.propertyViewOfObjectSettings(
                app, elements, new ObjectSettingsSession.Context());
        if (selector == null) {
            return null;
        }
        GfvPropertiesDialog dialog = new GfvPropertiesDialog(app, gui, selector, null);
        dialog.selectOptionType(initialType);
        dialog.show();
        return dialog;
    }

    /**
     * 打开应用设置（Options）对话框。
     *
     * @param app         应用
     * @param gui         GUI 管理器
     * @param initialType 初始页签类型（EUCLIDIAN/GLOBAL/ALGEBRA 等）
     * @return 打开的对话框
     */
    public static GfvPropertiesDialog openSettings(GfvApp app, GfvGuiManager gui,
            OptionType initialType) {
        PropertyView.TabbedPageSelector selector = PropertyViewFactory.propertyViewOfAppSettings(
                app, app.appScope.propertiesRegistry, false);
        GfvPropertiesDialog dialog = new GfvPropertiesDialog(app, gui, selector, null);
        dialog.selectOptionType(initialType);
        dialog.show();
        return dialog;
    }

    private void selectOptionType(OptionType type) {
        if (type == null) {
            return;
        }
        String localized = app.getLocalization().getMenu(type.getName());
        int index = selector.getTabTitles().indexOf(localized);
        if (index >= 0) {
            selector.setSelectedTabIndex(index);
        }
    }

    public void show() {
        stage.show();
    }

    public void close() {
        if (!closed) {
            stage.close();
        }
    }

    private void cleanup() {
        if (closed) {
            return;
        }
        closed = true;
        selector.detach();
        if (app.getKernel() != null) {
            app.getKernel().notifyRepaint();
        }
        if (gui != null) {
            gui.updateMenubar();
            gui.updateStyleBar();
            if (gui.getAlgebraView() != null) {
                gui.getAlgebraView().refreshRows();
            }
        }
        if (onClosed != null) {
            onClosed.run();
        }
    }

    public Stage getStage() {
        return stage;
    }

    public PropertyView.TabbedPageSelector getSelector() {
        return selector;
    }

    public boolean isClosed() {
        return closed;
    }
}
