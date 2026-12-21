package com.bingbaihanji.gfv.euclidian;

import java.util.LinkedList;

import com.bingbaihanji.geo.common.awt.GPoint;
import com.bingbaihanji.geo.common.euclidian.event.AbstractEvent;
import com.bingbaihanji.geo.common.euclidian.event.PointerEventType;

import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;

/**
 * JavaFX 鼠标事件到 GeoGebra {@link AbstractEvent} 的适配（对象池复用，需 release）。
 */
public final class MouseEventFx extends AbstractEvent {

    private static final LinkedList<MouseEventFx> pool = new LinkedList<>();

    private MouseEvent event;

    private MouseEventFx(MouseEvent e) {
        this.event = e;
    }

    /**
     * @param e JavaFX 鼠标事件
     * @return 包装后的跨平台事件
     */
    public static AbstractEvent wrapEvent(MouseEvent e) {
        MouseEventFx wrap;
        if (!pool.isEmpty()) {
            wrap = pool.removeLast();
        } else {
            wrap = new MouseEventFx(e);
        }
        wrap.event = e;
        wrap.resetTime();
        return wrap;
    }

    @Override
    public GPoint getPoint() {
        return new GPoint((int) event.getX(), (int) event.getY());
    }

    @Override
    public boolean isAltDown() {
        return event.isAltDown();
    }

    @Override
    public boolean isShiftDown() {
        return event.isShiftDown();
    }

    @Override
    public void release() {
        // 公共控制器可能在事件处理中途调用 release, 这里保证重复释放不会重复入池
        if (event == null) {
            return;
        }
        event = null;
        pool.add(this);
    }

    @Override
    public int getX() {
        return (int) event.getX();
    }

    @Override
    public int getY() {
        return (int) event.getY();
    }

    @Override
    public boolean isRightClick() {
        return event.getButton() == MouseButton.SECONDARY
                || (event.getButton() == null && event.isPopupTrigger());
    }

    @Override
    public boolean isControlDown() {
        return event.isControlDown();
    }

    @Override
    public int getClickCount() {
        return event.getClickCount();
    }

    @Override
    public boolean isMetaDown() {
        return event.isMetaDown();
    }

    @Override
    public boolean isMiddleClick() {
        return event.getButton() == MouseButton.MIDDLE && event.getClickCount() == 1;
    }

    @Override
    public boolean isPopupTrigger() {
        return event.isPopupTrigger();
    }

    @Override
    public PointerEventType getType() {
        return PointerEventType.MOUSE;
    }
}
