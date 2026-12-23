package com.bingbaihanji.gfv.gui.view;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

import com.bingbaihanji.geo.common.keyboard.LocalizedTemplateKeyProvider;
import com.bingbaihanji.geo.common.main.LocalizationI;
import com.bingbaihanji.geo.keyboard.base.Accents;
import com.bingbaihanji.geo.keyboard.base.Action;
import com.bingbaihanji.geo.keyboard.base.ActionType;
import com.bingbaihanji.geo.keyboard.base.Keyboard;
import com.bingbaihanji.geo.keyboard.base.impl.TemplateKeyProvider;
import com.bingbaihanji.geo.keyboard.base.model.KeyboardModel;
import com.bingbaihanji.geo.keyboard.base.model.Row;
import com.bingbaihanji.geo.keyboard.base.model.WeightedButton;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.GfvKeyboardSettings;
import com.bingbaihanji.gfv.gui.GfvGuiManager;
import com.bingbaihanji.gfv.gui.algebra.GfvMathField;
import com.bingbaihanji.gfv.gui.inputbar.GfvAlgebraInput;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.TextInputControl;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

/**
 * GFV 虚拟键盘: 基于 geo-keyboard-base 模型渲染完整布局.
 * <p>
 * 支持 ABC / 123 / 希腊字母 / 数学符号模式切换, 按模型权重渲染行与按键,
 * 点击按键向当前焦点的可编辑文本控件或代数输入栏插入字符/命令片段.
 *
 * @author bingbaihanji
 * @date 2026-12-22
 */
public final class GfvVirtualKeyboard extends VBox {

    private static final double KEY_SPACING = 3.0;
    private static final double KEY_HEIGHT = 28.0;
    private static final double KEY_UNIT_WIDTH = 42.0;
    // 模式切换行与内外边距的固定高度估算, 用于按设置高度缩放按键行.
    private static final double MODE_ROW_HEIGHT = 26.0;
    private static final double VERTICAL_PADDING = 6.0;

    private final LocalizationI loc;
    private final GfvAlgebraInput algebraInput;
    private final Supplier<Node> focusSupplier;
    private final GfvKeyboardModels models;
    private final ToggleGroup modeGroup = new ToggleGroup();
    private final ToggleButton abcButton = new ToggleButton();
    private final ToggleButton numButton = new ToggleButton();
    private final ToggleButton greekButton = new ToggleButton();
    private final ToggleButton mathButton = new ToggleButton();
    private final VBox rowsBox = new VBox(KEY_SPACING);

    private Keyboard currentKeyboard;
    private int keyButtonCount;
    // 设置的键盘总高度, 0 表示使用默认行高.
    private double configuredHeight;

    /**
     * 创建 GFV 虚拟键盘.
     *
     * @param app GFV 应用对象
     * @param gui GFV GUI 管理器
     */
    public GfvVirtualKeyboard(GfvApp app, GfvGuiManager gui) {
        this(localizationOf(app), templateProviderOf(app),
                gui == null ? null : gui.getAlgebraInput(), () -> focusOwner(gui));
    }

    /**
     * 创建可脱离 GfvApp 装配的虚拟键盘, 便于测试与复用.
     *
     * @param localization 本地化对象
     * @param templateKeyProvider 模板键输入提供器
     * @param algebraInput 代数输入栏, 可为 null
     * @param focusSupplier 当前焦点节点提供器
     */
    GfvVirtualKeyboard(LocalizationI localization, TemplateKeyProvider templateKeyProvider,
            GfvAlgebraInput algebraInput, Supplier<Node> focusSupplier) {
        this.loc = Objects.requireNonNull(localization, "localization");
        this.algebraInput = algebraInput;
        this.focusSupplier = Objects.requireNonNull(focusSupplier, "focusSupplier");
        TemplateKeyProvider provider = Objects.requireNonNull(
                templateKeyProvider, "templateKeyProvider");
        this.models = new GfvKeyboardModels(loc, provider);
        initLayout();
        currentKeyboard = models.getKeyboard(GfvKeyboardModels.KeyboardMode.ABC);
        registerObservers();
        setLabels();
    }

    private static LocalizationI localizationOf(GfvApp app) {
        return Objects.requireNonNull(app, "app").getLocalization();
    }

    private static TemplateKeyProvider templateProviderOf(GfvApp app) {
        return new LocalizedTemplateKeyProvider(Objects.requireNonNull(app, "app"));
    }

    private static Node focusOwner(GfvGuiManager gui) {
        if (gui == null) {
            return null;
        }
        Stage stage = gui.getStage();
        if (stage == null || stage.getScene() == null) {
            return null;
        }
        return stage.getScene().getFocusOwner();
    }

    private void initLayout() {
        getStyleClass().add("gfv-virtual-keyboard");
        setPadding(new Insets(3, 6, 3, 6));
        setSpacing(3);
        setMaxWidth(Double.MAX_VALUE);

        abcButton.setToggleGroup(modeGroup);
        numButton.setToggleGroup(modeGroup);
        greekButton.setToggleGroup(modeGroup);
        mathButton.setToggleGroup(modeGroup);
        abcButton.setSelected(true);
        abcButton.setFocusTraversable(false);
        numButton.setFocusTraversable(false);
        greekButton.setFocusTraversable(false);
        mathButton.setFocusTraversable(false);
        abcButton.setOnAction(e -> selectMode(GfvKeyboardModels.KeyboardMode.ABC));
        numButton.setOnAction(e -> selectMode(GfvKeyboardModels.KeyboardMode.NUM));
        greekButton.setOnAction(e -> selectMode(GfvKeyboardModels.KeyboardMode.GREEK));
        mathButton.setOnAction(e -> selectMode(GfvKeyboardModels.KeyboardMode.MATH));

        HBox modes = new HBox(4, abcButton, numButton, greekButton, mathButton);
        modes.setAlignment(Pos.CENTER_LEFT);
        rowsBox.setAlignment(Pos.TOP_LEFT);
        rowsBox.setFillWidth(true);
        rowsBox.setMaxWidth(Double.MAX_VALUE);
        getChildren().addAll(modes, rowsBox);
    }

    private void registerObservers() {
        for (GfvKeyboardModels.KeyboardMode keyboardMode : GfvKeyboardModels.KeyboardMode.values()) {
            models.getKeyboard(keyboardMode).registerKeyboardObserver(this::onKeyboardModelChanged);
        }
    }

    private void onKeyboardModelChanged(Keyboard keyboard) {
        if (keyboard == currentKeyboard) {
            renderRows();
        }
    }

    /**
     * 刷新模式切换按钮与当前模型按键文字.
     */
    public void setLabels() {
        abcButton.setText(loc.getMenu("Keyboard.ABC"));
        numButton.setText(loc.getMenu("Keyboard.Numeric"));
        greekButton.setText(loc.getMenu("Keyboard.Greek"));
        mathButton.setText(loc.getMenu("Keyboard.Math"));
        renderRows();
    }

    private void selectMode(GfvKeyboardModels.KeyboardMode newMode) {
        GfvKeyboardModels.KeyboardMode targetMode = Objects.requireNonNull(newMode, "newMode");
        switch (targetMode) {
            case ABC:
                abcButton.setSelected(true);
                break;
            case NUM:
                numButton.setSelected(true);
                break;
            case GREEK:
                greekButton.setSelected(true);
                break;
            case MATH:
                mathButton.setSelected(true);
                break;
            default:
                abcButton.setSelected(true);
                break;
        }
        currentKeyboard = models.getKeyboard(targetMode);
        renderRows();
    }

    private void renderRows() {
        rowsBox.getChildren().clear();
        keyButtonCount = 0;
        if (currentKeyboard == null) {
            return;
        }
        KeyboardModel model = currentKeyboard.getModel();
        double rowHeight = resolveRowHeight(model.getRows().size());
        for (Row row : model.getRows()) {
            WeightedRowPane rowPane = new WeightedRowPane(rowHeight);
            for (WeightedButton modelButton : row.getButtons()) {
                Node keyNode = createKeyNode(modelButton);
                rowPane.addSlot(keyNode, modelButton.getWeight());
                if (keyNode instanceof Button) {
                    keyButtonCount++;
                }
            }
            rowsBox.getChildren().add(rowPane);
        }
    }

    private Node createKeyNode(WeightedButton modelButton) {
        if (GfvKeyboardModels.isInvisible(modelButton)) {
            Region spacer = new Region();
            spacer.setMouseTransparent(true);
            return spacer;
        }
        Button viewButton = new Button(GfvKeyboardModels.getDisplayText(modelButton, loc));
        viewButton.getStyleClass().add("gfv-vk-key");
        if (GfvKeyboardModels.isActionKey(modelButton)) {
            viewButton.getStyleClass().add("gfv-vk-action");
        }
        viewButton.setFocusTraversable(false);
        viewButton.setMinWidth(0);
        viewButton.setMaxWidth(Double.MAX_VALUE);
        String accessibleText = GfvKeyboardModels.getAccessibleText(modelButton, loc);
        if (accessibleText != null && !accessibleText.isEmpty()) {
            viewButton.setAccessibleText(accessibleText);
        }
        viewButton.setOnAction(e -> handleModelButton(modelButton));
        return viewButton;
    }

    private void handleModelButton(WeightedButton modelButton) {
        if (modelButton.getPrimaryActionType() == ActionType.CUSTOM) {
            handleCustomAction(modelButton);
            return;
        }
        String inputText = GfvKeyboardModels.getInputText(modelButton, loc);
        if (inputText.isEmpty()) {
            return;
        }
        insertIntoFocus(inputText);
        resetModifiers();
    }

    private void handleCustomAction(WeightedButton modelButton) {
        String actionName = modelButton.getPrimaryActionName();
        if (GfvKeyboardModels.CLEAR_ACTION.equals(actionName)) {
            clearFocusedInput();
            return;
        }
        Action action = GfvKeyboardModels.getCustomAction(modelButton);
        if (action == null) {
            return;
        }
        switch (action) {
            case BACKSPACE_DELETE:
                deleteInFocus();
                break;
            case CAPS_LOCK:
                toggleCapsLock();
                break;
            case RETURN_ENTER:
                submitFocusedInput();
                break;
            case LEFT_CURSOR:
                moveCaret(-1);
                break;
            case RIGHT_CURSOR:
                moveCaret(1);
                break;
            case UP_CURSOR:
            case DOWN_CURSOR:
                // 当前纯文本输入框不支持上下移动光标, 保留模型动作定义
                break;
            case TOGGLE_ACCENT_ACUTE:
                toggleAccent(Accents.ACCENT_ACUTE);
                break;
            case TOGGLE_ACCENT_GRAVE:
                toggleAccent(Accents.ACCENT_GRAVE);
                break;
            case TOGGLE_ACCENT_CARON:
                toggleAccent(Accents.ACCENT_CARON);
                break;
            case TOGGLE_ACCENT_CIRCUMFLEX:
                toggleAccent(Accents.ACCENT_CIRCUMFLEX);
                break;
            case SWITCH_TO_ABC:
            case SWITCH_TO_LATIN_CHARACTERS:
                selectMode(GfvKeyboardModels.KeyboardMode.ABC);
                break;
            case SWITCH_TO_GREEK_CHARACTERS:
                selectMode(GfvKeyboardModels.KeyboardMode.GREEK);
                break;
            case SWITCH_TO_SPECIAL_SYMBOLS:
                selectMode(GfvKeyboardModels.KeyboardMode.MATH);
                break;
            case SWITCH_TO_123:
                selectMode(GfvKeyboardModels.KeyboardMode.NUM);
                break;
            case ANS:
                insertIntoFocus("ans");
                resetModifiers();
                break;
            case NONE:
                // 空白占位键不处理
                break;
            default:
                break;
        }
    }

    private void toggleCapsLock() {
        for (GfvKeyboardModels.KeyboardMode keyboardMode : GfvKeyboardModels.KeyboardMode.values()) {
            models.getKeyboard(keyboardMode).toggleCapsLock();
        }
    }

    private void toggleAccent(String accent) {
        for (GfvKeyboardModels.KeyboardMode keyboardMode : GfvKeyboardModels.KeyboardMode.values()) {
            models.getKeyboard(keyboardMode).toggleAccent(accent);
        }
    }

    private void resetModifiers() {
        for (GfvKeyboardModels.KeyboardMode keyboardMode : GfvKeyboardModels.KeyboardMode.values()) {
            Keyboard keyboard = models.getKeyboard(keyboardMode);
            keyboard.disableCapsLock();
            keyboard.toggleAccent(null);
        }
    }

    /**
     * 向当前焦点的可编辑文本控件或代数输入栏插入文本.
     *
     * @param text 待插入的字符或命令片段
     */
    public void insertIntoFocus(String text) {
        if (text == null || text.isEmpty()) {
            return;
        }
        Node focus = currentFocus();
        if (focus instanceof GfvMathField mathField) {
            mathField.insertString(text);
            mathField.requestViewFocus();
            return;
        }
        if (focus instanceof TextInputControl input && input.isEditable()) {
            input.replaceSelection(text);
            input.requestFocus();
            return;
        }
        if (algebraInput != null) {
            algebraInput.insertString(text);
        }
    }

    private void deleteInFocus() {
        Node focus = currentFocus();
        if (focus instanceof GfvMathField mathField) {
            mathField.deleteBackward();
            mathField.requestViewFocus();
            return;
        }
        if (focus instanceof TextInputControl input && input.isEditable()) {
            deleteBackward(input);
            input.requestFocus();
            return;
        }
        if (algebraInput != null) {
            TextInputControl field = algebraInput.getField();
            deleteBackward(field);
            field.requestFocus();
        }
    }

    private static void deleteBackward(TextInputControl input) {
        if (input.getSelection().getLength() > 0) {
            input.replaceSelection("");
        } else if (input.getCaretPosition() > 0) {
            input.deleteText(input.getCaretPosition() - 1, input.getCaretPosition());
        }
    }

    private void clearFocusedInput() {
        Node focus = currentFocus();
        if (focus instanceof GfvMathField mathField) {
            mathField.clear();
            mathField.requestViewFocus();
            return;
        }
        if (focus instanceof TextInputControl input && input.isEditable()) {
            if (input.getLength() > 0) {
                input.deleteText(0, input.getLength());
            }
            input.requestFocus();
            return;
        }
        if (algebraInput != null) {
            algebraInput.clear();
            algebraInput.getField().requestFocus();
        }
    }

    private void moveCaret(int delta) {
        Node focus = currentFocus();
        if (focus instanceof GfvMathField mathField) {
            mathField.moveCaret(delta);
            mathField.requestViewFocus();
            return;
        }
        TextInputControl target = null;
        if (focus instanceof TextInputControl input && input.isEditable()) {
            target = input;
        } else if (algebraInput != null) {
            target = algebraInput.getField();
        }
        if (target == null) {
            return;
        }
        int caret = target.getCaretPosition();
        if (target.getSelection().getLength() > 0) {
            caret = delta < 0 ? target.getSelection().getStart() : target.getSelection().getEnd();
        } else {
            caret = Math.max(0, Math.min(target.getLength(), caret + delta));
        }
        target.positionCaret(caret);
        target.requestFocus();
    }

    private void submitFocusedInput() {
        Node focus = currentFocus();
        if (focus instanceof GfvMathField mathField) {
            mathField.submit();
            return;
        }
        if (algebraInput == null) {
            return;
        }
        if (focus == null || focus == algebraInput.getField() || focus == algebraInput) {
            algebraInput.submit();
        }
    }

    private Node currentFocus() {
        return focusSupplier.get();
    }

    /**
     * 获取当前模式实际渲染的按键按钮数量, 不含空白占位.
     *
     * @return 按键按钮数量
     */
    public int getKeyButtonCount() {
        return keyButtonCount;
    }

    /**
     * 切换到数学键盘模式.
     */
    public void selectMathMode() {
        selectMode(GfvKeyboardModels.KeyboardMode.MATH);
    }

    /**
     * 应用虚拟键盘设置, 同步宽度, 高度, 透明度与按键行高.
     *
     * @param settings 虚拟键盘设置, 为 null 时忽略
     */
    public void applyKeyboardSettings(GfvKeyboardSettings settings) {
        if (settings == null) {
            return;
        }
        configuredHeight = Math.max(80.0, settings.getKeyboardHeight());
        double width = Math.max(120.0, settings.getKeyboardWidth());
        setPrefWidth(width);
        setMinWidth(0.0);
        setMaxWidth(width);
        setPrefHeight(configuredHeight);
        setOpacity(Math.max(0.05, Math.min(1.0, settings.getKeyboardOpacity())));
        renderRows();
    }

    // 根据设置高度与行数计算单行按键高度.
    private double resolveRowHeight(int rowCount) {
        if (configuredHeight <= 0 || rowCount <= 0) {
            return KEY_HEIGHT;
        }
        double fixed = VERTICAL_PADDING + MODE_ROW_HEIGHT + 2 * KEY_SPACING
                + KEY_SPACING * (rowCount - 1);
        double available = configuredHeight - fixed;
        return Math.max(16.0, available / rowCount);
    }

    /**
     * 按权重分配宽度的键盘行容器.
     */
    private static final class WeightedRowPane extends Pane {

        private final List<RowSlot> slots = new ArrayList<>();
        private final double rowHeight;
        private double weightSum;

        WeightedRowPane(double rowHeight) {
            this.rowHeight = rowHeight;
            setMinHeight(rowHeight);
            setPrefHeight(rowHeight);
            setMaxWidth(Double.MAX_VALUE);
        }

        void addSlot(Node node, double weight) {
            double safeWeight = Math.max(0.0, weight);
            slots.add(new RowSlot(node, safeWeight));
            weightSum += safeWeight;
            getChildren().add(node);
        }

        @Override
        protected void layoutChildren() {
            Insets insets = getInsets();
            double totalWidth = Math.max(0.0, getWidth() - insets.getLeft() - insets.getRight());
            double contentHeight = Math.max(0.0, getHeight() - insets.getTop() - insets.getBottom());
            int count = slots.size();
            if (count == 0) {
                return;
            }
            double spacing = KEY_SPACING * (count - 1);
            double usableWidth = Math.max(0.0, totalWidth - spacing);
            double divisor = weightSum > 0.0 ? weightSum : count;
            double x = insets.getLeft();
            double y = insets.getTop();
            for (RowSlot slot : slots) {
                double slotWeight = weightSum > 0.0 ? slot.weight : 1.0;
                double width = usableWidth * slotWeight / divisor;
                slot.node.resizeRelocate(x, y, width, contentHeight);
                x += width + KEY_SPACING;
            }
        }

        @Override
        protected double computePrefWidth(double height) {
            Insets insets = getInsets();
            double width = 0.0;
            for (RowSlot slot : slots) {
                width += slot.weight * KEY_UNIT_WIDTH;
            }
            width += KEY_SPACING * Math.max(0, slots.size() - 1);
            return width + insets.getLeft() + insets.getRight();
        }

        @Override
        protected double computePrefHeight(double width) {
            Insets insets = getInsets();
            return rowHeight + insets.getTop() + insets.getBottom();
        }

        @Override
        protected double computeMinHeight(double width) {
            return computePrefHeight(width);
        }
    }

    /**
     * 行内占位槽, 记录节点与宽度权重.
     */
    private static final class RowSlot {

        private final Node node;
        private final double weight;

        RowSlot(Node node, double weight) {
            this.node = node;
            this.weight = weight;
        }
    }
}
