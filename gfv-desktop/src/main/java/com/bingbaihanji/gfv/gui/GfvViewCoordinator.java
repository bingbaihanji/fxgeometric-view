package com.bingbaihanji.gfv.gui;

import com.bingbaihanji.geo.common.euclidian.EuclidianView;
import com.bingbaihanji.geo.common.geogebra3D.kernel3D.geos.GeoElement3D;
import com.bingbaihanji.geo.common.io.XMLStringBuilder;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.main.settings.ProbabilityCalculatorSettings;
import com.bingbaihanji.geo.common.util.debug.Log;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.euclidian.EuclidianViewFx;
import com.bingbaihanji.gfv.euclidian3d.GfvEuclidian3DView;
import com.bingbaihanji.gfv.gui.algebra.GfvAlgebraView;
import com.bingbaihanji.gfv.gui.stylebar.GfvEuclidianStyleBar;
import com.bingbaihanji.gfv.gui.view.GfvCasView;
import com.bingbaihanji.gfv.gui.view.GfvConstructionProtocolView;
import com.bingbaihanji.gfv.gui.view.GfvDataAnalysisView;
import com.bingbaihanji.gfv.gui.view.GfvProbabilityCalculatorView;
import com.bingbaihanji.gfv.gui.view.GfvProbabilityCalculatorXml;
import com.bingbaihanji.gfv.gui.view.GfvSpreadsheetView;

/**
 * GFV 视图协调器.
 * <p>
 * 负责扩展视图(表格, CAS, 构图协议, 概率计算器, 数据分析, 3D 绘图区)的懒创建, 附加与分离,
 * 并协调 {@link GfvLayout} 与各视图的显示状态和页签标题.
 */
public class GfvViewCoordinator {

    private final GfvApp app;
    private final GfvGuiManager gui;
    private GfvSpreadsheetView spreadsheetView;
    private GfvCasView casView;
    private GfvConstructionProtocolView constructionProtocolView;
    private GfvProbabilityCalculatorView probabilityView;
    private GfvDataAnalysisView dataAnalysisView;
    private GfvEuclidian3DView euclidian3DView;

    /**
     * 构造视图协调器.
     *
     * @param app 应用
     * @param gui GUI 管理器
     */
    public GfvViewCoordinator(GfvApp app, GfvGuiManager gui) {
        this.app = app;
        this.gui = gui;
    }

    /**
     * 是否已创建代数区视图.
     *
     * @return 代数区视图非空时返回 true
     */
    public boolean hasAlgebraView() {
        return gui.getAlgebraView() != null;
    }

    /**
     * 代数区视图是否已创建且当前可见.
     *
     * @return 可见时返回 true
     */
    public boolean hasAlgebraViewShowing() {
        GfvAlgebraView algebraView = gui.getAlgebraView();
        GfvLayout layout = gui.getGfvLayout();
        return algebraView != null && layout != null && layout.isAlgebraViewVisible();
    }

    /**
     * 附加代数区视图, 使其显示在布局中.
     */
    public void attachAlgebraView() {
        GfvAlgebraView algebraView = gui.getAlgebraView();
        if (algebraView != null) {
            algebraView.setShowingVisible(true);
        }
    }

    /**
     * 分离代数区视图, 使其从布局中隐藏.
     */
    public void detachAlgebraView() {
        GfvAlgebraView algebraView = gui.getAlgebraView();
        if (algebraView != null) {
            algebraView.setShowingVisible(false);
        }
    }

    /**
     * 查询指定视图当前是否显示.
     *
     * @param viewID 视图编号
     * @return 显示时返回 true
     */
    public boolean showView(int viewID) {
        GfvLayout layout = gui.getGfvLayout();
        if (viewID == GfvApp.VIEW_ALGEBRA) {
            return layout != null && layout.isAlgebraViewVisible();
        }
        if (viewID == GfvApp.VIEW_EUCLIDIAN) {
            return layout != null && layout.isGraphicsViewVisible();
        }
        if (viewID == GfvApp.VIEW_EUCLIDIAN2) {
            return layout != null && layout.isGraphicsView2Visible();
        }
        if (viewID == GfvApp.VIEW_PROPERTIES) {
            return gui.getPropertiesView() != null
                    && gui.getPropertiesView().isShowingAnywhere();
        }
        if (layout == null) {
            return false;
        }
        return switch (viewID) {
            case GfvApp.VIEW_SPREADSHEET -> layout.isExtraViewShowing(viewID);
            case GfvApp.VIEW_CAS -> layout.isExtraViewShowing(viewID);
            case GfvApp.VIEW_CONSTRUCTION_PROTOCOL -> layout.isExtraViewShowing(viewID);
            case GfvApp.VIEW_PROBABILITY_CALCULATOR -> layout.isExtraViewShowing(viewID);
            case GfvApp.VIEW_DATA_ANALYSIS -> layout.isExtraViewShowing(viewID);
            case GfvApp.VIEW_EUCLIDIAN3D -> layout.isExtraViewShowing(viewID);
            default -> false;
        };
    }

    /**
     * 显示或隐藏指定视图, 默认视为永久切换.
     *
     * @param visible 是否显示
     * @param viewId 视图编号
     */
    public void setShowView(boolean visible, int viewId) {
        setShowView(visible, viewId, true);
    }

    /**
     * 显示或隐藏指定视图.
     *
     * @param visible 是否显示
     * @param viewId 视图编号
     * @param isPermanent 是否永久切换
     */
    public void setShowView(boolean visible, int viewId, boolean isPermanent) {
        GfvLayout layout = gui.getGfvLayout();
        if (layout == null) {
            return;
        }
        if (viewId == GfvApp.VIEW_ALGEBRA) {
            layout.setAlgebraViewVisible(visible);
            GfvAlgebraView algebraView = gui.getAlgebraView();
            if (algebraView != null) {
                algebraView.setShowingVisible(visible);
            }
        } else if (viewId == GfvApp.VIEW_EUCLIDIAN) {
            layout.setGraphicsViewVisible(visible);
        } else if (viewId == GfvApp.VIEW_EUCLIDIAN2) {
            if (visible) {
                attachEuclidianView2();
            } else {
                detachEuclidianView2();
            }
        } else if (viewId == GfvApp.VIEW_SPREADSHEET) {
            if (visible) {
                attachSpreadsheetView();
            } else {
                detachSpreadsheetView();
            }
        } else if (viewId == GfvApp.VIEW_CAS) {
            if (visible) {
                attachCasView();
            } else {
                detachCasView();
            }
        } else if (viewId == GfvApp.VIEW_PROPERTIES) {
            if (visible) {
                // 与 DialogManager 一致: 有选区显示对象属性, 无选区显示设置.
                gui.showPropertiesForSelection();
            } else {
                gui.closeSettings();
            }
        } else if (viewId == GfvApp.VIEW_CONSTRUCTION_PROTOCOL) {
            if (visible) {
                attachConstructionProtocolView();
            } else {
                detachConstructionProtocolView();
            }
        } else if (viewId == GfvApp.VIEW_PROBABILITY_CALCULATOR) {
            if (visible) {
                attachProbabilityCalculatorView();
            } else {
                detachProbabilityCalculatorView();
            }
        } else if (viewId == GfvApp.VIEW_DATA_ANALYSIS) {
            if (visible) {
                attachDataAnalysisView();
            } else {
                detachDataAnalysisView();
            }
        } else if (viewId == GfvApp.VIEW_EUCLIDIAN3D) {
            if (visible) {
                attachEuclidian3DView();
            } else {
                detachEuclidian3DView();
            }
        }
        gui.updateMenubar();
    }

    /**
     * 获取表格视图.
     *
     * @return 表格视图, 未创建时为 null
     */
    public GfvSpreadsheetView getSpreadsheetView() {
        return spreadsheetView;
    }

    /**
     * 获取 CAS 视图.
     *
     * @return CAS 视图, 未创建时为 null
     */
    public GfvCasView getCasView() {
        return casView;
    }

    /**
     * 获取构图协议视图.
     *
     * @return 构图协议视图, 未创建时为 null
     */
    public GfvConstructionProtocolView getConstructionProtocolView() {
        return constructionProtocolView;
    }

    /** 仅为绘图区导航创建步骤模型时, 不自动打开作图过程页签. */
    void ensureConstructionNavigation() {
        if (constructionProtocolView == null) {
            constructionProtocolView = new GfvConstructionProtocolView(app);
            constructionProtocolView.setShowingVisible(false);
        }
    }

    /**
     * 获取概率计算器视图.
     *
     * @return 概率计算器视图, 未创建时为 null
     */
    public GfvProbabilityCalculatorView getProbabilityCalculatorView() {
        return probabilityView;
    }

    /**
     * 获取数据分析视图.
     *
     * @return 数据分析视图, 未创建时为 null
     */
    public GfvDataAnalysisView getDataAnalysisView() {
        return dataAnalysisView;
    }

    /**
     * 获取 3D 绘图区视图.
     *
     * @return 3D 绘图区视图, 未创建时为 null
     */
    public GfvEuclidian3DView getEuclidian3DView() {
        return euclidian3DView;
    }

    /**
     * 代数区视图当前是否可见.
     *
     * @return 可见时返回 true
     */
    public boolean isAlgebraViewVisible() {
        GfvLayout layout = gui.getGfvLayout();
        return layout != null && layout.isAlgebraViewVisible();
    }

    /**
     * 显示或隐藏代数区视图, 显示时请求焦点.
     *
     * @param visible 是否显示
     */
    public void setAlgebraViewVisible(boolean visible) {
        setShowView(visible, GfvApp.VIEW_ALGEBRA);
        GfvAlgebraView algebraView = gui.getAlgebraView();
        if (visible && algebraView != null) {
            algebraView.requestFocus();
        }
    }

    /**
     * 样式栏当前是否可见.
     *
     * @return 可见时返回 true
     */
    public boolean isStyleBarVisible() {
        GfvLayout layout = gui.getGfvLayout();
        return layout != null && layout.isStyleBarVisible();
    }

    /**
     * 显示或隐藏样式栏并刷新菜单.
     *
     * @param visible 是否显示
     */
    public void setStyleBarVisible(boolean visible) {
        GfvLayout layout = gui.getGfvLayout();
        if (layout != null) {
            layout.setStyleBarVisible(visible);
        }
        gui.updateMenubar();
    }

    /**
     * 显示或隐藏输入栏并刷新菜单.
     *
     * @param visible 是否显示
     */
    public void setInputBarVisible(boolean visible) {
        app.setShowAlgebraInput(visible, true);
        gui.updateMenubar();
    }

    /**
     * 显示或隐藏输入帮助面板.
     *
     * @param visible 是否显示
     */
    public void setInputHelpVisible(boolean visible) {
        GfvLayout layout = gui.getGfvLayout();
        if (layout != null) {
            layout.setHelpPanelVisible(visible);
        }
    }

    /**
     * 输入帮助面板当前是否可见.
     *
     * @return 可见时返回 true
     */
    public boolean isInputHelpVisible() {
        GfvLayout layout = gui.getGfvLayout();
        return layout != null && layout.isHelpPanelVisible();
    }

    /**
     * 同步布局可见性并刷新菜单.
     */
    public void updateApplicationLayout() {
        GfvLayout layout = gui.getGfvLayout();
        if (layout != null) {
            layout.updateVisibility();
        }
        gui.updateMenubar();
    }

    /**
     * 刷新所有已打开扩展视图的文案与页签标题.
     */
    public void updateExtraViewLabels() {
        if (spreadsheetView != null) {
            spreadsheetView.setLabels();
        }
        if (casView != null) {
            casView.setLabels();
        }
        if (constructionProtocolView != null) {
            constructionProtocolView.setLabels();
        }
        if (probabilityView != null) {
            probabilityView.setLabels();
        }
        if (dataAnalysisView != null) {
            dataAnalysisView.setLabels();
        }
        if (euclidian3DView != null) {
            euclidian3DView.setLabels();
        }
        GfvEuclidianStyleBar styleBar2 = gui.getStyleBar2();
        if (styleBar2 != null) {
            styleBar2.setLabels();
        }
        GfvLayout layout = gui.getGfvLayout();
        if (layout != null) {
            layout.setExtraViewTitle(GfvApp.VIEW_SPREADSHEET, extraViewTitle(GfvApp.VIEW_SPREADSHEET));
            layout.setExtraViewTitle(GfvApp.VIEW_CAS, extraViewTitle(GfvApp.VIEW_CAS));
            layout.setExtraViewTitle(GfvApp.VIEW_CONSTRUCTION_PROTOCOL,
                    extraViewTitle(GfvApp.VIEW_CONSTRUCTION_PROTOCOL));
            layout.setExtraViewTitle(GfvApp.VIEW_PROBABILITY_CALCULATOR,
                    extraViewTitle(GfvApp.VIEW_PROBABILITY_CALCULATOR));
            layout.setExtraViewTitle(GfvApp.VIEW_DATA_ANALYSIS,
                    extraViewTitle(GfvApp.VIEW_DATA_ANALYSIS));
            layout.setExtraViewTitle(GfvApp.VIEW_EUCLIDIAN3D,
                    extraViewTitle(GfvApp.VIEW_EUCLIDIAN3D));
        }
    }

    /**
     * 判断当前构造是否包含可见的 3D 对象.
     *
     * @return 存在可见 3D 对象时返回 true
     */
    public boolean containsVisible3DGeo() {
        try {
            for (GeoElement geo : app.getKernel().getConstruction().getGeoSetConstructionOrder()) {
                if (geo instanceof GeoElement3D && geo.isEuclidianVisible() && geo.isVisibleInView3D()) {
                    return true;
                }
            }
        } catch (RuntimeException e) {
            Log.debug(e);
        }
        return false;
    }

    /**
     * 获取扩展视图页签的本地化标题.
     *
     * @param viewId 视图编号
     * @return 本地化标题, 未知视图返回空字符串
     */
    public String extraViewTitle(int viewId) {
        return switch (viewId) {
            case GfvApp.VIEW_SPREADSHEET -> app.getLocalization().getMenu("Spreadsheet");
            case GfvApp.VIEW_CAS -> app.getLocalization().getMenu("CAS");
            case GfvApp.VIEW_CONSTRUCTION_PROTOCOL -> app.getLocalization().getMenu("ConstructionProtocol");
            case GfvApp.VIEW_PROBABILITY_CALCULATOR -> app.getLocalization().getMenu("ProbabilityCalculator");
            case GfvApp.VIEW_DATA_ANALYSIS -> app.getLocalization().getMenu("DataAnalysis");
            case GfvApp.VIEW_EUCLIDIAN3D -> app.getLocalization().getMenu("GraphicsView3D");
            default -> "";
        };
    }

    /**
     * 获取概率计算器的 XML 配置.
     *
     * @param sb XML 构建器
     */
    public void getProbabilityCalculatorXML(XMLStringBuilder sb) {
        if (probabilityView != null) {
            probabilityView.getXML(sb);
            return;
        }
        ProbabilityCalculatorSettings settings = app.getSettings().getProbCalcSettings();
        if (settings != null && settings.isIntervalSet()) {
            GfvProbabilityCalculatorXml.write(sb, settings);
        }
    }

    /**
     * 是否已创建表格视图.
     *
     * @return 表格视图非空时返回 true
     */
    public boolean hasSpreadsheetView() {
        return spreadsheetView != null;
    }

    /**
     * 是否已创建 CAS 视图.
     *
     * @return CAS 视图非空时返回 true
     */
    public boolean hasCasView() {
        return casView != null;
    }

    /**
     * 是否已创建概率计算器视图.
     *
     * @return 概率计算器视图非空时返回 true
     */
    public boolean hasProbabilityCalculator() {
        return probabilityView != null;
    }

    /**
     * 是否已创建数据分析视图.
     *
     * @return 数据分析视图非空时返回 true
     */
    public boolean hasDataAnalysisView() {
        return dataAnalysisView != null;
    }

    /**
     * 刷新表格列宽对应的文案.
     */
    public void updateSpreadsheetColumnWidths() {
        if (spreadsheetView != null) {
            spreadsheetView.setLabels();
        }
    }

    /**
     * 表格视图是否拥有焦点, 当前实现不持有焦点.
     *
     * @return 恒为 false
     */
    public boolean isSpreadsheetFocused() {
        return false;
    }

    /**
     * 滚动表格视图到指定对象所在单元格.
     *
     * @param geo 对象
     * @param labelNew 新标签
     */
    public void scrollSpreadsheetToCell(GeoElement geo, String labelNew) {
        if (spreadsheetView == null || geo == null) {
            return;
        }
        var coords = geo.getSpreadsheetCoords();
        if (coords != null) {
            spreadsheetView.scrollToCell(coords.row, coords.column);
        }
    }

    /**
     * 是否正在使用构图协议视图.
     *
     * @return 构图协议视图非空时返回 true
     */
    public boolean isUsingConstructionProtocol() {
        return constructionProtocolView != null;
    }

    /**
     * 刷新构图协议视图内容.
     */
    public void updateConstructionProtocol() {
        if (constructionProtocolView != null) {
            constructionProtocolView.update();
        }
    }

    /**
     * 写入扩展视图相关的 XML.
     *
     * @param sb XML 构建器
     */
    public void getExtraViewsXML(XMLStringBuilder sb) {
        if (isUsingConstructionProtocol()) {
            gui.getConsProtocolXML(sb);
        }
        // 简化版数据分析视图未实现 IDataAnalysisListener/Model XML
    }

    /**
     * 应用代数区视图设置并重载条目.
     */
    public void applyAlgebraViewSettings() {
        GfvAlgebraView algebraView = gui.getAlgebraView();
        if (algebraView != null) {
            algebraView.reloadItems();
        }
    }

    /**
     * 附加表格视图, 首次使用时懒创建.
     */
    public void attachSpreadsheetView() {
        if (spreadsheetView == null) {
            spreadsheetView = new GfvSpreadsheetView(app, gui);
        }
        GfvLayout layout = gui.getGfvLayout();
        layout.showExtraView(GfvApp.VIEW_SPREADSHEET, extraViewTitle(GfvApp.VIEW_SPREADSHEET),
                spreadsheetView);
        layout.updateVisibility();
    }

    /**
     * 分离表格视图.
     */
    public void detachSpreadsheetView() {
        GfvLayout layout = gui.getGfvLayout();
        if (layout != null) {
            layout.hideExtraView(GfvApp.VIEW_SPREADSHEET);
        }
    }

    /**
     * 附加数据分析视图, 已创建时重新分析数据.
     */
    public void attachDataAnalysisView() {
        if (dataAnalysisView == null) {
            dataAnalysisView = new GfvDataAnalysisView(app, gui);
        } else {
            dataAnalysisView.analyze();
        }
        GfvLayout layout = gui.getGfvLayout();
        layout.showExtraView(GfvApp.VIEW_DATA_ANALYSIS, extraViewTitle(GfvApp.VIEW_DATA_ANALYSIS),
                dataAnalysisView);
        layout.updateVisibility();
    }

    /**
     * 分离数据分析视图.
     */
    public void detachDataAnalysisView() {
        GfvLayout layout = gui.getGfvLayout();
        if (layout != null) {
            layout.hideExtraView(GfvApp.VIEW_DATA_ANALYSIS);
        }
    }

    /**
     * 附加第二 2D 绘图区, 首次使用时懒创建独立视图与样式栏并接入布局.
     */
    public void attachEuclidianView2() {
        GfvLayout layout = gui.getGfvLayout();
        if (layout == null) {
            return;
        }
        EuclidianViewFx ev2 = (EuclidianViewFx) gui.getEuclidianView2(1);
        if (ev2 == null) {
            return;
        }
        GfvEuclidianStyleBar styleBar2 = gui.getStyleBar2();
        layout.setView2Node(ev2.getContainer());
        layout.setStyleBar2Node(styleBar2);
        layout.setGraphicsView2Visible(true);
        layout.updateVisibility();
        ev2.updateFonts();
        ev2.repaint();
    }

    /**
     * 分离第二 2D 绘图区, 保留视图实例以便再次显示.
     */
    public void detachEuclidianView2() {
        GfvLayout layout = gui.getGfvLayout();
        if (layout != null) {
            layout.setGraphicsView2Visible(false);
            layout.updateVisibility();
        }
        EuclidianView activeView = app.getActiveEuclidianView();
        if (activeView != null && activeView.getViewID() == GfvApp.VIEW_EUCLIDIAN2) {
            app.setActiveView(GfvApp.VIEW_EUCLIDIAN);
        }
    }

    /**
     * 显示 3D 绘图区, 首次使用时懒创建并复用 OpenGL 视口.
     */
    public void attachEuclidian3DView() {
        if (euclidian3DView == null) {
            euclidian3DView = new GfvEuclidian3DView(app);
        } else {
            euclidian3DView.setLabels();
            euclidian3DView.applyViewSettingsFromStore();
        }
        GfvLayout layout = gui.getGfvLayout();
        layout.showExtraView(GfvApp.VIEW_EUCLIDIAN3D, extraViewTitle(GfvApp.VIEW_EUCLIDIAN3D),
                euclidian3DView);
        layout.updateVisibility();
        euclidian3DView.rebuildNow();
    }

    /**
     * 隐藏 3D 绘图区.
     */
    public void detachEuclidian3DView() {
        GfvLayout layout = gui.getGfvLayout();
        if (layout != null) {
            layout.hideExtraView(GfvApp.VIEW_EUCLIDIAN3D);
        }
    }

    /**
     * 附加 CAS 视图, 首次使用时懒创建.
     */
    public void attachCasView() {
        if (casView == null) {
            casView = new GfvCasView(app, gui);
        }
        GfvLayout layout = gui.getGfvLayout();
        layout.showExtraView(GfvApp.VIEW_CAS, extraViewTitle(GfvApp.VIEW_CAS), casView);
        layout.updateVisibility();
    }

    /**
     * 分离 CAS 视图.
     */
    public void detachCasView() {
        GfvLayout layout = gui.getGfvLayout();
        if (layout != null) {
            layout.hideExtraView(GfvApp.VIEW_CAS);
        }
    }

    /**
     * 附加构图协议视图, 已创建时刷新内容.
     */
    public void attachConstructionProtocolView() {
        if (constructionProtocolView == null) {
            constructionProtocolView = new GfvConstructionProtocolView(app);
        } else {
            constructionProtocolView.setShowingVisible(true);
        }
        GfvLayout layout = gui.getGfvLayout();
        layout.showExtraView(GfvApp.VIEW_CONSTRUCTION_PROTOCOL,
                extraViewTitle(GfvApp.VIEW_CONSTRUCTION_PROTOCOL), constructionProtocolView.getNode());
    }

    /**
     * 分离构图协议视图.
     */
    public void detachConstructionProtocolView() {
        if (constructionProtocolView != null) {
            constructionProtocolView.setShowingVisible(false);
        }
        GfvLayout layout = gui.getGfvLayout();
        if (layout != null) {
            layout.hideExtraView(GfvApp.VIEW_CONSTRUCTION_PROTOCOL);
        }
    }

    /**
     * 附加概率计算器视图, 已创建时重绘分布图.
     */
    public void attachProbabilityCalculatorView() {
        if (probabilityView == null) {
            probabilityView = new GfvProbabilityCalculatorView(app, gui);
        } else {
            probabilityView.redrawPlot();
        }
        GfvLayout layout = gui.getGfvLayout();
        layout.showExtraView(GfvApp.VIEW_PROBABILITY_CALCULATOR,
                extraViewTitle(GfvApp.VIEW_PROBABILITY_CALCULATOR), probabilityView);
        layout.updateVisibility();
    }

    /**
     * 分离概率计算器视图.
     */
    public void detachProbabilityCalculatorView() {
        GfvLayout layout = gui.getGfvLayout();
        if (layout != null) {
            layout.hideExtraView(GfvApp.VIEW_PROBABILITY_CALCULATOR);
        }
    }
}
