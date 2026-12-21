package com.bingbaihanji.gfv.gui.algebra;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.bingbaihanji.geo.editor.share.event.MathFieldListener;
import com.bingbaihanji.gfv.GfvApp;
import com.himamis.retex.renderer.javafx.FactoryProviderJavaFx;
import com.himamis.retex.renderer.share.platform.FactoryProvider;

import javafx.application.Platform;
import javafx.event.Event;
import javafx.scene.SnapshotParameters;
import javafx.scene.canvas.Canvas;
import javafx.scene.image.PixelFormat;
import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.paint.Color;

/**
 * GfvMathField 公式编辑控件测试.
 */
class GfvMathFieldTest {

    // 启动 JavaFX 工具包并保持线程存活, 供同 JVM 后续测试类复用
    @BeforeAll
    static void startJavaFxToolkit() throws InterruptedException {
        try {
            CountDownLatch latch = new CountDownLatch(1);
            Platform.startup(latch::countDown);
            latch.await(10, TimeUnit.SECONDS);
        } catch (IllegalStateException alreadyStarted) {
            // 工具包已初始化, 无需重复启动
        }
        Platform.setImplicitExit(false);
        if (FactoryProvider.getInstance() == null) {
            FactoryProvider.setInstance(new FactoryProviderJavaFx());
        }
    }

    @Test
    void parsesFormulaAndRoundTripsText() throws Exception {
        String serialized = onFx(() -> {
            GfvMathField field = new GfvMathField((GfvApp) null);
            field.parse("x^2+1");
            assertNotNull(field.getIcon(), "解析后应生成公式图标");
            assertNotNull(field.getInternal(), "内部编辑器状态不应为空");
            assertFalse(field.getInternal().isEmpty(), "公式内容不应为空");
            String text = field.getText();
            assertNotNull(text, "序列化文本不应为空");
            assertFalse(text.isBlank(), "序列化文本不应为空白");
            assertTrue(text.contains("x"), "结果应包含变量 x");
            assertTrue(text.contains("1"), "结果应包含常数项 1");

            GfvMathField roundTrip = new GfvMathField((GfvApp) null);
            roundTrip.parse(text);
            assertEquals(text, roundTrip.getText(), "解析后再解析应保持稳定");
            return text;
        });
        assertFalse(serialized.isEmpty(), "最终文本不应为空");
    }

    @Test
    void parsesSimpleAlgebraExpressions() throws Exception {
        onFx(() -> {
            String[] expressions = {"x^2", "A=(1,2)", "2+3", "=A1+2"};
            for (String expression : expressions) {
                GfvMathField field = new GfvMathField((GfvApp) null);
                field.setText(expression);
                String text = field.getText();
                assertNotNull(text, "表达式不应返回空文本: " + expression);
                assertFalse(text.isBlank(), "表达式不应退化为空白: " + expression);
                assertFalse(text.contains("?"), "表达式不应包含占位符: " + expression);
                GfvMathField roundTrip = new GfvMathField((GfvApp) null);
                roundTrip.parse(text);
                assertEquals(text, roundTrip.getText(), "表达式应可稳定往返: " + expression);
            }
            return null;
        });
    }

    @Test
    void fallsBackToPlainTextForIncompleteInput() throws Exception {
        onFx(() -> {
            String[] inputs = {"sin(", "x^", "\\sqrt{"};
            for (String input : inputs) {
                GfvMathField field = new GfvMathField((GfvApp) null);
                field.setText(input);
                assertFalse(field.getInternal().isEmpty(), "降级文本模式内容不应为空: " + input);
                assertEquals(input, field.getText(), "无法解析的输入应保留原始文本: " + input);
            }
            return null;
        });
    }

    @Test
    void insertStringAndDeleteBackwardUpdateFormula() throws Exception {
        onFx(() -> {
            GfvMathField field = new GfvMathField((GfvApp) null);
            field.parse("x");
            String before = field.getText();
            field.insertString("+1");
            String afterInsert = field.getText();
            assertTrue(afterInsert.contains("x"), "插入后应保留变量 x");
            assertTrue(afterInsert.contains("1"), "插入后应包含新增常数 1");
            assertFalse(before.equals(afterInsert), "插入后文本应发生变化");

            field.deleteBackward();
            String afterDelete = field.getText();
            assertFalse(afterInsert.equals(afterDelete), "退格后文本应发生变化");
            return null;
        });
    }

    @Test
    void rendersIconToCanvasWithVisiblePixels() throws Exception {
        onFx(() -> {
            GfvMathField field = new GfvMathField((GfvApp) null);
            field.setText("x^2+1");
            assertNotNull(field.getIcon(), "控件应持有当前公式图标");
            Canvas canvas = field.getCanvas();
            assertTrue(canvas.getWidth() > 0, "画布宽度应大于 0");
            assertTrue(canvas.getHeight() > 0, "画布高度应大于 0");
            assertTrue(field.prefWidth(-1) > 0, "首选宽度应大于 0");
            assertTrue(field.prefHeight(-1) > 0, "首选高度应大于 0");

            SnapshotParameters parameters = new SnapshotParameters();
            parameters.setFill(Color.TRANSPARENT);
            WritableImage snapshot = canvas.snapshot(parameters, null);
            assertNotNull(snapshot, "画布快照不应为空");
            int width = (int) Math.round(snapshot.getWidth());
            int height = (int) Math.round(snapshot.getHeight());
            assertTrue(width > 0 && height > 0, "快照尺寸应大于 0");
            PixelReader reader = snapshot.getPixelReader();
            assertNotNull(reader, "像素读取器不应为空");
            int[] pixels = new int[width * height];
            reader.getPixels(
                    0, 0, width, height, PixelFormat.getIntArgbInstance(), pixels, 0, width);
            int visible = 0;
            for (int pixel : pixels) {
                if ((pixel >>> 24) != 0) {
                    visible++;
                }
            }
            assertTrue(visible > 0, "公式渲染结果应包含非透明像素");

            field.setForegroundColor(Color.RED);
            assertEquals(255, field.getForegroundColor().getAlpha(), "前景色透明度应正确");
            return null;
        });
    }

    @Test
    void keyEventsUpdateFormulaAndNotifyListeners() throws Exception {
        onFx(() -> {
            GfvMathField field = new GfvMathField((GfvApp) null);
            AtomicBoolean entered = new AtomicBoolean();
            AtomicBoolean escaped = new AtomicBoolean();
            AtomicBoolean tabbed = new AtomicBoolean();
            field.getInternal().addMathFieldListener(new MathFieldListener() {
                @Override
                public void onEnter() {
                    entered.set(true);
                }

                @Override
                public void onKeyTyped(String key) {
                    // 测试仅关注按键与提交回调
                }

                @Override
                public boolean onArrowKeyPressed(int keyCode) {
                    return false;
                }

                @Override
                public boolean onEscape() {
                    escaped.set(true);
                    return true;
                }

                @Override
                public boolean onTab(boolean shiftDown) {
                    tabbed.set(true);
                    return false;
                }
            });

            field.setText("");
            fireTyped(field, "x");
            assertTrue(field.getText().contains("x"), "字符事件应插入变量 x");
            firePressed(field, KeyCode.BACK_SPACE, false, false, false, false);
            assertTrue(field.getText().isEmpty(), "退格键应删除刚输入的字符");

            fireTyped(field, "2");
            fireTyped(field, "+");
            fireTyped(field, "3");
            String text = field.getText();
            assertTrue(text.contains("2") && text.contains("3"), "连续输入应更新公式文本");

            firePressed(field, KeyCode.ENTER, false, false, false, false);
            assertTrue(entered.get(), "回车键应触发 onEnter");
            firePressed(field, KeyCode.ESCAPE, false, false, false, false);
            assertTrue(escaped.get(), "Esc 键应触发 onEscape");
            firePressed(field, KeyCode.TAB, false, false, false, false);
            assertTrue(tabbed.get(), "Tab 键应触发 onTab");
            return null;
        });
    }

    private static void fireTyped(GfvMathField field, String character) {
        KeyEvent event = new KeyEvent(
                KeyEvent.KEY_TYPED,
                character,
                "",
                KeyCode.UNDEFINED,
                false,
                false,
                false,
                false);
        Event.fireEvent(field, event);
    }

    private static void firePressed(
            GfvMathField field,
            KeyCode code,
            boolean shiftDown,
            boolean controlDown,
            boolean altDown,
            boolean metaDown) {
        KeyEvent event = new KeyEvent(
                KeyEvent.KEY_PRESSED,
                KeyEvent.CHAR_UNDEFINED,
                "",
                code,
                shiftDown,
                controlDown,
                altDown,
                metaDown);
        Event.fireEvent(field, event);
    }

    private static <T> T onFx(Supplier<T> supplier) throws Exception {
        if (Platform.isFxApplicationThread()) {
            return supplier.get();
        }
        AtomicReference<T> result = new AtomicReference<>();
        AtomicReference<Throwable> failure = new AtomicReference<>();
        CountDownLatch latch = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                result.set(supplier.get());
            } catch (Throwable error) {
                failure.set(error);
            } finally {
                latch.countDown();
            }
        });
        assertTrue(latch.await(20, TimeUnit.SECONDS), "等待 JavaFX 线程执行超时");
        Throwable error = failure.get();
        if (error != null) {
            throw new AssertionError("JavaFX 线程执行失败", error);
        }
        return result.get();
    }
}
