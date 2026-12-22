package com.bingbaihanji.gfv.plugin;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Supplier;

import com.bingbaihanji.geo.common.euclidian.EuclidianView;
import com.bingbaihanji.geo.common.kernel.CommandLookupStrategy;
import com.bingbaihanji.geo.common.kernel.Construction;
import com.bingbaihanji.geo.common.kernel.Kernel;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoElementND;
import com.bingbaihanji.geo.common.main.error.ErrorHandler;
import com.bingbaihanji.geo.common.main.error.ErrorHelper;
import com.bingbaihanji.geo.common.plugin.GgbAPI;
import com.bingbaihanji.geo.common.util.AsyncOperation;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.euclidian.EuclidianViewFx;
import com.bingbaihanji.gfv.export.GfvExportService;
import com.bingbaihanji.gfv.gui.GfvGuiManager;
import com.bingbaihanji.gfv.plugin.api.GfvCommandResult;
import com.bingbaihanji.gfv.plugin.api.GfvDrawingApi;
import com.bingbaihanji.gfv.plugin.api.GfvObjectInfo;

import javafx.application.Platform;

/**
 * 基于当前活动 GFV 应用实现的绘图构造宿主 API.
 * <p>
 * 所有操作均同步调度到 JavaFX 线程执行, 供插件后台线程安全调用.
 */
public final class GfvDrawingHost implements GfvDrawingApi {

    // 等待 JavaFX 线程执行绘图操作的最长时间, 单位秒
    private static final long FX_TIMEOUT_SECONDS = 20L;

    // 活动应用提供者
    private final Supplier<GfvApp> appSupplier;

    /**
     * 构造绘图宿主 API.
     *
     * @param appSupplier 活动应用提供者, 可能返回 null
     */
    public GfvDrawingHost(Supplier<GfvApp> appSupplier) {
        this.appSupplier = Objects.requireNonNull(appSupplier, "appSupplier");
    }

    @Override
    public GfvCommandResult evalCommand(String command) {
        if (command == null || command.isBlank()) {
            return GfvCommandResult.failure("Command must not be blank.");
        }
        return onFx(() -> evalCommandOnFx(requireApp(), command));
    }

    @Override
    public List<GfvObjectInfo> listObjects() {
        return onFx(() -> {
            GfvApp app = requireApp();
            GgbAPI api = app.getGgbApi();
            Construction construction = app.getKernel().getConstruction();
            List<GfvObjectInfo> result = new ArrayList<>();
            for (GeoElement geo : construction.getGeoSetConstructionOrder()) {
                if (geo == null || app.getKernel().isAxis(geo)) {
                    continue;
                }
                String label = geo.getLabelSimple();
                if (label == null || label.isBlank()) {
                    continue;
                }
                result.add(new GfvObjectInfo(label, api.getObjectType(label),
                        api.getDefinitionString(label), api.getValueString(label)));
            }
            return List.copyOf(result);
        });
    }

    @Override
    public boolean deleteObject(String label) {
        if (label == null || label.isBlank()) {
            return false;
        }
        return onFx(() -> {
            GfvApp app = requireApp();
            if (!app.getGgbApi().exists(label)) {
                return false;
            }
            app.getGgbApi().deleteObject(label);
            app.getKernel().notifyRepaint();
            return true;
        });
    }

    @Override
    public void clearConstruction() {
        onFx(() -> {
            GfvApp app = requireApp();
            GfvGuiManager gui = app.getGfvGuiManager();
            app.fileNew();
            app.resetCurrentFile();
            app.setTmpPerspective(null);
            if (gui != null) {
                gui.detachEuclidian3DView();
                app.setSaved();
                gui.updateGUIafterLoadFile(true, false);
            }
            app.getKernel().notifyRepaint();
            return null;
        });
    }

    @Override
    public void setCoordSystem(double xmin, double xmax, double ymin, double ymax) {
        validateFinite(xmin, "xmin");
        validateFinite(xmax, "xmax");
        validateFinite(ymin, "ymin");
        validateFinite(ymax, "ymax");
        if (xmin >= xmax || ymin >= ymax) {
            throw new IllegalArgumentException("Coordinate bounds must satisfy xmin < xmax and ymin < ymax");
        }
        onFx(() -> {
            GfvApp app = requireApp();
            app.getGgbApi().setCoordSystem(xmin, xmax, ymin, ymax);
            app.getKernel().notifyRepaint();
            return null;
        });
    }

    @Override
    public void setAxesVisible(boolean xAxisVisible, boolean yAxisVisible) {
        onFx(() -> {
            GfvApp app = requireApp();
            app.getGgbApi().setAxesVisible(xAxisVisible, yAxisVisible);
            app.getKernel().notifyRepaint();
            return null;
        });
    }

    @Override
    public void setGridVisible(boolean visible) {
        onFx(() -> {
            GfvApp app = requireApp();
            app.getGgbApi().setGridVisible(visible);
            app.getKernel().notifyRepaint();
            return null;
        });
    }

    @Override
    public String exportPngBase64(double scale) {
        if (!Double.isFinite(scale) || scale <= 0) {
            throw new IllegalArgumentException("scale must be a positive finite number");
        }
        return onFx(() -> {
            GfvApp app = requireApp();
            EuclidianView view = app.getEuclidianView1();
            if (!(view instanceof EuclidianViewFx fxView)) {
                throw new IllegalStateException("2D graphics view is unavailable");
            }
            try {
                return GfvExportService.pngBase64(fxView, scale, false);
            } catch (IOException e) {
                throw new IllegalStateException("Failed to encode PNG snapshot", e);
            }
        });
    }

    /**
     * 在 JavaFX 线程上执行 GeoGebra 命令并收集错误信息.
     *
     * @param app 应用实例
     * @param command 命令文本
     * @return 命令执行结果
     */
    private GfvCommandResult evalCommandOnFx(GfvApp app, String command) {
        Kernel kernel = app.getKernel();
        CapturingErrorHandler errorHandler = new CapturingErrorHandler();
        List<String> labels = new ArrayList<>();
        CommandLookupStrategy previousStrategy = kernel.getCommandLookupStrategy();
        kernel.setCommandLookupStrategy(CommandLookupStrategy.XML);
        try {
            String[] lines = command.split("\\R");
            for (String rawLine : lines) {
                String line = rawLine.trim();
                if (line.isEmpty()) {
                    continue;
                }
                try {
                    GeoElementND[] result = kernel.getAlgebraProcessor()
                            .processAlgebraCommandNoExceptionHandling(line, true, errorHandler, false, null);
                    if (result != null) {
                        for (GeoElementND geo : result) {
                            if (geo == null) {
                                continue;
                            }
                            String label = geo.getLabelSimple();
                            if (label != null && !label.isEmpty() && !labels.contains(label)) {
                                labels.add(label);
                            }
                        }
                    }
                } catch (Exception e) {
                    ErrorHelper.handleException(e, app, errorHandler);
                }
                if (errorHandler.hasError()) {
                    break;
                }
            }
        } finally {
            kernel.setCommandLookupStrategy(previousStrategy);
        }
        if (errorHandler.hasError()) {
            return new GfvCommandResult(false, labels, errorHandler.message());
        }
        app.getKernel().notifyRepaint();
        return GfvCommandResult.ok(labels);
    }

    /**
     * 获取当前活动应用, 无窗口时抛出 IllegalStateException.
     *
     * @return 应用实例
     */
    private GfvApp requireApp() {
        GfvApp app = appSupplier.get();
        if (app == null) {
            throw new IllegalStateException("No active GeoFunVis window");
        }
        return app;
    }

    /**
     * 同步调度到 JavaFX 线程执行.
     *
     * @param action 任务
     * @param <T> 返回值类型
     * @return 任务返回值
     */
    private <T> T onFx(Callable<T> action) {
        if (Platform.isFxApplicationThread()) {
            try {
                return action.call();
            } catch (Exception e) {
                if (e instanceof RuntimeException runtimeException) {
                    throw runtimeException;
                }
                throw new IllegalStateException("Drawing action failed", e);
            }
        }
        FutureTask<T> task = new FutureTask<>(action);
        try {
            Platform.runLater(task);
            return task.get(FX_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while waiting for JavaFX thread", e);
        } catch (TimeoutException e) {
            throw new IllegalStateException("Timed out waiting for JavaFX thread", e);
        } catch (ExecutionException e) {
            Throwable cause = e.getCause();
            if (cause instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }
            if (cause instanceof Error error) {
                throw error;
            }
            throw new IllegalStateException("Drawing action failed", cause);
        } catch (IllegalStateException e) {
            throw new IllegalStateException("JavaFX toolkit is not running", e);
        }
    }

    /**
     * 校验数值是否为有限数.
     *
     * @param value 待校验数值
     * @param name 参数名
     */
    private static void validateFinite(double value, String name) {
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException(name + " must be a finite number");
        }
    }

    /**
     * 收集 GeoGebra 命令错误而不弹出界面提示的错误处理器.
     */
    private static final class CapturingErrorHandler implements ErrorHandler {

        // 收集到的错误文本
        private final List<String> messages = new ArrayList<>();
        // 当前命令名
        private String currentCommand;

        @Override
        public void showError(String msg) {
            if (msg != null && !msg.isBlank()) {
                messages.add(msg);
            }
        }

        @Override
        public void showCommandError(String command, String message) {
            currentCommand = command;
            if (message != null && !message.isBlank()) {
                if (command == null || command.isBlank()) {
                    messages.add(message);
                } else {
                    messages.add(command + ": " + message);
                }
            }
        }

        @Override
        public String getCurrentCommand() {
            return currentCommand;
        }

        @Override
        public boolean onUndefinedVariables(String string, AsyncOperation<String[]> callback) {
            return false;
        }

        @Override
        public void resetError() {
            // 无需重置界面状态
        }

        // 是否存在错误
        private boolean hasError() {
            return !messages.isEmpty();
        }

        // 汇总错误文本
        private String message() {
            return String.join("\n", messages);
        }
    }
}
