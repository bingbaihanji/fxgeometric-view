package com.bingbaihanji.gfv.gui;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BooleanSupplier;

import com.bingbaihanji.geo.common.io.layout.DockPanelData;
import com.bingbaihanji.geo.common.io.layout.Perspective;
import com.bingbaihanji.geo.common.util.debug.Log;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.GfvFrame;
import com.bingbaihanji.gfv.euclidian3d.GfvEuclidian3DView;
import com.bingbaihanji.gfv.gui.algebra.GfvAlgebraView;
import com.bingbaihanji.gfv.gui.inputbar.GfvAlgebraInput;
import com.bingbaihanji.gfv.gui.view.GfvProbabilityCalculatorView;
import com.bingbaihanji.gfv.i18n.I18nUtil;

import javafx.application.Platform;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

/**
 * GFV 文件流程协作类.
 * <p>
 * 负责最近文件列表, 首选窗口尺寸, 打开/保存/新建/退出等文件生命周期操作,
 * 以及加载文件后的界面刷新和目录记忆.
 */
public class GfvFileWorkflow {

    private static final int MAX_RECENT_FILES = 8;
    private static final int MIN_WINDOW_WIDTH = 400;
    private static final int MIN_WINDOW_HEIGHT = 300;
    private static final AtomicBoolean EXITING_ALL = new AtomicBoolean(false);

    private final GfvApp app;
    private final GfvGuiManager gui;
    private final GfvViewCoordinator viewCoordinator;
    private final Runnable exitAction;
    private final LinkedList<File> recentFiles = new LinkedList<>();
    private File lastDirectory;
    private int preferredWindowWidth = GfvApp.DEFAULT_WINDOW_WIDTH;
    private int preferredWindowHeight = GfvApp.DEFAULT_WINDOW_HEIGHT;

    /**
     * 构造文件流程协作类.
     *
     * @param app 应用
     * @param gui GUI 管理器
     * @param viewCoordinator 视图协调器
     */
    public GfvFileWorkflow(GfvApp app, GfvGuiManager gui, GfvViewCoordinator viewCoordinator) {
        this(app, gui, viewCoordinator, Platform::exit);
    }

    /**
     * 构造文件流程协作类并指定退出应用的动作.
     *
     * @param app 应用
     * @param gui GUI 管理器
     * @param viewCoordinator 视图协调器
     * @param exitAction 关闭最后一个窗口后执行的退出动作, 为 null 时使用 Platform.exit
     */
    GfvFileWorkflow(GfvApp app, GfvGuiManager gui, GfvViewCoordinator viewCoordinator,
            Runnable exitAction) {
        this.app = app;
        this.gui = gui;
        this.viewCoordinator = viewCoordinator;
        if (exitAction == null) {
            this.exitAction = Platform::exit;
        } else {
            this.exitAction = exitAction;
        }
    }

    /**
     * 获取最近文件列表.
     *
     * @return 最近文件列表
     */
    public List<File> getRecentFiles() {
        return recentFiles;
    }

    /**
     * 从偏好设置恢复最近文件列表, 去重并截断到上限.
     *
     * @param files 偏好设置中的最近文件
     */
    public void setRecentFilesFromPreferences(List<File> files) {
        recentFiles.clear();
        if (files != null) {
            for (File file : files) {
                if (file != null && !recentFiles.contains(file)) {
                    recentFiles.add(file);
                }
                if (recentFiles.size() >= MAX_RECENT_FILES) {
                    break;
                }
            }
        }
        gui.updateMenubar();
    }

    /**
     * 获取首选窗口宽度.
     *
     * @return 窗口宽度
     */
    public int getPreferredWindowWidth() {
        return preferredWindowWidth;
    }

    /**
     * 获取首选窗口高度.
     *
     * @return 窗口高度
     */
    public int getPreferredWindowHeight() {
        return preferredWindowHeight;
    }

    /**
     * 设置首选窗口尺寸, 小于下限的值会被忽略.
     *
     * @param width 窗口宽度
     * @param height 窗口高度
     */
    public void setPreferredWindowSize(int width, int height) {
        if (width >= MIN_WINDOW_WIDTH) {
            preferredWindowWidth = width;
        }
        if (height >= MIN_WINDOW_HEIGHT) {
            preferredWindowHeight = height;
        }
    }

    /**
     * 获取最近一次使用的目录.
     *
     * @return 目录, 未知时为 null
     */
    File getLastDirectory() {
        return lastDirectory;
    }

    /**
     * 记录最近一次使用的目录.
     *
     * @param directory 目录
     */
    void setLastDirectory(File directory) {
        this.lastDirectory = directory;
    }

    /**
     * 把文件加入最近文件列表头部并刷新菜单.
     *
     * @param file 文件
     */
    private void addRecentFile(File file) {
        if (file == null) {
            return;
        }
        recentFiles.remove(file);
        recentFiles.addFirst(file);
        while (recentFiles.size() > MAX_RECENT_FILES) {
            recentFiles.removeLast();
        }
        gui.updateMenubar();
    }

    /**
     * 加载文件并刷新界面.
     *
     * @param file 文件
     * @param isMacroFile 是否宏文件
     * @return 加载成功返回 true
     */
    public boolean loadFile(File file, boolean isMacroFile) {
        boolean success = app.loadFile(file);
        if (success) {
            lastDirectory = file.getParentFile();
            addRecentFile(file);
        }
        updateGUIafterLoadFile(success, isMacroFile);
        app.setDefaultCursor();
        return success;
    }

    /**
     * 打开文件选择流程.
     */
    public void openFile() {
        openFileDialog();
    }

    /**
     * 打开新的应用窗口.
     *
     * @return 新窗口, 失败返回 null
     */
    public GfvFrame openNewWindow() {
        GfvFrame frame = gui.getFrame();
        if (frame == null) {
            return null;
        }
        try {
            return frame.openNewWindow();
        } catch (RuntimeException | LinkageError e) {
            Log.debug(e);
            gui.showError(e.getMessage() == null ? e.toString() : e.getMessage());
            return null;
        }
    }

    /**
     * 确认保存后弹出打开文件对话框.
     */
    public void openFileDialog() {
        if (!confirmSaveIfNeeded()) {
            return;
        }
        FileChooser chooser = new FileChooser();
        chooser.setTitle(app.getLocalization().getMenu("Open"));
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter(
                "GeoGebra " + app.getLocalization().getMenu("Files") + " (*.ggb, *.ggt)",
                "*.ggb", "*.ggt"));
        if (lastDirectory != null && lastDirectory.isDirectory()) {
            chooser.setInitialDirectory(lastDirectory);
        }
        Stage stage = gui.getStage();
        File file = stage == null ? null : chooser.showOpenDialog(stage);
        if (file != null) {
            loadFile(file, false);
        }
    }

    /**
     * 打开最近文件, 文件不存在时提示错误.
     *
     * @param file 最近文件
     */
    public void openRecent(File file) {
        if (!confirmSaveIfNeeded()) {
            return;
        }
        if (file != null && file.exists()) {
            loadFile(file, false);
        } else if (file != null) {
            app.showError(I18nUtil.getString("error.fileNotFound", file.getAbsolutePath()));
        }
    }

    /**
     * 新建构造并重置文件状态与界面.
     */
    public void newFile() {
        if (!confirmSaveIfNeeded()) {
            return;
        }
        app.fileNew();
        app.resetCurrentFile();
        app.setTmpPerspective(null);
        gui.detachEuclidian3DView();
        app.setSaved();
        updateGUIafterLoadFile(true, false);
    }

    /**
     * 保存当前文件, 未指定路径时转为另存为.
     *
     * @return 保存成功返回 true
     */
    public boolean save() {
        File current = app.getCurrentFile();
        if (current == null) {
            return saveAs();
        }
        return saveTo(current);
    }

    /**
     * 弹出另存为对话框并保存文件.
     *
     * @return 保存成功返回 true
     */
    public boolean saveAs() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle(app.getLocalization().getMenu("SaveAs"));
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter(
                "GeoGebra " + app.getLocalization().getMenu("Files") + " (*.ggb)", "*.ggb"));
        File current = app.getCurrentFile();
        if (current != null) {
            chooser.setInitialFileName(current.getName());
            if (current.getParentFile() != null) {
                chooser.setInitialDirectory(current.getParentFile());
            }
        } else if (lastDirectory != null && lastDirectory.isDirectory()) {
            chooser.setInitialDirectory(lastDirectory);
        }
        Stage stage = gui.getStage();
        File file = stage == null ? null : chooser.showSaveDialog(stage);
        if (file == null) {
            return false;
        }
        if (!file.getName().toLowerCase().endsWith(".ggb")) {
            file = new File(file.getParentFile(), file.getName() + ".ggb");
        }
        return saveTo(file);
    }

    /**
     * 保存文件到指定路径并更新界面状态.
     *
     * @param file 目标文件
     * @return 保存成功返回 true
     */
    public boolean saveTo(File file) {
        boolean ok = app.saveFile(file);
        if (ok) {
            lastDirectory = file.getParentFile();
            addRecentFile(file);
            gui.updateMenubar();
            GfvFrame frame = gui.getFrame();
            if (frame != null) {
                frame.updateTitle();
            }
            GfvLayout layout = gui.getGfvLayout();
            if (layout != null) {
                layout.setStatusMessage(I18nUtil.getString("status.savedWithPath", file.getAbsolutePath()));
            }
        } else {
            app.showError(I18nUtil.getString("error.saveFailed", file.getAbsolutePath()));
        }
        return ok;
    }

    /**
     * 在关闭前询问是否保存未保存的更改.
     *
     * @return 可以继续关闭时返回 true
     */
    public boolean saveCurrentFile() {
        if (app.isSaved()) {
            return true;
        }
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle(app.getLocalization().getMenu("CloseFile"));
        alert.setHeaderText(app.getLocalization().getMenu("DoYouWantToSaveYourChanges"));
        ButtonType save = new ButtonType(app.getLocalization().getMenu("Save"), ButtonBar.ButtonData.YES);
        ButtonType dontSave =
                new ButtonType(app.getLocalization().getMenu("DontSave"), ButtonBar.ButtonData.NO);
        ButtonType cancel = new ButtonType(app.getLocalization().getMenu("Cancel"), ButtonBar.ButtonData.CANCEL_CLOSE);
        alert.getButtonTypes().setAll(save, dontSave, cancel);
        Stage stage = gui.getStage();
        if (stage != null) {
            alert.initOwner(stage);
        }
        ButtonType result = alert.showAndWait().orElse(cancel);
        if (result == save) {
            return save();
        }
        return result == dontSave;
    }

    /**
     * 需要时确认保存更改.
     *
     * @return 可继续操作时返回 true
     */
    private boolean confirmSaveIfNeeded() {
        return app.isSaved() || saveCurrentFile();
    }

    /**
     * 确认保存后关闭当前窗口, 不触发应用退出.
     *
     * @return 窗口已关闭返回 true, 用户取消保存返回 false
     */
    public boolean closeCurrentWindow() {
        if (!confirmSaveIfNeeded()) {
            return false;
        }
        GfvFrame frame = gui.getFrame();
        if (frame != null) {
            frame.markClosing();
            frame.getStage().close();
        }
        return true;
    }

    /**
     * 确认保存后关闭当前窗口; 仅当没有其他窗口时退出应用.
     */
    public void exitApplication() {
        if (!closeCurrentWindow()) {
            return;
        }
        if (gui.getFrame() == null || GfvFrame.getOpenFrames().isEmpty()) {
            exitAction.run();
        }
    }

    /**
     * 关闭所有已打开窗口; 任一窗口取消保存时停止后续关闭, 全部关闭后退出应用.
     */
    public void exitAllApplication() {
        if (!EXITING_ALL.compareAndSet(false, true)) {
            return;
        }
        try {
            List<BooleanSupplier> closeActions = new ArrayList<>();
            for (GfvFrame frame : GfvFrame.getOpenFrames()) {
                GfvGuiManager frameGui = frame.getGui();
                if (frameGui == null) {
                    closeActions.add(() -> true);
                } else {
                    closeActions.add(frameGui::closeCurrentWindow);
                }
            }
            closeAllWindows(closeActions, exitAction);
        } finally {
            EXITING_ALL.set(false);
        }
    }

    /**
     * 依次关闭全部窗口, 任一窗口取消关闭时停止后续关闭; 全部关闭后执行退出动作.
     *
     * @param closeActions 各窗口关闭动作, 返回 true 表示窗口已关闭
     * @param exitAction 全部窗口关闭后执行的退出动作
     * @return 已执行退出动作返回 true, 中途取消返回 false
     */
    static boolean closeAllWindows(List<BooleanSupplier> closeActions, Runnable exitAction) {
        if (closeActions != null) {
            for (BooleanSupplier closeAction : closeActions) {
                if (closeAction == null || !closeAction.getAsBoolean()) {
                    return false;
                }
            }
        }
        if (exitAction != null) {
            exitAction.run();
        }
        return true;
    }

    /**
     * 文件加载完成后同步视角, 扩展视图, 代数区, 工具栏与菜单状态.
     *
     * @param success 是否加载成功
     * @param isMacroFile 是否宏文件
     */
    public void updateGUIafterLoadFile(boolean success, boolean isMacroFile) {
        GfvLayout layout = gui.getGfvLayout();
        if (success && !isMacroFile) {
            if (layout != null) {
                layout.setPerspectiveOrDefault(app.getTmpPerspective());
            }
            // 按文件保存的视角自动打开/关闭 3D 绘图区
            Perspective perspective = app.getTmpPerspective();
            boolean has3DPanel = false;
            boolean show3D = false;
            if (perspective != null && perspective.getDockPanelData() != null) {
                for (DockPanelData data : perspective.getDockPanelData()) {
                    if (data.getViewId() == GfvApp.VIEW_EUCLIDIAN3D) {
                        has3DPanel = true;
                        show3D = data.isVisible();
                    }
                }
            }
            if (has3DPanel) {
                gui.setShowView(show3D, GfvApp.VIEW_EUCLIDIAN3D);
            } else if (viewCoordinator.containsVisible3DGeo()) {
                // 没有视角信息但构造包含可见 3D 对象时自动打开 3D 绘图区
                gui.attachEuclidian3DView();
            }
            GfvEuclidian3DView euclidian3DView = gui.getGfvEuclidian3DView();
            if (euclidian3DView != null) {
                euclidian3DView.applyViewSettingsFromStore();
                euclidian3DView.rebuildNow();
            }
            GfvAlgebraView algebraView = gui.getAlgebraView();
            if (algebraView != null) {
                algebraView.reloadItems();
            }
            GfvToolbar toolbar = gui.getGfvToolbar();
            if (toolbar != null) {
                toolbar.buildGui();
            }
            app.updateCommandDictionary();
            GfvAlgebraInput algebraInput = gui.getAlgebraInput();
            if (algebraInput != null) {
                algebraInput.getField().reloadCommands();
            }
            app.refreshViews();
            GfvProbabilityCalculatorView probabilityView = gui.getGfvProbabilityView();
            if (probabilityView != null) {
                probabilityView.syncFromSettings();
            }
        }
        gui.updateMenubar();
        GfvFrame frame = gui.getFrame();
        if (frame != null) {
            frame.updateTitle();
        }
        if (layout != null) {
            layout.updateVisibility();
            if (success) {
                layout.setStatusMessage(I18nUtil.getString("status.ready"));
            }
        }
        app.getScriptManager().ggbOnInit();
    }
}
