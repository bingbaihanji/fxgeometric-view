package com.bingbaihanji.gfv.gui.contextmenu;

import java.util.ArrayList;

import com.bingbaihanji.geo.common.awt.GPoint;
import com.bingbaihanji.geo.common.euclidian.EuclidianConstants;
import com.bingbaihanji.geo.common.euclidian.EuclidianViewInterfaceCommon;
import com.bingbaihanji.geo.common.euclidian.Hits;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.euclidian.EuclidianViewFx;
import com.bingbaihanji.gfv.gui.GfvGuiManager;

import javafx.scene.Node;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.MenuItem;

/**
 * 重叠对象选择菜单 (对照 GeoGebra desktop 的 ContextMenuChooseGeoD 简化移植).
 */
public class GfvContextMenuChooseGeo {

    private final GfvApp app;
    private final GfvGuiManager gui;
    private final ContextMenu popup = new ContextMenu();
    private GPoint point;

    public GfvContextMenuChooseGeo(
            GfvApp app,
            GfvGuiManager gui,
            ArrayList<GeoElement> selectedGeos,
            ArrayList<GeoElement> geos,
            EuclidianViewInterfaceCommon view,
            GPoint p) {
        this.app = app;
        this.gui = gui;
        this.point = p;
        for (GeoElement geo : geos) {
            String description = geo.getLongDescriptionHTML(false, false);
            if (description == null || description.isEmpty()) {
                description = geo.getLabelSimple();
            }
            String text = com.bingbaihanji.gfv.gui.GfvIcon.toPlainText(description);
            MenuItem item = new MenuItem(text);
            item.setOnAction(e -> choose(geo, selectedGeos, geos, view));
            popup.getItems().add(item);
        }
    }

    private void choose(
            GeoElement geo,
            ArrayList<GeoElement> selectedGeos,
            ArrayList<GeoElement> geos,
            EuclidianViewInterfaceCommon view) {
        if (EuclidianConstants.isMoveOrSelectionMode(view.getMode())) {
            app.getSelectionManager().clearSelectedGeos(false);
            app.getSelectionManager().addSelectedGeo(geo);
            selectedGeos.clear();
            selectedGeos.add(geo);
            gui.showPopupChooseGeo(selectedGeos, geos, view, point);
        } else {
            Hits hits = new Hits();
            hits.add(geo);
            view.getEuclidianController().processMode(hits, false, false);
        }
    }

    public ContextMenu getPopup() {
        return popup;
    }

    public void showAt(EuclidianViewInterfaceCommon view, GPoint p) {
        Node invoker = null;
        if (view instanceof EuclidianViewFx) {
            invoker = ((EuclidianViewFx) view).getCanvas();
        } else if (app.getEuclidianView1() instanceof EuclidianViewFx) {
            invoker = ((EuclidianViewFx) app.getEuclidianView1()).getCanvas();
        }
        int x = p == null ? 0 : p.x;
        int y = p == null ? 0 : p.y;
        if (invoker != null && invoker.getScene() != null) {
            javafx.geometry.Point2D screen = invoker.localToScreen(x, y);
            if (screen != null) {
                popup.show(invoker, screen.getX(), screen.getY());
                return;
            }
        }
        popup.show(gui.getStage(), x, y);
    }
}
