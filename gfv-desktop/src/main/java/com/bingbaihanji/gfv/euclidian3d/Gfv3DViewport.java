package com.bingbaihanji.gfv.euclidian3d;

import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.IntConsumer;

import com.bingbaihanji.geo.common.main.settings.EuclidianSettings3D;
import com.bingbaihanji.geo.common.util.debug.Log;
import com.bingbaihanji.geo.javafx.image.FxPngEncoder;
import com.bingbaihanji.zonem.api.draw.MeshHandle;
import com.bingbaihanji.zonem.api.structure.ColorSettings;
import com.bingbaihanji.zonem.api.structure.DebugSettings;
import com.bingbaihanji.zonem.api.structure.FogSettings;
import com.bingbaihanji.zonem.api.structure.ImageData;
import com.bingbaihanji.zonem.api.structure.LightingSettings;
import com.bingbaihanji.zonem.api.structure.MaterialData;
import com.bingbaihanji.zonem.api.structure.PipelineSettings;
import com.bingbaihanji.zonem.api.structure.PostProcessSettings;
import com.bingbaihanji.zonem.api.structure.EnvironmentSettings;
import com.bingbaihanji.zonem.api.structure.PrimitiveTopology;
import com.bingbaihanji.zonem.api.structure.RenderFrame;
import com.bingbaihanji.zonem.api.structure.RenderItem;
import com.bingbaihanji.zonem.api.structure.RenderMeshData;
import com.bingbaihanji.zonem.api.structure.RenderSettings;
import com.bingbaihanji.zonem.api.structure.RenderSubMesh;
import com.bingbaihanji.zonem.api.structure.Rgba;
import com.bingbaihanji.zonem.api.structure.VertexFormat;
import com.bingbaihanji.zonem.core.ArcballCamera;
import com.bingbaihanji.zonem.draw.opengl.OpenGlRenderer;
import com.huskerdev.grapl.gl.GLProfile;
import com.huskerdev.openglfx.canvas.GLCanvas;
import com.huskerdev.openglfx.internal.GLInteropType;
import com.huskerdev.openglfx.lwjgl.LWJGLExecutor;

import javafx.application.Platform;
import javafx.geometry.VPos;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontPosture;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;

import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL30;

/**
 * GFV 3D 视口: 封装 ZONEM GLCanvas、OpenGlRenderer 与 ArcballCamera.
 * <p>
 * 负责 GPU 网格上传/销毁、RenderFrame 构建、轨迹球相机交互、GPU 拾取、
 * 截图读取与 JavaFX 覆盖层标签绘制.
 */
public final class Gfv3DViewport extends StackPane {

    /** 点击位移阈值 (像素). */
    private static final double CLICK_THRESHOLD = 3.0;

    private final GLCanvas canvas;
    private final Canvas overlay = new Canvas();
    private final OpenGlRenderer renderer = new OpenGlRenderer();
    private final ArcballCamera camera = ArcballCamera.INSTANCE;

    private final AtomicReference<Gfv3DSceneSnapshot> pendingSnapshot = new AtomicReference<>();
    private final AtomicReference<Gfv3DSceneSnapshot> currentSnapshot = new AtomicReference<>();
    private final AtomicReference<CaptureRequest> captureRequest = new AtomicReference<>();

    // GL 线程独占状态
    private final RenderFrame glFrame = new RenderFrame();
    private final List<RenderItem> glItems = new ArrayList<>();
    private final List<MeshHandle> glHandles = new ArrayList<>();
    private boolean glReady;
    private volatile Gfv3DSceneSnapshot renderedSnapshot;

    // 线程共享状态
    private volatile boolean disposed;
    private volatile int frameCount;
    private volatile int lastDrawCalls;
    private volatile int renderedObjectCount;
    private volatile int renderedPickableCount;
    private volatile int backgroundR = 255;
    private volatile int backgroundG = 255;
    private volatile int backgroundB = 255;
    private volatile boolean pickRequested;
    private volatile int lastPickId = -2;
    private volatile int glFailureCount;
    private int lastRenderWidth;
    private int lastRenderHeight;
    private volatile String lastGlError;

    private final CountDownLatch firstFrameLatch = new CountDownLatch(1);
    private volatile CountDownLatch pickLatch;
    private volatile IntConsumer onPickResult;
    private volatile ContextMenuHandler onContextMenu;
    private volatile boolean toolActive;
    private volatile double[] pendingToolClick;

    // GeoGebra 3D 视图姿态 (角度/比例/投影), 由 <euclidianView3D> 设置应用
    private volatile double poseAngleA = -60.0;
    private volatile double poseAngleB = 20.0;
    private double poseScale = 50.0;
    private boolean poseOrthographic = true;
    private volatile double logicalWidth = 640.0;
    private volatile double logicalHeight = 480.0;
    private volatile boolean posePendingForSize = true;
    private volatile LatexImageProvider latexImageProvider;

    // 覆盖层标签字体缓存, 避免每帧重复构造 JavaFX Font
    private final Map<String, Font> labelFontCache = new HashMap<>();

    /**
     * LaTeX 文本图像提供者 (由 3D 视图注入, 在 FX 线程调用).
     */
    @FunctionalInterface
    public interface LatexImageProvider {
        /**
         * 渲染 LaTeX 文本为图像.
         *
         * @param latex LaTeX 字符串
         * @param fontSize 字号像素
         * @param r 红色分量
         * @param g 绿色分量
         * @param b 蓝色分量
         * @param bold 是否加粗
         * @param italic 是否斜体
         * @param serif 是否衬线
         * @return JavaFX 图像, 失败返回 null
         */
        Image render(String latex, int fontSize, int r, int g, int b, boolean bold,
                boolean italic, boolean serif);
    }

    // 输入状态 (FX 线程)
    private double pressX;
    private double pressY;
    private boolean pressMoved;
    private boolean pressRotate;
    private boolean pressPan;
    private MouseButton pressButton = MouseButton.NONE;

    /**
     * 3D 视图右键菜单回调.
     */
    @FunctionalInterface
    public interface ContextMenuHandler {
        /**
         * 请求显示右键菜单.
         *
         * @param screenX 屏幕 x
         * @param screenY 屏幕 y
         */
        void onContextMenu(double screenX, double screenY);
    }

    /**
     * 截图请求.
     */
    private static final class CaptureRequest {
        private final File file;
        private final CountDownLatch latch = new CountDownLatch(1);
        private volatile boolean success;

        /**
         * 构造截图请求.
         *
         * @param file 输出文件
         */
        private CaptureRequest(File file) {
            this.file = file;
        }
    }

    /**
     * 构造 3D 视口.
     */
    public Gfv3DViewport() {
        setMinSize(160, 120);
        getStyleClass().add("gfv-3d-viewport");

        // 初始化 ZONEM 弧线球相机 (默认姿态在构造末尾按 GeoGebra 3D 设置计算)
        camera.init(640, 480);
        camera.setNearPlane(0.02f);
        camera.setFarPlane(2000f);
        camera.setMinDistance(0.5f);
        camera.setMaxDistance(500.0f);

        // 创建 OpenGL JavaFX 画布
        GLCanvas.Builder builder = new GLCanvas.Builder();
        builder.setExecutor(LWJGLExecutor.LWJGL_MODULE);
        builder.setFlipY(false);
        builder.setMSAA(0);
        builder.setFps(-1.0);
        builder.setSwapBuffers(2);
        builder.setInteropType(GLInteropType.Blit);
        GLCanvas.Builder.ContextDescription.New context =
                new GLCanvas.Builder.ContextDescription.New();
        context.setProfile(GLProfile.CORE);
        context.setGLDebug(false);
        builder.setContextDescription(context);
        canvas = builder.build();
        canvas.setFocusTraversable(true);

        overlay.setMouseTransparent(true);
        overlay.widthProperty().bind(widthProperty());
        overlay.heightProperty().bind(heightProperty());
        getChildren().addAll(canvas, overlay);

        canvas.addOnInitEvent(event -> onGlInit());
        canvas.addOnReshapeEvent(event -> {
            camera.setViewport(event.width, event.height);
            renderer.resize(event.width, event.height);
            Platform.runLater(this::updateOverlay);
        });
        canvas.addOnRenderEvent(event -> onGlRender(event.width, event.height, event.fbo));
        canvas.addOnDisposeEvent(event -> onGlDispose());

        canvas.setOnMousePressed(this::handleMousePressed);
        canvas.setOnMouseDragged(this::handleMouseDragged);
        canvas.setOnMouseReleased(this::handleMouseReleased);
        canvas.setOnScroll(event -> {
            camera.mouseScrolled(event.getDeltaY());
            updateOverlay();
        });
        widthProperty().addListener((obs, oldV, newV) -> {
            logicalWidth = newV.doubleValue();
            handleLogicalSizeChange();
        });
        heightProperty().addListener((obs, oldV, newV) -> {
            logicalHeight = newV.doubleValue();
            handleLogicalSizeChange();
        });
        applyStoredPose(640.0, 480.0);
        posePendingForSize = true;
    }

    /**
     * 处理逻辑尺寸变化: 首次获得有效尺寸后按加载的设置应用相机姿态.
     */
    private void handleLogicalSizeChange() {
        if (logicalWidth > 20.0 && logicalHeight > 20.0 && posePendingForSize) {
            posePendingForSize = false;
            applyStoredPose(logicalWidth, logicalHeight);
        }
        Platform.runLater(this::updateOverlay);
    }


    // ------------------------------------------------------------------
    // GL 线程逻辑
    // ------------------------------------------------------------------

    /**
     * GL 初始化回调.
     */
    private void onGlInit() {
        if (glReady) {
            return;
        }
        try {
            renderer.init();
            glReady = true;
        } catch (Throwable t) {
            recordGlError("renderer init", t);
        }
    }

    /**
     * GL 渲染回调.
     *
     * @param width 视口像素宽
     * @param height 视口像素高
     * @param fbo GLCanvas 当前绑定的帧缓冲 id
     */
    private void onGlRender(int width, int height, int fbo) {
        if (disposed || !glReady) {
            return;
        }
        try {
            // 1) 上传新快照
            Gfv3DSceneSnapshot snapshot = pendingSnapshot.getAndSet(null);
            if (snapshot != null) {
                uploadSnapshot(snapshot);
                renderedSnapshot = snapshot;
                Platform.runLater(this::updateOverlay);
            }
            // 2) 构建并渲染一帧
            RenderFrame frame = prepareFrame(width, height);
            boolean resized = width != lastRenderWidth || height != lastRenderHeight;
            lastRenderWidth = width;
            lastRenderHeight = height;
            if (resized) {
                // ZONEM PostProcessPipeline.resize 会解绑当前 FBO (即便未开启后处理),
                // 重新绑定 GLCanvas FBO 后再渲染一帧, 避免尺寸变化帧画面丢失
                renderer.render(frame);
                GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
                renderer.render(frame);
            } else {
                renderer.render(frame);
            }
            frameCount++;
            RenderStatsHolder.update(this);
            firstFrameLatch.countDown();
            // 3) GPU 拾取
            if (pickRequested) {
                pickRequested = false;
                int id = renderer.pollPickId();
                lastPickId = id;
                CountDownLatch latch = pickLatch;
                if (latch != null) {
                    latch.countDown();
                }
                int pickedId = id;
                IntConsumer callback = onPickResult;
                if (callback != null) {
                    Platform.runLater(() -> callback.accept(pickedId));
                }
            }
            // 4) 截图
            CaptureRequest request = captureRequest.getAndSet(null);
            if (request != null) {
                request.success = capturePixels(request.file);
                request.latch.countDown();
            }
        } catch (Throwable t) {
            recordGlError("render", t);
        }
    }

    /**
     * GL 资源释放回调.
     */
    private void onGlDispose() {
        try {
            destroyUploadedMeshes();
            if (glReady) {
                renderer.dispose();
                glReady = false;
            }
        } catch (Throwable t) {
            recordGlError("dispose", t);
        }
    }

    /**
     * 记录 GL 错误.
     *
     * @param stage 阶段
     * @param t 异常
     */
    private void recordGlError(String stage, Throwable t) {
        glFailureCount++;
        lastGlError = stage + ": " + t.getClass().getSimpleName() + ": " + t.getMessage();
        Log.warn("GFV 3D GL " + lastGlError);
        Log.debug(t);
    }

    /**
     * 构建当前帧的 RenderFrame.
     *
     * @param width 视口宽
     * @param height 视口高
     * @return 渲染帧
     */
    private RenderFrame prepareFrame(int width, int height) {
        RenderFrame frame = glFrame;
        frame.resetFrame();
        frame.setViewportWidth(width);
        frame.setViewportHeight(height);
        frame.getViewMatrix().set(camera.getViewMatrix());
        frame.getProjectionMatrix().set(camera.getProjectionMatrix());
        Vector3f pos = camera.getPosition();
        Vector3f target = camera.getTarget();
        Quaternionf rot = camera.getRotationQuat();
        frame.getCameraPosition().set(pos);
        frame.getCameraTarget().set(target);
        frame.getCameraForward().set(rot.transform(new Vector3f(0f, 0f, -1f)).normalize());
        frame.getCameraUp().set(rot.transform(new Vector3f(0f, 1f, 0f)).normalize());
        frame.getCameraRight().set(rot.transform(new Vector3f(1f, 0f, 0f)).normalize());
        frame.setCameraNear(camera.getNearPlane());
        frame.setCameraFar(camera.getFarPlane());
        frame.setCameraFov(camera.getFov());
        frame.setOrthographic(camera.getOrthographic());
        frame.setTargetDistance(pos.distance(target));
        frame.setSettings(buildSettings());
        frame.setFrameTimeNanos(System.nanoTime());
        for (RenderItem item : glItems) {
            frame.getItems().add(item);
        }
        return frame;
    }

    /**
     * 构建渲染设置: 关闭 PBR/后处理/剔除/阴影, 仅用 Phong 环境色绘制顶点色几何.
     *
     * @return 渲染设置
     */
    private RenderSettings buildSettings() {
        PipelineSettings pipeline = new PipelineSettings.Builder()
                .usePBR(false)
                .postProcessing(false)
                .msaaSamples(0)
                .showTexture(false)
                .cullFace(false)
                .occlusionCulling(false)
                .lodEnabled(false)
                .clipPlaneEnabled(false)
                .materialMode(0)
                .build();
        DebugSettings debug = new DebugSettings.Builder()
                .showWireframe(false)
                .showNormals(false)
                .showBoundingBox(false)
                .showGrid(false)
                .showCoordinateAxes(false)
                .showMeasurements(false)
                .showTrackball(false)
                .showPointCloud(false)
                .pointSize(7.0f)
                .build();
        LightingSettings lighting = new LightingSettings.Builder()
                .ambientStrength(1.0f)
                .emissiveIntensity(0.0f)
                .build();
        ColorSettings colors = new ColorSettings.Builder()
                .backgroundColor(new Rgba(backgroundR / 255.0f, backgroundG / 255.0f,
                        backgroundB / 255.0f, 1.0f))
                .baseColor(Rgba.WHITE)
                .fogColor(Rgba.WHITE)
                .build();
        return new RenderSettings(debug, pipeline, colors, lighting, FogSettings.defaults(),
                PostProcessSettings.defaults(), EnvironmentSettings.defaults());
    }

    /**
     * 上传场景快照为其 GL 网格与渲染项 (仅 GL 线程调用).
     *
     * @param snapshot 场景快照
     */
    private void uploadSnapshot(Gfv3DSceneSnapshot snapshot) {
        destroyUploadedMeshes();
        if (snapshot == null) {
            renderedObjectCount = 0;
            renderedPickableCount = 0;
            return;
        }
        for (Gfv3DSceneSnapshot.SceneObject object : snapshot.getObjects()) {
            List<Gfv3DSceneSnapshot.MeshBatch> batches = object.getBatches();
            if (batches.isEmpty()) {
                continue;
            }
            RenderItem item = new RenderItem();
            item.setItemKey(object.getKey());
            item.setPickId(object.getPickId());
            item.setVisible(true);
            item.setSubMeshCount(batches.size());
            int subIndex = 0;
            for (Gfv3DSceneSnapshot.MeshBatch batch : batches) {
                float[] vertices = batch.getVertices();
                int vertexCount = vertices.length / Gfv3DSceneSnapshot.VERTEX_FLOATS;
                if (vertexCount == 0) {
                    continue;
                }
                FloatBuffer vertexBuffer = BufferUtils.createFloatBuffer(vertices.length);
                vertexBuffer.put(vertices).flip();
                IntBuffer indexBuffer = BufferUtils.createIntBuffer(vertexCount);
                for (int i = 0; i < vertexCount; i++) {
                    indexBuffer.put(i);
                }
                indexBuffer.flip();
                RenderMeshData meshData = new RenderMeshData(vertexBuffer, indexBuffer,
                        vertexCount, 0, VertexFormat.STANDARD_16F, batch.getTopology());
                MeshHandle handle = renderer.createMesh(meshData);
                glHandles.add(handle);
                RenderSubMesh sub = item.getOrCreateSubMesh(subIndex);
                sub.setBaseMesh(handle);
                sub.setTopology(batch.getTopology());
                sub.setVertexCount(vertexCount);
                sub.setIndexCount(0);
                sub.setMeshIndex(subIndex);
                sub.setPickId(0);
                MaterialData material = sub.getMaterial();
                float opacity = Math.max(0.0f, Math.min(1.0f, batch.getOpacity()));
                material.setOpacity(opacity);
                material.setAlphaMode(opacity < 0.999f ? 2 : 0);
                material.setDoubleSided(batch.isDoubleSided());
                material.setDiffuseTextureAlphaBlend(false);
                material.setSpecularColor(Rgba.BLACK);
                material.setShininess(1.0f);
                material.setMetallic(0.0f);
                material.setRoughness(1.0f);
                subIndex++;
            }
            item.setSubMeshCount(subIndex);
            if (subIndex > 0) {
                glItems.add(item);
            }
        }
        renderedObjectCount = glItems.size();
        renderedPickableCount = snapshot.getPickableCount();
    }

    /**
     * 销毁已上传的 GL 网格与渲染项 (仅 GL 线程调用).
     */
    private void destroyUploadedMeshes() {
        for (MeshHandle handle : glHandles) {
            try {
                renderer.destroyMesh(handle);
            } catch (RuntimeException e) {
                Log.debug(e);
            }
        }
        glHandles.clear();
        glItems.clear();
        renderedObjectCount = 0;
        renderedPickableCount = 0;
    }

    /**
     * 读取当前帧缓冲并写出 PNG (仅 GL 线程调用).
     *
     * @param file 输出文件
     * @return 是否成功
     */
    private boolean capturePixels(File file) {
        ImageData image = renderer.readPixels();
        if (image.width() <= 0 || image.height() <= 0) {
            return false;
        }
        int w = image.width();
        int h = image.height();
        ByteBuffer rgba = image.rgba();
        int[] pixels = new int[w * h];
        for (int i = 0; i < pixels.length && rgba.remaining() >= 4; i++) {
            int r = rgba.get() & 0xFF;
            int g = rgba.get() & 0xFF;
            int b = rgba.get() & 0xFF;
            int a = rgba.get() & 0xFF;
            pixels[i] = (a << 24) | (r << 16) | (g << 8) | b;
        }
        try {
            Files.write(file.toPath(), FxPngEncoder.encodeArgb(pixels, w, h));
            return true;
        } catch (IOException | RuntimeException e) {
            recordGlError("capture", e);
            return false;
        }
    }

    /**
     * 统计信息更新辅助类: 把 GL 线程统计同步到共享字段.
     */
    private static final class RenderStatsHolder {
        /**
         * 更新统计字段.
         *
         * @param viewport 视口
         */
        private static void update(Gfv3DViewport viewport) {
            viewport.lastDrawCalls = viewport.renderer.getStats().drawCalls();
        }
    }

    // ------------------------------------------------------------------
    // 输入处理
    // ------------------------------------------------------------------

    /**
     * 将 JavaFX 逻辑坐标转换到 GL 视口像素坐标.
     *
     * @param x 逻辑 x
     * @param y 逻辑 y
     * @return {viewportX, viewportY}
     */
    private double[] toViewport(double x, double y) {
        double cw = Math.max(1.0, canvas.getWidth());
        double ch = Math.max(1.0, canvas.getHeight());
        double vw = Math.max(1, camera.getViewportW());
        double vh = Math.max(1, camera.getViewportH());
        return new double[] {x * vw / cw, y * vh / ch};
    }

    /**
     * 鼠标按下.
     *
     * @param e 鼠标事件
     */
    private void handleMousePressed(MouseEvent e) {
        canvas.requestFocus();
        pressX = e.getX();
        pressY = e.getY();
        pressMoved = false;
        pressButton = e.getButton();
        double[] v = toViewport(e.getX(), e.getY());
        boolean primary = e.getButton() == MouseButton.PRIMARY;
        pressRotate = primary && !e.isShiftDown();
        pressPan = !primary || e.isShiftDown();
        if (e.getButton() == MouseButton.SECONDARY || e.getButton() == MouseButton.MIDDLE
                || pressPan) {
            pressRotate = false;
            pressPan = true;
        }
        camera.mousePressed(v[0], v[1], pressRotate, pressPan);
    }

    /**
     * 鼠标拖拽.
     *
     * @param e 鼠标事件
     */
    private void handleMouseDragged(MouseEvent e) {
        double dx = e.getX() - pressX;
        double dy = e.getY() - pressY;
        if (dx * dx + dy * dy > CLICK_THRESHOLD * CLICK_THRESHOLD) {
            pressMoved = true;
        }
        double[] v = toViewport(e.getX(), e.getY());
        camera.mouseDragged(v[0], v[1]);
        updateOverlay();
    }

    /**
     * 鼠标松开: 处理点击拾取与 xOy 平面落点.
     *
     * @param e 鼠标事件
     */
    private void handleMouseReleased(MouseEvent e) {
        camera.mouseReleased();
        if (pressMoved) {
            return;
        }
        if (pressButton == MouseButton.SECONDARY) {
            ContextMenuHandler handler = onContextMenu;
            if (handler != null) {
                handler.onContextMenu(e.getScreenX(), e.getScreenY());
            }
            return;
        }
        if (e.getButton() != MouseButton.PRIMARY) {
            return;
        }
        double[] v = toViewport(e.getX(), e.getY());
        if (toolActive) {
            // 工具点击先计算 xOy 平面落点, 再通过 GPU 拾取判断是否命中已有点
            double[] geo = groundIntersection(v[0], v[1]);
            pendingToolClick = geo == null
                    ? new double[] {Double.NaN, Double.NaN} : geo;
            requestPick(v[0], v[1]);
            return;
        }
        requestPick(v[0], v[1]);
    }

    /**
     * 计算屏幕坐标射线与 xOy 平面 (渲染空间 y=0) 的交点.
     *
     * @param vx 视口 x
     * @param vy 视口 y
     * @return GeoGebra 坐标 {x, y}, 无交点返回 null
     */
    private double[] groundIntersection(double vx, double vy) {
        kotlin.Pair<Vector3f, Vector3f> ray = camera.screenToWorldRay((float) vx, (float) vy,
                Math.max(1, camera.getViewportW()), Math.max(1, camera.getViewportH()));
        Vector3f origin = ray.getFirst();
        Vector3f dir = ray.getSecond();
        if (Math.abs(dir.y) < 1e-7f) {
            return null;
        }
        float t = -origin.y / dir.y;
        if (t <= 0) {
            return null;
        }
        float hx = origin.x + dir.x * t;
        float hy = origin.y + dir.y * t;
        float hz = origin.z + dir.z * t;
        double[] geo = Gfv3DSceneSnapshot.toGeoSpace(hx, hy, hz);
        return new double[] {geo[0], geo[1]};
    }

    // ------------------------------------------------------------------
    // 公共 API
    // ------------------------------------------------------------------

    /**
     * 设置待渲染场景快照 (FX 线程调用).
     *
     * @param snapshot 场景快照
     */
    public void setSnapshot(Gfv3DSceneSnapshot snapshot) {
        currentSnapshot.set(snapshot);
        pendingSnapshot.set(snapshot);
        updateOverlay();
    }

    /**
     * 设置背景颜色.
     *
     * @param r 红 0..255
     * @param g 绿 0..255
     * @param b 蓝 0..255
     */
    public void setBackgroundColor(int r, int g, int b) {
        backgroundR = clampColor(r);
        backgroundG = clampColor(g);
        backgroundB = clampColor(b);
    }

    /**
     * 限制颜色分量到 0..255.
     *
     * @param v 分量
     * @return 限制后的值
     */
    private static int clampColor(int v) {
        return Math.max(0, Math.min(255, v));
    }

    /**
     * 复位相机到当前/加载的 GeoGebra 3D 视图姿态.
     */
    public void resetCamera() {
        camera.cancelInteraction();
        applyStoredPose(Math.max(160.0, logicalWidth), Math.max(120.0, logicalHeight));
    }

    /**
     * 应用 GeoGebra 3D 视图设置 (旋转角/比例/投影) 到相机.
     *
     * @param settings 3D 视图设置, null 时使用默认值
     * @param width 视口逻辑宽度
     * @param height 视口逻辑高度
     */
    public void applyGeoGebraViewSettings(EuclidianSettings3D settings, double width,
            double height) {
        if (settings != null) {
            poseAngleA = settings.getAngleA();
            poseAngleB = settings.getAngleB();
            poseScale = Math.max(1.0, settings.getXscale());
            poseOrthographic = settings.getProjection() != 1;
        } else {
            poseAngleA = -60.0;
            poseAngleB = 20.0;
            poseScale = 50.0;
            poseOrthographic = true;
        }
        if (width > 20.0 && height > 20.0) {
            logicalWidth = width;
            logicalHeight = height;
            posePendingForSize = false;
            applyStoredPose(width, height);
        } else {
            posePendingForSize = true;
        }
    }

    /**
     * 按当前保存的姿态角度/比例/投影与视口尺寸更新相机.
     *
     * @param width 逻辑宽度
     * @param height 逻辑高度
     */
    private void applyStoredPose(double width, double height) {
        double scale = Math.max(1.0e-6, poseScale);
        double visibleWorldHeight = height / scale;
        double halfHeight = Math.max(0.5, visibleWorldHeight / 2.0);
        Quaternionf q = geoGebraOrientation(poseAngleA, poseAngleB);
        float fov = camera.getFov();
        float distance;
        if (poseOrthographic) {
            // ZONEM ArcballCamera 正交半高 = distance * 0.8
            distance = (float) (halfHeight / 0.8);
        } else {
            distance = (float) (halfHeight / Math.tan(fov / 2.0));
        }
        distance = Math.max(1.0f, Math.min(2000.0f, distance));
        camera.applyAnimationPose(0f, 0f, 0f, distance, q.x, q.y, q.z, q.w, fov,
                poseOrthographic, 0f);
        camera.setMinDistance(Math.max(0.2f, distance * 0.05f));
        camera.setMaxDistance(Math.max(120.0f, distance * 12.0f));
        updateOverlay();
    }

    /**
     * 轻量设置视角旋转角并更新相机姿态, 不重建场景 (应在 FX 线程调用).
     * <p>
     * 非 FX 线程调用时转投 FX 事件队列; 更新后的姿态角会被后续
     * {@link #resetCamera()} 与尺寸变化回调复用, 并与 {@link #applyGeoGebraViewSettings}
     * 写入的姿态保持兼容.
     *
     * @param angleADeg 绕 Oz 旋转角 (度)
     * @param angleBDeg 绕 xOy 倾斜角 (度)
     */
    public void setViewRotationAngles(double angleADeg, double angleBDeg) {
        if (!Double.isFinite(angleADeg) || !Double.isFinite(angleBDeg)) {
            return;
        }
        if (!Platform.isFxApplicationThread()) {
            Platform.runLater(() -> setViewRotationAngles(angleADeg, angleBDeg));
            return;
        }
        poseAngleA = angleADeg;
        poseAngleB = angleBDeg;
        if (logicalWidth > 20.0 && logicalHeight > 20.0) {
            posePendingForSize = false;
            applyStoredPose(logicalWidth, logicalHeight);
        } else {
            // 逻辑尺寸尚未确定时延迟到尺寸回调再应用到相机
            posePendingForSize = true;
        }
    }

    /**
     * @return 当前保存的绕 Oz 旋转角 (度)
     */
    public double getPoseAngleA() {
        return poseAngleA;
    }

    /**
     * @return 当前保存的绕 xOy 倾斜角 (度)
     */
    public double getPoseAngleB() {
        return poseAngleB;
    }

    /**
     * 将角度归一化到 [-180, 180) 区间, 供旋转动画循环使用.
     *
     * @param angleDeg 任意角度 (度)
     * @return 归一化角度; 非有限值原样返回
     */
    public static double normalizeAngleDegrees(double angleDeg) {
        if (!Double.isFinite(angleDeg)) {
            return angleDeg;
        }
        double normalized = angleDeg % 360.0;
        if (normalized < -180.0) {
            normalized += 360.0;
        } else if (normalized >= 180.0) {
            normalized -= 360.0;
        }
        return normalized;
    }

    /**
     * 根据 GeoGebra 旋转角 (a 绕 Oz, b 绕 xOy) 计算 ZONEM 相机朝向四元数.
     *
     * @param angleADeg 绕 Oz 旋转角 (度)
     * @param angleBDeg 绕 xOy 倾斜角 (度)
     * @return 相机旋转四元数 (局部 +Z 映射到观察方向, +Y 映射到屏幕上方)
     */
    public static Quaternionf geoGebraOrientation(double angleADeg, double angleBDeg) {
        double a = Math.toRadians(angleADeg);
        double b = Math.toRadians(angleBDeg);
        double cb = Math.cos(b);
        double sb = Math.sin(b);
        double ca = Math.cos(a);
        double sa = Math.sin(a);
        // GeoGebra: eye=(cos b cos a, cos b sin a, sin b), up=(-sin b cos a, -sin b sin a, cos b)
        // 渲染空间映射 (x,y,z) -> (x,z,-y)
        Vector3f eye = new Vector3f((float) (cb * ca), (float) sb, (float) (-cb * sa))
                .normalize();
        Vector3f up = new Vector3f((float) (-sb * ca), (float) cb, (float) (sb * sa))
                .normalize();
        Vector3f right = new Vector3f(up).cross(eye, new Vector3f()).normalize();
        Matrix3f m = new Matrix3f();
        m.setColumn(0, right);
        m.setColumn(1, up);
        m.setColumn(2, eye);
        return new Quaternionf().setFromUnnormalized(m);
    }

    /**
     * 设置正交/透视投影.
     *
     * @param orthographic 是否正交
     */
    public void setOrthographic(boolean orthographic) {
        poseOrthographic = orthographic;
        camera.setOrthographic(orthographic);
        updateOverlay();
    }

    /**
     * @return 是否正交投影
     */
    public boolean isOrthographic() {
        return camera.getOrthographic();
    }

    /**
     * 设置 3D 构造工具是否激活.
     *
     * @param active 是否激活
     */
    public void setToolActive(boolean active) {
        this.toolActive = active;
        if (!active) {
            pendingToolClick = null;
        }
    }

    /**
     * @return 3D 构造工具是否激活
     */
    public boolean isToolActive() {
        return toolActive;
    }

    /**
     * 取出并清空最近一次工具点击的地面坐标.
     *
     * @return {x, y}, 无待处理点击返回 null; 无地面交点时坐标为 NaN
     */
    public double[] consumePendingToolClick() {
        double[] pending = pendingToolClick;
        pendingToolClick = null;
        return pending;
    }

    /**
     * 设置拾取结果回调 (在 FX 线程调用).
     *
     * @param callback 回调, 参数为 pickId (未命中为 -1)
     */
    public void setOnPickResult(IntConsumer callback) {
        this.onPickResult = callback;
    }

    /**
     * 设置右键菜单回调.
     *
     * @param handler 回调
     */
    public void setOnContextMenu(ContextMenuHandler handler) {
        this.onContextMenu = handler;
    }

    /**
     * 请求在视口像素坐标处拾取.
     *
     * @param vx 视口 x
     * @param vy 视口 y
     */
    public void requestPick(double vx, double vy) {
        CountDownLatch latch = new CountDownLatch(1);
        pickLatch = latch;
        lastPickId = -2;
        // 先写入渲染器的拾取坐标, 再发布 pickRequested, 避免渲染线程提前消费空请求
        renderer.requestPick((int) Math.round(vx), (int) Math.round(vy));
        pickRequested = true;
        // 主动触发一帧, 避免调用方阻塞 FX 线程时渲染循环休眠
        canvas.repaint();
    }

    /**
     * 在世界坐标 (GeoGebra 坐标) 处触发 GPU 拾取, 返回视口像素坐标.
     *
     * @param gx GeoGebra x
     * @param gy GeoGebra y
     * @param gz GeoGebra z
     * @return 视口像素坐标 {x, y}, 不可投影时返回 null
     */
    public double[] requestPickAtGeoPoint(double gx, double gy, double gz) {
        double[] v = projectToViewport(gx, gy, gz);
        if (v == null) {
            return null;
        }
        requestPick(v[0], v[1]);
        return v;
    }

    /**
     * 等待最近一次拾取结果 (供冒烟测试).
     *
     * @param timeoutMs 超时毫秒
     * @return 是否收到结果
     */
    public boolean awaitPick(long timeoutMs) {
        CountDownLatch latch = pickLatch;
        if (latch == null) {
            return false;
        }
        long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeoutMs);
        try {
            while (System.nanoTime() < deadline) {
                // 调用方阻塞 FX 线程时 AnimationTimer 停止, 需定期唤醒渲染线程
                canvas.repaint();
                long remain = Math.max(1L, deadline - System.nanoTime());
                if (latch.await(Math.min(remain, TimeUnit.MILLISECONDS.toNanos(150)),
                        TimeUnit.NANOSECONDS)) {
                    return true;
                }
            }
            return false;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    /**
     * @return 最近一次拾取结果 id (-2 表示尚无结果)
     */
    public int getLastPickId() {
        return lastPickId;
    }

    /**
     * 将 GeoGebra 坐标投影到视口像素坐标.
     *
     * @param gx GeoGebra x
     * @param gy GeoGebra y
     * @param gz GeoGebra z
     * @return 视口像素坐标 {x, y}, 位于相机后方时返回 null
     */
    public double[] projectToViewport(double gx, double gy, double gz) {
        float[] w = Gfv3DSceneSnapshot.toRenderSpace(gx, gy, gz);
        Matrix4f vp = new Matrix4f(camera.getProjectionMatrix()).mul(camera.getViewMatrix());
        Vector4f clip = new Vector4f(w[0], w[1], w[2], 1.0f).mul(vp);
        if (clip.w <= 1e-6f) {
            return null;
        }
        float ndcX = clip.x / clip.w;
        float ndcY = clip.y / clip.w;
        int vw = Math.max(1, camera.getViewportW());
        int vh = Math.max(1, camera.getViewportH());
        double sx = (ndcX * 0.5 + 0.5) * vw;
        double sy = (1.0 - (ndcY * 0.5 + 0.5)) * vh;
        return new double[] {sx, sy};
    }

    /**
     * @return 当前是否已有渲染帧
     */
    public boolean hasRenderedFrame() {
        return frameCount > 0;
    }

    /**
     * 等待首个 GL 帧渲染完成 (供冒烟测试).
     *
     * @param timeoutMs 超时毫秒
     * @return 是否成功渲染
     */
    public boolean waitForFirstFrame(long timeoutMs) {
        if (frameCount == 0) {
            canvas.repaint();
        }
        try {
            return firstFrameLatch.await(timeoutMs, TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    /**
     * @return 已渲染帧数
     */
    public int getFrameCount() {
        return frameCount;
    }

    /**
     * @return 最近一帧绘制调用数
     */
    public int getLastDrawCalls() {
        return lastDrawCalls;
    }

    /**
     * @return 已上传渲染对象数量
     */
    public int getRenderedObjectCount() {
        return renderedObjectCount;
    }

    /**
     * @return 已上传可拾取对象数量
     */
    public int getRenderedPickableCount() {
        return renderedPickableCount;
    }

    /**
     * @return GL 错误次数
     */
    public int getGlFailureCount() {
        return glFailureCount;
    }

    /**
     * @return 最近 GL 错误描述
     */
    public String getLastGlError() {
        return lastGlError;
    }

    /**
     * 请求读取当前 GL 帧缓冲并写出 PNG (阻塞等待 GL 线程完成).
     *
     * @param file 输出文件
     * @param timeoutMs 超时毫秒
     * @return 是否成功写出
     */
    public boolean captureToPng(File file, long timeoutMs) {
        CaptureRequest request = new CaptureRequest(file);
        captureRequest.set(request);
        try {
            long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeoutMs);
            while (System.nanoTime() < deadline) {
                // 主动唤醒渲染线程并等待读取帧缓冲完成
                canvas.repaint();
                long remain = Math.max(1L, deadline - System.nanoTime());
                if (request.latch.await(Math.min(remain, TimeUnit.MILLISECONDS.toNanos(150)),
                        TimeUnit.NANOSECONDS)) {
                    return request.success && file.exists() && file.length() > 0;
                }
                // 若渲染线程已处理但未成功, 不重复提交旧请求
                if (request.latch.getCount() == 0) {
                    break;
                }
                captureRequest.compareAndSet(null, request);
            }
            return false;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    /**
     * 释放视口资源.
     */
    public void dispose() {
        disposed = true;
        try {
            canvas.dispose();
        } catch (RuntimeException e) {
            Log.debug(e);
        }
    }

    /**
     * @return 底层 GLCanvas (供测试)
     */
    public GLCanvas getCanvas() {
        return canvas;
    }

    /**
     * @return 覆盖层 Canvas
     */
    public Canvas getOverlayCanvas() {
        return overlay;
    }

    // ------------------------------------------------------------------
    // 覆盖层标签绘制
    // ------------------------------------------------------------------

    /**
     * 在 JavaFX 覆盖层上投射并绘制 3D 标签 (FX 线程调用).
     */
    private void updateOverlay() {
        if (!Platform.isFxApplicationThread()) {
            Platform.runLater(this::updateOverlay);
            return;
        }
        double w = overlay.getWidth();
        double h = overlay.getHeight();
        GraphicsContext gc = overlay.getGraphicsContext2D();
        if (w <= 0 || h <= 0) {
            return;
        }
        gc.clearRect(0, 0, w, h);
        Gfv3DSceneSnapshot snapshot = currentSnapshot.get();
        if (snapshot == null || snapshot.getLabelCount() == 0) {
            return;
        }
        int vw = Math.max(1, camera.getViewportW());
        int vh = Math.max(1, camera.getViewportH());
        double sxScale = w / vw;
        double syScale = h / vh;
        Matrix4f vp = new Matrix4f(camera.getProjectionMatrix()).mul(camera.getViewMatrix());
        // 先绘制世界空间标签, 再绘制绝对屏幕标签 (标题/公式位于最上层)
        for (Gfv3DSceneSnapshot.Label label : snapshot.getLabels()) {
            if (label.isAbsolute()) {
                continue;
            }
            if (label.isLatex()) {
                drawWorldLatex(gc, label, vp, vw, vh, sxScale, syScale);
                continue;
            }
            Vector4f clip = new Vector4f(label.getX(), label.getY(), label.getZ(), 1.0f)
                    .mul(vp);
            if (clip.w <= 1e-6f) {
                continue;
            }
            float ndcX = clip.x / clip.w;
            float ndcY = clip.y / clip.w;
            if (ndcX < -1.05f || ndcX > 1.05f || ndcY < -1.05f || ndcY > 1.05f) {
                continue;
            }
            double px = (ndcX * 0.5 + 0.5) * vw * sxScale;
            double py = (1.0 - (ndcY * 0.5 + 0.5)) * vh * syScale;
            drawLabel(gc, label, px, py);
        }
        for (Gfv3DSceneSnapshot.Label label : snapshot.getLabels()) {
            if (!label.isAbsolute()) {
                continue;
            }
            drawAbsoluteLabel(gc, label, w, h);
        }
    }

    /**
     * 绘制世界空间 LaTeX 标签.
     *
     * @param gc 图形上下文
     * @param label 标签
     * @param vp 视图投影矩阵
     * @param vw 相机视口宽
     * @param vh 相机视口高
     * @param sxScale x 缩放
     * @param syScale y 缩放
     */
    private void drawWorldLatex(GraphicsContext gc, Gfv3DSceneSnapshot.Label label,
            Matrix4f vp, int vw, int vh, double sxScale, double syScale) {
        Vector4f clip = new Vector4f(label.getX(), label.getY(), label.getZ(), 1.0f).mul(vp);
        if (clip.w <= 1e-6f) {
            return;
        }
        float ndcX = clip.x / clip.w;
        float ndcY = clip.y / clip.w;
        if (ndcX < -1.05f || ndcX > 1.05f || ndcY < -1.05f || ndcY > 1.05f) {
            return;
        }
        double px = (ndcX * 0.5 + 0.5) * vw * sxScale;
        double py = (1.0 - (ndcY * 0.5 + 0.5)) * vh * syScale;
        Image image = renderLatexImage(label);
        if (image != null) {
            gc.drawImage(image, px, py);
        } else {
            drawLabel(gc, label, px, py);
        }
    }

    /**
     * 获取 LaTeX 标签图像.
     *
     * @param label 标签
     * @return 图像或 null
     */
    private Image renderLatexImage(Gfv3DSceneSnapshot.Label label) {
        LatexImageProvider provider = latexImageProvider;
        if (provider == null) {
            return null;
        }
        try {
            return provider.render(label.getText(), Math.max(8, Math.round(label.getFontSize())),
                    label.getR(), label.getG(), label.getB(), label.isBold(), label.isItalic(),
                    label.isSerif());
        } catch (RuntimeException e) {
            Log.debug(e);
            return null;
        }
    }

    /**
     * 绘制绝对屏幕位置的文本对象 (GeoText); 当窗口较小时将越界文本收敛到视口内.
     *
     * @param gc 图形上下文
     * @param label 标签
     * @param w 覆盖层宽度
     * @param h 覆盖层高度
     */
    private void drawAbsoluteLabel(GraphicsContext gc, Gfv3DSceneSnapshot.Label label,
            double w, double h) {
        double x = label.getAbsX();
        double y = label.getAbsY();
        if (label.isLatex()) {
            Image image = renderLatexImage(label);
            if (image != null) {
                // 原文件按较大 3D 视口布局, 视口较小时保持文本可见
                if (x + image.getWidth() > w - 4) {
                    x = Math.max(4.0, w - image.getWidth() - 4.0);
                }
                if (y + image.getHeight() > h - 4) {
                    y = Math.max(4.0, h - image.getHeight() - 4.0);
                }
                gc.drawImage(image, x, y);
                return;
            }
        }
        String text = label.getText();
        if (text == null || text.isEmpty()) {
            return;
        }
        gc.setFont(labelFont(label, Math.round(label.getFontSize())));
        gc.setTextAlign(TextAlignment.LEFT);
        gc.setTextBaseline(VPos.TOP);
        double lineHeight = label.getFontSize() * 1.3;
        // 估算纯文本宽度 (中英文按字符宽度近似), 避免超出视口
        double estWidth = Math.min(w - 8.0, text.length() * label.getFontSize() * 0.62);
        if (x + estWidth > w - 4) {
            x = Math.max(4.0, Math.min(x, w - estWidth - 4.0));
        }
        if (y + lineHeight > h - 4) {
            y = Math.max(4.0, h - lineHeight - 4.0);
        }
        gc.setLineWidth(3.0);
        gc.setLineDashes();
        gc.setStroke(Color.WHITE);
        gc.strokeText(text, x, y);
        gc.setFill(Color.rgb(label.getR(), label.getG(), label.getB()));
        gc.fillText(text, x, y);
    }

    /**
     * 构造标签字体 (带缓存).
     *
     * @param label 标签
     * @param size 字号
     * @return JavaFX 字体
     */
    private Font labelFont(Gfv3DSceneSnapshot.Label label, double size) {
        boolean serif = label.isSerif();
        boolean bold = label.isBold() || label.isSelected();
        boolean italic = label.isItalic();
        String key = (serif ? "S" : "D") + (bold ? "B" : "N") + (italic ? "I" : "R")
                + ":" + Math.round(size * 10.0);
        Font cached = labelFontCache.get(key);
        if (cached != null) {
            return cached;
        }
        String family = serif ? "Serif" : "System";
        FontWeight weight = bold ? FontWeight.BOLD : FontWeight.NORMAL;
        FontPosture posture = italic ? FontPosture.ITALIC : FontPosture.REGULAR;
        Font font = Font.font(family, weight, posture, size);
        labelFontCache.put(key, font);
        return font;
    }

    /**
     * 绘制带白色描边的标签文本.
     *
     * @param gc 图形上下文
     * @param label 标签
     * @param px 屏幕 x
     * @param py 屏幕 y
     */
    private void drawLabel(GraphicsContext gc, Gfv3DSceneSnapshot.Label label,
            double px, double py) {
        String text = label.getText();
        if (text == null || text.isEmpty()) {
            return;
        }
        gc.setFont(labelFont(label, label.getFontSize()));
        gc.setLineWidth(3.0);
        gc.setLineDashes();
        gc.setStroke(Color.WHITE);
        gc.setFill(Color.rgb(label.getR(), label.getG(), label.getB()));
        if (label.isCentered()) {
            gc.setTextAlign(TextAlignment.CENTER);
            gc.setTextBaseline(VPos.CENTER);
            gc.strokeText(text, px, py);
            gc.fillText(text, px, py);
            return;
        }
        gc.setTextAlign(TextAlignment.LEFT);
        gc.setTextBaseline(VPos.BASELINE);
        double tx = px + 6;
        double ty = py - 6;
        gc.strokeText(text, tx, ty);
        gc.fillText(text, tx, ty);
    }

    /**
     * 设置 LaTeX 图像渲染器.
     *
     * @param provider 渲染回调
     */
    public void setLatexImageProvider(LatexImageProvider provider) {
        this.latexImageProvider = provider;
    }
}
