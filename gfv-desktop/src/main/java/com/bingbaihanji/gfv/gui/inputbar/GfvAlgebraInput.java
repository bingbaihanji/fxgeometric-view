package com.bingbaihanji.gfv.gui.inputbar;

import java.util.ArrayList;

import com.bingbaihanji.geo.common.gui.inputfield.InputHelper;
import com.bingbaihanji.geo.common.kernel.Kernel;
import com.bingbaihanji.geo.common.kernel.commands.EvalInfo;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoElementND;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.geo.common.main.error.ErrorHandler;
import com.bingbaihanji.geo.common.plugin.GeoClass;
import com.bingbaihanji.geo.common.util.AsyncOperation;
import com.bingbaihanji.geo.common.util.debug.Log;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.gui.GfvGuiManager;
import com.bingbaihanji.gfv.gui.GfvIcon;
import com.bingbaihanji.gfv.gui.GfvTooltips;
import com.bingbaihanji.gfv.i18n.I18nUtil;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;

/**
 * GFV 代数输入栏（对照 GeoGebra desktop 的 AlgebraInputD 移植）。
 * <p>
 * 负责输入解析、错误提示、历史记录、命令补全及输入帮助面板开关。
 */
public class GfvAlgebraInput extends HBox {

    private final GfvApp app;
    private final GfvGuiManager gui;
    private final Localization loc;
    private final Label inputLabel = new Label();
    private final GfvInputField field;
    private final ToggleButton helpToggle = new ToggleButton();
    private String autoInput;
    private boolean updatingError;
    private boolean showHelpToggle = true;

    public GfvAlgebraInput(GfvApp app, GfvGuiManager gui) {
        this.app = app;
        this.gui = gui;
        this.loc = app.getLocalization();
        this.field = new GfvInputField(app);
        getStyleClass().add("gfv-algebra-input");
        setAlignment(Pos.CENTER_LEFT);
        setSpacing(6);
        setPadding(new Insets(4, 10, 4, 10));

        inputLabel.getStyleClass().add("gfv-input-label");
        HBox.setHgrow(field, Priority.ALWAYS);
        field.setMaxWidth(Double.MAX_VALUE);

        helpToggle.getStyleClass().add("gfv-input-help-toggle");
        helpToggle.setFocusTraversable(false);
        helpToggle.setTooltip(GfvTooltips.create(loc.getMenu("InputHelp")));
        showNormalHelpIcon();
        helpToggle.setOnAction(e -> {
            boolean show = helpToggle.isSelected();
            gui.setInputHelpVisible(show);
            if (show && gui.getInputHelpPanel() != null) {
                gui.getInputHelpPanel().updateLabels();
            }
        });

        getChildren().addAll(inputLabel, field, helpToggle);
        updateLabels();
        setShowHelpToggle(app.showInputHelpToggle());

        field.setOnAction(e -> onEnterPressed(true));
        field.textProperty().addListener((obs, oldV, newV) -> onTextChanged(newV));
    }

    public void updateLabels() {
        inputLabel.setText(loc.getMenu("InputLabel") + ":");
        helpToggle.setTooltip(GfvTooltips.create(loc.getMenu("InputHelp")));
        field.reloadCommands();
        setShowHelpToggle(app.showInputHelpToggle());
    }

    /**
     * 设置输入栏帮助切换按钮是否显示.
     *
     * @param visible 是否显示
     */
    public void setShowHelpToggle(boolean visible) {
        this.showHelpToggle = visible;
        helpToggle.setVisible(visible);
        helpToggle.setManaged(visible);
    }

    /**
     * @return 输入栏帮助切换按钮是否允许显示
     */
    public boolean isShowHelpToggle() {
        return showHelpToggle;
    }

    /**
     * @return 输入栏帮助切换按钮节点
     */
    public ToggleButton getHelpToggle() {
        return helpToggle;
    }

    public GfvInputField getField() {
        return field;
    }

    public void clear() {
        field.setText("");
        resetError();
    }

    public void setText(String text) {
        field.setText(text == null ? "" : text);
        field.positionCaret(field.getText().length());
    }

    public void replaceSelection(String text) {
        if (text == null) {
            return;
        }
        field.replaceSelection(text);
        field.requestFocus();
    }

    /**
     * 在光标处插入命令并附加方括号，光标定位到括号内。
     */
    public void insertCommand(String cmd) {
        if (cmd == null) {
            return;
        }
        field.insertText(cmd + "[]");
        field.positionCaret(field.getCaretPosition() - 1);
        field.requestFocus();
    }

    public void insertString(String str) {
        if (str == null) {
            return;
        }
        field.insertText(str);
        field.requestFocus();
    }

    @Override
    public void requestFocus() {
        field.requestFocus();
    }

    public boolean hasFieldFocus() {
        return field.isFocused();
    }

    public void setAutoInput(String string) {
        this.autoInput = string;
    }

    /**
     * 提交当前输入文本（等价于用户按 Enter；供冒烟测试与外部调用）。
     */
    public void submit() {
        onEnterPressed(true);
    }

    // ------------------------------------------------------------------
    // 预览
    // ------------------------------------------------------------------

    private void onTextChanged(String text) {
        if (updatingError) {
            return;
        }
        try {
            if (text == null || text.trim().isEmpty()) {
                resetError();
                return;
            }
            Kernel kernel = app.getKernel();
            kernel.getInputPreviewHelper().updatePreviewFromInputBar(text, new PreviewErrorLogger());
        } catch (RuntimeException e) {
            Log.debug(e);
        }
    }

    // ------------------------------------------------------------------
    // 输入执行
    // ------------------------------------------------------------------

    private void onEnterPressed(boolean explicit) {
        if (!explicit && autoInput != null && autoInput.equals(field.getText())) {
            return;
        }
        String text = field.getText();
        if (text == null || text.trim().isEmpty()) {
            resetError();
            app.getActiveEuclidianView().requestFocus();
            return;
        }
        Kernel kernel = app.getKernel();
        autoInput = null;
        kernel.clearJustCreatedGeosInViews();
        boolean valid = kernel.getInputPreviewHelper().isValid();
        String input = kernel.getInputPreviewHelper().getInput(text);
        if (input.trim().isEmpty()) {
            app.getActiveEuclidianView().requestFocus();
            return;
        }
        app.setScrollToShow(true);
        kernel.getInputPreviewHelper().removePreview();
        int oldStep = kernel.getConstructionStep();
        AsyncOperation<GeoElementND[]> callback = new InputBarCallback(oldStep);
        try {
            EvalInfo info = new EvalInfo(true, true)
                    .withSliders(true)
                    .addDegree(kernel.getAngleUnitUsesDegrees())
                    .withSymbolic(true);
            kernel.getAlgebraProcessor().processAlgebraCommandNoExceptionHandling(
                    input, true, new InputErrorHandler(valid, explicit), info, callback);
        } catch (Exception ee) {
            Log.debug(ee);
            field.addToHistory(text);
            showError(loc.getInvalidInputError());
        } catch (Error ee) {
            Log.debug(ee);
            field.addToHistory(text);
            showError(ee.getLocalizedMessage());
        }
    }

    private final class InputBarCallback implements AsyncOperation<GeoElementND[]> {
        private final int oldStep;

        InputBarCallback(int oldStep) {
            this.oldStep = oldStep;
        }

        @Override
        public void callback(GeoElementND[] geos) {
            if (geos != null && geos.length == 1 && geos[0] != null && !geos[0].isLabelSet()) {
                geos[0].setLabel(geos[0].getDefaultLabel());
            }
            if (geos != null && geos.length > 0 && geos[0] != null) {
                ArrayList<GeoElement> list = new ArrayList<>();
                GeoElementND geo = geos[0];
                list.add(geo.toGeoElement());
                GeoClass c = geo.getGeoClassType();
                int i = 1;
                while (i < geos.length) {
                    geo = geos[i];
                    if (geo.getGeoClassType() == c) {
                        list.add(geo.toGeoElement());
                        i++;
                    } else {
                        break;
                    }
                }
                app.getSelectionManager().setSelectedGeos(list);
            }
            InputHelper.updateProperties(geos, app.getActiveEuclidianView(), oldStep);
            if (geos != null) {
                app.setScrollToShow(false);
                String input = field.getText();
                field.addToHistory(input);
                if (!field.getText().equals(input)) {
                    field.addToHistory(field.getText());
                }
                resetError();
                field.setText("");
                field.requestFocus();
                gui.updateMenubar();
                gui.updateStyleBar();
                gui.setStatusMessage(I18nUtil.getString("status.ready"));
            }
        }
    }

    private final class InputErrorHandler implements ErrorHandler {
        private final boolean valid;
        private final boolean explicit;

        InputErrorHandler(boolean valid, boolean explicit) {
            this.valid = valid;
            this.explicit = explicit;
        }

        @Override
        public void showError(String msg) {
            if (explicit) {
                showErrorAndStore(msg == null ? loc.getInvalidInputError() : msg);
            }
        }

        @Override
        public void resetError() {
            GfvAlgebraInput.this.resetError();
        }

        @Override
        public void showCommandError(String command, String message) {
            if (explicit) {
                showErrorAndStore(message == null ? loc.getInvalidInputError() : message);
                if (gui.getInputHelpPanel() != null && command != null) {
                    gui.getInputHelpPanel().focusCommand(loc.getCommand(command));
                }
            }
        }

        @Override
        public String getCurrentCommand() {
            return field.getCurrentCommandName();
        }

        @Override
        public boolean onUndefinedVariables(String string, AsyncOperation<String[]> callback) {
            if (explicit && valid) {
                ErrorHandler handler = this;
                return gui.checkAutoCreateSliders(string, callback);
            }
            return false;
        }
    }

    private final class PreviewErrorLogger implements ErrorHandler {
        @Override
        public void showError(String msg) {
            if (msg == null) {
                resetError();
            } else {
                // 仅标记帮助按钮为错误状态，不打断输入
                helpToggle.setText("!");
                if (!helpToggle.getStyleClass().contains("gfv-input-warning")) {
                    helpToggle.getStyleClass().add("gfv-input-warning");
                }
                helpToggle.setTooltip(GfvTooltips.create(msg));
            }
        }

        @Override
        public void resetError() {
            GfvAlgebraInput.this.resetError();
        }

        @Override
        public void showCommandError(String command, String message) {
            showError(message);
        }

        @Override
        public String getCurrentCommand() {
            return field.getCurrentCommandName();
        }

        @Override
        public boolean onUndefinedVariables(String string, AsyncOperation<String[]> callback) {
            return false;
        }
    }

    private void showErrorAndStore(String message) {
        field.addToHistory(field.getText());
        autoInput = field.getText();
        showError(message);
    }

    public void showError(String message) {
        if (!field.getStyleClass().contains("gfv-input-error")) {
            field.getStyleClass().add("gfv-input-error");
        }
        helpToggle.setText("!");
        if (!helpToggle.getStyleClass().contains("gfv-input-warning")) {
            helpToggle.getStyleClass().add("gfv-input-warning");
        }
        helpToggle.setTooltip(GfvTooltips.create(message == null ? loc.getInvalidInputError() : message));
        gui.setStatusMessage(message == null ? loc.getInvalidInputError() : message);
        gui.updateMenubar();
    }

    public void resetError() {
        field.getStyleClass().remove("gfv-input-error");
        showNormalHelpIcon();
        helpToggle.setTooltip(GfvTooltips.create(loc.getMenu("InputHelp")));
    }

    private void showNormalHelpIcon() {
        helpToggle.setText("");
        helpToggle.getStyleClass().remove("gfv-input-warning");
        javafx.scene.image.Image image = GfvIcon.menu("menu-help");
        if (image != null) {
            javafx.scene.image.ImageView view = new javafx.scene.image.ImageView(image);
            view.setFitWidth(16);
            view.setFitHeight(16);
            helpToggle.setGraphic(view);
        } else {
            helpToggle.setText("?");
        }
    }
}
