package com.bingbaihanji.gfv.euclidian;

import com.bingbaihanji.geo.common.euclidian.CoordSystemAnimation;
import com.bingbaihanji.geo.common.euclidian.EuclidianView;

import javafx.animation.AnimationTimer;

/**
 * 基于 JavaFX {@link AnimationTimer} 的坐标系缩放动画。
 */
public class CoordSystemAnimationFx extends CoordSystemAnimation {

    private final AnimationTimer timer;
    private boolean running;
    private long lastTick;

    public CoordSystemAnimationFx(EuclidianView view) {
        super(view);
        this.timer = new AnimationTimer() {
            @Override
            public void handle(long now) {
                if (!running) {
                    return;
                }
                if (lastTick == 0) {
                    lastTick = now;
                    return;
                }
                if (now - lastTick >= DELAY * 1_000_000L) {
                    lastTick = now;
                    step();
                }
            }
        };
    }

    @Override
    protected void stopTimer() {
        running = false;
        timer.stop();
    }

    @Override
    protected void startTimer() {
        if (running) {
            return;
        }
        running = true;
        lastTick = 0;
        timer.start();
    }

    @Override
    protected boolean hasTimer() {
        return true;
    }
}
