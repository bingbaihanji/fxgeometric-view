package com.bingbaihanji.gfv.euclidian;

import com.bingbaihanji.geo.common.awt.AwtFactory;
import com.bingbaihanji.geo.common.awt.GColor;
import com.bingbaihanji.geo.common.awt.GDimension;
import com.bingbaihanji.geo.common.awt.GFont;
import com.bingbaihanji.geo.common.awt.GGraphics2D;
import com.bingbaihanji.geo.common.euclidian.CoordSystemAnimation;
import com.bingbaihanji.geo.common.euclidian.EuclidianController;
import com.bingbaihanji.geo.common.euclidian.EuclidianCursor;
import com.bingbaihanji.geo.common.euclidian.EuclidianStyleBar;
import com.bingbaihanji.geo.common.euclidian.EuclidianView;
import com.bingbaihanji.geo.common.euclidian.ScreenReaderAdapter;
import com.bingbaihanji.geo.common.euclidian.ScreenReaderSilent;
import com.bingbaihanji.geo.common.kernel.EVProperty;
import com.bingbaihanji.geo.common.main.settings.EuclidianSettings;
import com.bingbaihanji.geo.common.util.debug.Log;
import com.bingbaihanji.geo.javafx.awt.GFontFx;
import com.bingbaihanji.geo.javafx.awt.GGraphics2DFx;

import javafx.application.Platform;
import javafx.scene.Cursor;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.layout.Pane;

/**
 * 基于 JavaFX Canvas 的 2D 绘图区 (对照 GeoGebra desktop 的 EuclidianViewD 移植).
 * <p>
 * 绘制委托公共类 {@link EuclidianView#paint(GGraphics2D)}, 图形上下文为 {@link GGraphics2DFx}.
 * 背景不做离屏缓存 (bgImage 为 null), 每次直接绘制背景与对象.
 */
public class EuclidianViewFx extends EuclidianView {

    private final Canvas canvas;
    private final Pane container;
    private final GGraphics2D tempGraphics;
    private GColor backgroundColor = GColor.WHITE;
    private GDimension preferredSize;
    private ScreenReaderAdapter screenReader = ScreenReaderSilent.INSTANCE;
    private boolean repaintScheduled;
    private boolean resizing;

    /**
     * @param ec 控制器
     * @param showAxes 是否显示 x/y 轴
     * @param showGrid 是否显示网格
     * @param evno 视图编号
     * @param settings 视图设置
     */
    public EuclidianViewFx(
            EuclidianController ec,
            boolean[] showAxes,
            boolean showGrid,
            int evno,
            EuclidianSettings settings) {
        super(ec, evno, settings);

        this.canvas = new Canvas(800, 600);
        this.container = new CanvasPane(canvas);
        this.tempGraphics = new GGraphics2DFx(new Canvas(5, 5).getGraphicsContext2D());
        this.tempGraphics.setAntialiasing();

        setApplication(ec.getApplication());

        setShowAxis(0, showAxes == null || showAxes.length < 1 || showAxes[0], false);
        setShowAxis(1, showAxes == null || showAxes.length < 2 || showAxes[1], false);
        this.showGrid = showGrid;

        euclidianController.setView(this);

        attachView();

        initView(false);

        EuclidianSettings es = settings;
        if (es != null) {
            settingsChanged(es);
            es.addListener(this);
        }

        registerCanvasListeners();
    }

    /**
     * @return 承载绘图 Canvas 的 JavaFX 容器节点, 放入主窗口布局
     */
    public Pane getContainer() {
        return container;
    }

    /**
     * @return 绘图 Canvas
     */
    public Canvas getCanvas() {
        return canvas;
    }

    // ------------------------------------------------------------------
    // 事件注册
    // ------------------------------------------------------------------

    private void registerCanvasListeners() {
        canvas.setFocusTraversable(true);
        canvas.setOnMousePressed(e -> {
            canvas.requestFocus();
            controllerFx().mousePressed(e);
        });
        canvas.setOnMouseDragged(e -> controllerFx().mouseDragged(e));
        canvas.setOnMouseReleased(e -> controllerFx().mouseReleased(e));
        canvas.setOnMouseMoved(e -> controllerFx().mouseMoved(e));
        canvas.setOnMouseEntered(e -> controllerFx().mouseEntered());
        canvas.setOnMouseExited(e -> controllerFx().mouseExited(e));
        canvas.setOnScroll(e -> {
            controllerFx().mouseWheelMoved(e);
            e.consume();
        });
        canvas.widthProperty().addListener((obs, oldV, newV) -> onCanvasResized());
        canvas.heightProperty().addListener((obs, oldV, newV) -> onCanvasResized());
    }

    private EuclidianControllerFx controllerFx() {
        return (EuclidianControllerFx) euclidianController;
    }

    private void onCanvasResized() {
        if (resizing || getWidth() <= 0 || getHeight() <= 0) {
            return;
        }
        resizing = true;
        try {
            updateSize();
        } catch (RuntimeException ex) {
            Log.debug(ex);
        } finally {
            resizing = false;
        }
        repaint();
    }

    // ------------------------------------------------------------------
    // 绘制
    // ------------------------------------------------------------------

    @Override
    public void repaint() {
        updateBackgroundIfNecessary();
        if (Platform.isFxApplicationThread()) {
            scheduleRepaint();
        } else {
            Platform.runLater(this::repaint);
        }
    }

    private void scheduleRepaint() {
        if (repaintScheduled) {
            return;
        }
        repaintScheduled = true;
        Platform.runLater(() -> {
            repaintScheduled = false;
            paintNow();
        });
    }

    /**
     * 立即在 JavaFX 画布上重绘 (需在 JavaFX 应用线程调用).
     */
    public void paintNow() {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }
        GraphicsContext gc = canvas.getGraphicsContext2D();
        gc.setTransform(1, 0, 0, 1, 0, 0);
        gc.setGlobalAlpha(1.0);
        gc.setLineDashes((double[]) null);
        gc.clearRect(0, 0, w, h);
        GGraphics2D g2 = new GGraphics2DFx(gc);
        try {
            super.paint(g2);
        } catch (RuntimeException ex) {
            Log.debug(ex);
        }
    }

    @Override
    public void paintBackground(GGraphics2D g2) {
        // 不使用离屏背景缓存: 直接绘制背景图片列表 + 背景 (网格/坐标轴)
        drawBackgroundWithImages(g2, false);
    }

    @Override
    protected void updateSizeKeepDrawables() {
        if (getWidth() <= 0 || getHeight() <= 0) {
            return;
        }
        companion.setXYMinMaxForUpdateSize();
        if (app.getKernel().getConstruction() != null && !isPlotPanel()) {
            app.getKernel().getConstruction().notifyEuclidianViewCE(EVProperty.SIZE);
        }
        setRealWorldBounds();
        updateBackgroundImage();
    }

    @Override
    public void clearView() {
        resetLists();
        removeTextField();
        updateBackgroundImage();
    }

    // ------------------------------------------------------------------
    // 尺寸 / 字体 / 光标
    // ------------------------------------------------------------------

    @Override
    public int getWidth() {
        return (int) Math.round(canvas.getWidth());
    }

    @Override
    public int getHeight() {
        return (int) Math.round(canvas.getHeight());
    }

    @Override
    public void setPreferredSize(GDimension preferredSize) {
        this.preferredSize = preferredSize;
        if (preferredSize != null) {
            container.setPrefSize(preferredSize.getWidth(), preferredSize.getHeight());
        }
    }

    public GDimension getPreferredSize() {
        return preferredSize;
    }

    @Override
    public GGraphics2D getTempGraphics2D(GFont fontForGraphics) {
        tempGraphics.setFont(fontForGraphics);
        return tempGraphics;
    }

    @Override
    public GFont getFont() {
        return getApplication() != null
                ? getApplication().getPlainFontCommon()
                : new GFontFx("SansSerif", GFont.PLAIN, 12);
    }

    @Override
    public GColor getBackgroundCommon() {
        return backgroundColor;
    }

    @Override
    public void setBackground(GColor bgColor) {
        if (bgColor != null) {
            this.backgroundColor = GColor.newColor(
                    bgColor.getRed(), bgColor.getGreen(), bgColor.getBlue(), bgColor.getAlpha());
        }
        updateBackground();
    }

    @Override
    protected void initCursor() {
        canvas.setCursor(Cursor.CROSSHAIR);
    }

    @Override
    public void setCursor(EuclidianCursor cursor) {
        if (cursor == null) {
            return;
        }
        switch (cursor) {
            case DRAG:
                canvas.setCursor(Cursor.HAND);
                break;
            case GRABBING:
                canvas.setCursor(Cursor.CLOSED_HAND);
                break;
            case MOVE:
                canvas.setCursor(Cursor.MOVE);
                break;
            case RESIZE_X:
                canvas.setCursor(Cursor.E_RESIZE);
                break;
            case RESIZE_Y:
                canvas.setCursor(Cursor.N_RESIZE);
                break;
            case TRANSPARENT:
                canvas.setCursor(Cursor.NONE);
                break;
            case CROSSHAIR:
            case ZOOM_IN:
            case ZOOM_OUT:
                canvas.setCursor(Cursor.CROSSHAIR);
                break;
            case GRAB:
                canvas.setCursor(Cursor.OPEN_HAND);
                break;
            case DEFAULT:
            case HIT:
            default:
                canvas.setCursor(Cursor.DEFAULT);
                break;
        }
    }

    @Override
    public EuclidianCursor getDefaultCursor() {
        return EuclidianCursor.CROSSHAIR;
    }

    // ------------------------------------------------------------------
    // 焦点 / 显示状态
    // ------------------------------------------------------------------

    @Override
    public boolean hasFocus() {
        return canvas.isFocused();
    }

    @Override
    public void requestFocus() {
        canvas.requestFocus();
    }

    @Override
    public boolean requestFocusInWindow() {
        canvas.requestFocus();
        return true;
    }

    @Override
    public boolean isShowing() {
        return canvas.getScene() != null && canvas.isVisible();
    }

    // ------------------------------------------------------------------
    // 空实现: 样式栏, 下拉, 提示, 动画按钮等由后续阶段按需扩展
    // ------------------------------------------------------------------

    @Override
    public boolean hitAnimationButton(int x, int y) {
        return false;
    }

    @Override
    public void setToolTipText(String plainTooltip) {
        // JavaFX Tooltip 在后续阶段实现
    }

    @Override
    public void closeDropdowns() {
        if (getApplication() instanceof com.bingbaihanji.gfv.GfvApp) {
            com.bingbaihanji.gfv.GfvApp gfvApp =
                    (com.bingbaihanji.gfv.GfvApp) getApplication();
            if (gfvApp.getGfvGuiManager() != null
                    && gfvApp.getGfvGuiManager().getStyleBar() != null) {
                gfvApp.getGfvGuiManager().getStyleBar().hidePopups();
            }
        }
    }

    @Override
    public EuclidianController getEuclidianController() {
        return euclidianController;
    }

    @Override
    public boolean suggestRepaint() {
        return false;
    }

    @Override
    protected void setStyleBarMode(int mode) {
        if (getApplication() instanceof com.bingbaihanji.gfv.GfvApp) {
            com.bingbaihanji.gfv.GfvApp gfvApp =
                    (com.bingbaihanji.gfv.GfvApp) getApplication();
            if (gfvApp.getGfvGuiManager() != null
                    && gfvApp.getGfvGuiManager().getStyleBar() != null) {
                gfvApp.getGfvGuiManager().getStyleBar().setMode(mode);
            }
        }
    }

    @Override
    protected void drawResetIcon(GGraphics2D g) {
        // 重置图标在后续阶段实现
    }

    @Override
    protected CoordSystemAnimation newZoomer() {
        return new CoordSystemAnimationFx(this);
    }

    @Override
    protected EuclidianStyleBar newEuclidianStyleBar() {
        if (getApplication() instanceof com.bingbaihanji.gfv.GfvApp) {
            com.bingbaihanji.gfv.GfvApp gfvApp =
                    (com.bingbaihanji.gfv.GfvApp) getApplication();
            if (gfvApp.getGfvGuiManager() != null) {
                return gfvApp.getGfvGuiManager().getStyleBar();
            }
        }
        return null;
    }

    @Override
    protected EuclidianStyleBar newDynamicStyleBar() {
        return null;
    }

    @Override
    protected void addDynamicStylebarToEV(EuclidianStyleBar dynamicStylebar) {
        // 动态样式栏在后续阶段实现
    }

    @Override
    public ScreenReaderAdapter getScreenReader() {
        return screenReader;
    }

    @Override
    public double getPixelRatio() {
        return 1;
    }

    /**
     * 画布容器: 负责把 Canvas 尺寸同步为容器布局尺寸.
     */
    private static final class CanvasPane extends Pane {
        private final Canvas canvas;

        CanvasPane(Canvas canvas) {
            this.canvas = canvas;
            getChildren().add(canvas);
            setMinSize(20, 20);
            setPrefSize(800, 600);
        }

        @Override
        protected void layoutChildren() {
            double w = getWidth();
            double h = getHeight();
            if (canvas.getWidth() != w) {
                canvas.setWidth(w);
            }
            if (canvas.getHeight() != h) {
                canvas.setHeight(h);
            }
            canvas.relocate(0, 0);
        }
    }
}
