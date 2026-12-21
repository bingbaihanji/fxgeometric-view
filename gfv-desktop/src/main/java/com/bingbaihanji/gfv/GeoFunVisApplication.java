package com.bingbaihanji.gfv;

import java.awt.image.BufferedImage;
import java.io.File;

import javax.imageio.ImageIO;

import com.bingbaihanji.gfv.euclidian.EuclidianViewFx;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.canvas.Canvas;
import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;
import javafx.stage.Stage;

/**
 * GeoFunVis（GFV）桌面版 JavaFX 启动入口。
 * <p>
 * 支持参数：{@code --smokeTest=<input.ggb>} 用于无人工干预的冒烟验证（加载、绘制、另存并退出）。
 */
public class GeoFunVisApplication extends Application {

    private static final String SMOKE_ARG = "--smokeTest=";

    private GfvApp app;
    private GfvFrame frame;

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage stage) {
        String smokeInput = null;
        for (String arg : getParameters().getRaw()) {
            if (arg.startsWith(SMOKE_ARG)) {
                smokeInput = arg.substring(SMOKE_ARG.length());
            }
        }

        app = new GfvApp();
        frame = new GfvFrame(app, stage);
        frame.show();

        if (smokeInput != null) {
            runSmokeTest(new File(smokeInput));
        }
    }

    private void runSmokeTest(File input) {
        Platform.runLater(() -> {
            boolean loaded = app.loadFile(input);
            int objectCount = 0;
            if (app.getKernel().getConstruction().getGeoSetLabelOrder() != null) {
                objectCount = app.getKernel().getConstruction().getGeoSetLabelOrder().size();
            }
            boolean painted = false;
            try {
                frame.getRoot().applyCss();
                frame.getRoot().layout();
                EuclidianViewFx view = (EuclidianViewFx) app.getEuclidianView1();
                view.paintNow();
                painted = true;
                File png = new File(input.getAbsolutePath() + ".smoke.png");
                saveSnapshot(view.getCanvas(), png);
                System.out.println("GFV_SMOKE_PNG " + png.getAbsolutePath());
            } catch (Throwable t) {
                t.printStackTrace();
            }
            File out = new File(input.getAbsolutePath() + ".roundtrip.ggb");
            boolean saved = app.saveFile(out);
            System.out.println("GFV_SMOKE loaded=" + loaded + " objects=" + objectCount
                    + " painted=" + painted + " saved=" + saved + " out=" + out.getAbsolutePath());
            System.out.println(loaded && painted && saved ? "GFV_SMOKE_OK" : "GFV_SMOKE_FAIL");
            Platform.exit();
        });
    }

    private static void saveSnapshot(Canvas canvas, File out) throws Exception {
        int w = (int) Math.round(canvas.getWidth());
        int h = (int) Math.round(canvas.getHeight());
        if (w <= 0 || h <= 0) {
            return;
        }
        WritableImage fxImage = new WritableImage(w, h);
        canvas.snapshot(null, fxImage);
        BufferedImage awtImage = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        PixelReader reader = fxImage.getPixelReader();
        int[] pixels = new int[w * h];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                pixels[y * w + x] = reader.getArgb(x, y);
            }
        }
        awtImage.setRGB(0, 0, w, h, pixels, 0, w);
        ImageIO.write(awtImage, "png", out);
    }
}
