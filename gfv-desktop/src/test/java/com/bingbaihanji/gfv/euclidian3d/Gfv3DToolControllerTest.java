package com.bingbaihanji.gfv.euclidian3d;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * Gfv3DToolController 点击序列与命令派发单元测试.
 */
class Gfv3DToolControllerTest {

    /**
     * 测试上下文: 记录创建的点与执行的命令.
     */
    private static final class FakeContext implements Gfv3DToolController.Context {
        private final List<String> created = new ArrayList<>();
        private final List<String> commands = new ArrayList<>();
        private boolean failCreate;

        @Override
        public String createPoint(double x, double y) {
            if (failCreate) {
                return null;
            }
            String label = "P" + (created.size() + 1);
            created.add(label);
            return label;
        }

        @Override
        public void executeCommand(String command) {
            commands.add(command);
        }
    }

    @Test
    void pointToolCreatesPointOnEachClick() {
        FakeContext ctx = new FakeContext();
        Gfv3DToolController controller = new Gfv3DToolController(ctx);
        controller.setTool(Gfv3DToolController.Tool.POINT);
        assertTrue(controller.handleClick(1, 2, null));
        assertTrue(controller.handleClick(3, 4, null));
        assertEquals(2, ctx.created.size());
        assertEquals(0, ctx.commands.size());
    }

    @Test
    void segmentToolDispatchesCommandAfterTwoClicks() {
        FakeContext ctx = new FakeContext();
        Gfv3DToolController controller = new Gfv3DToolController(ctx);
        controller.setTool(Gfv3DToolController.Tool.SEGMENT);
        assertTrue(controller.handleClick(1, 2, null));
        assertEquals(1, controller.getPendingPointCount());
        assertTrue(controller.handleClick(3, 4, null));
        assertEquals(0, controller.getPendingPointCount());
        assertEquals(List.of("Segment(P1,P2)"), ctx.commands);
    }

    @Test
    void linePlaneAndSphereToolsDispatchExpectedCommands() {
        FakeContext ctx = new FakeContext();
        Gfv3DToolController controller = new Gfv3DToolController(ctx);

        controller.setTool(Gfv3DToolController.Tool.LINE);
        controller.handleClick(1, 0, null);
        controller.handleClick(2, 0, null);

        controller.setTool(Gfv3DToolController.Tool.PLANE);
        controller.handleClick(0, 0, null);
        controller.handleClick(1, 0, null);
        controller.handleClick(0, 1, null);

        controller.setTool(Gfv3DToolController.Tool.SPHERE);
        controller.handleClick(0, 0, null);
        controller.handleClick(1, 0, null);

        assertEquals(List.of("Line(P1,P2)", "Plane(P3,P4,P5)", "Sphere(P6,P7)"), ctx.commands);
    }

    @Test
    void existingPointLabelIsReusedWithoutCreatingPoint() {
        FakeContext ctx = new FakeContext();
        Gfv3DToolController controller = new Gfv3DToolController(ctx);
        controller.setTool(Gfv3DToolController.Tool.SEGMENT);
        controller.handleClick(0, 0, "A");
        controller.handleClick(0, 0, "B");
        assertTrue(ctx.created.isEmpty());
        assertEquals(List.of("Segment(A,B)"), ctx.commands);
    }

    @Test
    void failedPointCreationClearsPendingPoints() {
        FakeContext ctx = new FakeContext();
        Gfv3DToolController controller = new Gfv3DToolController(ctx);
        controller.setTool(Gfv3DToolController.Tool.SEGMENT);
        controller.handleClick(0, 0, null);
        ctx.failCreate = true;
        controller.handleClick(1, 1, null);
        assertEquals(0, controller.getPendingPointCount());
        assertTrue(ctx.commands.isEmpty());
    }

    @Test
    void duplicatePointDoesNotDispatchCommand() {
        FakeContext ctx = new FakeContext();
        Gfv3DToolController controller = new Gfv3DToolController(ctx);
        controller.setTool(Gfv3DToolController.Tool.SEGMENT);
        controller.handleClick(0, 0, null);
        controller.handleClick(0, 0, "P1");
        assertTrue(ctx.commands.isEmpty());
        assertEquals(1, controller.getPendingPointCount());
    }

    @Test
    void inactiveControllerDoesNotConsumeClicks() {
        FakeContext ctx = new FakeContext();
        Gfv3DToolController controller = new Gfv3DToolController(ctx);
        assertFalse(controller.handleClick(0, 0, null));
        controller.setTool(Gfv3DToolController.Tool.POINT);
        assertTrue(controller.isActive());
        controller.setTool(null);
        assertFalse(controller.isActive());
    }
}
