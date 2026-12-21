package com.bingbaihanji.gfv.gui.dialog;

import com.bingbaihanji.geo.common.awt.GColor;
import com.bingbaihanji.geo.common.gui.dialog.TextInputDialog;
import com.bingbaihanji.geo.common.gui.dialog.handler.TextBuilder;
import com.bingbaihanji.geo.common.kernel.StringTemplate;
import com.bingbaihanji.geo.common.kernel.geos.GeoText;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoPointND;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.geo.common.main.MyError;
import com.bingbaihanji.geo.common.main.error.ErrorHandler;
import com.bingbaihanji.geo.common.plugin.EventType;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.gui.GfvGuiManager;
import com.bingbaihanji.gfv.gui.algebra.LatexRenderer;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

/**
 * 文本工具编辑对话框（简化版 desktop 的 TextInputDialogD：TextArea + LaTeX 复选框 + retex 预览）。
 * <p>
 * 支持新建文本与编辑已有 GeoText，文本解析与创建复用了公共的 {@link TextBuilder} 与
 * AlgebraProcessor.changeGeoElement 流程；公式编辑器仍登记 FB-08。
 */
public final class GfvTextInputDialog implements TextInputDialog {

    private final GfvApp app;
    private final GfvGuiManager gui;
    private final Localization loc;
    private final Stage stage;
    private final TextArea editor = new TextArea();
    private final CheckBox latexBox;
    private final VBox previewBox = new VBox();
    private final Label errorLabel;
    private final ErrorHandler errorHandler;
    private GeoText editGeo;
    private GeoPointND startPoint;
    private boolean rw;
    private boolean loading;

    public GfvTextInputDialog(GfvApp app, GfvGuiManager gui, GfvDialogManager manager) {
        this.app = app;
        this.gui = gui;
        this.loc = app.getLocalization();
        this.stage = GfvInputDialogs.createStage(app, gui, loc.getMenu("Text"));
        this.latexBox = new CheckBox(loc.getMenu("LaTeXFormula"));
        this.errorLabel = GfvInputDialogs.createErrorLabel();
        this.errorHandler = GfvInputDialogs.inlineErrorHandler(errorLabel);

        editor.setWrapText(true);
        editor.setPrefRowCount(5);
        editor.getStyleClass().add("gfv-prop-textarea");
        latexBox.setOnAction(e -> updatePreview());
        editor.textProperty().addListener((obs, oldV, newV) -> {
            if (!loading) {
                updatePreview();
            }
        });

        Label editHeader = new Label(loc.getMenu("Edit"));
        editHeader.getStyleClass().add("gfv-prop-subtitle");
        Label previewHeader = new Label(loc.getMenu("Preview"));
        previewHeader.getStyleClass().add("gfv-prop-subtitle");
        previewBox.getStyleClass().add("gfv-dialog-preview");
        previewBox.setMinHeight(90);
        previewBox.setPrefHeight(110);
        previewBox.setPadding(new Insets(8));
        previewBox.setAlignment(Pos.CENTER_LEFT);

        Button ok = new Button(loc.getMenu("OK"));
        ok.setDefaultButton(true);
        ok.getStyleClass().add("gfv-dialog-ok");
        Button cancel = new Button(loc.getMenu("Cancel"));
        cancel.setCancelButton(true);
        ok.setOnAction(e -> onOk());
        cancel.setOnAction(e -> stage.close());
        HBox buttons = new HBox(8);
        buttons.setAlignment(Pos.CENTER_RIGHT);
        buttons.getChildren().addAll(cancel, ok);

        VBox root = new VBox(6, editHeader, editor, latexBox, previewHeader, previewBox,
                errorLabel, buttons);
        root.setPadding(new Insets(14));
        root.getStyleClass().add("gfv-dialog-root");
        VBox.setVgrow(editor, Priority.ALWAYS);
        stage.setScene(GfvInputDialogs.styledScene(root, 480, 430));
        stage.setOnHidden(e -> {
            if (app.getMode() == com.bingbaihanji.geo.common.euclidian.EuclidianConstants.MODE_TEXT) {
                app.setMoveMode();
            }
        });
        if (manager != null) {
            manager.registerDialog(stage);
        }
    }

    @Override
    public void reInitEditor(GeoText text, GeoPointND startPoint, boolean rw) {
        this.editGeo = text;
        this.startPoint = startPoint;
        this.rw = rw;
        loading = true;
        try {
            GfvInputDialogs.setErrorLabel(errorLabel, null);
            if (text == null) {
                editor.setText("");
                latexBox.setSelected(false);
            } else {
                String init;
                if (text.isIndependent()) {
                    init = text.getTextString();
                    if (init != null && !init.isEmpty() && app.getKernel().lookupLabel(init) != null) {
                        init = "\"" + init + "\"";
                    }
                } else {
                    init = text.getDefinition(StringTemplate.defaultTemplate);
                }
                editor.setText(init == null ? "" : init);
                latexBox.setSelected(text.isLaTeX());
            }
        } finally {
            loading = false;
        }
        updatePreview();
        stage.show();
        stage.toFront();
        editor.requestFocus();
        editor.positionCaret(editor.getText() == null ? 0 : editor.getText().length());
    }

    private void updatePreview() {
        previewBox.getChildren().clear();
        String raw = editor.getText() == null ? "" : editor.getText();
        if (raw.isEmpty()) {
            return;
        }
        if (latexBox.isSelected()) {
            String latex = raw;
            if (latex.length() >= 2 && latex.startsWith("\"") && latex.endsWith("\"")) {
                latex = latex.substring(1, latex.length() - 1);
            }
            Node rendered = LatexRenderer.render(app, latex, Math.max(12, app.getFontSize() + 3),
                    GColor.BLACK, false, false);
            previewBox.getChildren().add(rendered);
        } else {
            Label preview = new Label(raw);
            preview.setWrapText(true);
            previewBox.getChildren().add(preview);
        }
    }

    private void onOk() {
        if (loading) {
            return;
        }
        GfvInputDialogs.setErrorLabel(errorLabel, null);
        String inputValue0 = editor.getText();
        if (inputValue0 == null) {
            return;
        }
        String inputValue = inputValue0;
        if (!inputValue.contains("\"")) {
            String trimmed = inputValue.trim();
            if (!trimmed.isEmpty() && app.getKernel().lookupLabel(trimmed) != null) {
                inputValue = "(" + trimmed + ") + \"\"";
            } else {
                inputValue = "\"" + inputValue + "\"";
            }
        } else {
            inputValue = inputValue.replaceAll("\n\"", "\"\n");
        }
        if ("\"\"".equals(inputValue)) {
            return;
        }
        boolean latex = latexBox.isSelected();
        boolean createText = editGeo == null;
        try {
            if (createText) {
                new TextBuilder(app, startPoint, rw, latex).createText(inputValue, errorHandler,
                        ok -> {
                            if (Boolean.TRUE.equals(ok)) {
                                if (gui != null) {
                                    gui.updateStyleBar();
                                    gui.updateMenubar();
                                }
                                updateAfterChange();
                                stage.close();
                            }
                        });
            } else {
                if (editGeo.isProtected(EventType.UPDATE) || !editGeo.isLabelSet()) {
                    return;
                }
                app.getKernel().getAlgebraProcessor().changeGeoElement(editGeo, inputValue,
                        true, true, errorHandler, obj -> {
                            if (obj instanceof GeoText newText) {
                                newText.setLaTeX(latex, true);
                                if (newText.getParentAlgorithm() != null) {
                                    newText.getParentAlgorithm().update();
                                } else {
                                    newText.updateRepaint();
                                }
                                app.doAfterRedefine(newText);
                                app.getSelectionManager().addSelectedGeo(newText);
                                editGeo = newText;
                                if (gui != null) {
                                    gui.updateStyleBar();
                                    gui.updateMenubar();
                                }
                                updateAfterChange();
                                stage.close();
                            }
                        });
            }
        } catch (MyError err) {
            GfvInputDialogs.setErrorLabel(errorLabel, err.getLocalizedMessage());
        } catch (RuntimeException e) {
            GfvInputDialogs.setErrorLabel(errorLabel, e.getMessage() == null
                    ? e.toString() : e.getMessage());
        }
    }

    private void updateAfterChange() {
        app.getKernel().notifyRepaint();
        if (gui != null && gui.getAlgebraView() != null) {
            gui.getAlgebraView().refreshRows();
        }
    }
}
