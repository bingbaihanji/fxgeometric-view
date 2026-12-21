package com.bingbaihanji.gfv.euclidian3d;

import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.IntConsumer;

import javax.imageio.ImageIO;

import com.bingbaihanji.geo.common.util.debug.Log;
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
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;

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

    /** 初始相机距离. */
    private static final float DEFAULT_DISTANCE = 14.0f;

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
    private volatile GroundClickHandler onGroundClick;
    private volatile boolean pointToolActive;

    // 输入状态 (FX 线程)
    private double pressX;
    private double pressY;
    private boolean pressMoved;
    private boolean pressRotate;
    private boolean pressPan;

    /**
     * 地面点击回调: 射线与 xOy 平面交点 (GeoGebra x, y).
     */
    @FunctionalInterface
    public interface GroundClickHandler {
        /**
         * 处理 xOy 平面落点.
         *
         * @param x GeoGebra x 坐标
         * @param y GeoGebra y 坐标
         */
        void onClick(double x, double y);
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

        // 初始化 ZONEM 弧线球相机
        camera.init(640, 480);
        camera.setNearPlane(0.05f);
        camera.setFarPlane(500f);
        camera.setMinDistance(1.0f);
        camera.setMaxDistance(120.0f);
        camera.setOrthographic(false);
        camera.setTarget(0f, 0f, 0f);
        camera.setDistance(DEFAULT_DISTANCE);
        resetCameraOrientation();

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
        widthProperty().addListener((obs, oldV, newV) -> Platform.runLater(this::updateOverlay));
        heightProperty().addListener((obs, oldV, newV) -> Platform.runLater(this::updateOverlay));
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
        BufferedImage buffered = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        buffered.setRGB(0, 0, w, h, pixels, 0, w);
        try {
            return ImageIO.write(buffered, "png", file);
        } catch (Exception e) {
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
        if (pressMoved || e.getButton() != MouseButton.PRIMARY) {
            return;
        }
        double[] v = toViewport(e.getX(), e.getY());
        if (pointToolActive) {
            GroundClickHandler handler = onGroundClick;
            if (handler != null) {
                double[] geo = groundIntersection(v[0], v[1]);
                if (geo != null) {
                    handler.onClick(geo[0], geo[1]);
                }
            }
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
     * 复位相机到默认视角.
     */
    public void resetCamera() {
        camera.cancelInteraction();
        camera.setTarget(0f, 0f, 0f);
        camera.setDistance(DEFAULT_DISTANCE);
        resetCameraOrientation();
        updateOverlay();
    }

    /**
     * 设置默认初始视角四元数 (类似 GeoGebra 默认斜视角度).
     */
    private void resetCameraOrientation() {
        Quaternionf q = new Quaternionf()
                .rotateY((float) Math.toRadians(-30.0))
                .rotateX((float) Math.toRadians(-22.0));
        camera.setRotationQuat(q.x, q.y, q.z, q.w);
    }

    /**
     * 设置正交/透视投影.
     *
     * @param orthographic 是否正交
     */
    public void setOrthographic(boolean orthographic) {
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
     * 设置 3D 点工具是否激活.
     *
     * @param active 是否激活
     */
    public void setPointToolActive(boolean active) {
        this.pointToolActive = active;
    }

    /**
     * @return 3D 点工具是否激活
     */
    public boolean isPointToolActive() {
        return pointToolActive;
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
     * 设置 xOy 平面点击回调.
     *
     * @param handler 回调
     */
    public void setOnGroundClick(GroundClickHandler handler) {
        this.onGroundClick = handler;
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
        for (Gfv3DSceneSnapshot.Label label : snapshot.getLabels()) {
            Vector4f clip = new Vector4f(label.getX(), label.getY(), label.getZ(), 1.0f).mul(vp);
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
    }

    /**
     * 绘制带白色描边的标签文本.
     *
     * @param gc 图形上下文
     * @param label 标签
     * @param px 屏幕 x
     * @param py 屏幕 y
     */
    private static void drawLabel(GraphicsContext gc, Gfv3DSceneSnapshot.Label label,
            double px, double py) {
        String text = label.getText();
        if (text == null || text.isEmpty()) {
            return;
        }
        gc.setFont(Font.font("System", label.isSelected() ? FontWeight.BOLD : FontWeight.NORMAL,
                13));
        gc.setTextAlign(TextAlignment.LEFT);
        gc.setTextBaseline(VPos.BASELINE);
        double tx = px + 6;
        double ty = py - 6;
        gc.setLineWidth(3.0);
        gc.setLineDashes();
        gc.setStroke(Color.WHITE);
        gc.strokeText(text, tx, ty);
        gc.setFill(Color.rgb(label.getR(), label.getG(), label.getB()));
        gc.fillText(text, tx, ty);
    }
}
