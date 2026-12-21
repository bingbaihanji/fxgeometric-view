package com.bingbaihanji.gfv.gui.dialog;

import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.GfvInfo;
import com.bingbaihanji.gfv.gui.GfvGuiManager;
import com.bingbaihanji.gfv.i18n.I18nUtil;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

/**
 * 关于对话框 (JavaFX 实现): 展示应用图标/版本/作者/邮箱与项目架构说明.
 */
public final class GfvAboutDialog {

    // 工具类禁止实例化
    private GfvAboutDialog() {
    }

    /**
     * 显示关于对话框.
     *
     * @param app 应用
     * @param gui GUI 管理器
     * @return 对话框窗口
     */
    public static Stage show(GfvApp app, GfvGuiManager gui) {
        Stage stage = new Stage();
        stage.setTitle(I18nUtil.getString("about.title", GfvInfo.APP_NAME));
        Stage owner = gui == null ? null : gui.getStage();
        if (owner != null) {
            stage.initOwner(owner);
        }
        stage.initModality(Modality.APPLICATION_MODAL);
        stage.setResizable(false);
        Image logo = GfvInfo.loadLogo();
        GfvInfo.applyIcon(stage);

        Label nameLabel = new Label(GfvInfo.APP_NAME + " (" + GfvInfo.APP_SHORT_NAME + ")");
        nameLabel.getStyleClass().add("gfv-about-title");
        Label versionLabel = new Label(I18nUtil.getString("about.version", GfvInfo.VERSION));
        versionLabel.getStyleClass().add("gfv-about-line");
        Label authorLabel = new Label(I18nUtil.getString("about.author", GfvInfo.AUTHOR));
        authorLabel.getStyleClass().add("gfv-about-line");
        Label emailLabel = new Label(I18nUtil.getString("about.email", GfvInfo.EMAIL));
        emailLabel.getStyleClass().add("gfv-about-line");

        VBox headerText = new VBox(4, nameLabel, versionLabel, authorLabel, emailLabel);
        headerText.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(headerText, Priority.ALWAYS);

        ImageView logoView = null;
        if (logo != null) {
            logoView = new ImageView(logo);
            logoView.setFitWidth(72);
            logoView.setFitHeight(72);
            logoView.setPreserveRatio(true);
            logoView.setSmooth(true);
        }
        HBox header = new HBox(16);
        header.setAlignment(Pos.CENTER_LEFT);
        if (logoView != null) {
            header.getChildren().add(logoView);
        }
        header.getChildren().add(headerText);

        Label archTitle = new Label(I18nUtil.getString("about.architecture"));
        archTitle.getStyleClass().add("gfv-about-section-title");
        Label archText = new Label(I18nUtil.getString("about.architecture.text"));
        archText.setWrapText(true);
        archText.getStyleClass().add("gfv-about-text");
        archText.setMaxWidth(440);
        VBox archBox = new VBox(4, archTitle, archText);
        archBox.getStyleClass().add("gfv-about-arch");

        ScrollPane scroll = new ScrollPane(archBox);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setPrefViewportHeight(215);
        scroll.getStyleClass().add("gfv-about-scroll");

        Button ok = new Button(app.getLocalization().getMenu("OK"));
        ok.setDefaultButton(true);
        ok.setCancelButton(true);
        ok.getStyleClass().add("gfv-dialog-ok");
        ok.setOnAction(e -> stage.close());
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox buttons = new HBox(8, spacer, ok);

        VBox root = new VBox(12, header, scroll, buttons);
        root.setPadding(new Insets(16));
        root.getStyleClass().add("gfv-dialog-root");
        stage.setScene(GfvInputDialogs.styledScene(root, 520, 450));
        stage.show();
        ok.requestFocus();
        return stage;
    }
}
