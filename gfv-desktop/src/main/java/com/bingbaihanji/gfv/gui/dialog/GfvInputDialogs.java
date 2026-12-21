package com.bingbaihanji.gfv.gui.dialog;

import java.net.URL;

import com.bingbaihanji.geo.common.gui.InputHandler;
import com.bingbaihanji.geo.common.gui.dialog.handler.NumberChangeSignInputHandler;
import com.bingbaihanji.geo.common.gui.dialog.handler.NumberInputHandler;
import com.bingbaihanji.geo.common.kernel.commands.AlgebraProcessor;
import com.bingbaihanji.geo.common.kernel.geos.GeoNumberValue;
import com.bingbaihanji.geo.common.main.error.ErrorHandler;
import com.bingbaihanji.geo.common.util.AsyncOperation;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.GfvInfo;
import com.bingbaihanji.gfv.gui.GfvGuiManager;
import com.bingbaihanji.gfv.i18n.I18nUtil;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

/**
 * 工具输入对话框公共构建器（数字/角度/创建几何对象等）。
 * <p>
 * 错误通过 {@link ErrorHandler} 写入对话框内的错误提示行并保持打开，成功回调后关闭。
 */
public final class GfvInputDialogs {

    private GfvInputDialogs() {
    }

    /**
     * 输入处理动作：由调用方决定如何解析输入并产生结果。
     */
    @FunctionalInterface
    public interface InputAction {
        void process(String input, boolean changeSign, ErrorHandler errorHandler,
                AsyncOperation<Boolean> callback);
    }

    public static Scene styledScene(Parent root, double width, double height) {
        Scene scene = new Scene(root, width, height);
        URL css = GfvInputDialogs.class.getResource("/gfv/gfv.css");
        if (css != null) {
            scene.getStylesheets().add(css.toExternalForm());
        }
        return scene;
    }

    public static Stage createStage(GfvApp app, GfvGuiManager gui, String title) {
        Stage stage = new Stage();
        GfvInfo.applyIcon(stage);
        stage.setTitle(title == null ? "" : title);
        Stage owner = gui == null ? null : gui.getStage();
        if (owner != null) {
            stage.initOwner(owner);
        }
        stage.initModality(Modality.NONE);
        stage.setResizable(false);
        return stage;
    }

    public static Label createErrorLabel() {
        Label error = new Label();
        error.getStyleClass().add("gfv-dialog-error");
        error.setWrapText(true);
        error.setVisible(false);
        error.setManaged(false);
        return error;
    }

    public static void setErrorLabel(Label error, String message) {
        boolean hasError = message != null && !message.isEmpty();
        if (hasError) {
            error.setText(message);
        } else {
            error.setText("");
        }
        error.setVisible(hasError);
        error.setManaged(hasError);
    }

    public static HBox createButtonBar(Runnable onOk, Runnable onCancel, GfvApp app) {
        Button ok = new Button(app.getLocalization().getMenu("OK"));
        ok.setDefaultButton(true);
        ok.getStyleClass().add("gfv-dialog-ok");
        Button cancel = new Button(app.getLocalization().getMenu("Cancel"));
        cancel.setCancelButton(true);
        cancel.getStyleClass().add("gfv-dialog-cancel");
        ok.setOnAction(e -> onOk.run());
        cancel.setOnAction(e -> onCancel.run());
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox box = new HBox(8, spacer, cancel, ok);
        box.setAlignment(Pos.CENTER_RIGHT);
        box.setPadding(new Insets(4, 0, 0, 0));
        return box;
    }

    public static ErrorHandler inlineErrorHandler(Label errorLabel) {
        return new ErrorHandler() {
            @Override
            public void showError(String msg) {
                setErrorLabel(errorLabel, msg);
            }

            @Override
            public void showCommandError(String command, String message) {
                setErrorLabel(errorLabel, message);
            }

            @Override
            public String getCurrentCommand() {
                return null;
            }

            @Override
            public boolean onUndefinedVariables(String string, AsyncOperation<String[]> callback) {
                return false;
            }

            @Override
            public void resetError() {
                setErrorLabel(errorLabel, null);
            }
        };
    }

    /**
     * 显示通用输入对话框。
     */
    public static Stage showInputDialog(GfvApp app, GfvGuiManager gui, GfvDialogManager manager,
            String title, String message, String initText, boolean changingSign, String checkBoxText,
            InputAction action) {
        Stage stage = createStage(app, gui, title);
        Label messageLabel = new Label(message == null ? "" : message);
        messageLabel.setWrapText(true);
        messageLabel.getStyleClass().add("gfv-dialog-message");
        TextField input = new TextField(initText == null ? "" : initText);
        input.getStyleClass().add("gfv-dialog-input");
        input.setPrefColumnCount(24);
        CheckBox signBox = changingSign ? new CheckBox(checkBoxText == null ? "" : checkBoxText) : null;
        Label error = createErrorLabel();
        boolean[] closed = {false};
        Runnable cancel = () -> {
            closed[0] = true;
            stage.close();
        };
        InputAction actionRef = action;
        Runnable okAction = () -> {
            if (closed[0]) {
                return;
            }
            setErrorLabel(error, null);
            ErrorHandler inline = inlineErrorHandler(error);
            try {
                actionRef.process(input.getText(),
                        signBox != null && signBox.isSelected(), inline, success -> {
                            if (Boolean.TRUE.equals(success)) {
                                closed[0] = true;
                                stage.close();
                            }
                        });
            } catch (RuntimeException e) {
                setErrorLabel(error, e.getMessage() == null ? e.toString() : e.getMessage());
            }
        };
        input.setOnAction(e -> okAction.run());
        VBox root = new VBox(8);
        root.getStyleClass().add("gfv-dialog-root");
        root.setPadding(new Insets(14));
        root.getChildren().add(messageLabel);
        root.getChildren().add(input);
        if (signBox != null) {
            root.getChildren().add(signBox);
        }
        root.getChildren().add(error);
        root.getChildren().add(createButtonBar(okAction, cancel, app));
        stage.setScene(styledScene(root, 360, 160));
        stage.setOnCloseRequest(e -> closed[0] = true);
        if (manager != null) {
            manager.registerDialog(stage);
        }
        stage.show();
        input.requestFocus();
        input.selectAll();
        return stage;
    }

    /**
     * 数字输入对话框（回调返回解析后的数值）。
     */
    public static Stage showNumberInputDialog(GfvApp app, GfvGuiManager gui, GfvDialogManager manager,
            String title, String message, String initText, AsyncOperation<GeoNumberValue> callback) {
        NumberInputHandler handler = new NumberInputHandler(
                app.getKernel().getAlgebraProcessor(), callback, app);
        return showInputDialog(app, gui, manager, title, message, initText, false, null,
                (input, changeSign, eh, cb) -> handler.processInput(input, eh, cb));
    }

    /**
     * 带“改变符号”复选框的数字输入对话框。
     */
    public static Stage showNumberChangeSignInputDialog(GfvApp app, GfvGuiManager gui,
            GfvDialogManager manager, String title, String message, String initText,
            boolean changingSign, String checkBoxText, AsyncOperation<GeoNumberValue> callback) {
        NumberChangeSignInputHandler handler = new NumberChangeSignInputHandler(
                app.getKernel().getAlgebraProcessor(), callback, app);
        String signLabel = checkBoxText;
        if (signLabel == null || signLabel.isEmpty()) {
            signLabel = I18nUtil.getString("input.changeSign");
        }
        return showInputDialog(app, gui, manager, title, message, initText, true,
                signLabel,
                (input, changeSign, eh, cb) -> handler.processInput(input, changeSign, eh, cb));
    }

    /**
     * 使用已有 {@link InputHandler} 的输入对话框。
     */
    public static Stage showWithHandler(GfvApp app, GfvGuiManager gui, GfvDialogManager manager,
            String title, String message, String initText, InputHandler handler) {
        return showInputDialog(app, gui, manager, title, message, initText, false, null,
                (input, changeSign, eh, cb) -> handler.processInput(input, eh, cb));
    }

    /**
     * 使用已有 {@link NumberInputHandler} 的输入对话框。
     */
    public static Stage showWithNumberHandler(GfvApp app, GfvGuiManager gui,
            GfvDialogManager manager, String title, String message, String initText,
            NumberInputHandler handler, AsyncOperation<Boolean> onFinished) {
        return showInputDialog(app, gui, manager, title, message, initText, false, null,
                (input, changeSign, eh, cb) -> handler.processInput(input, eh, ok -> {
                    if (Boolean.TRUE.equals(ok) && onFinished != null) {
                        onFinished.callback(true);
                    }
                    cb.callback(ok);
                }));
    }

    public static AlgebraProcessor processor(GfvApp app) {
        return app.getKernel().getAlgebraProcessor();
    }
}
