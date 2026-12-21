package com.bingbaihanji.gfv.gui.view;

import com.bingbaihanji.geo.common.gui.view.consprotocol.ConstructionProtocolNavigation;
import com.bingbaihanji.geo.common.kernel.ConstructionStepper;
import com.bingbaihanji.geo.common.main.App;
import com.bingbaihanji.gfv.GfvApp;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.util.Duration;

/**
 * GFV 构图协议导航条（JavaFX 简版，对照 desktop 的 ConstructionProtocolNavigationD）。
 * <p>
 * 提供首步/上一步/播放暂停/下一步/末步按钮；主要通过 {@link ConstructionProtocolView}
 * 内置工具栏与菜单/XML 钩子使用，节点可通过 {@link #getNode()} 嵌入布局。
 */
public final class GfvConstructionProtocolNavigation extends ConstructionProtocolNavigation {

    private final GfvApp gfvApp;
    private final HBox node = new HBox(4);
    private final Button firstButton = new Button("|◀");
    private final Button prevButton = new Button("◀");
    private final ToggleButton playButton = new ToggleButton("▶");
    private final Button nextButton = new Button("▶");
    private final Button lastButton = new Button("▶|");
    private Timeline timeline;
    private boolean initialized;

    public GfvConstructionProtocolNavigation(App app, int viewID) {
        super(app, viewID);
        this.gfvApp = app instanceof GfvApp gfv ? gfv : null;
    }

    @Override
    public void setVisible(boolean visible) {
        node.setVisible(visible);
        node.setManaged(visible);
    }

    @Override
    public void setPlayDelay(double delay) {
        if (delay > 0) {
            playDelay = delay;
        }
    }

    @Override
    public void setConsProtButtonVisible(boolean flag) {
        showConsProtButton = flag;
    }

    @Override
    public void setLabels() {
        setTooltip(firstButton, "Start");
        setTooltip(prevButton, "Previous");
        setTooltip(nextButton, "Next");
        setTooltip(lastButton, "End");
    }

    @Override
    protected void setPlayPanelVisible(boolean flag) {
        playButton.setVisible(flag);
        playButton.setManaged(flag);
    }

    @Override
    protected void initGUI() {
        if (initialized) {
            return;
        }
        initialized = true;
        node.setAlignment(Pos.CENTER_LEFT);
        node.getStyleClass().add("gfv-consprot-nav");
        firstButton.setOnAction(e -> getProt().firstStep());
        prevButton.setOnAction(e -> getProt().previousStep());
        nextButton.setOnAction(e -> getProt().nextStep());
        lastButton.setOnAction(e -> getProt().lastStep());
        playButton.setOnAction(e -> togglePlay());
        node.getChildren().addAll(firstButton, prevButton, playButton, nextButton, lastButton);
        setPlayPanelVisible(showPlayButton);
        setLabels();
    }

    private void togglePlay() {
        if (playButton.isSelected()) {
            stopTimeline();
            timeline = new Timeline(new KeyFrame(Duration.seconds(Math.max(0.1, playDelay)), e -> {
                ConstructionStepper stepper = getProt();
                if (gfvApp == null || gfvApp.getKernel().getConstructionStep()
                        >= gfvApp.getKernel().getLastConstructionStep()) {
                    stopPlay();
                    return;
                }
                stepper.nextStep();
            }));
            timeline.setCycleCount(Timeline.INDEFINITE);
            timeline.play();
            playButton.setText("⏸");
        } else {
            stopPlay();
        }
    }

    private void stopPlay() {
        stopTimeline();
        playButton.setSelected(false);
        playButton.setText("▶");
        if (gfvApp != null && gfvApp.getGfvGuiManager() != null) {
            gfvApp.getGfvGuiManager().setNavBarButtonPlay();
        }
    }

    private void stopTimeline() {
        if (timeline != null) {
            timeline.stop();
            timeline = null;
        }
    }

    @Override
    public void setButtonPlay() {
        if (playButton != null) {
            playButton.setText("▶");
        }
    }

    @Override
    public void setButtonPause() {
        if (playButton != null) {
            playButton.setText("⏸");
        }
    }

    @Override
    public void update() {
        // 按钮状态由视图自身刷新，导航条仅响应播放控制
    }

    public HBox getNode() {
        return node;
    }

    private void setTooltip(javafx.scene.control.Control control, String key) {
        if (gfvApp != null && control != null) {
            control.setTooltip(new Tooltip(gfvApp.getLocalization().getMenu(key)));
        }
    }
}
