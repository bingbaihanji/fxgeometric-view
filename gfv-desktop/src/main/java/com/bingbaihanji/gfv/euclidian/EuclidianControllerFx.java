package com.bingbaihanji.gfv.euclidian;

import com.bingbaihanji.geo.common.euclidian.EuclidianController;
import com.bingbaihanji.geo.common.euclidian.EuclidianView;
import com.bingbaihanji.geo.common.euclidian.event.AbstractEvent;
import com.bingbaihanji.geo.common.kernel.Kernel;
import com.bingbaihanji.geo.common.main.App;

import javafx.scene.input.MouseEvent;
import javafx.scene.input.ScrollEvent;

/**
 * JavaFX 平台绘图区控制器：包装 JavaFX 鼠标/滚轮事件后委托 GeoGebra 公共交互逻辑。
 */
public class EuclidianControllerFx extends EuclidianController {

    private int moveCounter;
    private double lastScrollY;

    public EuclidianControllerFx(App app, Kernel kernel) {
        super(app);
        setKernel(kernel);
    }

    // 将控制器所属绘图区设为当前活动视图, 使工具/命令/样式栏作用于该视图.
    private void activateView() {
        EuclidianView view = getView();
        if (view != null) {
            app.setActiveView(view.getViewID());
        }
    }

    /**
     * @param e JavaFX 鼠标按下事件
     */
    public void mousePressed(MouseEvent e) {
        activateView();
        AbstractEvent event = MouseEventFx.wrapEvent(e);
        try {
            // 拖拽创建模式会在 wrapMousePressed 内部提前 release 事件, 因此先读取右键标记
            int x = event.getX();
            int y = event.getY();
            boolean rightClick = app.isRightClick(event);
            closePopups(x, y, null);
            wrapMousePressed(event);
            if (!rightClick) {
                prepareModeForFreehand();
            }
            moveCounter = 0;
        } finally {
            event.release();
        }
    }

    /**
     * @param e JavaFX 鼠标拖动事件
     */
    public void mouseDragged(MouseEvent e) {
        activateView();
        AbstractEvent event = MouseEventFx.wrapEvent(e);
        wrapMouseDragged(event, true);
        moveCounter++;
        event.release();
    }

    /**
     * @param e JavaFX 鼠标释放事件
     */
    public void mouseReleased(MouseEvent e) {
        activateView();
        AbstractEvent event = MouseEventFx.wrapEvent(e);
        if (moveCounter < 2) {
            resetModeAfterFreehand();
        }
        wrapMouseReleased(event);
        resetModeAfterFreehand();
        event.release();
    }

    /**
     * @param e JavaFX 鼠标移动事件
     */
    public void mouseMoved(MouseEvent e) {
        activateView();
        AbstractEvent event = MouseEventFx.wrapEvent(e);
        wrapMouseMoved(event);
        event.release();
    }

    /**
     * 鼠标进入画布。
     */
    public void mouseEntered() {
        activateView();
        wrapMouseEntered();
    }

    /**
     * @param e JavaFX 鼠标离开事件
     */
    public void mouseExited(MouseEvent e) {
        AbstractEvent event = MouseEventFx.wrapEvent(e);
        wrapMouseExited(event);
        event.release();
    }

    /**
     * @param e JavaFX 滚轮事件
     */
    public void mouseWheelMoved(ScrollEvent e) {
        activateView();
        if (e.getDeltaY() == 0) {
            return;
        }
        double rotation = -e.getDeltaY() / 40.0;
        lastScrollY = rotation;
        wrapMouseWheelMoved(
                (int) e.getX(),
                (int) e.getY(),
                rotation,
                e.isShiftDown() || e.isMetaDown(),
                e.isAltDown());
    }

    /**
     * @return 最近一次滚轮旋转量（调试用）
     */
    public double getLastScrollY() {
        return lastScrollY;
    }
}
