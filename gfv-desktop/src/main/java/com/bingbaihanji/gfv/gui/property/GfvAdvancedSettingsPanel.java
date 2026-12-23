package com.bingbaihanji.gfv.gui.property;

import com.bingbaihanji.geo.common.euclidian.EuclidianView;
import com.bingbaihanji.geo.common.jre.main.LocalizationJre;
import com.bingbaihanji.geo.common.kernel.Kernel;
import com.bingbaihanji.geo.common.kernel.PathRegionHandling;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.geo.common.plugin.EuclidianStyleConstants;
import com.bingbaihanji.geo.common.util.Util;
import com.bingbaihanji.geo.common.util.lang.Language;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.GfvKeyboardSettings;
import com.bingbaihanji.gfv.gui.GfvGuiManager;
import com.bingbaihanji.gfv.i18n.I18nUtil;

import javafx.beans.value.ChangeListener;
import javafx.beans.value.ObservableValue;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Slider;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * 高级设置面板, 对照 GeoGebra desktop 的 OptionsAdvancedD.
 * <p>
 * 分区依次为角度单位, 直角符号, 坐标, 连续性, 路径与区域参数, 虚拟键盘, 字号,
 * 工具提示与语言. 所有修改即时写回内核, 绘图区或应用设置, 并在每次显示前通过
 * {@link #refreshFromModel()} 同步实际设置值.
 */
public final class GfvAdvancedSettingsPanel {

    // 工具提示超时下拉的可选秒数, 最后一项对应不自动隐藏.
    private static final String[] TOOLTIP_TIMEOUTS = {"1", "3", "5", "10", "20", "30", "60"};

    private final GfvApp app;
    private final Localization loc;
    private final Node root;
    private final Language[] tooltipLanguages;

    private final RadioButton angleDegreeRadio;
    private final RadioButton angleRadianRadio;
    private final RadioButton angleDmsRadio;
    private final RadioButton rightAngleNoneRadio;
    private final RadioButton rightAngleSquareRadio;
    private final RadioButton rightAngleDotRadio;
    private final RadioButton rightAngleLRadio;
    private final RadioButton coordinatesDefaultRadio;
    private final RadioButton coordinatesAustrianRadio;
    private final RadioButton coordinatesFrenchRadio;
    private final RadioButton continuityOnRadio;
    private final RadioButton continuityOffRadio;
    private final RadioButton pathRegionOnRadio;
    private final RadioButton pathRegionOffRadio;

    private final ComboBox<String> keyboardLanguageCombo;
    private final TextField keyboardWidthField;
    private final TextField keyboardHeightField;
    private final CheckBox keyboardAutoShowCheck;
    private final Slider keyboardOpacitySlider;

    private final ComboBox<String> guiFontSizeCombo;
    private final ComboBox<String> tooltipLanguageCombo;
    private final ComboBox<String> tooltipTimeoutCombo;

    private final CheckBox localizedDigitsCheck;
    private final CheckBox localizedLabelsCheck;

    private final ChangeListener<Number> opacityListener;
    private final ChangeListener<Boolean> keyboardSizeFocusListener;

    // 模型回填控件时抑制事件回调.
    private boolean refreshing;
    // 面板释放后忽略残留事件.
    private boolean disposed;

    /**
     * 构造高级设置面板.
     *
     * @param app 应用
     */
    public GfvAdvancedSettingsPanel(GfvApp app) {
        this.app = app;
        this.loc = app.getLocalization();
        this.tooltipLanguages = loc.getSupportedLanguages(false);

        this.angleDegreeRadio = createRadio(loc.getMenu("Degree"),
                () -> applyAngleUnit(Kernel.ANGLE_DEGREE));
        this.angleRadianRadio = createRadio(loc.getMenu("Radiant"),
                () -> applyAngleUnit(Kernel.ANGLE_RADIANT));
        this.angleDmsRadio = createRadio(loc.getMenu("DegreesMinutesSeconds"),
                () -> applyAngleUnit(Kernel.ANGLE_DEGREES_MINUTES_SECONDS));
        groupRadios(angleDegreeRadio, angleRadianRadio, angleDmsRadio);

        this.rightAngleNoneRadio = createRadio(loc.getMenu("Off"),
                () -> applyRightAngleStyle(EuclidianStyleConstants.RIGHT_ANGLE_STYLE_NONE));
        this.rightAngleSquareRadio = createRadio("□",
                () -> applyRightAngleStyle(EuclidianStyleConstants.RIGHT_ANGLE_STYLE_SQUARE));
        this.rightAngleDotRadio = createRadio("∙",
                () -> applyRightAngleStyle(EuclidianStyleConstants.RIGHT_ANGLE_STYLE_DOT));
        this.rightAngleLRadio = createRadio("⌵",
                () -> applyRightAngleStyle(EuclidianStyleConstants.RIGHT_ANGLE_STYLE_L));
        groupRadios(rightAngleNoneRadio, rightAngleSquareRadio, rightAngleDotRadio,
                rightAngleLRadio);

        this.coordinatesDefaultRadio = createRadio(
                I18nUtil.getString("advanced.coordStyle.default"),
                () -> applyCoordStyle(Kernel.COORD_STYLE_DEFAULT));
        this.coordinatesAustrianRadio = createRadio(
                I18nUtil.getString("advanced.coordStyle.austrian"),
                () -> applyCoordStyle(Kernel.COORD_STYLE_AUSTRIAN));
        this.coordinatesFrenchRadio = createRadio(
                I18nUtil.getString("advanced.coordStyle.french"),
                () -> applyCoordStyle(Kernel.COORD_STYLE_FRENCH));
        groupRadios(coordinatesDefaultRadio, coordinatesAustrianRadio, coordinatesFrenchRadio);

        this.continuityOnRadio = createRadio(loc.getMenu("On"), () -> applyContinuity(true));
        this.continuityOffRadio = createRadio(loc.getMenu("Off"), () -> applyContinuity(false));
        groupRadios(continuityOnRadio, continuityOffRadio);

        this.pathRegionOnRadio = createRadio(loc.getMenu("On"), () -> applyPathRegion(true));
        this.pathRegionOffRadio = createRadio(loc.getMenu("Off"), () -> applyPathRegion(false));
        groupRadios(pathRegionOnRadio, pathRegionOffRadio);

        this.keyboardLanguageCombo = createKeyboardLanguageCombo();
        this.keyboardWidthField = createKeyboardSizeField();
        this.keyboardHeightField = createKeyboardSizeField();
        this.keyboardAutoShowCheck = createKeyboardAutoShowCheck();
        this.keyboardOpacitySlider = new Slider(25, 100, 70);
        this.keyboardOpacitySlider.setPrefWidth(120);
        this.keyboardOpacitySlider.getStyleClass().add("gfv-prop-slider");
        this.opacityListener = (obs, oldValue, newValue) -> {
            if (refreshing || disposed) {
                return;
            }
            GfvKeyboardSettings settings = app.getGfvKeyboardSettings();
            if (settings != null) {
                settings.setKeyboardOpacity(newValue.doubleValue() / 100.0);
                applyKeyboardSettings();
            }
        };
        this.keyboardOpacitySlider.valueProperty().addListener(opacityListener);
        this.keyboardSizeFocusListener = (obs, wasFocused, nowFocused) -> {
            if (wasFocused && !nowFocused) {
                commitKeyboardSize();
            }
        };
        this.keyboardWidthField.focusedProperty().addListener(keyboardSizeFocusListener);
        this.keyboardHeightField.focusedProperty().addListener(keyboardSizeFocusListener);

        this.guiFontSizeCombo = createGuiFontSizeCombo();
        this.tooltipLanguageCombo = createTooltipLanguageCombo();
        this.tooltipTimeoutCombo = createTooltipTimeoutCombo();

        this.localizedDigitsCheck = createLocalizedDigitsCheck();
        this.localizedLabelsCheck = createLocalizedLabelsCheck();

        VBox page = new VBox(10);
        page.getStyleClass().addAll("gfv-prop-page", "gfv-advanced-page");
        page.setPadding(new Insets(10));
        page.getChildren().addAll(
                buildAngleUnitSection(),
                buildRightAngleSection(),
                buildCoordinatesSection(),
                buildContinuitySection(),
                buildPathRegionSection(),
                buildVirtualKeyboardSection(),
                buildFontSizeSection(),
                buildTooltipSection(),
                buildLanguageSection());

        ScrollPane scroll = new ScrollPane(page);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.getStyleClass().add("gfv-prop-scroll");

        VBox wrapper = new VBox(scroll);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        wrapper.getStyleClass().add("gfv-settings");
        this.root = wrapper;
        refreshFromModel();
    }

    /**
     * 获取面板根节点.
     *
     * @return 面板节点
     */
    public Node getNode() {
        return root;
    }

    /**
     * 释放面板事件监听.
     */
    public void dispose() {
        if (disposed) {
            return;
        }
        disposed = true;
        for (Node control : new Node[] {angleDegreeRadio, angleRadianRadio, angleDmsRadio,
                rightAngleNoneRadio, rightAngleSquareRadio, rightAngleDotRadio, rightAngleLRadio,
                coordinatesDefaultRadio, coordinatesAustrianRadio, coordinatesFrenchRadio,
                continuityOnRadio, continuityOffRadio, pathRegionOnRadio, pathRegionOffRadio,
                keyboardLanguageCombo, keyboardWidthField, keyboardHeightField,
                keyboardAutoShowCheck, guiFontSizeCombo, tooltipLanguageCombo,
                tooltipTimeoutCombo, localizedDigitsCheck, localizedLabelsCheck}) {
            if (control instanceof RadioButton radio) {
                radio.setOnAction(null);
            } else if (control instanceof CheckBox check) {
                check.setOnAction(null);
            } else if (control instanceof ComboBox<?> combo) {
                combo.setOnAction(null);
            } else if (control instanceof TextField field) {
                field.setOnAction(null);
            }
        }
        keyboardOpacitySlider.valueProperty().removeListener(opacityListener);
        keyboardWidthField.focusedProperty().removeListener(keyboardSizeFocusListener);
        keyboardHeightField.focusedProperty().removeListener(keyboardSizeFocusListener);
    }

    /**
     * 将当前内核与应用设置同步到控件.
     */
    public void refreshFromModel() {
        if (disposed || app == null) {
            return;
        }
        Kernel kernel = app.getKernel();
        if (kernel == null) {
            return;
        }
        refreshing = true;
        try {
            int angleUnit = kernel.getAngleUnit();
            angleDegreeRadio.setSelected(angleUnit == Kernel.ANGLE_DEGREE);
            angleRadianRadio.setSelected(angleUnit == Kernel.ANGLE_RADIANT);
            angleDmsRadio.setSelected(angleUnit == Kernel.ANGLE_DEGREES_MINUTES_SECONDS);

            int rightAngle = currentRightAngleStyle();
            rightAngleNoneRadio.setSelected(
                    rightAngle == EuclidianStyleConstants.RIGHT_ANGLE_STYLE_NONE);
            rightAngleSquareRadio.setSelected(
                    rightAngle == EuclidianStyleConstants.RIGHT_ANGLE_STYLE_SQUARE);
            rightAngleDotRadio.setSelected(
                    rightAngle == EuclidianStyleConstants.RIGHT_ANGLE_STYLE_DOT);
            rightAngleLRadio.setSelected(
                    rightAngle == EuclidianStyleConstants.RIGHT_ANGLE_STYLE_L);

            int coordStyle = kernel.getCoordStyle();
            coordinatesDefaultRadio.setSelected(coordStyle == Kernel.COORD_STYLE_DEFAULT);
            coordinatesAustrianRadio.setSelected(coordStyle == Kernel.COORD_STYLE_AUSTRIAN);
            coordinatesFrenchRadio.setSelected(coordStyle == Kernel.COORD_STYLE_FRENCH);

            boolean continuous = kernel.isContinuous();
            continuityOnRadio.setSelected(continuous);
            continuityOffRadio.setSelected(!continuous);

            boolean pathRegionOn =
                    kernel.usePathAndRegionParameters == PathRegionHandling.ON;
            pathRegionOnRadio.setSelected(pathRegionOn);
            pathRegionOffRadio.setSelected(!pathRegionOn);

            localizedDigitsCheck.setSelected(loc.isUsingLocalizedDigits());
            localizedLabelsCheck.setSelected(loc.isUsingLocalizedLabels());

            int rawFontSize = app.getSettings().getFontSettings().getGuiFontSize();
            selectComboIndex(guiFontSizeCombo, guiFontSizeIndex(rawFontSize));

            GfvKeyboardSettings keyboard = app.getGfvKeyboardSettings();
            if (keyboard != null) {
                int languageIndex = 0;
                if (keyboard.getKeyboardLocale() != null) {
                    int found = GfvKeyboardSettings.indexOfLocale(keyboard.getKeyboardLocale());
                    if (found >= 0) {
                        languageIndex = found + 1;
                    }
                }
                selectComboIndex(keyboardLanguageCombo, languageIndex);
                keyboardWidthField.setText(String.valueOf(keyboard.getKeyboardWidth()));
                keyboardHeightField.setText(String.valueOf(keyboard.getKeyboardHeight()));
                keyboardAutoShowCheck.setSelected(keyboard.isShowKeyboardOnStart());
                keyboardOpacitySlider.setValue(Math.round(keyboard.getKeyboardOpacity() * 100.0));
            }

            selectComboIndex(tooltipLanguageCombo, tooltipLanguageIndex());
            selectComboIndex(tooltipTimeoutCombo,
                    tooltipTimeoutIndex(app.getTooltipTimeout()));
        } finally {
            refreshing = false;
        }
    }

    // ------------------------------------------------------------------
    // 分区构建
    // ------------------------------------------------------------------

    private Node buildAngleUnitSection() {
        return section(loc.getMenu("AngleUnit"),
                radioRow(angleDegreeRadio, angleRadianRadio, angleDmsRadio));
    }

    private Node buildRightAngleSection() {
        return section(loc.getMenu("RightAngleStyle"), radioRow(rightAngleNoneRadio,
                rightAngleSquareRadio, rightAngleDotRadio, rightAngleLRadio));
    }

    private Node buildCoordinatesSection() {
        return section(loc.getMenu("Coordinates"), radioRow(coordinatesDefaultRadio,
                coordinatesAustrianRadio, coordinatesFrenchRadio));
    }

    private Node buildContinuitySection() {
        return section(loc.getMenu("Continuity"), radioRow(continuityOnRadio, continuityOffRadio));
    }

    private Node buildPathRegionSection() {
        return section(loc.getMenu("UsePathAndRegionParameters"),
                radioRow(pathRegionOnRadio, pathRegionOffRadio));
    }

    private Node buildVirtualKeyboardSection() {
        Label languageLabel = new Label(loc.getMenu("VirtualKeyboardLanguage") + ":");
        languageLabel.getStyleClass().add("gfv-prop-label");
        HBox languageRow = new HBox(20, keyboardLanguageCombo);
        languageRow.setAlignment(Pos.CENTER_LEFT);
        languageRow.setPadding(new Insets(0, 0, 0, 8));

        Label widthLabel = new Label(loc.getMenu("Width") + ":");
        widthLabel.getStyleClass().add("gfv-prop-label");
        Label heightLabel = new Label(loc.getMenu("Height") + ":");
        heightLabel.getStyleClass().add("gfv-prop-label");
        Label pixelsLabel = new Label(loc.getMenu("Pixels.short"));
        pixelsLabel.getStyleClass().add("gfv-prop-label");
        Label pixelsLabel2 = new Label(loc.getMenu("Pixels.short"));
        pixelsLabel2.getStyleClass().add("gfv-prop-label");
        HBox sizeRow = new HBox(6, widthLabel, keyboardWidthField, pixelsLabel,
                spacer(), heightLabel, keyboardHeightField, pixelsLabel2);
        sizeRow.setAlignment(Pos.CENTER_LEFT);

        Label opacityLabel = new Label(loc.getMenu("Opacity") + ":");
        opacityLabel.getStyleClass().add("gfv-prop-label");
        HBox opacityRow = new HBox(8, keyboardAutoShowCheck, opacityLabel, keyboardOpacitySlider);
        opacityRow.setAlignment(Pos.CENTER_LEFT);

        VBox content = new VBox(8, languageLabel, languageRow, sizeRow, opacityRow);
        return section(loc.getMenu("VirtualKeyboard"), content);
    }

    private Node buildFontSizeSection() {
        Label label = new Label(loc.getMenu("GUIFontSize") + ":");
        label.getStyleClass().add("gfv-prop-label");
        HBox row = new HBox(8, label, guiFontSizeCombo);
        row.setAlignment(Pos.CENTER_LEFT);
        return section(loc.getMenu("FontSize"), row);
    }

    private Node buildTooltipSection() {
        Label languageLabel = new Label(loc.getMenu("TooltipLanguage") + ":");
        languageLabel.getStyleClass().add("gfv-prop-label");
        HBox languageRow = new HBox(20, tooltipLanguageCombo);
        languageRow.setAlignment(Pos.CENTER_LEFT);
        languageRow.setPadding(new Insets(0, 0, 0, 8));

        Label timeoutLabel = new Label(loc.getMenu("TooltipTimeout") + ":");
        timeoutLabel.getStyleClass().add("gfv-prop-label");
        HBox timeoutRow = new HBox(8, timeoutLabel, tooltipTimeoutCombo);
        timeoutRow.setAlignment(Pos.CENTER_LEFT);

        return section(loc.getMenu("Tooltips"),
                new VBox(8, languageLabel, languageRow, timeoutRow));
    }

    private Node buildLanguageSection() {
        HBox row = new HBox(18, localizedDigitsCheck, localizedLabelsCheck);
        row.setAlignment(Pos.CENTER_LEFT);
        return section(loc.getMenu("Language"), row);
    }

    private static VBox section(String title, Node... content) {
        VBox box = new VBox(8);
        box.getStyleClass().add("gfv-settings-section");
        Label heading = new Label(title == null ? "" : title);
        heading.getStyleClass().add("gfv-prop-subtitle");
        box.getChildren().add(heading);
        box.getChildren().addAll(content);
        return box;
    }

    private static HBox radioRow(RadioButton... buttons) {
        HBox row = new HBox(18);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getChildren().addAll(buttons);
        return row;
    }

    private static Region spacer() {
        Region spacer = new Region();
        spacer.setMinWidth(12);
        return spacer;
    }

    // ------------------------------------------------------------------
    // 控件构建
    // ------------------------------------------------------------------

    private RadioButton createRadio(String text, Runnable onSelect) {
        RadioButton radio = new RadioButton(text == null ? "" : text);
        radio.getStyleClass().add("gfv-prop-radio");
        radio.setOnAction(event -> {
            if (refreshing || disposed || !radio.isSelected()) {
                return;
            }
            onSelect.run();
        });
        return radio;
    }

    private static void groupRadios(RadioButton... buttons) {
        ToggleGroup group = new ToggleGroup();
        for (RadioButton button : buttons) {
            button.setToggleGroup(group);
        }
    }

    private ComboBox<String> createKeyboardLanguageCombo() {
        ComboBox<String> combo = new ComboBox<>();
        combo.getStyleClass().add("gfv-prop-combo");
        combo.getItems().add(loc.getMenu("Default"));
        for (int i = 0; i < GfvKeyboardSettings.getLocaleCount(); i++) {
            combo.getItems().add(GfvKeyboardSettings.getLocaleDisplayName(i));
        }
        combo.setOnAction(event -> {
            if (refreshing || disposed) {
                return;
            }
            GfvKeyboardSettings settings = app.getGfvKeyboardSettings();
            if (settings == null) {
                return;
            }
            settings.setKeyboardLocale(combo.getSelectionModel().getSelectedIndex());
        });
        return combo;
    }

    private TextField createKeyboardSizeField() {
        TextField field = new TextField();
        field.setPrefColumnCount(3);
        field.setPrefWidth(60);
        field.getStyleClass().add("gfv-prop-input");
        field.setOnAction(event -> {
            if (!refreshing && !disposed) {
                commitKeyboardSize();
            }
        });
        return field;
    }

    private CheckBox createKeyboardAutoShowCheck() {
        CheckBox check = new CheckBox(loc.getMenu("ShowAutomatically"));
        check.getStyleClass().add("gfv-prop-checkbox");
        check.setOnAction(event -> {
            if (refreshing || disposed) {
                return;
            }
            GfvKeyboardSettings settings = app.getGfvKeyboardSettings();
            if (settings != null) {
                settings.setShowKeyboardOnStart(check.isSelected());
            }
        });
        return check;
    }

    private ComboBox<String> createGuiFontSizeCombo() {
        ComboBox<String> combo = new ComboBox<>();
        combo.getStyleClass().add("gfv-prop-combo");
        combo.setMaxWidth(Double.MAX_VALUE);
        combo.getItems().add(loc.getMenu("Default"));
        for (int i = 0; i < Util.menuFontSizesLength(); i++) {
            combo.getItems().add(loc.getPlain("Apt", String.valueOf(Util.menuFontSizes(i))));
        }
        combo.setOnAction(event -> {
            if (refreshing || disposed) {
                return;
            }
            int index = combo.getSelectionModel().getSelectedIndex();
            if (index == 0) {
                applyGuiFontSize(-1);
            } else if (index > 0 && index <= Util.menuFontSizesLength()) {
                applyGuiFontSize(Util.menuFontSizes(index - 1));
            }
        });
        return combo;
    }

    private ComboBox<String> createTooltipLanguageCombo() {
        ComboBox<String> combo = new ComboBox<>();
        combo.getStyleClass().add("gfv-prop-combo");
        combo.getItems().add(loc.getMenu("Default"));
        for (Language language : tooltipLanguages) {
            combo.getItems().add(language.name);
        }
        combo.setOnAction(event -> {
            if (refreshing || disposed) {
                return;
            }
            int index = combo.getSelectionModel().getSelectedIndex() - 1;
            if (index < 0 || index >= tooltipLanguages.length) {
                app.setTooltipLanguage(null);
            } else {
                app.setTooltipLanguage(tooltipLanguages[index].toLanguageTag());
            }
        });
        return combo;
    }

    private ComboBox<String> createTooltipTimeoutCombo() {
        ComboBox<String> combo = new ComboBox<>();
        combo.getStyleClass().add("gfv-prop-combo");
        combo.getItems().addAll(TOOLTIP_TIMEOUTS);
        combo.getItems().add(loc.getMenu("Off"));
        combo.setOnAction(event -> {
            if (refreshing || disposed) {
                return;
            }
            int index = combo.getSelectionModel().getSelectedIndex();
            if (index < 0) {
                return;
            }
            int seconds = index < TOOLTIP_TIMEOUTS.length
                    ? Integer.parseInt(TOOLTIP_TIMEOUTS[index]) : -1;
            app.setTooltipTimeout(seconds);
        });
        return combo;
    }

    private CheckBox createLocalizedDigitsCheck() {
        CheckBox check = new CheckBox(loc.getMenu("LocalizedDigits"));
        check.getStyleClass().add("gfv-prop-checkbox");
        check.setOnAction(event -> {
            if (refreshing || disposed) {
                return;
            }
            applyLocalizedDigits(check.isSelected());
        });
        return check;
    }

    private CheckBox createLocalizedLabelsCheck() {
        CheckBox check = new CheckBox(loc.getMenu("LocalizedLabels"));
        check.getStyleClass().add("gfv-prop-checkbox");
        check.setOnAction(event -> {
            if (refreshing || disposed) {
                return;
            }
            applyLocalizedLabels(check.isSelected());
        });
        return check;
    }

    // ------------------------------------------------------------------
    // 写回模型
    // ------------------------------------------------------------------

    private void applyAngleUnit(int unit) {
        Kernel kernel = app.getKernel();
        if (kernel == null || kernel.getAngleUnit() == unit) {
            return;
        }
        kernel.setAngleUnit(unit);
        kernel.updateConstruction(false);
        app.setUnsaved();
        updateAllDrawables();
    }

    private void applyCoordStyle(int style) {
        Kernel kernel = app.getKernel();
        if (kernel == null || kernel.getCoordStyle() == style) {
            return;
        }
        kernel.setCoordStyle(style);
        kernel.updateConstruction(false);
        app.setUnsaved();
        updateAllDrawables();
    }

    private void applyContinuity(boolean continuous) {
        Kernel kernel = app.getKernel();
        if (kernel == null || kernel.isContinuous() == continuous) {
            return;
        }
        kernel.setContinuous(continuous);
        kernel.updateConstruction(false);
        app.setUnsaved();
        updateAllDrawables();
    }

    private void applyPathRegion(boolean enabled) {
        Kernel kernel = app.getKernel();
        if (kernel == null) {
            return;
        }
        PathRegionHandling target = enabled ? PathRegionHandling.ON : PathRegionHandling.OFF;
        if (kernel.usePathAndRegionParameters == target) {
            return;
        }
        kernel.setUsePathAndRegionParameters(target);
        app.setUnsaved();
    }

    private void applyRightAngleStyle(int style) {
        if (currentRightAngleStyle() == style) {
            return;
        }
        app.setRightAngleStyle(style);
        app.setUnsaved();
        updateAllDrawables();
    }

    private void applyLocalizedDigits(boolean useLocalizedDigits) {
        Localization localization = app.getLocalization();
        if (localization.isUsingLocalizedDigits() == useLocalizedDigits) {
            return;
        }
        localization.setUseLocalizedDigits(useLocalizedDigits, app);
        finishLocalizationChange();
    }

    private void applyLocalizedLabels(boolean useLocalizedLabels) {
        Localization localization = app.getLocalization();
        if (localization.isUsingLocalizedLabels() == useLocalizedLabels) {
            return;
        }
        localization.setUseLocalizedLabels(useLocalizedLabels);
        Kernel kernel = app.getKernel();
        if (kernel != null) {
            kernel.updateConstruction(false);
        }
        app.setUnsaved();
        finishLocalizationChange();
    }

    private void finishLocalizationChange() {
        updateAllDrawables();
        GfvGuiManager gui = app.getGfvGuiManager();
        if (gui != null) {
            gui.updateMenubar();
            gui.updateStyleBar();
            if (gui.getAlgebraView() != null) {
                gui.getAlgebraView().refreshRows();
            }
        }
    }

    private void applyGuiFontSize(int size) {
        int currentRaw = app.getSettings().getFontSettings().getGuiFontSize();
        if (currentRaw == size) {
            return;
        }
        app.setGUIFontSize(size);
        app.setUnsaved();
        GfvGuiManager gui = app.getGfvGuiManager();
        if (gui != null) {
            gui.updateMenubar();
        }
    }

    // 解析并应用虚拟键盘宽高输入, 非法输入回退为当前设置值.
    private void commitKeyboardSize() {
        if (refreshing || disposed) {
            return;
        }
        GfvKeyboardSettings settings = app.getGfvKeyboardSettings();
        if (settings == null) {
            return;
        }
        boolean changed = false;
        try {
            int width = Integer.parseInt(keyboardWidthField.getText().trim());
            if (width > 0 && width != settings.getKeyboardWidth()) {
                settings.setKeyboardWidth(width);
                changed = true;
            }
        } catch (NumberFormatException e) {
            // 非法宽度回退到当前值.
        }
        keyboardWidthField.setText(String.valueOf(settings.getKeyboardWidth()));
        try {
            int height = Integer.parseInt(keyboardHeightField.getText().trim());
            if (height > 0 && height != settings.getKeyboardHeight()) {
                settings.setKeyboardHeight(height);
                changed = true;
            }
        } catch (NumberFormatException e) {
            // 非法高度回退到当前值.
        }
        keyboardHeightField.setText(String.valueOf(settings.getKeyboardHeight()));
        if (changed) {
            applyKeyboardSettings();
        }
    }

    private void applyKeyboardSettings() {
        GfvGuiManager gui = app.getGfvGuiManager();
        if (gui != null) {
            gui.applyKeyboardSettings();
        }
    }

    private void updateAllDrawables() {
        EuclidianView view1 = app.getEuclidianView1();
        if (view1 != null) {
            view1.updateAllDrawables(true);
        }
        if (app.hasEuclidianView2EitherShowingOrNot(1)) {
            EuclidianView view2 = app.getEuclidianView2(1);
            if (view2 != null) {
                view2.updateAllDrawables(true);
            }
        }
    }

    private int currentRightAngleStyle() {
        EuclidianView view1 = app.getEuclidianView1();
        return view1 == null ? app.rightAngleStyle : view1.getRightAngleStyle();
    }

    // ------------------------------------------------------------------
    // 选项索引映射与辅助
    // ------------------------------------------------------------------

    private int tooltipLanguageIndex() {
        Localization localization = app.getLocalization();
        if (!(localization instanceof LocalizationJre jre)) {
            return 0;
        }
        Language current = jre.getTooltipLanguage();
        if (current == null) {
            return 0;
        }
        for (int i = 0; i < tooltipLanguages.length; i++) {
            if (tooltipLanguages[i] == current) {
                return i + 1;
            }
        }
        return 0;
    }

    private static int tooltipTimeoutIndex(int timeoutSeconds) {
        for (int i = 0; i < TOOLTIP_TIMEOUTS.length; i++) {
            if (Integer.parseInt(TOOLTIP_TIMEOUTS[i]) == timeoutSeconds) {
                return i;
            }
        }
        return TOOLTIP_TIMEOUTS.length;
    }

    private static int guiFontSizeIndex(int rawFontSize) {
        if (rawFontSize < 0) {
            return 0;
        }
        int length = Util.menuFontSizesLength();
        for (int i = 0; i < length; i++) {
            if (Util.menuFontSizes(i) >= rawFontSize) {
                return i + 1;
            }
        }
        return length;
    }

    private static void selectComboIndex(ComboBox<String> combo, int index) {
        if (index >= 0 && index < combo.getItems().size()) {
            combo.getSelectionModel().select(index);
        } else {
            combo.getSelectionModel().clearSelection();
        }
    }

    // ------------------------------------------------------------------
    // 供同包测试检查控件状态
    // ------------------------------------------------------------------

    RadioButton getAngleDegreeRadio() {
        return angleDegreeRadio;
    }

    RadioButton getAngleRadianRadio() {
        return angleRadianRadio;
    }

    RadioButton getAngleDmsRadio() {
        return angleDmsRadio;
    }

    RadioButton getRightAngleNoneRadio() {
        return rightAngleNoneRadio;
    }

    RadioButton getRightAngleSquareRadio() {
        return rightAngleSquareRadio;
    }

    RadioButton getRightAngleDotRadio() {
        return rightAngleDotRadio;
    }

    RadioButton getRightAngleLRadio() {
        return rightAngleLRadio;
    }

    RadioButton getCoordinatesDefaultRadio() {
        return coordinatesDefaultRadio;
    }

    RadioButton getCoordinatesAustrianRadio() {
        return coordinatesAustrianRadio;
    }

    RadioButton getCoordinatesFrenchRadio() {
        return coordinatesFrenchRadio;
    }

    RadioButton getContinuityOnRadio() {
        return continuityOnRadio;
    }

    RadioButton getContinuityOffRadio() {
        return continuityOffRadio;
    }

    RadioButton getPathRegionOnRadio() {
        return pathRegionOnRadio;
    }

    RadioButton getPathRegionOffRadio() {
        return pathRegionOffRadio;
    }

    ComboBox<String> getKeyboardLanguageCombo() {
        return keyboardLanguageCombo;
    }

    TextField getKeyboardWidthField() {
        return keyboardWidthField;
    }

    TextField getKeyboardHeightField() {
        return keyboardHeightField;
    }

    CheckBox getKeyboardAutoShowCheck() {
        return keyboardAutoShowCheck;
    }

    Slider getKeyboardOpacitySlider() {
        return keyboardOpacitySlider;
    }

    ComboBox<String> getGuiFontSizeCombo() {
        return guiFontSizeCombo;
    }

    ComboBox<String> getTooltipLanguageCombo() {
        return tooltipLanguageCombo;
    }

    ComboBox<String> getTooltipTimeoutCombo() {
        return tooltipTimeoutCombo;
    }

    CheckBox getLocalizedDigitsCheck() {
        return localizedDigitsCheck;
    }

    CheckBox getLocalizedLabelsCheck() {
        return localizedLabelsCheck;
    }
}
