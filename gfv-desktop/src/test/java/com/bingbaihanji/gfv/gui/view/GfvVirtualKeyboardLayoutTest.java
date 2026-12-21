package com.bingbaihanji.gfv.gui.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.bingbaihanji.geo.common.jre.headless.LocalizationCommon;
import com.bingbaihanji.geo.common.main.LocalizationI;
import com.bingbaihanji.geo.keyboard.base.Action;
import com.bingbaihanji.geo.keyboard.base.impl.DefaultKeyboardFactory;
import com.bingbaihanji.geo.keyboard.base.model.KeyboardModel;
import com.bingbaihanji.geo.keyboard.base.model.Row;
import com.bingbaihanji.geo.keyboard.base.model.WeightedButton;
import com.bingbaihanji.gfv.gui.view.GfvKeyboardModels.KeyboardMode;

import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.TextField;

/**
 * 虚拟键盘布局模型与 JavaFX 视图渲染测试.
 */
class GfvVirtualKeyboardLayoutTest {

    private LocalizationCommon localization;
    private GfvKeyboardModels models;

    @BeforeEach
    void setUp() {
        localization = new LocalizationCommon(3);
        models = new GfvKeyboardModels(localization,
                new DefaultKeyboardFactory.BaseTemplateKeyProvider());
    }

    @Test
    void abcKeyboardBuildsQwertyRowsAndCapsLockTogglesCase() {
        KeyboardModel model = models.getModel(KeyboardMode.ABC);
        assertEquals(4, model.getRows().size());
        assertEquals(36, visibleButtons(model).size());

        List<WeightedButton> topRow = visibleRowButtons(model.getRows().get(0));
        assertEquals(List.of("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
                labels(topRow, localization));
        assertEquals(List.of("a", "s", "d", "f", "g", "h", "j", "k", "l"),
                labels(visibleRowButtons(model.getRows().get(1)), localization));
        List<String> bottomLabels = labels(visibleRowButtons(model.getRows().get(2)), localization);
        assertEquals(9, bottomLabels.size());
        assertTrue(bottomLabels.containsAll(List.of("z", "x", "c", "v", "b", "n", "m")));
        assertNotNull(findAction(model, Action.CAPS_LOCK));
        assertNotNull(findAction(model, Action.BACKSPACE_DELETE));
        assertNotNull(findAction(model, Action.RETURN_ENTER));
        assertNotNull(findAction(model, Action.SWITCH_TO_GREEK_CHARACTERS));

        WeightedButton qButton = topRow.get(0);
        assertEquals("q", GfvKeyboardModels.getDisplayText(qButton, localization));
        assertEquals("q", GfvKeyboardModels.getInputText(qButton, localization));

        models.getKeyboard(KeyboardMode.ABC).toggleCapsLock();
        assertEquals("Q", GfvKeyboardModels.getDisplayText(qButton, localization));
        assertEquals("Q", GfvKeyboardModels.getInputText(qButton, localization));
        assertEquals(List.of("Q", "W", "E", "R", "T", "Y", "U", "I", "O", "P"),
                labels(visibleRowButtons(model.getRows().get(0)), localization));
        assertTrue(labels(visibleRowButtons(model.getRows().get(2)), localization).contains("Z"));

        models.getKeyboard(KeyboardMode.ABC).toggleCapsLock();
        assertEquals("q", GfvKeyboardModels.getDisplayText(qButton, localization));
    }

    @Test
    void numericKeyboardHasOperatorsTemplatesClearAndInputMapping() {
        KeyboardModel model = models.getModel(KeyboardMode.NUM);
        assertEquals(4, model.getRows().size());
        assertEquals(40, visibleButtons(model).size());
        List<String> labels = allLabels(model);
        List<String> expected = List.of("7", "8", "9", "4", "5", "6", "1", "2", "3", "0",
                "+", "-", "×", "÷", "=", ".", "π", "e", "x²", "x^", "x⁻¹", "√", "abs",
                "a/b", "aₙ", "ln", "log₁₀", "e^", "⌫", "⏎", "C");
        for (String key : expected) {
            assertTrue(labels.contains(key), "缺少按键: " + key);
        }
        assertNotNull(findAction(model, Action.BACKSPACE_DELETE));
        assertNotNull(findAction(model, Action.RETURN_ENTER));
        assertNotNull(findButtonByActionName(model, GfvKeyboardModels.CLEAR_ACTION));

        WeightedButton multiply = findButtonByLabel(model, "×");
        assertNotNull(multiply);
        assertEquals("*", GfvKeyboardModels.getInputText(multiply, localization));
        assertEquals("/", GfvKeyboardModels.getInputText(
                findButtonByLabel(model, "÷"), localization));
        assertEquals("^2", GfvKeyboardModels.getInputText(
                findButtonByLabel(model, "x²"), localization));
        assertEquals("sqrt(", GfvKeyboardModels.getInputText(
                findButtonByLabel(model, "√"), localization));
        assertEquals("abs(", GfvKeyboardModels.getInputText(
                findButtonByLabel(model, "abs"), localization));
        assertEquals("_", GfvKeyboardModels.getInputText(
                findButtonByLabel(model, "aₙ"), localization));
        assertEquals("/", GfvKeyboardModels.getInputText(
                findButtonByLabel(model, "a/b"), localization));
        assertEquals("e^", GfvKeyboardModels.getInputText(
                findButtonByLabel(model, "e^"), localization));
    }

    @Test
    void greekKeyboardContainsGreekLettersAndCapsLockTogglesCase() {
        KeyboardModel model = models.getModel(KeyboardMode.GREEK);
        assertEquals(4, model.getRows().size());
        assertEquals(36, visibleButtons(model).size());
        List<String> labels = allLabels(model);
        assertTrue(labels.contains("α"));
        assertTrue(labels.contains("β"));
        assertTrue(labels.contains("γ"));
        assertTrue(labels.contains("π"));
        assertTrue(labels.contains("Ω") || labels.contains("ω"));
        assertNotNull(findAction(model, Action.CAPS_LOCK));
        assertNotNull(findAction(model, Action.SWITCH_TO_ABC));
        assertNotNull(findAction(model, Action.BACKSPACE_DELETE));
        assertNotNull(findAction(model, Action.RETURN_ENTER));

        models.getKeyboard(KeyboardMode.GREEK).toggleCapsLock();
        List<String> upperLabels = allLabels(model);
        assertTrue(upperLabels.contains("Α"));
        assertTrue(upperLabels.contains("Β"));
        assertTrue(upperLabels.contains("Π"));
    }

    @Test
    void mathKeyboardContainsFunctionsSymbolsAndTemplates() {
        KeyboardModel model = models.getModel(KeyboardMode.MATH);
        assertEquals(6, model.getRows().size());
        assertEquals(60, visibleButtons(model).size());
        List<String> labels = allLabels(model);
        List<String> expected = List.of("sin", "cos", "tan", "ln", "log₁₀", "log_b",
                "e^", "10^", "ⁿ√", "√", "abs", "x²", "x^", "x⁻¹", "aₙ", "a/b", "π",
                "d/dx", "∫", "Σ", "∏", "lim", "∞", "≤", "≥", "≠", "≟",
                "∧", "∨", "¬", "⊗", "∥", "⟂", "∈", "⊂", "⊆", "∠",
                "→", "⌈⌉", "⌊⌋", "[", "]", "{", "}", "′", "″", "Point", "Vector", "Matrix",
                "⌫", "⏎", "C");
        for (String key : expected) {
            assertTrue(labels.contains(key), "缺少按键: " + key);
        }
        assertNotNull(findAction(model, Action.BACKSPACE_DELETE));
        assertNotNull(findAction(model, Action.RETURN_ENTER));
        assertNotNull(findButtonByActionName(model, GfvKeyboardModels.CLEAR_ACTION));
        assertNotNull(findButtonByActionName(model, "$point:2"));
        assertNotNull(findButtonByActionName(model, "$vector:2"));
        assertNotNull(findButtonByActionName(model, "$matrix:2:2"));

        assertEquals("sin(", GfvKeyboardModels.getInputText(
                findButtonByLabel(model, "sin"), localization));
        assertEquals("ln(", GfvKeyboardModels.getInputText(
                findButtonByLabel(model, "ln"), localization));
        assertEquals("sqrt(", GfvKeyboardModels.getInputText(
                findButtonByLabel(model, "√"), localization));
        assertEquals("Derivative(", GfvKeyboardModels.getInputText(
                findButtonByLabel(model, "d/dx"), localization));
        assertEquals("Integral(", GfvKeyboardModels.getInputText(
                findButtonByLabel(model, "∫"), localization));
        assertEquals("floor(", GfvKeyboardModels.getInputText(
                findButtonByLabel(model, "⌊⌋"), localization));
        WeightedButton pointTemplate = findButtonByActionName(model, "$point:2");
        assertEquals("(", GfvKeyboardModels.getInputText(pointTemplate, localization));
    }

    @Test
    void fxViewRendersWeightedButtonsAndHandlesBasicInput() throws Exception {
        boolean startedHere = false;
        CountDownLatch startupLatch = new CountDownLatch(1);
        try {
            Platform.startup(startupLatch::countDown);
            startedHere = true;
        } catch (IllegalStateException alreadyStarted) {
            startedHere = false;
        } catch (RuntimeException unavailable) {
            Assumptions.assumeTrue(false, "JavaFX toolkit unavailable: " + unavailable.getMessage());
            return;
        }
        try {
            if (startedHere && !startupLatch.await(10, TimeUnit.SECONDS)) {
                Assumptions.assumeTrue(false, "JavaFX toolkit startup timed out");
                return;
            }
            runFxAssertions();
        } finally {
            if (startedHere) {
                Platform.exit();
            }
        }
    }

    private void runFxAssertions() throws Exception {
        AtomicReference<Throwable> failure = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                TextField field = new TextField();
                GfvVirtualKeyboard keyboard = new GfvVirtualKeyboard(localization,
                        new DefaultKeyboardFactory.BaseTemplateKeyProvider(), null, () -> field);
                assertEquals(36, keyboard.getKeyButtonCount());

                javafx.scene.control.Button qButton = findFxButton(keyboard, "q");
                assertNotNull(qButton);
                assertTrue(qButton.getStyleClass().contains("gfv-vk-key"));
                assertFalse(qButton.isFocusTraversable());
                qButton.fire();
                assertEquals("q", field.getText());

                javafx.scene.control.Button shiftButton = findFxButton(keyboard, "⇧");
                assertNotNull(shiftButton);
                assertTrue(shiftButton.getStyleClass().contains("gfv-vk-action"));
                shiftButton.fire();

                javafx.scene.control.Button upperQButton = findFxButton(keyboard, "Q");
                assertNotNull(upperQButton);
                upperQButton.fire();
                assertEquals("qQ", field.getText());
                assertNotNull(findFxButton(keyboard, "q"));

                javafx.scene.control.Button backspace = findFxButton(keyboard, "⌫");
                assertNotNull(backspace);
                backspace.fire();
                assertEquals("q", field.getText());

                keyboard.selectMathMode();
                assertEquals(60, keyboard.getKeyButtonCount());
                javafx.scene.control.Button sinButton = findFxButton(keyboard, "sin");
                assertNotNull(sinButton);
                sinButton.fire();
                assertEquals("qsin(", field.getText());
            } catch (Throwable t) {
                failure.set(t);
            } finally {
                done.countDown();
            }
        });
        assertTrue(done.await(10, TimeUnit.SECONDS), "JavaFX 视图测试超时");
        Throwable thrown = failure.get();
        if (thrown instanceof AssertionError assertionError) {
            throw assertionError;
        }
        if (thrown != null) {
            throw new AssertionError("JavaFX 视图测试失败", thrown);
        }
    }

    private static javafx.scene.control.Button findFxButton(Parent parent, String text) {
        for (Node node : parent.getChildrenUnmodifiable()) {
            if (node instanceof javafx.scene.control.Button button && text.equals(button.getText())) {
                return button;
            }
            if (node instanceof Parent childParent) {
                javafx.scene.control.Button found = findFxButton(childParent, text);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static List<WeightedButton> visibleButtons(KeyboardModel model) {
        List<WeightedButton> result = new ArrayList<>();
        for (Row row : model.getRows()) {
            result.addAll(visibleRowButtons(row));
        }
        return result;
    }

    private static List<WeightedButton> visibleRowButtons(Row row) {
        List<WeightedButton> result = new ArrayList<>();
        for (WeightedButton button : row.getButtons()) {
            if (!GfvKeyboardModels.isInvisible(button)) {
                result.add(button);
            }
        }
        return result;
    }

    private List<String> allLabels(KeyboardModel model) {
        return labels(visibleButtons(model), localization);
    }

    private static List<String> labels(List<WeightedButton> buttons, LocalizationI loc) {
        List<String> result = new ArrayList<>();
        for (WeightedButton button : buttons) {
            result.add(GfvKeyboardModels.getDisplayText(button, loc));
        }
        return result;
    }

    private static WeightedButton findAction(KeyboardModel model, Action action) {
        for (WeightedButton button : visibleButtons(model)) {
            if (GfvKeyboardModels.getCustomAction(button) == action) {
                return button;
            }
        }
        return null;
    }

    private static WeightedButton findButtonByActionName(KeyboardModel model, String actionName) {
        for (WeightedButton button : visibleButtons(model)) {
            if (actionName.equals(button.getPrimaryActionName())) {
                return button;
            }
        }
        return null;
    }

    private WeightedButton findButtonByLabel(KeyboardModel model, String label) {
        for (WeightedButton button : visibleButtons(model)) {
            if (label.equals(GfvKeyboardModels.getDisplayText(button, localization))) {
                return button;
            }
        }
        return null;
    }
}
