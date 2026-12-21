package com.bingbaihanji.gfv.gui.view;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

import com.bingbaihanji.geo.common.keyboard.KeyboardRowDefinitionProvider;
import com.bingbaihanji.geo.common.main.LocalizationI;
import com.bingbaihanji.geo.common.util.lang.Language;
import com.bingbaihanji.geo.keyboard.base.Action;
import com.bingbaihanji.geo.keyboard.base.ActionType;
import com.bingbaihanji.geo.keyboard.base.Background;
import com.bingbaihanji.geo.keyboard.base.Button;
import com.bingbaihanji.geo.keyboard.base.Keyboard;
import com.bingbaihanji.geo.keyboard.base.KeyboardType;
import com.bingbaihanji.geo.keyboard.base.Resource;
import com.bingbaihanji.geo.keyboard.base.ResourceType;
import com.bingbaihanji.geo.keyboard.base.impl.DefaultKeyboardFactory;
import com.bingbaihanji.geo.keyboard.base.impl.KeyboardImpl;
import com.bingbaihanji.geo.keyboard.base.impl.TemplateKeyProvider;
import com.bingbaihanji.geo.keyboard.base.model.KeyboardModel;
import com.bingbaihanji.geo.keyboard.base.model.KeyboardModelFactory;
import com.bingbaihanji.geo.keyboard.base.model.WeightedButton;
import com.bingbaihanji.geo.keyboard.base.model.impl.KeyboardModelImpl;
import com.bingbaihanji.geo.keyboard.base.model.impl.RowImpl;
import com.bingbaihanji.geo.keyboard.base.model.impl.factory.ButtonFactory;
import com.bingbaihanji.geo.keyboard.base.model.impl.factory.Characters;
import com.bingbaihanji.geo.keyboard.base.model.impl.factory.Util;

/**
 * GFV 虚拟键盘模型工厂与按键文本/输入解析辅助.
 * <p>
 * 复用 geo-keyboard-base 的键盘模型构建 ABC/123/希腊/数学四组完整布局,
 * 并结合 geo-common 的本地化键盘行定义与模板键提供器生成按键定义.
 *
 * @author bingbaihanji
 * @date 2026-12-21
 */
public final class GfvKeyboardModels {

    /** 清空输入自定义动作名. */
    public static final String CLEAR_ACTION = "GFV_CLEAR";

    private static final float SPACER_WEIGHT = 0.2f;
    private static final String CURRENCY_KEY = "Translate.currency";
    private static final String ALT_TEXT_PREFIX = "altText.";

    /** 虚拟键盘模式, 对应 ABC/123/希腊/数学四个切换入口. */
    public enum KeyboardMode {
        /** 字母键盘, 三行 QWERTY 与大小写切换. */
        ABC,
        /** 数字与运算符键盘. */
        NUM,
        /** 希腊字母键盘. */
        GREEK,
        /** 数学函数, 特殊符号与模板键盘. */
        MATH
    }

    private final LocalizationI localization;
    private final DefaultKeyboardFactory keyboardFactory;
    private final Map<KeyboardMode, Keyboard> keyboards = new EnumMap<>(KeyboardMode.class);

    /**
     * 创建键盘模型集合.
     *
     * @param localization 当前本地化对象
     * @param templateKeyProvider 模板键输入提供器
     */
    public GfvKeyboardModels(LocalizationI localization, TemplateKeyProvider templateKeyProvider) {
        this.localization = Objects.requireNonNull(localization, "localization");
        TemplateKeyProvider provider = Objects.requireNonNull(templateKeyProvider, "templateKeyProvider");
        this.keyboardFactory = new DefaultKeyboardFactory(provider);
        initKeyboards(provider);
    }

    private void initKeyboards(TemplateKeyProvider templateKeyProvider) {
        keyboards.put(KeyboardMode.ABC, createLettersKeyboard());
        keyboards.put(KeyboardMode.NUM,
                createCustomKeyboard(KeyboardType.NUMBERS_DEFAULT, new NumericModelFactory()));
        keyboards.put(KeyboardMode.GREEK, keyboardFactory.createGreekKeyboard());
        keyboards.put(KeyboardMode.MATH,
                createCustomKeyboard(KeyboardType.OPERATORS, new MathModelFactory(templateKeyProvider)));
    }

    private Keyboard createLettersKeyboard() {
        KeyboardRowDefinitionProvider rowProvider = new KeyboardRowDefinitionProvider(localization);
        String[] lowerRows = rowProvider.getLowerKeys();
        Map<String, String> upperKeys = rowProvider.getUpperKeys();
        if (!isUsableLetterRows(lowerRows)) {
            lowerRows = rowProvider.getDefaultLowerKeys();
            upperKeys = null;
        }
        return keyboardFactory.createLettersKeyboard(
                lowerRows[0], lowerRows[1], lowerRows[2], upperKeys);
    }

    private static boolean isUsableLetterRows(String[] rows) {
        if (rows == null || rows.length < 3) {
            return false;
        }
        for (int i = 0; i < 3; i++) {
            String row = rows[i];
            if (row == null || row.length() < 5 || !Character.isLetter(row.charAt(0))) {
                return false;
            }
        }
        return rows[2].length() <= Math.max(rows[0].length(), rows[1].length());
    }

    private static Keyboard createCustomKeyboard(KeyboardType type, KeyboardModelFactory modelFactory) {
        ButtonFactory buttonFactory = new ButtonFactory(null);
        return new KeyboardImpl(type, () -> modelFactory.createKeyboardModel(buttonFactory), null, null);
    }

    /**
     * 获取指定模式对应的键盘控制器.
     *
     * @param mode 键盘模式
     * @return 键盘控制器
     */
    public Keyboard getKeyboard(KeyboardMode mode) {
        Objects.requireNonNull(mode, "mode");
        return keyboards.get(mode);
    }

    /**
     * 获取指定模式的键盘模型.
     *
     * @param mode 键盘模式
     * @return 键盘模型
     */
    public KeyboardModel getModel(KeyboardMode mode) {
        return getKeyboard(mode).getModel();
    }

    /**
     * 判断按键是否为空白占位键.
     *
     * @param button 模型按键
     * @return 空白占位返回 true
     */
    public static boolean isInvisible(Button button) {
        Objects.requireNonNull(button, "button");
        return button.getBackground() == Background.INVISIBLE
                || (button.getPrimaryActionType() == ActionType.CUSTOM
                        && Action.NONE.name().equals(button.getPrimaryActionName()));
    }

    /**
     * 解析模型按键对应的自定义动作, 非自定义动作返回 null.
     *
     * @param button 模型按键
     * @return 自定义动作或 null
     */
    public static Action getCustomAction(Button button) {
        Objects.requireNonNull(button, "button");
        if (button.getPrimaryActionType() != ActionType.CUSTOM) {
            return null;
        }
        String actionName = button.getPrimaryActionName();
        for (Action action : Action.values()) {
            if (action.name().equals(actionName)) {
                return action;
            }
        }
        return null;
    }

    /**
     * 判断按键是否应使用动作键样式.
     *
     * @param button 模型按键
     * @return 动作键返回 true
     */
    public static boolean isActionKey(Button button) {
        Objects.requireNonNull(button, "button");
        if (isInvisible(button)) {
            return false;
        }
        Background background = button.getBackground();
        if (background == Background.FUNCTIONAL || background == Background.FUNCTIONAL_PRESSED
                || background == Background.STANDARD_PRESSED) {
            return true;
        }
        return button.getPrimaryActionType() == ActionType.CUSTOM;
    }

    /**
     * 解析按键显示文本, 包含大小写与本地化处理.
     *
     * @param button 模型按键
     * @param localization 本地化对象
     * @return 显示文本
     */
    public static String getDisplayText(Button button, LocalizationI localization) {
        Objects.requireNonNull(button, "button");
        Objects.requireNonNull(localization, "localization");
        if (isInvisible(button)) {
            return "";
        }
        String resourceName = button.getResourceName();
        String actionName = button.getPrimaryActionName();
        ResourceType resourceType = button.getResourceType();
        switch (resourceType) {
            case TEXT:
                return resourceName;
            case TRANSLATION_MENU_KEY:
                return translationMenuLabel(resourceName, actionName, localization);
            case TRANSLATION_COMMAND_KEY:
                return localization.getCommand(actionName);
            case DEFINED_CONSTANT:
                return constantLabel(resourceName, actionName, localization);
            default:
                return resourceName;
        }
    }

    private static String translationMenuLabel(String resourceName, String actionName,
            LocalizationI localization) {
        if (CURRENCY_KEY.equals(resourceName) || CURRENCY_KEY.equals(actionName)) {
            return Language.getCurrency(localization.getLanguageTag());
        }
        return localization.getFunction(actionName);
    }

    private static String constantLabel(String resourceName, String actionName,
            LocalizationI localization) {
        switch (resourceName) {
            case "POWA2":
                return "x²";
            case "POWAB":
                return "x^";
            case "INVERSE":
                return "x⁻¹";
            case "ROOT":
                return "√";
            case "N_ROOT":
                return "ⁿ√";
            case "ABS":
                return "abs";
            case "LOG_10":
                return "log₁₀";
            case "LOG_B":
                return "log_b";
            case "POWE_X":
                return "e^";
            case "POW10_X":
                return "10^";
            case "A_N":
                return "aₙ";
            case "FRACTION":
                return "a/b";
            case "MIXED_NUMBER":
                return "1½";
            case "RECURRING_DECIMAL":
                return "0.3‾";
            case "BACKSPACE_DELETE":
                return "⌫";
            case "RETURN_ENTER":
                return "⏎";
            case "LEFT_ARROW":
                return "←";
            case "RIGHT_ARROW":
                return "→";
            case "UP_ARROW":
                return "↑";
            case "DOWN_ARROW":
                return "↓";
            case "CAPS_LOCK":
            case "CAPS_LOCK_ENABLED":
                return "⇧";
            case "FLOOR":
                return "⌊⌋";
            case "CEIL":
                return "⌈⌉";
            case "INTEGRAL":
                return "∫";
            case "DEFINITE_INTEGRAL":
                return "∫ₐᵇ";
            case "DERIVATIVE":
                return "d/dx";
            case "SUM":
                return "Σ";
            case "PRODUCT":
                return "∏";
            case "LIM":
                return "lim";
            case "POINT_TEMPLATE":
                return localization.getMenu("Point");
            case "VECTOR_TEMPLATE":
                return localization.getMenu("Vector");
            case "MATRIX_TEMPLATE":
                return localization.getMenu("Matrix");
            case "EMPTY_IMAGE":
                return "";
            default:
                return actionName == null || actionName.isEmpty() ? resourceName : actionName;
        }
    }

    /**
     * 解析按键点击后向纯文本输入框插入的字符或命令片段.
     *
     * @param button 模型按键
     * @param localization 本地化对象
     * @return 输入片段, 自定义动作或空白键返回空字符串
     */
    public static String getInputText(Button button, LocalizationI localization) {
        Objects.requireNonNull(button, "button");
        Objects.requireNonNull(localization, "localization");
        ActionType actionType = button.getPrimaryActionType();
        String actionName = button.getPrimaryActionName();
        switch (actionType) {
            case INPUT:
                return convertInputToken(actionName);
            case INPUT_TRANSLATE_MENU:
                return translateMenuInput(button, actionName, localization);
            case INPUT_TRANSLATE_COMMAND:
                return translateCommandInput(button, actionName);
            case CUSTOM:
            default:
                return "";
        }
    }

    private static String translateMenuInput(Button button, String actionName,
            LocalizationI localization) {
        if (CURRENCY_KEY.equals(actionName) || CURRENCY_KEY.equals(button.getResourceName())) {
            return Language.getCurrency(localization.getLanguageTag());
        }
        return appendFunctionParenthesis(actionName);
    }

    private static String translateCommandInput(Button button, String actionName) {
        if (actionName == null || actionName.isEmpty()) {
            return "";
        }
        if (actionName.startsWith("$point")) {
            return "(";
        }
        if (actionName.startsWith("$vector")) {
            return "Vector(";
        }
        if (actionName.startsWith("$matrix")) {
            return "{{";
        }
        if ("$piecewise".equals(actionName)) {
            return "If(";
        }
        String resourceName = button.getResourceName();
        if ("FLOOR".equals(resourceName) || actionName.equals(String.valueOf(Characters.LEFT_FLOOR))) {
            return "floor(";
        }
        if ("CEIL".equals(resourceName) || actionName.equals(String.valueOf(Characters.LEFT_CEILING))) {
            return "ceil(";
        }
        switch (actionName) {
            case "Derivative":
                return "Derivative(";
            case "Integral":
                return "Integral(";
            case "Sum":
                return "Sum(";
            case "Product":
                return "Product(";
            case "Limit":
            case "Lim":
                return "Limit(";
            default:
                return appendFunctionParenthesis(actionName);
        }
    }

    private static String convertInputToken(String actionName) {
        if (actionName == null) {
            return "";
        }
        switch (actionName) {
            case "²":
                return "^2";
            case "√":
                return "sqrt(";
            case "|":
                return "abs(";
            case "a_n":
                return "_";
            case "log_{10}":
                return "log(";
            case "logb":
                return "logb(";
            case "nroot":
                return "nroot(";
            case "x^(-1)":
                return "^(-1)";
            case "recurringDecimal":
                return "0.";
            case "mixedNumber":
                return "1+1/2";
            case "ln":
            case "log":
            case "sin":
            case "cos":
            case "tan":
            case "asin":
            case "acos":
            case "atan":
            case "abs":
            case "sqrt":
                return actionName + "(";
            default:
                if ((Characters.EULER + "^").equals(actionName)) {
                    return "e^";
                }
                return actionName;
        }
    }

    private static String appendFunctionParenthesis(String actionName) {
        if (actionName == null || actionName.isEmpty() || actionName.endsWith("(")) {
            return actionName == null ? "" : actionName;
        }
        return actionName + "(";
    }

    /**
     * 解析按键的无障碍文本.
     *
     * @param button 模型按键
     * @param localization 本地化对象
     * @return 无障碍文本
     */
    public static String getAccessibleText(Button button, LocalizationI localization) {
        Objects.requireNonNull(button, "button");
        Objects.requireNonNull(localization, "localization");
        if (button instanceof WeightedButton weightedButton) {
            String altText = weightedButton.getAltText();
            if (altText != null && altText.startsWith(ALT_TEXT_PREFIX)) {
                return localization.getAltText(altText);
            }
        }
        return getDisplayText(button, localization);
    }

    /**
     * 数字与运算符键盘模型工厂.
     */
    private static final class NumericModelFactory implements KeyboardModelFactory {

        @Override
        public KeyboardModel createKeyboardModel(ButtonFactory buttonFactory) {
            KeyboardModelImpl model = new KeyboardModelImpl();
            addFirstRow(model.nextRow(), buttonFactory);
            addSecondRow(model.nextRow(), buttonFactory);
            addThirdRow(model.nextRow(), buttonFactory);
            addFourthRow(model.nextRow(), buttonFactory);
            return model;
        }

        private static void addFirstRow(RowImpl row, ButtonFactory buttonFactory) {
            Util.addConstantInputButton(row, buttonFactory, Resource.POWA2, Characters.SUP2, 1.0f);
            Util.addConstantInputButton(row, buttonFactory, Resource.POWAB, "^", 1.0f);
            Util.addConstantInputButton(row, buttonFactory, Resource.INVERSE, "x^(-1)", 1.0f);
            Util.addConstantInputButton(row, buttonFactory, Resource.ROOT, Characters.ROOT, 1.0f);
            Util.addConstantInputButton(row, buttonFactory, Resource.ABS, "|", 1.0f);
            Util.addButton(row, buttonFactory.createEmptySpace(SPACER_WEIGHT));
            addInput(row, buttonFactory, "7", "7");
            addInput(row, buttonFactory, "8", "8");
            addInput(row, buttonFactory, "9", "9");
            addInput(row, buttonFactory, String.valueOf(Characters.MULTIPLICATION), "*");
            addInput(row, buttonFactory, String.valueOf(Characters.DIVISION), "/");
        }

        private static void addSecondRow(RowImpl row, ButtonFactory buttonFactory) {
            Util.addTranslateInputCommandButton(row, buttonFactory, "ln", "ln", 1.0f);
            Util.addConstantInputButton(row, buttonFactory, Resource.LOG_10, "log_{10}", 1.0f);
            Util.addConstantInputButton(row, buttonFactory, Resource.FRACTION, "/", 1.0f);
            Util.addConstantInputButton(row, buttonFactory, Resource.A_N, "a_n", 1.0f);
            Util.addConstantInputButton(row, buttonFactory, Resource.POWE_X,
                    Characters.EULER + "^", 1.0f);
            Util.addButton(row, buttonFactory.createEmptySpace(SPACER_WEIGHT));
            addInput(row, buttonFactory, "4", "4");
            addInput(row, buttonFactory, "5", "5");
            addInput(row, buttonFactory, "6", "6");
            addInput(row, buttonFactory, "+", "+");
            addInput(row, buttonFactory, "-", "-");
        }

        private static void addThirdRow(RowImpl row, ButtonFactory buttonFactory) {
            addInput(row, buttonFactory, Characters.PI, Characters.PI);
            addInput(row, buttonFactory, "e", "e");
            addInput(row, buttonFactory, "x", "x");
            addInput(row, buttonFactory, "y", "y");
            addInput(row, buttonFactory, String.valueOf(Characters.COMMA), ",");
            Util.addButton(row, buttonFactory.createEmptySpace(SPACER_WEIGHT));
            addInput(row, buttonFactory, "1", "1");
            addInput(row, buttonFactory, "2", "2");
            addInput(row, buttonFactory, "3", "3");
            addInput(row, buttonFactory, "=", "=");
            Util.addConstantCustomButton(row, buttonFactory, Resource.BACKSPACE_DELETE,
                    Action.BACKSPACE_DELETE, 1.0f);
        }

        private static void addFourthRow(RowImpl row, ButtonFactory buttonFactory) {
            Util.addCustomButton(row, buttonFactory, "C", CLEAR_ACTION);
            addInput(row, buttonFactory, "(", "(");
            addInput(row, buttonFactory, ")", ")");
            addInput(row, buttonFactory, "[", "[");
            addInput(row, buttonFactory, "]", "]");
            Util.addButton(row, buttonFactory.createEmptySpace(SPACER_WEIGHT));
            addInput(row, buttonFactory, "0", "0");
            addInput(row, buttonFactory, ".", ".");
            Util.addConstantCustomButton(row, buttonFactory, Resource.LEFT_ARROW, Action.LEFT_CURSOR, 1.0f);
            Util.addConstantCustomButton(row, buttonFactory, Resource.RIGHT_ARROW, Action.RIGHT_CURSOR, 1.0f);
            Util.addConstantCustomButton(row, buttonFactory, Resource.RETURN_ENTER, Action.RETURN_ENTER, 1.0f);
        }
    }

    /**
     * 数学函数, 特殊符号与模板键盘模型工厂.
     */
    private static final class MathModelFactory implements KeyboardModelFactory {

        private final TemplateKeyProvider templateKeyProvider;

        MathModelFactory(TemplateKeyProvider templateKeyProvider) {
            this.templateKeyProvider = templateKeyProvider;
        }

        @Override
        public KeyboardModel createKeyboardModel(ButtonFactory buttonFactory) {
            KeyboardModelImpl model = new KeyboardModelImpl();
            addFunctionRow(model.nextRow(), buttonFactory);
            addTemplateRow(model.nextRow(), buttonFactory);
            addCalculusRow(model.nextRow(), buttonFactory);
            addSymbolRow(model.nextRow(), buttonFactory);
            addBracketRow(model.nextRow(), buttonFactory);
            addControlRow(model.nextRow(), buttonFactory);
            return model;
        }

        private static void addFunctionRow(RowImpl row, ButtonFactory buttonFactory) {
            Util.addTranslateInputCommandButton(row, buttonFactory, "sin", "sin", 1.0f);
            Util.addTranslateInputCommandButton(row, buttonFactory, "cos", "cos", 1.0f);
            Util.addTranslateInputCommandButton(row, buttonFactory, "tan", "tan", 1.0f);
            Util.addTranslateInputCommandButton(row, buttonFactory, "asin", "altText.asin", "asin", 1.0f);
            Util.addTranslateInputCommandButton(row, buttonFactory, "acos", "altText.acos", "acos", 1.0f);
            Util.addTranslateInputCommandButton(row, buttonFactory, "atan", "altText.atan", "atan", 1.0f);
            Util.addTranslateInputCommandButton(row, buttonFactory, "ln", "ln", 1.0f);
            Util.addConstantInputButton(row, buttonFactory, Resource.LOG_10, "log_{10}", 1.0f);
            Util.addConstantInputButton(row, buttonFactory, Resource.LOG_B, "logb", 1.0f);
            Util.addConstantInputButton(row, buttonFactory, Resource.INVERSE, "x^(-1)", 1.0f);
        }

        private static void addTemplateRow(RowImpl row, ButtonFactory buttonFactory) {
            Util.addConstantInputButton(row, buttonFactory, Resource.POWE_X,
                    Characters.EULER + "^", 1.0f);
            Util.addConstantInputButton(row, buttonFactory, Resource.POW10_X, "10^", 1.0f);
            Util.addConstantInputButton(row, buttonFactory, Resource.N_ROOT, "nroot", 1.0f);
            Util.addConstantInputButton(row, buttonFactory, Resource.ROOT, Characters.ROOT, 1.0f);
            Util.addConstantInputButton(row, buttonFactory, Resource.ABS, "|", 1.0f);
            Util.addConstantInputButton(row, buttonFactory, Resource.POWA2, Characters.SUP2, 1.0f);
            Util.addConstantInputButton(row, buttonFactory, Resource.POWAB, "^", 1.0f);
            Util.addConstantInputButton(row, buttonFactory, Resource.A_N, "a_n", 1.0f);
            Util.addConstantInputButton(row, buttonFactory, Resource.FRACTION, "/", 1.0f);
            addInput(row, buttonFactory, Characters.PI, Characters.PI);
        }

        private static void addCalculusRow(RowImpl row, ButtonFactory buttonFactory) {
            Util.addConstantInputCommandButton(row, buttonFactory, Resource.DERIVATIVE,
                    "Derivative", 1.0f);
            Util.addConstantInputCommandButton(row, buttonFactory, Resource.INTEGRAL,
                    "Integral", 1.0f);
            Util.addConstantInputCommandButton(row, buttonFactory, Resource.SUM, "Sum", 1.0f);
            Util.addConstantInputCommandButton(row, buttonFactory, Resource.PRODUCT,
                    "Product", 1.0f);
            Util.addConstantInputCommandButton(row, buttonFactory, Resource.LIM, "Limit", 1.0f);
            addInput(row, buttonFactory, Characters.INFINITY, Characters.INFINITY);
            addInput(row, buttonFactory, Characters.LEQ, Characters.LEQ);
            addInput(row, buttonFactory, Characters.GEQ, Characters.GEQ);
            addInput(row, buttonFactory, Characters.NOT_EQUAL_TO, Characters.NOT_EQUAL_TO);
            addInput(row, buttonFactory, Characters.QUESTIONED_EQUAL_TO,
                    Characters.QUESTIONED_EQUAL_TO);
        }

        private static void addSymbolRow(RowImpl row, ButtonFactory buttonFactory) {
            addInput(row, buttonFactory, Characters.LOGICAL_AND, Characters.LOGICAL_AND);
            addInput(row, buttonFactory, Characters.LOGICAL_OR, Characters.LOGICAL_OR);
            addInput(row, buttonFactory, Characters.NOT_SIGN, Characters.NOT_SIGN);
            addInput(row, buttonFactory, Characters.CIRCLED_TIMES, Characters.CIRCLED_TIMES);
            addInput(row, buttonFactory, Characters.PARALLEL_TO, Characters.PARALLEL_TO);
            addInput(row, buttonFactory, Characters.PERPENDICULAR, Characters.PERPENDICULAR);
            addInput(row, buttonFactory, Characters.ELEMENT_OF, Characters.ELEMENT_OF);
            addInput(row, buttonFactory, Characters.SUBSET_OF, Characters.SUBSET_OF);
            addInput(row, buttonFactory, Characters.SUBSET_OF_OR_EQUAL_TO,
                    Characters.SUBSET_OF_OR_EQUAL_TO);
            addInput(row, buttonFactory, Characters.ANGLE, Characters.ANGLE);
        }

        private static void addBracketRow(RowImpl row, ButtonFactory buttonFactory) {
            addInput(row, buttonFactory, Characters.RIGHTWARDS_ARROW, Characters.RIGHTWARDS_ARROW);
            Util.addConstantInputCommandButton(row, buttonFactory, Resource.CEIL,
                    String.valueOf(Characters.LEFT_CEILING), 1.0f);
            Util.addConstantInputCommandButton(row, buttonFactory, Resource.FLOOR,
                    String.valueOf(Characters.LEFT_FLOOR), 1.0f);
            addInput(row, buttonFactory, Characters.LEFT_SQUARE_BRACKET,
                    Characters.LEFT_SQUARE_BRACKET);
            addInput(row, buttonFactory, Characters.RIGHT_SQUARE_BRACKET,
                    Characters.RIGHT_SQUARE_BRACKET);
            addInput(row, buttonFactory, "{", "{");
            addInput(row, buttonFactory, "}", "}");
            addInput(row, buttonFactory, Characters.MINUTES, Characters.MINUTES);
            addInput(row, buttonFactory, Characters.SECONDS, Characters.SECONDS);
            Util.addConstantCustomButton(row, buttonFactory, Resource.BACKSPACE_DELETE,
                    Action.BACKSPACE_DELETE, 1.0f);
        }

        private void addControlRow(RowImpl row, ButtonFactory buttonFactory) {
            Util.addConstantInputCommandButton(row, buttonFactory, Resource.POINT_TEMPLATE,
                    templateKeyProvider.getPointFunction(), 1.0f);
            Util.addConstantInputCommandButton(row, buttonFactory, Resource.VECTOR_TEMPLATE,
                    templateKeyProvider.getVectorFunction(), 1.0f);
            Util.addConstantInputCommandButton(row, buttonFactory, Resource.MATRIX_TEMPLATE,
                    templateKeyProvider.getMatrixFunction(), 1.0f);
            addInput(row, buttonFactory, "(", "(");
            addInput(row, buttonFactory, ")", ")");
            addInput(row, buttonFactory, Characters.COMMA, Characters.COMMA);
            addInput(row, buttonFactory, Characters.SEMICOLON, Characters.SEMICOLON);
            addInput(row, buttonFactory, Characters.COLON, Characters.COLON);
            Util.addCustomButton(row, buttonFactory, "C", CLEAR_ACTION);
            Util.addConstantCustomButton(row, buttonFactory, Resource.RETURN_ENTER,
                    Action.RETURN_ENTER, 1.0f);
        }
    }

    private static void addInput(RowImpl row, ButtonFactory buttonFactory, String label, String input) {
        addInput(row, buttonFactory, label, input, 1.0f);
    }

    private static void addInput(RowImpl row, ButtonFactory buttonFactory, String label,
            String input, float weight) {
        row.addButton(buttonFactory.createInputButton(label, label, input, weight, true));
    }

    private static void addInput(RowImpl row, ButtonFactory buttonFactory, char label, char input) {
        addInput(row, buttonFactory, String.valueOf(label), String.valueOf(input), 1.0f);
    }
}
