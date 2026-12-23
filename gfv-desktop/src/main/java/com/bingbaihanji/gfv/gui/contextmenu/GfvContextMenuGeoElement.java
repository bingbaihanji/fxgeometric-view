package com.bingbaihanji.gfv.gui.contextmenu;

import java.util.ArrayList;

import com.bingbaihanji.geo.common.awt.GPoint;
import com.bingbaihanji.geo.common.euclidian.EuclidianViewInterfaceCommon;
import com.bingbaihanji.geo.common.gui.ContextMenuGeoElement;
import com.bingbaihanji.geo.common.gui.dialog.options.model.ConicEqnModel;
import com.bingbaihanji.geo.common.kernel.Kernel;
import com.bingbaihanji.geo.common.kernel.LinearEquationRepresentable;
import com.bingbaihanji.geo.common.kernel.QuadraticEquationRepresentable;
import com.bingbaihanji.geo.common.kernel.arithmetic.TextValue;
import com.bingbaihanji.geo.common.kernel.geos.Animatable;
import com.bingbaihanji.geo.common.kernel.geos.GeoBoolean;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.GeoLine;
import com.bingbaihanji.geo.common.kernel.geos.GeoNumeric;
import com.bingbaihanji.geo.common.kernel.geos.GeoSegment;
import com.bingbaihanji.geo.common.kernel.geos.Traceable;
import com.bingbaihanji.geo.common.kernel.implicit.GeoImplicit;
import com.bingbaihanji.geo.common.kernel.kernelND.CoordStyle;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoQuadricND;
import com.bingbaihanji.geo.common.kernel.kernelND.ViewCreator;
import com.bingbaihanji.geo.common.main.App;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.geo.common.plugin.EventType;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.euclidian.EuclidianViewFx;
import com.bingbaihanji.gfv.gui.GfvGuiManager;
import com.bingbaihanji.gfv.gui.GfvIcon;

import javafx.scene.Node;
import javafx.scene.control.CheckMenuItem;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.CustomMenuItem;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.input.MouseEvent;

/**
 * 绘图区对象右键菜单（对照 GeoGebra desktop 的 ContextMenuGeoElementD 移植）。
 * <p>
 * 复用公共 {@link ContextMenuGeoElement} 的动作方法，使用 JavaFX {@link ContextMenu} 呈现。
 */
public class GfvContextMenuGeoElement extends ContextMenuGeoElement {

    protected final GfvApp app;
    protected final GfvGuiManager gui;
    protected final Localization loc;
    protected final ContextMenu popup = new ContextMenu();

    public GfvContextMenuGeoElement(GfvApp app, GfvGuiManager gui, ArrayList<GeoElement> geos) {
        super(app);
        this.app = app;
        this.gui = gui;
        this.loc = app.getLocalization();
        setGeos(geos);
        setGeo(geos.get(0));

        String title;
        if (geos.size() == 1) {
            title = GfvIcon.toPlainText(getDescription(geos.get(0), false));
        } else {
            title = loc.getMenu("Selection");
        }
        if (title == null || title.trim().isEmpty()) {
            title = geos.get(0).getLabelSimple();
        }
        addTitle(title);

        if (gui.showView(App.VIEW_ALGEBRA)) {
            addCoordsModeItems();
            addLineItems();
            addConicItems();
            addUserInputItem();
        }
        addForAllItems();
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

    private void addTitle(String title) {
        Label label = new Label(title);
        label.setStyle("-fx-font-weight: bold;");
        label.setPadding(new javafx.geometry.Insets(4, 8, 4, 8));
        label.addEventHandler(MouseEvent.MOUSE_CLICKED, e -> popup.hide());
        CustomMenuItem header = new CustomMenuItem(label, true);
        popup.getItems().add(header);
        popup.getItems().add(new SeparatorMenuItem());
    }

    private MenuItem addAction(String text, Runnable action) {
        MenuItem item = new MenuItem(text);
        item.setOnAction(e -> action.run());
        popup.getItems().add(item);
        return item;
    }

    private void addCheckItem(String text, boolean selected, Runnable action) {
        CheckMenuItem item = new CheckMenuItem(text);
        item.setSelected(selected);
        item.setOnAction(e -> action.run());
        popup.getItems().add(item);
    }

    // ------------------------------------------------------------------
    // 坐标/方程形式
    // ------------------------------------------------------------------

    private void addCoordsModeItems() {
        GeoElement geo = getGeo();
        if (!(geo instanceof CoordStyle) || geo instanceof GeoLine) {
            return;
        }
        if (geo.isProtected(EventType.UPDATE)) {
            return;
        }
        int mode = ((CoordStyle) geo).getToStringMode();
        switch (mode) {
            case Kernel.COORD_POLAR:
                addAction(loc.getMenu("CartesianCoords"), () -> setCoordStyle(Kernel.COORD_CARTESIAN));
                break;
            case Kernel.COORD_CARTESIAN:
                addAction(loc.getMenu("PolarCoords"), () -> setCoordStyle(Kernel.COORD_POLAR));
                break;
            case Kernel.COORD_SPHERICAL:
                addAction(loc.getMenu("CartesianCoords"), () -> setCoordStyle(Kernel.COORD_CARTESIAN_3D));
                break;
            case Kernel.COORD_CARTESIAN_3D:
                addAction(loc.getMenu("Spherical"), () -> setCoordStyle(Kernel.COORD_SPHERICAL));
                break;
            default:
                break;
        }
    }

    private void addLineItems() {
        GeoElement geo = getGeo();
        if (!(geo instanceof GeoLine) || geo instanceof GeoSegment) {
            return;
        }
        GeoLine line = (GeoLine) geo;
        LinearEquationRepresentable.Form mode = line.getEquationForm();
        if (mode != LinearEquationRepresentable.Form.IMPLICIT) {
            addAction(loc.getMenu("Equation") + " " + loc.getMenu("ImplicitLineEquation"),
                    this::equationImplicitEquationCmd);
        }
        if (mode != LinearEquationRepresentable.Form.EXPLICIT) {
            addAction(loc.getMenu("Equation") + " " + loc.getMenu("ExplicitLineEquation"),
                    this::equationExplicitEquationCmd);
        }
        if (mode != LinearEquationRepresentable.Form.PARAMETRIC) {
            addAction(loc.getMenu("ParametricForm"), this::parametricFormCmd);
        }
        if (mode != LinearEquationRepresentable.Form.GENERAL) {
            addAction(loc.getMenu("Equation") + " " + loc.getMenu("GeneralLineEquation"),
                    this::equationGeneralLineEquationCmd);
        }
    }

    private void addConicItems() {
        GeoElement geo = getGeo();
        if (!ConicEqnModel.isValid(geo)) {
            return;
        }
        GeoQuadricND conic = (GeoQuadricND) geo;
        boolean specificPossible = conic.isSpecificFormPossible();
        boolean explicitPossible = conic.isExplicitFormPossible();
        boolean vertexFormPossible = conic.isVertexFormPossible();
        boolean conicformPossible = conic.isConicFormPossible();
        boolean userPossible = conic.getDefinition() != null;
        if (!(specificPossible || explicitPossible || userPossible)) {
            return;
        }
        QuadraticEquationRepresentable.Form form = conic.getEquationForm();
        if (form != QuadraticEquationRepresentable.Form.IMPLICIT) {
            addAction(ConicEqnModel.getImplicitEquation(conic, loc, true),
                    this::implicitConicEquationCmd);
        }
        if (specificPossible && form != QuadraticEquationRepresentable.Form.SPECIFIC) {
            String conicEqn = conic.getSpecificEquationLabel();
            if (conicEqn != null) {
                addAction(loc.getMenu("Equation") + " " + conicEqn, this::equationConicEqnCmd);
            }
        }
        if (explicitPossible && form != QuadraticEquationRepresentable.Form.EXPLICIT) {
            addAction(loc.getMenu("Equation") + " " + loc.getMenu("ExplicitConicEquation"),
                    this::equationExplicitConicEquationCmd);
        }
        if (vertexFormPossible && form != QuadraticEquationRepresentable.Form.VERTEX) {
            addAction(loc.getMenu("Equation") + " " + loc.getMenu("ParabolaVertexForm"),
                    this::equationVertexEquationCmd);
        }
        if (conicformPossible && form != QuadraticEquationRepresentable.Form.CONICFORM) {
            addAction(loc.getMenu("Equation") + " " + loc.getMenu("ParabolaConicForm"),
                    this::equationConicformEquationCmd);
        }
    }

    private void addUserInputItem() {
        GeoElement geo = getGeo();
        if (geo instanceof GeoImplicit) {
            final GeoImplicit inputElement = (GeoImplicit) geo;
            if (inputElement.isValidInputForm()) {
                if (inputElement.isInputForm()) {
                    addAction(loc.getMenu("ExpandedForm"), this::implicitConicEquationCmd);
                } else {
                    addAction(loc.getMenu("InputForm"), () -> inputFormCmd(geo));
                }
            }
        } else if (needsInputFormItem(geo)) {
            addAction(loc.getMenu("InputForm"), () -> inputFormCmd(geo));
        }
    }

    // ------------------------------------------------------------------
    // 通用菜单项
    // ------------------------------------------------------------------

    private void addForAllItems() {
        GeoElement geo = getGeo();
        if (geo == null) {
            return;
        }
        if (geo.isDrawable()) {
            if (geo.isEuclidianToggleable()) {
                addCheckItem(loc.getMenu("ShowObject"), geo.isSetEuclidianVisible(), this::showObjectCmd);
            }
            if (geo.isLabelShowable()) {
                addCheckItem(loc.getMenu("ShowLabel"), isLabelShown(), this::showLabelCmd);
            }
            if (geo.isTraceable()) {
                addCheckItem(loc.getMenu("TraceOn"), ((Traceable) geo).getTrace(), this::traceCmd);
            }
            if (geo.isAnimatable()) {
                addCheckItem(loc.getMenu("Animating"),
                        ((Animatable) geo).isAnimating()
                                && app.getKernel().getAnimationManager().isRunning(),
                        this::animationCmd);
            }
            if (gui.showView(App.VIEW_ALGEBRA) && app.showAuxiliaryObjects()
                    && geo.isAlgebraShowable()) {
                addCheckItem(loc.getMenu("AuxiliaryObject"), geo.isAuxiliaryObject(),
                        this::showObjectAuxiliaryCmd);
            }
            if (geo.isFixable()
                    && (geo.isGeoText() || geo.isGeoImage() || geo.isGeoButton())) {
                addCheckItem(loc.getMenu("FixObject"), geo.isLocked(),
                        () -> fixObjectCmd(!geo.isLocked()));
            } else if (geo.isGeoNumeric()) {
                final GeoNumeric num = (GeoNumeric) geo;
                if (num.isSlider()) {
                    addCheckItem(loc.getMenu("FixObject"), num.isLockedPosition(),
                            () -> fixObjectNumericCmd(num));
                }
            } else if (geo.isGeoBoolean()) {
                addCheckItem(loc.getMenu("FixCheckbox"), geo.isLockedPosition(),
                        this::fixCheckboxCmd);
            }
            if (geo.isPinnable()) {
                addCheckItem(loc.getMenu("AbsoluteScreenLocation"), geo.isPinned(),
                        () -> pinCmd(geo.isPinned()));
            }
            popup.getItems().add(new SeparatorMenuItem());
        }

        ArrayList<GeoElement> geos = getGeos();
        if (geos.size() == 1 && app.letRename() && geo.isRenameable()) {
            addAction(loc.getMenu("Rename"), this::renameCmd);
        }
        if (geos.size() == 1 && geo instanceof TextValue && !geo.isTextCommand()
                && !geo.isProtected(EventType.UPDATE)) {
            addAction(loc.getMenu("Edit"), this::editCmd);
        }
        for (GeoElement selectedGeo : geos) {
            if (selectedGeo instanceof ViewCreator creator) {
                addAction(loc.getPlain("ShowAAs2DView", selectedGeo.getLabelSimple()),
                        () -> creator.setView2DVisible(true));
            }
        }
        if (app.letDelete() && !geo.isProtected(EventType.REMOVE)) {
            addAction(loc.getMenu("Delete"), () -> deleteCmd(false));
        }
        if (app.letShowPropertiesDialog() && geo.hasProperties()) {
            popup.getItems().add(new SeparatorMenuItem());
            addAction(loc.getMenu("Properties") + " ...", this::openPropertiesDialogCmd);
        }
    }
}
