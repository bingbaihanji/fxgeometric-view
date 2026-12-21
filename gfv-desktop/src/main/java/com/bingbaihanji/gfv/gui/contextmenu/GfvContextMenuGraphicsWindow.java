package com.bingbaihanji.gfv.gui.contextmenu;

import com.bingbaihanji.geo.common.awt.GPoint;
import com.bingbaihanji.geo.common.euclidian.EuclidianView;
import com.bingbaihanji.geo.common.euclidian.EuclidianViewInterfaceCommon;
import com.bingbaihanji.geo.common.gui.ContextMenuGeoElement;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.geo.common.util.DoubleUtil;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.euclidian.EuclidianViewFx;
import com.bingbaihanji.gfv.gui.GfvGuiManager;

import javafx.scene.Node;
import javafx.scene.control.CheckMenuItem;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.CustomMenuItem;
import javafx.scene.control.Label;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;

/**
 * 绘图区空白处右键菜单（对照 GeoGebra desktop 的 ContextMenuGraphicsWindowD 移植）。
 */
public class GfvContextMenuGraphicsWindow {

    private static final double[] AXES_RATIOS = {
            1.0 / 1000.0, 1.0 / 500.0, 1.0 / 200.0, 1.0 / 100.0, 1.0 / 50.0, 1.0 / 20.0,
            1.0 / 10.0, 1.0 / 5.0, 1.0 / 2.0, 1, 2, 5, 10, 20, 50, 100, 200, 500, 1000};

    private final GfvApp app;
    private final GfvGuiManager gui;
    private final Localization loc;
    private final ContextMenu popup = new ContextMenu();
    private double px;
    private double py;

    public GfvContextMenuGraphicsWindow(GfvApp app, GfvGuiManager gui) {
        this.app = app;
        this.gui = gui;
        this.loc = app.getLocalization();
        EuclidianViewInterfaceCommon view = app.getActiveEuclidianView();
        addTitle(loc.getMenu("DrawingPad"));
        addAxesAndGrid(view);
        addZoom(view);
        addAxesRatio(view);
        popup.getItems().add(new SeparatorMenuItem());
        MenuItem showAll = new MenuItem(loc.getMenu("ShowAllObjects"));
        showAll.setOnAction(e -> app.setViewShowAllObjects(false));
        showAll.setDisable(!view.isZoomable());
        MenuItem standard = new MenuItem(loc.getMenu("StandardView"));
        standard.setOnAction(e -> app.setStandardView());
        standard.setDisable(!view.isZoomable());
        popup.getItems().addAll(showAll, standard);
        popup.getItems().add(new SeparatorMenuItem());
        MenuItem props = new MenuItem(loc.getMenu("DrawingPad") + " ...");
        props.setOnAction(e -> gui.showSettingsDialog(com.bingbaihanji.geo.common.main.OptionType.EUCLIDIAN));
        popup.getItems().add(props);
    }

    public ContextMenu getPopup() {
        return popup;
    }

    public void showAt(EuclidianViewInterfaceCommon view, GPoint p) {
        if (p != null) {
            this.px = p.x;
            this.py = p.y;
        }
        Node invoker = null;
        if (view instanceof EuclidianViewFx) {
            invoker = ((EuclidianViewFx) view).getCanvas();
        } else if (app.getEuclidianView1() instanceof EuclidianViewFx) {
            invoker = ((EuclidianViewFx) app.getEuclidianView1()).getCanvas();
        }
        if (invoker != null && invoker.getScene() != null) {
            javafx.geometry.Point2D screen = invoker.localToScreen(px, py);
            if (screen != null) {
                popup.show(invoker, screen.getX(), screen.getY());
                return;
            }
        }
        popup.show(gui.getStage(), px, py);
    }

    private void addTitle(String title) {
        Label label = new Label(title);
        label.setStyle("-fx-font-weight: bold;");
        label.setPadding(new javafx.geometry.Insets(4, 8, 4, 8));
        popup.getItems().add(new CustomMenuItem(label, true));
        popup.getItems().add(new SeparatorMenuItem());
    }

    private void addAxesAndGrid(EuclidianViewInterfaceCommon view) {
        CheckMenuItem axes = new CheckMenuItem(loc.getMenu("Axes"));
        axes.setSelected(view.getShowAxis(0) && view.getShowAxis(1));
        axes.setOnAction(e -> {
            boolean show = axes.isSelected();
            if (view instanceof EuclidianView) {
                EuclidianView ev = (EuclidianView) view;
                ev.setShowAxes(show, true);
            }
            app.getKernel().notifyRepaint();
            gui.updateStyleBar();
        });
        CheckMenuItem grid = new CheckMenuItem(loc.getMenu("Grid"));
        grid.setSelected(view.getShowGrid());
        grid.setOnAction(e -> {
            boolean show = grid.isSelected();
            if (view instanceof EuclidianView) {
                EuclidianView ev = (EuclidianView) view;
                ev.showGrid(show);
            }
            app.getKernel().notifyRepaint();
            gui.updateStyleBar();
        });
        popup.getItems().addAll(axes, grid, new SeparatorMenuItem());
    }

    private void addZoom(EuclidianViewInterfaceCommon view) {
        Menu zoomMenu = new Menu(loc.getMenu("Zoom"));
        boolean separatorAdded = false;
        for (int i = 0; i < ContextMenuGeoElement.getZoomFactorLength(); i++) {
            double factor = ContextMenuGeoElement.getZoomFactor(i);
            int perc = (int) (factor * 100.0);
            if (perc <= 100 && !separatorAdded) {
                zoomMenu.getItems().add(new SeparatorMenuItem());
                separatorAdded = true;
            }
            final double zoomFactor = factor;
            MenuItem item = new MenuItem(perc + "%");
            item.setOnAction(e -> app.zoom(px, py, zoomFactor));
            zoomMenu.getItems().add(item);
        }
        zoomMenu.setDisable(!view.isZoomable());
        popup.getItems().add(zoomMenu);
    }

    private void addAxesRatio(EuclidianViewInterfaceCommon view) {
        Menu ratioMenu = new Menu(loc.getMenu("xAxis") + " : " + loc.getMenu("yAxis"));
        double scaleRatio = view instanceof EuclidianView ? ((EuclidianView) view).getScaleRatio() : 1.0;
        boolean separatorAdded = false;
        for (double ratio : AXES_RATIOS) {
            String text;
            if (ratio > 1.0) {
                text = (int) ratio + " : 1";
                if (!separatorAdded) {
                    ratioMenu.getItems().add(new SeparatorMenuItem());
                    separatorAdded = true;
                }
            } else {
                if (ratio == 1) {
                    ratioMenu.getItems().add(new SeparatorMenuItem());
                }
                text = "1 : " + (int) (1.0 / ratio);
            }
            CheckMenuItem item = new CheckMenuItem(text);
            item.setSelected(DoubleUtil.isEqual(ratio, scaleRatio));
            final double target = ratio;
            item.setOnAction(e -> app.zoomAxesRatio(target));
            ratioMenu.getItems().add(item);
        }
        ratioMenu.setDisable(!view.isZoomable() || view.isLockedAxesRatio());
        popup.getItems().add(ratioMenu);
    }
}
