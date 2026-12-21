package com.bingbaihanji.gfv.euclidian;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.bingbaihanji.geo.common.euclidian.event.AbstractEvent;

import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import org.junit.jupiter.api.Test;

class MouseEventFxTest {

    // 构造测试用鼠标事件
    private static MouseEvent mouseEvent(boolean secondary, boolean primaryDown) {
        MouseButton button = secondary ? MouseButton.SECONDARY : MouseButton.PRIMARY;
        return new MouseEvent(MouseEvent.MOUSE_PRESSED, 100, 120, 100, 120, button, 1,
                false, false, false, false, primaryDown, false, secondary, false, false, true, null);
    }

    // 验证坐标与左右键识别
    @Test
    void wrapsCoordinatesAndButtons() {
        AbstractEvent event = MouseEventFx.wrapEvent(mouseEvent(false, true));
        try {
            assertEquals(100, event.getX());
            assertEquals(120, event.getY());
            assertFalse(event.isRightClick());
            assertFalse(event.isMiddleClick());
        } finally {
            event.release();
        }
        AbstractEvent right = MouseEventFx.wrapEvent(mouseEvent(true, false));
        try {
            assertTrue(right.isRightClick());
        } finally {
            right.release();
        }
    }

    // 验证重复 release 幂等且不会导致对象池实例被别名复用
    @Test
    void releaseIsIdempotentAndAvoidsAliasing() {
        AbstractEvent first = MouseEventFx.wrapEvent(mouseEvent(false, true));
        first.release();
        first.release();
        AbstractEvent second = MouseEventFx.wrapEvent(mouseEvent(true, false));
        AbstractEvent third = MouseEventFx.wrapEvent(mouseEvent(false, true));
        try {
            assertNotSame(second, third);
            assertTrue(second.isRightClick());
            assertFalse(third.isRightClick());
            assertEquals(100, third.getX());
        } finally {
            second.release();
            third.release();
        }
    }
}
