package com.bingbaihanji.gfv.main;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import com.bingbaihanji.geo.common.awt.GPoint;
import com.bingbaihanji.geo.common.euclidian.EuclidianConstants;
import com.bingbaihanji.geo.common.euclidian.EuclidianView;
import com.bingbaihanji.geo.common.kernel.StringTemplate;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.main.App;
import com.bingbaihanji.geo.common.main.GlobalKeyDispatcher;
import com.bingbaihanji.geo.common.util.CopyPaste;
import com.bingbaihanji.geo.editor.share.util.JavaKeyCodes;
import com.bingbaihanji.geo.editor.share.util.KeyCodes;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.euclidian.EuclidianViewFx;
import com.bingbaihanji.gfv.gui.GfvGuiManager;
import com.bingbaihanji.gfv.gui.algebra.GfvMathField;

import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.TextInputControl;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;

/**
 * GFV 全局快捷键分发器（对照 GeoGebra desktop 的 GlobalKeyDispatcherD 移植）。
 * <p>
 * 在 Scene 上监听按键并转换为编辑器 {@link KeyCodes}，委托公共 {@link GlobalKeyDispatcher}
 * 实现与桌面版一致的 ESC/Enter/Tab/F 键、Ctrl 快捷键、选中对象方向键移动等行为。
 */
public class GfvKeyDispatcher extends GlobalKeyDispatcher {

    private final GfvApp app;
    private final GfvGuiManager gui;
    private final Runnable closeWindowAction;
    private Scene scene;
    private boolean newWindowAllowed = true;

    public GfvKeyDispatcher(GfvApp app, GfvGuiManager gui) {
        this(app, gui, () -> {
            if (gui != null) {
                gui.exitApplication();
            }
        });
    }

    /**
     * 构造快捷键分发器并指定关闭当前窗口的动作.
     *
     * @param app 应用
     * @param gui GUI 管理器
     * @param closeWindowAction 关闭当前窗口的动作
     */
    GfvKeyDispatcher(GfvApp app, GfvGuiManager gui, Runnable closeWindowAction) {
        super(app);
        this.app = app;
        this.gui = gui;
        if (closeWindowAction == null) {
            this.closeWindowAction = () -> { };
        } else {
            this.closeWindowAction = closeWindowAction;
        }
    }

    public void install(Scene scene) {
        this.scene = scene;
        scene.addEventFilter(KeyEvent.KEY_PRESSED, this::onKeyPressed);
        scene.addEventFilter(KeyEvent.KEY_TYPED, this::onKeyTyped);
        scene.addEventFilter(KeyEvent.KEY_RELEASED, this::onKeyReleased);
    }

    private boolean onKeyPressed(KeyEvent event) {
        Node focus = scene == null ? null : scene.getFocusOwner();
        if (focus instanceof GfvMathField mathField) {
            // 公式编辑器优先处理编辑快捷键, 其余按键交给 MathField 内部处理
            if (handleMathFieldShortcut(event, mathField)) {
                return true;
            }
            return false;
        }
        if (focus instanceof TextInputControl textInput) {
            // 文本输入控件优先处理编辑快捷键, 阻止菜单 Accelerator 抢占 Ctrl+C/V/X/A/Z/Y/Delete
            if (handleTextInputShortcut(event, textInput)) {
                return true;
            }
            return false;
        }
        // 作图过程表自行解释方向键和首尾导航, 不让全局快捷键移动绘图区对象.
        if (focus != null && focus.getStyleClass().contains("gfv-consprot-table")
                && !event.isShortcutDown() && !event.isAltDown() && !event.isShiftDown()) {
            return false;
        }
        if (event.getCode() == KeyCode.F10 && event.isShiftDown()
                || event.getCode() == KeyCode.CONTEXT_MENU) {
            showContextMenu();
            event.consume();
            return true;
        }
        KeyCodes key = map(event.getCode());
        if (key == KeyCodes.UNKNOWN) {
            return false;
        }
        boolean shift = event.isShiftDown();
        boolean ctrl = event.isControlDown() || event.isMetaDown();
        boolean alt = event.isAltDown();
        boolean fromEV = isFromEuclidianView(focus);
        // 窗口关闭快捷键优先处理: 只关闭当前窗口, 不落入公共层的 exitAll
        if (handleWindowCloseShortcut(key, shift, ctrl, alt)) {
            event.consume();
            return true;
        }
        // 纯 F4 不进入公共快捷键处理, 避免无端触发退出全部窗口
        if (key == KeyCodes.F4 && !shift && !ctrl && !alt) {
            return false;
        }
        // 跳过公共层的网页导出和复制 HTML 快捷键, 保留标准视图操作.
        if (ctrl && shift && (key == KeyCodes.W || key == KeyCodes.M)) {
            return false;
        }
        if (ctrl && !alt && key == KeyCodes.E) {
            gui.showPropertiesForSelection();
            event.consume();
            return true;
        }
        if (handleGeneralKeys(key, shift, ctrl, alt, false, fromEV)) {
            event.consume();
            return true;
        }
        if (fromEV || isInAlgebraView(focus)) {
            ArrayList<GeoElement> selected = selection.getSelectedGeos();
            if (handleSelectedGeosKeys(key, selected, shift, ctrl, alt, false)) {
                event.consume();
                return true;
            }
        }
        return false;
    }

    // 处理关闭当前窗口的窗口级快捷键, 避免进入公共层的退出全部窗口逻辑
    private boolean handleWindowCloseShortcut(KeyCodes key, boolean shift, boolean ctrl, boolean alt) {
        if (!isWindowCloseShortcut(key, shift, ctrl, alt)) {
            return false;
        }
        closeWindowAction.run();
        return true;
    }

    /**
     * 判断按键组合是否为关闭当前窗口快捷键.
     * <p>
     * Ctrl/Cmd+W (无 Shift/Alt), Alt+F4 (无 Ctrl/Shift); Ctrl+F4 在公共层会退出全部窗口,
     * GFV 同样只关闭当前窗口.
     *
     * @param key 编辑器键码
     * @param shift 是否按下 Shift
     * @param ctrl 是否按下 Ctrl 或 Meta
     * @param alt 是否按下 Alt
     * @return 是关闭当前窗口快捷键返回 true
     */
    static boolean isWindowCloseShortcut(KeyCodes key, boolean shift, boolean ctrl, boolean alt) {
        if (key == KeyCodes.W) {
            return ctrl && !shift && !alt;
        }
        if (key == KeyCodes.F4) {
            return !shift && ((alt && !ctrl) || (ctrl && !alt));
        }
        return false;
    }

    // 处理 MathField 内的编辑快捷键, 避免菜单 Accelerator 抢占复制/剪切/粘贴/全选/删除
    private boolean handleMathFieldShortcut(KeyEvent event, GfvMathField mathField) {
        KeyCode code = event.getCode();
        boolean ctrl = event.isControlDown() || event.isMetaDown();
        boolean alt = event.isAltDown();
        if (ctrl && !alt) {
            switch (code) {
                case C:
                    mathField.copy();
                    event.consume();
                    return true;
                case V:
                    mathField.paste();
                    event.consume();
                    return true;
                case A:
                    mathField.selectAll();
                    event.consume();
                    return true;
                case X:
                    mathField.getInternal().onKeyPressed(
                            new com.bingbaihanji.geo.editor.share.event.KeyEvent(
                                    JavaKeyCodes.VK_X,
                                    com.bingbaihanji.geo.editor.share.event.KeyEvent.CTRL_MASK,
                                    '\0', com.bingbaihanji.geo.editor.share.event.KeyEvent
                                            .KeyboardType.EXTERNAL));
                    event.consume();
                    return true;
                default:
                    break;
            }
        }
        if (!ctrl && !alt && code == KeyCode.DELETE) {
            mathField.getInternal().onKeyPressed(
                    new com.bingbaihanji.geo.editor.share.event.KeyEvent(
                            JavaKeyCodes.VK_DELETE, 0, '\0',
                            com.bingbaihanji.geo.editor.share.event.KeyEvent.KeyboardType.EXTERNAL));
            event.consume();
            return true;
        }
        return false;
    }

    // 处理文本输入控件内的编辑快捷键 (复制/剪切/粘贴/全选/撤销/重做/删除)
    private boolean handleTextInputShortcut(KeyEvent event, TextInputControl text) {
        KeyCode code = event.getCode();
        boolean ctrl = event.isControlDown() || event.isMetaDown();
        boolean alt = event.isAltDown();
        boolean editable = text.isEditable();
        if (ctrl && !alt) {
            boolean shift = event.isShiftDown();
            switch (code) {
                case C:
                    text.copy();
                    event.consume();
                    return true;
                case X:
                    if (editable) {
                        text.cut();
                    }
                    event.consume();
                    return true;
                case V:
                    if (editable) {
                        text.paste();
                    }
                    event.consume();
                    return true;
                case A:
                    text.selectAll();
                    event.consume();
                    return true;
                case Z:
                    if (editable) {
                        if (shift) {
                            text.redo();
                        } else {
                            text.undo();
                        }
                    }
                    event.consume();
                    return true;
                case Y:
                    if (editable && !shift) {
                        text.redo();
                    }
                    event.consume();
                    return true;
                default:
                    break;
            }
        }
        if (!ctrl && !alt && code == KeyCode.DELETE && editable) {
            if (text.getSelection().getLength() > 0) {
                text.replaceSelection("");
            } else {
                int caret = text.getCaretPosition();
                if (caret < text.getLength()) {
                    text.deleteText(caret, caret + 1);
                }
            }
            event.consume();
            return true;
        }
        return false;
    }

    private void onKeyTyped(KeyEvent event) {
        Node focus = scene == null ? null : scene.getFocusOwner();
        if (focus instanceof TextInputControl || focus instanceof GfvMathField
                || event.isControlDown() || event.isAltDown()
                || event.isMetaDown()) {
            return;
        }
        String ch = event.getCharacter();
        if (ch != null && ch.length() == 1) {
            keyPressedOnGeo(ch.charAt(0));
        }
    }

    private void onKeyReleased(KeyEvent event) {
        newWindowAllowed = true;
    }

    private boolean isFromEuclidianView(Node focus) {
        return app.getEuclidianView1() instanceof EuclidianViewFx
                && focus == ((EuclidianViewFx) app.getEuclidianView1()).getCanvas();
    }

    private boolean isInAlgebraView(Node focus) {
        Node algebra = gui.getAlgebraView();
        if (algebra == null || focus == null) {
            return false;
        }
        Node current = focus;
        while (current != null) {
            if (current == algebra) {
                return true;
            }
            current = current.getParent();
        }
        return false;
    }

    private void showContextMenu() {
        EuclidianView view = app.getActiveEuclidianView();
        ArrayList<GeoElement> selected = selection.getSelectedGeos();
        if (selected != null && !selected.isEmpty()) {
            gui.showPopupMenu(selected, view, new GPoint(0, 0));
        } else {
            gui.showDrawingPadPopup(view, new GPoint(0, 0));
        }
    }

    // ------------------------------------------------------------------
    // GlobalKeyDispatcher 钩子
    // ------------------------------------------------------------------

    @Override
    protected boolean handleCtrlKey(
            KeyCodes key, boolean isShiftDown, boolean fromSpreadsheet, boolean fromEuclidianView) {
        return handleCtrlKeys(key, isShiftDown, fromSpreadsheet, fromEuclidianView);
    }

    @Override
    protected boolean handleEnter() {
        if (super.handleEnter()) {
            return true;
        }
        if (app.isUsingFullGui() && app.getGuiManager().noMenusOpen()) {
            if (app.showAlgebraInput() && gui.getAlgebraInput() != null
                    && !gui.getAlgebraInput().hasFieldFocus()) {
                gui.getAlgebraInput().requestFocus();
                return true;
            }
        }
        return false;
    }

    @Override
    protected boolean handleTabDesktop(boolean isControlDown, boolean isShiftDown) {
        EuclidianView ev = app.getActiveEuclidianView();
        ev.closeDropdowns();
        if (isControlDown && app.isUsingFullGui()) {
            // M2 单视图：仅在代数区/绘图区之间切换焦点
            if (isFromEuclidianView(scene == null ? null : scene.getFocusOwner())) {
                gui.getAlgebraView().requestFocus();
            } else {
                ev.requestFocus();
            }
            return true;
        }
        Node focus = scene == null ? null : scene.getFocusOwner();
        boolean useTab = (focus == null || isFromEuclidianView(focus) || isInAlgebraView(focus));
        if (useTab) {
            if (isShiftDown) {
                selection.selectPreviousGeo();
            } else {
                selection.selectNextGeo();
            }
            return true;
        }
        return false;
    }

    @Override
    protected void handleCopyCut(boolean cut) {
        Node focus = scene == null ? null : scene.getFocusOwner();
        if (focus instanceof TextInputControl || focus instanceof GfvMathField) {
            return;
        }
        CopyPaste.handleCutCopy(app, cut);
    }

    @Override
    protected void handleCtrlV() {
        Node focus = scene == null ? null : scene.getFocusOwner();
        if (focus instanceof TextInputControl || focus instanceof GfvMathField) {
            return;
        }
        app.setWaitCursor();
        app.getCopyPaste().pasteFromXML(app);
        app.setDefaultCursor();
    }

    @Override
    protected boolean handleCtrlShiftN(boolean isAltDown) {
        return false;
    }

    @Override
    protected void copyDefinitionsToInputBarAsList(List<GeoElement> geos) {
        StringBuilder sb = new StringBuilder();
        sb.append('{');
        Iterator<GeoElement> it = geos.iterator();
        while (it.hasNext()) {
            sb.append(it.next().getFormulaString(StringTemplate.defaultTemplate, false));
            if (it.hasNext()) {
                sb.append(',');
            }
        }
        sb.append('}');
        gui.setInputText(sb.toString());
    }

    @Override
    protected void showPrintPreview(App app2) {
        gui.showPrintPreview();
    }

    @Override
    protected void createNewWindow() {
        if (newWindowAllowed) {
            newWindowAllowed = false;
            gui.openNewWindow();
        }
    }

    @Override
    protected boolean openToolHelp() {
        // 已按需求移除手册菜单与 F1 帮助
        return false;
    }

    // ------------------------------------------------------------------
    // JavaFX KeyCode -> 编辑器 KeyCodes 映射
    // ------------------------------------------------------------------

    private static KeyCodes map(KeyCode code) {
        if (code == null) {
            return KeyCodes.UNKNOWN;
        }
        String name = code.getName();
        switch (code) {
            case DIGIT0:
            case DIGIT1:
            case DIGIT2:
            case DIGIT3:
            case DIGIT4:
            case DIGIT5:
            case DIGIT6:
            case DIGIT7:
            case DIGIT8:
            case DIGIT9:
                return KeyCodes.valueOf("K" + name.substring(5));
            case NUMPAD0:
            case NUMPAD1:
            case NUMPAD2:
            case NUMPAD3:
            case NUMPAD4:
            case NUMPAD5:
            case NUMPAD6:
            case NUMPAD7:
            case NUMPAD8:
            case NUMPAD9:
                return KeyCodes.valueOf(name);
            case BACK_SPACE:
                return KeyCodes.BACKSPACE;
            case CONTROL:
                return KeyCodes.CTRL;
            case BACK_SLASH:
                return KeyCodes.BACKSLASH;
            case OPEN_BRACKET:
                return KeyCodes.LEFT_SQUARE_BRACKET;
            case CLOSE_BRACKET:
                return KeyCodes.RIGHT_SQUARE_BRACKET;
            case QUOTE:
                return KeyCodes.APOSTROPHE;
            case PAGE_UP:
                return KeyCodes.PAGEUP;
            case PAGE_DOWN:
                return KeyCodes.PAGEDOWN;
            case CONTEXT_MENU:
                return KeyCodes.CONTEXT_MENU;
            case WINDOWS:
                return KeyCodes.WINDOWS;
            case MULTIPLY:
                return KeyCodes.NUMPADASTERISK;
            case DIVIDE:
                return KeyCodes.NUMPADSLASH;
            case DECIMAL:
                return KeyCodes.DECIMALPOINT;
            case SEPARATOR:
                return KeyCodes.DECIMALCOMMA;
            case NUMBER_SIGN:
                return KeyCodes.HASH;
            case UNDEFINED:
                return KeyCodes.UNKNOWN;
            default:
                break;
        }
        try {
            return KeyCodes.valueOf(name);
        } catch (IllegalArgumentException e) {
            return KeyCodes.UNKNOWN;
        }
    }
}
