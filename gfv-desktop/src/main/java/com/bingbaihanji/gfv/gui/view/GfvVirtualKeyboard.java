package com.bingbaihanji.gfv.gui.view;

import java.util.List;

import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.gui.GfvGuiManager;
import com.bingbaihanji.gfv.gui.inputbar.GfvAlgebraInput;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.TextInputControl;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

/**
 * GFV 虚拟键盘（简化版）：支持 ABC / 123 / 希腊字母 / 数学符号四组按键，
 * 点击按键向当前焦点文本输入控件或代数输入栏插入字符/命令片段。
 */
public final class GfvVirtualKeyboard extends VBox {

    private static final String BACKSPACE = "BACKSPACE";
    private static final String ENTER = "ENTER";

    private final GfvApp app;
    private final GfvGuiManager gui;
    private final Localization loc;
    private final ToggleGroup modeGroup = new ToggleGroup();
    private final ToggleButton abcButton = new ToggleButton();
    private final ToggleButton numButton = new ToggleButton();
    private final ToggleButton greekButton = new ToggleButton();
    private final ToggleButton mathButton = new ToggleButton();
    private final FlowPane keysPane = new FlowPane(3, 3);

    private enum Mode {
        ABC, NUM, GREEK, MATH
    }

    private Mode mode = Mode.ABC;

    public GfvVirtualKeyboard(GfvApp app, GfvGuiManager gui) {
        this.app = app;
        this.gui = gui;
        this.loc = app.getLocalization();
        getStyleClass().add("gfv-virtual-keyboard");
        setPadding(new Insets(3, 6, 3, 6));
        setSpacing(3);

        abcButton.setToggleGroup(modeGroup);
        numButton.setToggleGroup(modeGroup);
        greekButton.setToggleGroup(modeGroup);
        mathButton.setToggleGroup(modeGroup);
        abcButton.setSelected(true);
        abcButton.setOnAction(e -> selectMode(Mode.ABC));
        numButton.setOnAction(e -> selectMode(Mode.NUM));
        greekButton.setOnAction(e -> selectMode(Mode.GREEK));
        mathButton.setOnAction(e -> selectMode(Mode.MATH));
        HBox modes = new HBox(4, abcButton, numButton, greekButton, mathButton);
        modes.setAlignment(Pos.CENTER_LEFT);
        keysPane.setAlignment(Pos.CENTER_LEFT);
        keysPane.setPrefWrapLength(900);
        getChildren().addAll(modes, keysPane);
        setLabels();
        buildKeys();
    }

    public void setLabels() {
        abcButton.setText(loc.getMenu("Keyboard.ABC"));
        numButton.setText(loc.getMenu("Keyboard.Numeric"));
        greekButton.setText(loc.getMenu("Keyboard.Greek"));
        mathButton.setText(loc.getMenu("Keyboard.Math"));
    }

    private void selectMode(Mode newMode) {
        mode = newMode;
        buildKeys();
    }

    private void buildKeys() {
        keysPane.getChildren().clear();
        List<String> keys = switch (mode) {
            case ABC -> List.of("q", "w", "e", "r", "t", "y", "u", "i", "o", "p",
                    "a", "s", "d", "f", "g", "h", "j", "k", "l",
                    "z", "x", "c", "v", "b", "n", "m",
                    "(", ")", "^", "/", BACKSPACE, ENTER);
            case NUM -> List.of("7", "8", "9", "/", "4", "5", "6", "*", "1", "2", "3", "-",
                    "0", ".", ",", "=", "+", "(", ")", BACKSPACE, ENTER);
            case GREEK -> List.of("α", "β", "γ", "δ", "ε", "θ", "λ", "μ", "π", "ρ",
                    "σ", "τ", "φ", "ω", "Δ", "Σ", "Π", "Ω", "∞", BACKSPACE, ENTER);
            case MATH -> List.of("x^2", "x^n", "sqrt(", "abs(", "sin(", "cos(", "tan(",
                    "ln(", "log(", "e^", "π", "≤", "≥", "≠", "±", "(", ")", "[", "]",
                    "{", "}", "+", "-", "*", "/", "=", BACKSPACE, ENTER);
        };
        for (String key : keys) {
            Button button = new Button(displayKey(key));
            button.getStyleClass().add("gfv-vk-key");
            button.setFocusTraversable(false);
            if (BACKSPACE.equals(key) || ENTER.equals(key)) {
                button.getStyleClass().add("gfv-vk-action");
            }
            button.setOnAction(e -> handleKey(key));
            keysPane.getChildren().add(button);
        }
    }

    private String displayKey(String key) {
        if (BACKSPACE.equals(key)) {
            return "⌫";
        }
        if (ENTER.equals(key)) {
            return "⏎";
        }
        return key;
    }

    private void handleKey(String key) {
        if (BACKSPACE.equals(key)) {
            Node focus = currentFocus();
            if (focus instanceof TextInputControl text && text.isEditable()) {
                if (text.getSelection().getLength() > 0) {
                    text.replaceSelection("");
                } else if (text.getCaretPosition() > 0) {
                    text.deleteText(text.getCaretPosition() - 1, text.getCaretPosition());
                }
                return;
            }
            GfvAlgebraInput input = gui == null ? null : gui.getAlgebraInput();
            if (input != null) {
                var field = input.getField();
                if (field.getSelection().getLength() > 0) {
                    field.replaceSelection("");
                } else if (field.getCaretPosition() > 0) {
                    field.deleteText(field.getCaretPosition() - 1, field.getCaretPosition());
                }
            }
            return;
        }
        if (ENTER.equals(key)) {
            GfvAlgebraInput input = gui == null ? null : gui.getAlgebraInput();
            if (input != null && (currentFocus() == null || currentFocus() == input.getField())) {
                input.submit();
            }
            return;
        }
        Node focus = currentFocus();
        if (focus instanceof TextInputControl text && text.isEditable()) {
            text.replaceSelection(key);
            text.requestFocus();
            return;
        }
        GfvAlgebraInput input = gui == null ? null : gui.getAlgebraInput();
        if (input != null) {
            input.insertString(key);
        }
    }

    private Node currentFocus() {
        if (gui == null || gui.getStage() == null || gui.getStage().getScene() == null) {
            return null;
        }
        return gui.getStage().getScene().getFocusOwner();
    }

    public int getKeyButtonCount() {
        return keysPane.getChildren().size();
    }

    public void selectMathMode() {
        mathButton.setSelected(true);
        selectMode(Mode.MATH);
    }
}
