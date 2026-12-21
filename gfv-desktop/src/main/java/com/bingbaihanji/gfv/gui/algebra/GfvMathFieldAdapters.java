package com.bingbaihanji.gfv.gui.algebra;

import com.bingbaihanji.geo.editor.share.event.KeyEvent;
import com.bingbaihanji.geo.editor.share.util.JavaKeyCodes;

import javafx.scene.input.KeyCode;

/**
 * JavaFX 事件到 geo-editor 事件的适配工具.
 * <p>
 * 负责键码映射, 修饰键掩码转换以及字符事件过滤, 供 {@link GfvMathField} 使用.
 */
final class GfvMathFieldAdapters {

    private GfvMathFieldAdapters() {
    }

    /**
     * 将 JavaFX KeyCode 映射为编辑器使用的虚拟键码.
     *
     * @param code JavaFX 键码
     * @return JavaKeyCodes 常量, 未知键返回 VK_UNDEFINED
     */
    static int toKeyCode(KeyCode code) {
        if (code == null) {
            return JavaKeyCodes.VK_UNDEFINED;
        }
        switch (code) {
            case A: return JavaKeyCodes.VK_A;
            case B: return JavaKeyCodes.VK_B;
            case C: return JavaKeyCodes.VK_C;
            case D: return JavaKeyCodes.VK_D;
            case E: return JavaKeyCodes.VK_E;
            case F: return JavaKeyCodes.VK_F;
            case G: return JavaKeyCodes.VK_G;
            case H: return JavaKeyCodes.VK_H;
            case I: return JavaKeyCodes.VK_I;
            case J: return JavaKeyCodes.VK_J;
            case K: return JavaKeyCodes.VK_K;
            case L: return JavaKeyCodes.VK_L;
            case M: return JavaKeyCodes.VK_M;
            case N: return JavaKeyCodes.VK_N;
            case O: return JavaKeyCodes.VK_O;
            case P: return JavaKeyCodes.VK_P;
            case Q: return JavaKeyCodes.VK_Q;
            case R: return JavaKeyCodes.VK_R;
            case S: return JavaKeyCodes.VK_S;
            case T: return JavaKeyCodes.VK_T;
            case U: return JavaKeyCodes.VK_U;
            case V: return JavaKeyCodes.VK_V;
            case W: return JavaKeyCodes.VK_W;
            case X: return JavaKeyCodes.VK_X;
            case Y: return JavaKeyCodes.VK_Y;
            case Z: return JavaKeyCodes.VK_Z;
            case DIGIT0: return JavaKeyCodes.VK_0;
            case DIGIT1: return JavaKeyCodes.VK_1;
            case DIGIT2: return JavaKeyCodes.VK_2;
            case DIGIT3: return JavaKeyCodes.VK_3;
            case DIGIT4: return JavaKeyCodes.VK_4;
            case DIGIT5: return JavaKeyCodes.VK_5;
            case DIGIT6: return JavaKeyCodes.VK_6;
            case DIGIT7: return JavaKeyCodes.VK_7;
            case DIGIT8: return JavaKeyCodes.VK_8;
            case DIGIT9: return JavaKeyCodes.VK_9;
            case NUMPAD0: return JavaKeyCodes.VK_NUMPAD0;
            case NUMPAD1: return JavaKeyCodes.VK_NUMPAD1;
            case NUMPAD2: return JavaKeyCodes.VK_NUMPAD2;
            case NUMPAD3: return JavaKeyCodes.VK_NUMPAD3;
            case NUMPAD4: return JavaKeyCodes.VK_NUMPAD4;
            case NUMPAD5: return JavaKeyCodes.VK_NUMPAD5;
            case NUMPAD6: return JavaKeyCodes.VK_NUMPAD6;
            case NUMPAD7: return JavaKeyCodes.VK_NUMPAD7;
            case NUMPAD8: return JavaKeyCodes.VK_NUMPAD8;
            case NUMPAD9: return JavaKeyCodes.VK_NUMPAD9;
            case ENTER: return JavaKeyCodes.VK_ENTER;
            case BACK_SPACE: return JavaKeyCodes.VK_BACK_SPACE;
            case TAB: return JavaKeyCodes.VK_TAB;
            case ESCAPE: return JavaKeyCodes.VK_ESCAPE;
            case SPACE: return JavaKeyCodes.VK_SPACE;
            case LEFT: return JavaKeyCodes.VK_LEFT;
            case UP: return JavaKeyCodes.VK_UP;
            case RIGHT: return JavaKeyCodes.VK_RIGHT;
            case DOWN: return JavaKeyCodes.VK_DOWN;
            case HOME: return JavaKeyCodes.VK_HOME;
            case END: return JavaKeyCodes.VK_END;
            case PAGE_UP: return JavaKeyCodes.VK_PAGE_UP;
            case PAGE_DOWN: return JavaKeyCodes.VK_PAGE_DOWN;
            case DELETE: return JavaKeyCodes.VK_DELETE;
            case INSERT: return JavaKeyCodes.VK_INSERT;
            case PRINTSCREEN: return JavaKeyCodes.VK_PRINTSCREEN;
            case SHIFT: return JavaKeyCodes.VK_SHIFT;
            case CONTROL: return JavaKeyCodes.VK_CONTROL;
            case ALT: return JavaKeyCodes.VK_ALT;
            case WINDOWS: return JavaKeyCodes.VK_WINDOWS;
            case CONTEXT_MENU: return JavaKeyCodes.VK_CONTEXT_MENU;
            case COMMA: return JavaKeyCodes.VK_COMMA;
            case MINUS: return JavaKeyCodes.VK_MINUS;
            case PERIOD: return JavaKeyCodes.VK_PERIOD;
            case SLASH: return JavaKeyCodes.VK_SLASH;
            case SEMICOLON: return JavaKeyCodes.VK_SEMICOLON;
            case EQUALS: return JavaKeyCodes.VK_EQUALS;
            case OPEN_BRACKET: return JavaKeyCodes.VK_OPEN_BRACKET;
            case BACK_SLASH: return JavaKeyCodes.VK_BACK_SLASH;
            case CLOSE_BRACKET: return JavaKeyCodes.VK_CLOSE_BRACKET;
            case QUOTE: return JavaKeyCodes.VK_QUOTE;
            case BACK_QUOTE: return JavaKeyCodes.VK_BACK_QUOTE;
            case MULTIPLY: return JavaKeyCodes.VK_MULTIPLY;
            case ADD: return JavaKeyCodes.VK_ADD;
            case SUBTRACT: return JavaKeyCodes.VK_SUBTRACT;
            case DECIMAL: return JavaKeyCodes.VK_DECIMAL;
            case DIVIDE: return JavaKeyCodes.VK_DIVIDE;
            case SEPARATOR: return JavaKeyCodes.VK_SEPARATOR;
            case F1: return JavaKeyCodes.VK_F1;
            case F2: return JavaKeyCodes.VK_F2;
            case F3: return JavaKeyCodes.VK_F3;
            case F4: return JavaKeyCodes.VK_F4;
            case F5: return JavaKeyCodes.VK_F5;
            case F6: return JavaKeyCodes.VK_F6;
            case F7: return JavaKeyCodes.VK_F7;
            case F8: return JavaKeyCodes.VK_F8;
            case F9: return JavaKeyCodes.VK_F9;
            case F10: return JavaKeyCodes.VK_F10;
            case F11: return JavaKeyCodes.VK_F11;
            case F12: return JavaKeyCodes.VK_F12;
            default:
                return JavaKeyCodes.VK_UNDEFINED;
        }
    }

    /**
     * 将 JavaFX 修饰键状态转换为 geo-editor 的掩码.
     *
     * @param event JavaFX 键盘事件
     * @return 修饰键掩码
     */
    static int toModifiers(javafx.scene.input.KeyEvent event) {
        int modifiers = 0;
        if (event.isShiftDown()) {
            modifiers |= KeyEvent.SHIFT_MASK;
        }
        if (event.isControlDown() || event.isShortcutDown()) {
            modifiers |= KeyEvent.CTRL_MASK;
        }
        if (event.isAltDown()) {
            modifiers |= KeyEvent.ALT_MASK;
        }
        if (event.isMetaDown()) {
            modifiers |= KeyEvent.META_DOWN_MASK;
        }
        return modifiers;
    }

    /**
     * 将 JavaFX 按键按下事件转换为编辑器键盘事件.
     *
     * @param event JavaFX 键盘事件
     * @return 编辑器键盘事件
     */
    static KeyEvent fromKeyPressed(javafx.scene.input.KeyEvent event) {
        return new KeyEvent(
                toKeyCode(event.getCode()),
                toModifiers(event),
                '\0',
                KeyEvent.KeyboardType.EXTERNAL);
    }

    /**
     * 将 JavaFX 按键释放事件转换为编辑器键盘事件.
     *
     * @param event JavaFX 键盘事件
     * @return 编辑器键盘事件
     */
    static KeyEvent fromKeyReleased(javafx.scene.input.KeyEvent event) {
        return new KeyEvent(
                toKeyCode(event.getCode()),
                toModifiers(event),
                '\0',
                KeyEvent.KeyboardType.EXTERNAL);
    }

    /**
     * 将 JavaFX 字符输入事件转换为编辑器键盘事件.
     *
     * @param event JavaFX 键盘事件
     * @return 编辑器键盘事件
     */
    static KeyEvent fromKeyTyped(javafx.scene.input.KeyEvent event) {
        char character = '\0';
        String text = event.getCharacter();
        if (text != null && !text.isEmpty()) {
            character = text.charAt(0);
        }
        return new KeyEvent(
                JavaKeyCodes.VK_UNDEFINED,
                toModifiers(event),
                character,
                KeyEvent.KeyboardType.EXTERNAL);
    }

    /**
     * 判断 JavaFX 字符输入事件是否应继续转发给编辑器.
     *
     * @param event JavaFX 键盘事件
     * @return 可打印字符返回 true
     */
    static boolean isTypedCharacter(javafx.scene.input.KeyEvent event) {
        if (event == null) {
            return false;
        }
        if (event.isShortcutDown() && !event.isAltDown()) {
            return false;
        }
        String text = event.getCharacter();
        if (text == null || text.isEmpty() || javafx.scene.input.KeyEvent.CHAR_UNDEFINED.equals(text)) {
            return false;
        }
        char character = text.charAt(0);
        return character >= 0x20 && character != 0x7f;
    }
}
