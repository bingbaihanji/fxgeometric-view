package com.bingbaihanji.gfv.gui.view;

import com.bingbaihanji.geo.common.gui.view.consprotocol.ConstructionProtocolNavigation;
import com.bingbaihanji.geo.common.kernel.ConstructionStepper;
import com.bingbaihanji.geo.common.main.App;
import com.bingbaihanji.gfv.gui.GfvIcon;
import com.bingbaihanji.gfv.gui.GfvTooltips;
import com.bingbaihanji.gfv.i18n.I18nUtil;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.util.Duration;

/** 绘图区和作图过程共用的步骤导航栏, 两处播放按钮同步控制同一段构造. */
public final class GfvConstructionProtocolNavigation extends ConstructionProtocolNavigation {

    private final HBox node = new HBox(3);
    private final Button firstButton = new Button("|◀");
    private final Button prevButton = new Button("◀");
    private final ToggleButton playButton = new ToggleButton("▶");
    private final Button nextButton = new Button("▶");
    private final Button lastButton = new Button("▶|");
    private final Button protocolButton = new Button();
    private final Label stepLabel = new Label();
    private Timeline timeline;
    private boolean updateScheduled;

    /** 创建指定视图的导航条, 默认不占用布局空间. */
    public GfvConstructionProtocolNavigation(App app, int viewID) {
        super(app, viewID);
        node.setVisible(false);
        node.setManaged(false);
        if (viewID == App.VIEW_EUCLIDIAN) {
            node.getStyleClass().add("gfv-consprot-nav");
        }
    }

    /** 隐藏播放发起方时停止定时器. */
    @Override
    public void setVisible(boolean visible) {
        if (visible) {
            initGUI();
        } else if (timeline != null) {
            app.setNavBarButtonPlay();
        }
        node.setVisible(visible);
        node.setManaged(visible);
        if (visible) {
            updateStepLabel();
        }
    }

    /** 使用文件或设置指定的播放间隔. */
    @Override
    public void setPlayDelay(double delay) {
        if (Double.isFinite(delay) && delay > 0) {
            playDelay = delay;
        }
    }

    /** 作图过程自身不显示打开面板的按钮. */
    @Override
    public void setConsProtButtonVisible(boolean flag) {
        showConsProtButton = flag;
        protocolButton.setVisible(isConsProtButtonVisible());
        protocolButton.setManaged(isConsProtButtonVisible());
    }

    /** 同步导航按钮和步骤计数的语言. */
    @Override
    public void setLabels() {
        firstButton.setTooltip(GfvTooltips.create(I18nUtil.getString("consprot.first")));
        prevButton.setTooltip(GfvTooltips.create(I18nUtil.getString("consprot.previous")));
        nextButton.setTooltip(GfvTooltips.create(I18nUtil.getString("consprot.next")));
        lastButton.setTooltip(GfvTooltips.create(I18nUtil.getString("consprot.last")));
        playButton.setTooltip(GfvTooltips.create(app.getLocalization().getMenu(isPlaying() ? "Pause" : "Play")));
        String title = app.getLocalization().getMenu("ConstructionProtocol");
        protocolButton.setAccessibleText(title);
        protocolButton.setTooltip(GfvTooltips.create(title));
        protocolButton.setGraphic(GfvIcon.menuView("menu_view_construction_protocol"));
        protocolButton.setText(protocolButton.getGraphic() == null ? title : null);
        updateStepLabel();
    }

    // 关闭播放按钮时不保留后台播放任务.
    @Override
    protected void setPlayPanelVisible(boolean flag) {
        if (!flag && timeline != null) {
            app.setNavBarButtonPlay();
        }
        playButton.setVisible(flag);
        playButton.setManaged(flag);
    }

    // 注册模型和从设置显示导航栏均可触发初始化, 只构建一次.
    @Override
    protected void initGUI() {
        if (!node.getChildren().isEmpty()) {
            return;
        }
        node.setAlignment(Pos.CENTER_LEFT);
        setIcon(firstButton, "skipback", "|◀");
        setIcon(prevButton, "rewind", "◀");
        setIcon(nextButton, "fastforward", "▶");
        setIcon(lastButton, "skipforward", "▶|");
        setIcon(playButton, "play_circle", "▶");
        stepLabel.getStyleClass().add("gfv-consprot-step");
        firstButton.setOnAction(e -> navigate(getProt()::firstStep));
        prevButton.setOnAction(e -> navigate(getProt()::previousStep));
        nextButton.setOnAction(e -> navigate(getProt()::nextStep));
        lastButton.setOnAction(e -> navigate(getProt()::lastStep));
        playButton.setOnAction(e -> togglePlay());
        protocolButton.setOnAction(e -> app.getGuiManager().setShowView(true, App.VIEW_CONSTRUCTION_PROTOCOL));
        node.getChildren().addAll(firstButton, prevButton, playButton, nextButton, lastButton, stepLabel, protocolButton);
        setPlayPanelVisible(showPlayButton);
        setConsProtButtonVisible(showConsProtButton);
        setLabels();
    }

    // 使用公共导航图标区分单步和连续播放, 图标缺失时才显示文字.
    private static void setIcon(ButtonBase button, String name, String fallback) {
        if (name.equals(button.getUserData())) {
            return;
        }
        button.setUserData(name);
        Image image = GfvIcon.load("icons_play/p24/nav_" + name + ".png", 18);
        button.setGraphic(image == null ? null : new ImageView(image));
        button.setText(image == null ? fallback : null);
    }

    // 手动跳步时停止两处播放并同步滚动位置.
    void navigate(Runnable action) {
        app.setNavBarButtonPlay();
        action.run();
        syncStep();
    }

    // 播放到末尾后再次启动时从头播放, 断点过滤无可用下一步时也要停下.
    private void togglePlay() {
        if (isPlaying() || app.getKernel().getLastConstructionStep() < 0) {
            app.setNavBarButtonPlay();
            return;
        }
        if (app.getKernel().getConstructionStep() == app.getKernel().getLastConstructionStep()) {
            getProt().setConstructionStep(-1);
            syncStep();
        }
        timeline = new Timeline(new KeyFrame(Duration.seconds(Math.max(0.1, playDelay)), e -> {
            int previous = app.getKernel().getConstructionStep();
            getProt().nextStep();
            syncStep();
            int current = app.getKernel().getConstructionStep();
            if (current <= previous || current >= app.getKernel().getLastConstructionStep()) {
                app.setNavBarButtonPlay();
            }
        }));
        timeline.setCycleCount(Timeline.INDEFINITE);
        app.setNavBarButtonPause();
        timeline.play();
    }

    // 作图过程已注册时, 使用同一个模型进行步骤定位.
    private void syncStep() {
        if (prot != null) {
            prot.scrollToConstructionStep();
        }
        update();
    }

    /** 停止本导航栏启动的动画并复位按钮. */
    @Override
    public void setButtonPlay() {
        if (timeline != null) {
            timeline.stop();
            timeline = null;
        }
        setPlaying(false);
        playButton.setSelected(false);
        setIcon(playButton, "play_circle", "▶");
        if (playButton.getTooltip() != null) {
            playButton.getTooltip().setText(app.getLocalization().getMenu("Play"));
        }
    }

    /** 同步其他导航栏启动的播放状态. */
    @Override
    public void setButtonPause() {
        setPlaying(true);
        playButton.setSelected(true);
        setIcon(playButton, "pause_circle", "⏸");
        if (playButton.getTooltip() != null) {
            playButton.getTooltip().setText(app.getLocalization().getMenu("Pause"));
        }
    }

    /** 批量载入时合并步骤计数通知, 避免每添加一个对象都扫描构造列表. */
    @Override
    public void update() {
        if (!node.isVisible() || updateScheduled) {
            return;
        }
        updateScheduled = true;
        Platform.runLater(() -> {
            updateScheduled = false;
            updateStepLabel();
        });
    }

    // 按可见步骤计数, 不把同一步生成的边和顶点当成额外步骤.
    private void updateStepLabel() {
        if (node.isVisible()) {
            ConstructionStepper stepper = getProt();
            stepLabel.setText(app.getLocalization().getMenu("Steps") + ": "
                    + stepper.getCurrentStepNumber() + " / " + stepper.getLastStepNumber());
        }
    }

    /** 返回可嵌入绘图区或作图过程的导航控件. */
    public HBox getNode() {
        return node;
    }
}
