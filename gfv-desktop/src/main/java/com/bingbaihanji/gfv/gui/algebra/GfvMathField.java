package com.bingbaihanji.gfv.gui.algebra;

import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;

import com.bingbaihanji.geo.common.awt.AwtFactory;
import com.bingbaihanji.geo.common.awt.GColor;
import com.bingbaihanji.geo.common.util.SyntaxAdapterImpl;
import com.bingbaihanji.geo.common.util.debug.Log;
import com.bingbaihanji.geo.editor.share.catalog.TemplateCatalog;
import com.bingbaihanji.geo.editor.share.editor.MathField;
import com.bingbaihanji.geo.editor.share.editor.MathFieldAsync;
import com.bingbaihanji.geo.editor.share.editor.MathFieldInternal;
import com.bingbaihanji.geo.editor.share.editor.MathFieldInternalListener;
import com.bingbaihanji.geo.editor.share.event.ClickListener;
import com.bingbaihanji.geo.editor.share.event.FocusListener;
import com.bingbaihanji.geo.editor.share.event.KeyEvent;
import com.bingbaihanji.geo.editor.share.event.KeyListener;
import com.bingbaihanji.geo.editor.share.tree.Formula;
import com.bingbaihanji.geo.editor.share.util.JavaKeyCodes;
import com.bingbaihanji.geo.javafx.awt.FxAwtFactory;
import com.bingbaihanji.gfv.GfvApp;
import com.himamis.retex.renderer.javafx.FactoryProviderJavaFx;
import com.himamis.retex.renderer.javafx.graphics.ImageFx;
import com.himamis.retex.renderer.share.CursorBox;
import com.himamis.retex.renderer.share.SelectionBox;
import com.himamis.retex.renderer.share.TeXFont;
import com.himamis.retex.renderer.share.TeXIcon;
import com.himamis.retex.renderer.share.platform.FactoryProvider;
import com.himamis.retex.renderer.share.platform.graphics.Graphics2DInterface;
import com.himamis.retex.renderer.share.platform.graphics.HasForegroundColor;
import com.himamis.retex.renderer.share.platform.graphics.Image;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.WritableImage;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.util.Duration;

/**
 * 基于 geo-editor-base 与 JavaFX retex 渲染的公式输入控件.
 * <p>
 * 复用 {@link MathFieldInternal} 的编辑状态与快捷键逻辑, 通过内部 {@link Canvas} 绘制公式与光标,
 * 并将 JavaFX 键盘, 鼠标, 焦点事件适配为 geo-editor 事件.
 */
public class GfvMathField extends Pane implements MathField, MathFieldAsync {

    /** 与桌面端一致的公式模板目录. */
    public static final TemplateCatalog CATALOG = createCatalog();

    private static final double DEFAULT_FONT_SIZE = 16.0;
    private static final double MIN_FIELD_SIZE = 1.0;
    private static final long BLINK_INTERVAL_MILLIS = 500L;

    private final Canvas canvas = new Canvas(MIN_FIELD_SIZE, MIN_FIELD_SIZE);
    private final FieldInternal internal;
    private final Timeline blinkTimeline;

    private TeXIcon icon;
    private GColor foregroundColor = GColor.BLACK;
    private FocusListener focusListener;
    private ClickListener clickListener;
    private KeyListener keyListener;
    private double scrollX;

    /**
     * 创建公式输入控件.
     *
     * @param app GFV 应用对象, 可为 null 以便离线测试
     */
    public GfvMathField(GfvApp app) {
        this(app, resolveFontSize(app));
    }

    /**
     * 创建指定字号的公式输入控件.
     *
     * @param app GFV 应用对象, 可为 null 以便离线测试
     * @param fontSize 公式字号
     */
    GfvMathField(GfvApp app, double fontSize) {
        ensureRenderingBackend();
        SelectionBox.setTouchSelection(false);
        CursorBox.setBlink(true);
        getStyleClass().add("gfv-math-field");
        setFocusTraversable(true);
        setPickOnBounds(true);
        setMinSize(0, 0);
        setMaxWidth(Double.MAX_VALUE);
        canvas.setMouseTransparent(true);
        getChildren().add(canvas);

        internal = new FieldInternal(this);
        if (app != null && app.getKernel() != null) {
            internal.setSyntaxAdapter(new SyntaxAdapterImpl(app.getKernel()));
        }
        internal.setSelectionMode(true);
        internal.setSize(fontSize);
        internal.setType(TeXFont.SANSSERIF);
        internal.setFormula(new Formula(CATALOG));

        blinkTimeline = new Timeline(new KeyFrame(Duration.millis(BLINK_INTERVAL_MILLIS), event -> {
            CursorBox.toggleBlink();
            repaint();
        }));
        blinkTimeline.setCycleCount(Timeline.INDEFINITE);
        installJavaFxHandlers();
    }

    private static TemplateCatalog createCatalog() {
        TemplateCatalog catalog = new TemplateCatalog();
        catalog.enableSubstitutions();
        catalog.setForceBracketAfterFunction(true);
        return catalog;
    }

    private static double resolveFontSize(GfvApp app) {
        if (app == null) {
            return DEFAULT_FONT_SIZE;
        }
        return Math.max(12.0, app.getFontSize() + 2.0);
    }

    private static void ensureRenderingBackend() {
        if (FactoryProvider.getInstance() == null) {
            FactoryProvider.setInstance(new FactoryProviderJavaFx());
        }
        AwtFactory.setPrototypeIfNull(new FxAwtFactory());
    }

    private void installJavaFxHandlers() {
        focusedProperty().addListener((obs, oldValue, newValue) -> {
            boolean focused = Boolean.TRUE.equals(newValue);
            if (focused) {
                CursorBox.setBlink(true);
                blinkTimeline.playFromStart();
                dispatchFocusGained();
            } else {
                blinkTimeline.stop();
                CursorBox.setBlink(true);
                dispatchFocusLost();
            }
        });
        setOnKeyPressed(this::handleKeyPressed);
        setOnKeyTyped(this::handleKeyTyped);
        setOnKeyReleased(this::handleKeyReleased);
        setOnMousePressed(event -> {
            if (event.getButton() != MouseButton.PRIMARY) {
                return;
            }
            requestFocus();
            if (clickListener != null) {
                clickListener.onPointerDown(toIconX(event.getX()), toIconY(event.getY()));
            }
            event.consume();
        });
        setOnMouseDragged(event -> {
            if (event.getButton() != MouseButton.PRIMARY) {
                return;
            }
            if (clickListener != null) {
                clickListener.onPointerMove(toIconX(event.getX()), toIconY(event.getY()));
            }
            event.consume();
        });
        setOnMouseReleased(event -> {
            if (event.getButton() != MouseButton.PRIMARY) {
                return;
            }
            if (clickListener != null) {
                clickListener.onPointerUp(toIconX(event.getX()), toIconY(event.getY()));
            }
            event.consume();
        });
        setOnMouseMoved(event -> {
            if (clickListener != null) {
                clickListener.onHover(toIconX(event.getX()), toIconY(event.getY()));
            }
        });
        setOnMouseExited(event -> {
            if (clickListener != null) {
                clickListener.onHoverEnd();
            }
        });
        setOnScroll(event -> {
            if (clickListener != null) {
                clickListener.onScroll(
                        (int) Math.round(event.getDeltaX()),
                        (int) Math.round(event.getDeltaY()));
                event.consume();
            }
        });
    }

    private void dispatchFocusGained() {
        FocusListener listener = focusListener;
        if (listener == null) {
            return;
        }
        try {
            listener.onFocusGained();
        } catch (RuntimeException error) {
            Log.debug(error);
        }
    }

    private void dispatchFocusLost() {
        FocusListener listener = focusListener;
        if (listener == null) {
            return;
        }
        try {
            listener.onFocusLost();
        } catch (RuntimeException error) {
            Log.debug(error);
        }
    }

    private void handleKeyPressed(javafx.scene.input.KeyEvent event) {
        KeyListener listener = keyListener;
        if (listener == null) {
            return;
        }
        try {
            if (listener.onKeyPressed(GfvMathFieldAdapters.fromKeyPressed(event))) {
                event.consume();
            }
        } catch (RuntimeException error) {
            Log.debug(error);
        }
    }

    private void handleKeyTyped(javafx.scene.input.KeyEvent event) {
        if (!GfvMathFieldAdapters.isTypedCharacter(event)) {
            return;
        }
        KeyListener listener = keyListener;
        if (listener == null) {
            return;
        }
        try {
            if (listener.onKeyTyped(GfvMathFieldAdapters.fromKeyTyped(event))) {
                event.consume();
            }
        } catch (RuntimeException error) {
            Log.debug(error);
        }
    }

    private void handleKeyReleased(javafx.scene.input.KeyEvent event) {
        KeyListener listener = keyListener;
        if (listener == null) {
            return;
        }
        try {
            listener.onKeyReleased(GfvMathFieldAdapters.fromKeyReleased(event));
        } catch (RuntimeException error) {
            Log.debug(error);
        }
    }

    private int toIconX(double eventX) {
        return (int) Math.round(eventX - snappedLeftInset() + scrollX);
    }

    private int toIconY(double eventY) {
        return (int) Math.round(eventY - snappedTopInset());
    }

    @Override
    protected double computePrefWidth(double height) {
        double iconWidth = icon == null ? MIN_FIELD_SIZE : Math.max(MIN_FIELD_SIZE, icon.getIconWidth());
        double minimumWidth = getMinWidth();
        double contentWidth = minimumWidth > 0 && Double.isFinite(minimumWidth)
                ? Math.max(iconWidth, minimumWidth)
                : iconWidth;
        return contentWidth + snappedLeftInset() + snappedRightInset();
    }

    @Override
    protected double computePrefHeight(double width) {
        double iconHeight = icon == null ? MIN_FIELD_SIZE : Math.max(MIN_FIELD_SIZE, icon.getIconHeight());
        return iconHeight + snappedTopInset() + snappedBottomInset();
    }

    @Override
    protected void layoutChildren() {
        Insets insets = getInsets();
        double contentWidth = Math.max(
                MIN_FIELD_SIZE, getWidth() - insets.getLeft() - insets.getRight());
        double contentHeight = Math.max(
                MIN_FIELD_SIZE, getHeight() - insets.getTop() - insets.getBottom());
        if (canvas.getWidth() != contentWidth) {
            canvas.setWidth(contentWidth);
        }
        if (canvas.getHeight() != contentHeight) {
            canvas.setHeight(contentHeight);
        }
        if (canvas.getLayoutX() != insets.getLeft() || canvas.getLayoutY() != insets.getTop()) {
            canvas.relocate(insets.getLeft(), insets.getTop());
        }
        paintOnFx();
    }

    @Override
    public void setTeXIcon(TeXIcon icon) {
        this.icon = icon;
        runOnFx(this::applyIconLayout);
    }

    private void applyIconLayout() {
        TeXIcon currentIcon = icon;
        double width = currentIcon == null
                ? MIN_FIELD_SIZE
                : Math.max(MIN_FIELD_SIZE, currentIcon.getIconWidth());
        double height = currentIcon == null
                ? MIN_FIELD_SIZE
                : Math.max(MIN_FIELD_SIZE, currentIcon.getIconHeight());
        if (canvas.getWidth() != width) {
            canvas.setWidth(width);
        }
        if (canvas.getHeight() != height) {
            canvas.setHeight(height);
        }
        double minimumWidth = getMinWidth();
        double contentWidth = minimumWidth > 0 && Double.isFinite(minimumWidth)
                ? Math.max(width, minimumWidth)
                : width;
        double preferredWidth = contentWidth + snappedLeftInset() + snappedRightInset();
        double preferredHeight = height + snappedTopInset() + snappedBottomInset();
        if (getPrefWidth() != preferredWidth) {
            setPrefWidth(preferredWidth);
        }
        if (getPrefHeight() != preferredHeight) {
            setPrefHeight(preferredHeight);
        }
        requestLayout();
        paintOnFx();
    }

    private void paintOnFx() {
        GraphicsContext graphicsContext = canvas.getGraphicsContext2D();
        double width = canvas.getWidth();
        double height = canvas.getHeight();
        graphicsContext.clearRect(0, 0, width, height);
        TeXIcon currentIcon = icon;
        if (currentIcon == null) {
            return;
        }
        int pixelWidth = Math.max(1, (int) Math.ceil(width));
        int pixelHeight = Math.max(1, (int) Math.ceil(height));
        ImageFx image = new ImageFx(pixelWidth, pixelHeight, Image.TYPE_INT_ARGB);
        Graphics2DInterface graphics = image.createGraphics2D();
        double offsetX = -scrollX;
        try {
            HasForegroundColor foreground = () -> foregroundColor;
            currentIcon.paintIcon(foreground, graphics, offsetX, 0);
            currentIcon.paintCursor(graphics, 0, offsetX);
        } finally {
            graphics.dispose();
        }
        WritableImage snapshot = image.flushAndSnapshotOnFx();
        if (snapshot != null) {
            graphicsContext.drawImage(snapshot, 0, 0);
        }
    }

    @Override
    public void repaint() {
        if (Platform.isFxApplicationThread()) {
            paintOnFx();
        } else {
            runOnFx(this::repaint);
        }
    }

    private static void runOnFx(Runnable action) {
        if (Platform.isFxApplicationThread()) {
            action.run();
            return;
        }
        try {
            Platform.runLater(action);
        } catch (IllegalStateException error) {
            Log.debug(error);
        }
    }

    /**
     * @return 当前公式图标
     */
    public TeXIcon getIcon() {
        return icon;
    }

    /**
     * @return 供测试检查渲染结果的画布
     */
    Canvas getCanvas() {
        return canvas;
    }

    /**
     * 设置前景颜色.
     *
     * @param color GColor 颜色
     */
    public void setForegroundColor(GColor color) {
        foregroundColor = color == null ? GColor.BLACK : color;
        repaint();
    }

    /**
     * 设置前景颜色.
     *
     * @param color JavaFX 颜色
     */
    public void setForegroundColor(Color color) {
        if (color == null) {
            setForegroundColor(GColor.BLACK);
            return;
        }
        int red = (int) Math.round(color.getRed() * 255.0);
        int green = (int) Math.round(color.getGreen() * 255.0);
        int blue = (int) Math.round(color.getBlue() * 255.0);
        int alpha = (int) Math.round(color.getOpacity() * 255.0);
        setForegroundColor(GColor.newColor(red, green, blue, alpha));
    }

    /**
     * @return 当前前景颜色
     */
    public GColor getForegroundColor() {
        return foregroundColor;
    }

    /**
     * @return 当前公式的 GeoGebra 语法文本
     */
    public String getText() {
        return internal.getText();
    }

    /**
     * 设置公式文本: 先按数学公式解析, 失败时降级为线性纯文本以保证原文本可编辑.
     *
     * @param text 公式文本
     */
    public void setText(String text) {
        String value = text == null ? "" : text;
        internal.setPlainTextMode(false);
        internal.parse("");
        if (value.isEmpty()) {
            return;
        }
        internal.parse(value);
        String serialized = internal.getText();
        if (serialized == null || serialized.isEmpty()) {
            internal.setPlainText(value);
        }
    }

    @Override
    public void parse(String str) {
        setText(str);
    }

    /**
     * 向当前光标位置插入文本或命令片段.
     *
     * @param text 待插入文本
     */
    public void insertString(String text) {
        if (text == null || text.isEmpty()) {
            return;
        }
        internal.insertString(text);
    }

    /**
     * 删除光标前一个字符或当前选区.
     */
    public void deleteBackward() {
        if (internal.isReadOnly()) {
            return;
        }
        internal.onKeyPressed(new KeyEvent(
                JavaKeyCodes.VK_BACK_SPACE, 0, '\0', KeyEvent.KeyboardType.INTERNAL));
    }

    /**
     * 触发回车提交事件.
     */
    public void submit() {
        internal.onKeyPressed(new KeyEvent(
                JavaKeyCodes.VK_ENTER, 0, '\0', KeyEvent.KeyboardType.INTERNAL));
    }

    /**
     * 清空公式内容.
     */
    public void clear() {
        setText("");
    }

    /**
     * 左右移动光标.
     *
     * @param delta 负数向左, 正数向右
     */
    public void moveCaret(int delta) {
        if (delta == 0) {
            return;
        }
        int keyCode = delta < 0 ? JavaKeyCodes.VK_LEFT : JavaKeyCodes.VK_RIGHT;
        int steps = Math.abs(delta);
        boolean moved = false;
        for (int i = 0; i < steps; i++) {
            KeyEvent event = new KeyEvent(keyCode, 0, '\0', KeyEvent.KeyboardType.INTERNAL);
            if (!internal.getKeyListener().onKeyPressed(event, internal.getEditorState())) {
                break;
            }
            moved = true;
        }
        if (moved) {
            internal.update();
        }
    }

    /**
     * 全选当前公式内容.
     */
    public void selectAll() {
        internal.getEditorState().selectAll();
        internal.update();
    }

    @Override
    public MathFieldInternal getInternal() {
        return internal;
    }

    @Override
    public TemplateCatalog getCatalog() {
        return CATALOG;
    }

    @Override
    public void setFocusListener(FocusListener focusListener) {
        this.focusListener = focusListener;
    }

    @Override
    public void setClickListener(ClickListener clickListener) {
        this.clickListener = clickListener;
    }

    @Override
    public void setKeyListener(KeyListener keyListener) {
        this.keyListener = keyListener;
    }

    @Override
    public boolean showKeyboard() {
        return false;
    }

    @Override
    public void showCopyPasteButtons() {
        // 桌面端无需移动端复制粘贴按钮
    }

    @Override
    public void hideCopyPasteButtons() {
        // 桌面端无需移动端复制粘贴按钮
    }

    @Override
    public void requestViewFocus() {
        runOnFx(this::requestFocus);
    }

    @Override
    public void requestViewFocus(Runnable callback) {
        runOnFx(() -> {
            requestFocus();
            if (callback != null) {
                callback.run();
            }
        });
    }

    @Override
    public boolean hasParent() {
        return getParent() != null;
    }

    @Override
    public boolean hasFocus() {
        return isFocused();
    }

    @Override
    public void scroll(int dx, int dy) {
        double iconWidth = icon == null ? 0 : icon.getIconWidth();
        double maxScroll = Math.max(0, iconWidth - canvas.getWidth());
        double next = Math.max(0, Math.min(maxScroll, scrollX + dx));
        if (next != scrollX) {
            scrollX = next;
            repaint();
        }
    }

    @Override
    public void fireInputChangedEvent() {
        internal.fireInputChanged();
    }

    @Override
    public void paste() {
        runOnFx(() -> {
            Clipboard clipboard = Clipboard.getSystemClipboard();
            if (clipboard == null || !clipboard.hasString()) {
                return;
            }
            String text = clipboard.getString();
            if (text == null || text.isEmpty()) {
                return;
            }
            internal.convertAndInsert(text);
        });
    }

    @Override
    public void copy() {
        runOnFx(() -> {
            String text = internal.copy();
            if (text == null || text.isEmpty()) {
                return;
            }
            ClipboardContent content = new ClipboardContent();
            content.putString(text);
            Clipboard.getSystemClipboard().setContent(content);
        });
    }

    @Override
    public boolean useCustomPaste() {
        return false;
    }

    /**
     * 扩展内部编辑器: 独立维护内部监听器集合, 由 JavaFX 控件统一触发变更事件.
     */
    private static final class FieldInternal extends MathFieldInternal {

        private final Set<MathFieldInternalListener> internalListeners = new CopyOnWriteArraySet<>();

        FieldInternal(MathField mathField) {
            super(mathField);
        }

        @Override
        public void registerMathFieldInternalListener(MathFieldInternalListener listener) {
            if (listener != null) {
                internalListeners.add(listener);
            }
        }

        @Override
        public void unregisterMathFieldInternalListener(MathFieldInternalListener listener) {
            if (listener != null) {
                internalListeners.remove(listener);
            }
        }

        void fireInputChanged() {
            for (MathFieldInternalListener listener : internalListeners) {
                listener.inputChanged(this);
            }
        }
    }
}
