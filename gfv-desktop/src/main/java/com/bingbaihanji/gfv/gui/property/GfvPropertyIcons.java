package com.bingbaihanji.gfv.gui.property;

import java.util.Locale;

import com.bingbaihanji.geo.common.properties.PropertyResource;

import javafx.scene.Node;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.paint.Color;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

/**
 * 属性面板图标工厂：把 {@link PropertyResource} 转为 JavaFX 节点。
 * <p>
 * 优先复用 geo-common 资源中的 PNG 图标；线型/点型/对齐等使用简单 Canvas 自绘；
 * 无法识别的资源回退为简短文字，避免界面出现空白按钮。
 */
public final class GfvPropertyIcons {

    private static final String STYLEBAR_PNG = "/com/bingbaihanji/geo/common/icons_64px/stylingbar/";

    private GfvPropertyIcons() {
    }

    public static Node create(PropertyResource resource) {
        if (resource == null) {
            return new Label("?");
        }
        String png = pngResource(resource);
        if (png != null) {
            Image image = load(png);
            if (image != null) {
                ImageView view = new ImageView(image);
                view.setFitWidth(20);
                view.setFitHeight(20);
                view.setPreserveRatio(true);
                view.setSmooth(true);
                return view;
            }
        }
        return drawnIcon(resource);
    }

    private static String pngResource(PropertyResource resource) {
        return switch (resource) {
            case ICON_CARTESIAN, ICON_CARTESIAN_MINOR -> STYLEBAR_PNG + "stylingbar_graphicsview_show_or_hide_the_grid.png";
            case ICON_POLAR -> STYLEBAR_PNG + "stylingbar_graphicsview_show_or_hide_the_polar_grid.png";
            case ICON_ISOMETRIC -> STYLEBAR_PNG + "stylingbar_graphicsview_show_or_hide_the_isometric_grid.png";
            case ICON_DOTS -> STYLEBAR_PNG + "stylingbar_dots.png";
            case ICON_STANDARD_VIEW -> STYLEBAR_PNG + "stylingbar_graphicsview_standardview.png";
            case ICON_ZOOM_TO_FIT -> STYLEBAR_PNG + "stylingbar_graphicsview_view_all_objects.png";
            case ICON_ALIGNMENT_LEFT -> STYLEBAR_PNG + "stylingbar_spreadsheet_align_left.png";
            case ICON_ALIGNMENT_CENTER -> STYLEBAR_PNG + "stylingbar_spreadsheet_align_center.png";
            case ICON_ALIGNMENT_RIGHT -> STYLEBAR_PNG + "stylingbar_spreadsheet_align_right.png";
            default -> null;
        };
    }

    private static Image load(String path) {
        try {
            var stream = GfvPropertyIcons.class.getResourceAsStream(path);
            if (stream == null) {
                return null;
            }
            Image image = new Image(stream);
            return image.isError() ? null : image;
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static Node drawnIcon(PropertyResource resource) {
        String name = resource.name();
        if (name.startsWith("ICON_LINE_TYPE_")) {
            return lineTypeIcon(name);
        }
        if (name.startsWith("ICON_POINT_STYLE_")) {
            return pointStyleIcon(name);
        }
        if (name.startsWith("ICON_AXES_LINE_TYPE_")) {
            return axesLineTypeIcon(name);
        }
        if (name.startsWith("ICON_AXIS_TICK_")) {
            return tickIcon(name);
        }
        if (name.startsWith("ICON_FILLING_") || "ICON_NO_FILLING".equals(name)) {
            return fillingIcon(name);
        }
        if (name.startsWith("ICON_ALIGNMENT_")) {
            return alignmentIcon(name);
        }
        if (name.startsWith("ICON_BUTTON_")) {
            return buttonIcon(name);
        }
        return glyph(resourceGlyph(resource));
    }

    private static Node glyph(String text) {
        Label label = new Label(text);
        label.setFont(Font.font("System", FontWeight.BOLD, 12));
        label.setMinWidth(20);
        label.setAlignment(javafx.geometry.Pos.CENTER);
        return label;
    }

    private static String resourceGlyph(PropertyResource resource) {
        return switch (resource) {
            case ICON_BOLD -> "B";
            case ICON_ITALIC -> "I";
            case ICON_SERIF -> "S";
            case ICON_UNDERLINE -> "U";
            case ICON_TEXT_STYLE -> "T";
            case ICON_TEXT_WRAPPING_WRAP -> "↵";
            case ICON_TEXT_WRAPPING_CLIP -> "|";
            case ICON_TEXT_ROTATION_NONE -> "→";
            case ICON_TEXT_ROTATION_UP -> "↗";
            case ICON_TEXT_ROTATION_DOWN -> "↘";
            case ICON_PROJECTION_PARALLEL -> "▱";
            case ICON_PROJECTION_PERSPECTIVE -> "⌗";
            case ICON_PROJECTION_GLASSES -> "◉";
            case ICON_PROJECTION_OBLIQUE -> "△";
            case ICON_RELOAD_AR -> "↻";
            case ICON_AR_FIT_THICKNESS -> "⇕";
            case ICON_CLEAR_COLOR -> "□";
            case ICON_SEGMENT_START_DEFAULT, ICON_SEGMENT_END_DEFAULT -> "●";
            default -> {
                String shortName = resource.name().replace("ICON_", "");
                String[] parts = shortName.split("_");
                if (parts.length == 0) {
                    yield "?";
                }
                String last = parts[parts.length - 1].toLowerCase(Locale.ROOT);
                yield last.length() > 2 ? last.substring(0, 2) : last;
            }
        };
    }

    private static Node lineTypeIcon(String name) {
        Canvas canvas = new Canvas(22, 20);
        GraphicsContext gc = canvas.getGraphicsContext2D();
        gc.setStroke(Color.web("#333333"));
        gc.setLineWidth(2);
        gc.setLineCap(StrokeLineCap.BUTT);
        double y = 10;
        switch (name) {
            case "ICON_LINE_TYPE_FULL" -> gc.strokeLine(2, y, 20, y);
            case "ICON_LINE_TYPE_DASHED_LONG" -> {
                gc.setLineDashes(8, 4);
                gc.strokeLine(2, y, 20, y);
            }
            case "ICON_LINE_TYPE_DASHED_SHORT" -> {
                gc.setLineDashes(4, 3);
                gc.strokeLine(2, y, 20, y);
            }
            case "ICON_LINE_TYPE_DOTTED" -> {
                gc.setLineDashes(2, 3);
                gc.strokeLine(2, y, 20, y);
            }
            case "ICON_LINE_TYPE_DASHED_DOTTED" -> {
                gc.setLineDashes(7, 3, 2, 3);
                gc.strokeLine(2, y, 20, y);
            }
            default -> gc.strokeLine(2, y, 20, y);
        }
        return canvas;
    }

    private static Node pointStyleIcon(String name) {
        Canvas canvas = new Canvas(20, 20);
        GraphicsContext gc = canvas.getGraphicsContext2D();
        gc.setStroke(Color.web("#333333"));
        gc.setFill(Color.web("#333333"));
        gc.setLineWidth(1.6);
        double cx = 10;
        double cy = 10;
        switch (name) {
            case "ICON_POINT_STYLE_DOT" -> gc.fillOval(cx - 3.5, cy - 3.5, 7, 7);
            case "ICON_POINT_STYLE_CIRCLE" -> gc.strokeOval(cx - 4, cy - 4, 8, 8);
            case "ICON_POINT_STYLE_FILLED_DIAMOND" -> {
                double[] x = {cx, cx + 5, cx, cx - 5};
                double[] y = {cy - 5, cy, cy + 5, cy};
                gc.fillPolygon(x, y, 4);
            }
            case "ICON_POINT_STYLE_EMPTY_DIAMOND" -> {
                double[] x = {cx, cx + 5, cx, cx - 5};
                double[] y = {cy - 5, cy, cy + 5, cy};
                gc.strokePolygon(x, y, 4);
            }
            case "ICON_POINT_STYLE_CROSS" -> {
                gc.strokeLine(cx - 4, cy - 4, cx + 4, cy + 4);
                gc.strokeLine(cx + 4, cy - 4, cx - 4, cy + 4);
            }
            case "ICON_POINT_STYLE_PLUS" -> {
                gc.strokeLine(cx - 5, cy, cx + 5, cy);
                gc.strokeLine(cx, cy - 5, cx, cy + 5);
            }
            case "ICON_POINT_STYLE_NO_OUTLINE" -> {
                gc.setFill(Color.WHITE);
                gc.fillOval(cx - 4, cy - 4, 8, 8);
                gc.setStroke(Color.web("#999999"));
                gc.strokeOval(cx - 4, cy - 4, 8, 8);
            }
            case "ICON_POINT_STYLE_TRIANGLE_NORTH" -> triangle(gc, cx, cy, 90);
            case "ICON_POINT_STYLE_TRIANGLE_SOUTH" -> triangle(gc, cx, cy, 270);
            case "ICON_POINT_STYLE_TRIANGLE_WEST" -> triangle(gc, cx, cy, 180);
            case "ICON_POINT_STYLE_TRIANGLE_EAST" -> triangle(gc, cx, cy, 0);
            default -> gc.fillOval(cx - 3, cy - 3, 6, 6);
        }
        return canvas;
    }

    private static void triangle(GraphicsContext gc, double cx, double cy, double angleDeg) {
        double radius = 5.5;
        double[] xs = new double[3];
        double[] ys = new double[3];
        for (int i = 0; i < 3; i++) {
            double angle = Math.toRadians(angleDeg + i * 120);
            xs[i] = cx + radius * Math.cos(angle);
            ys[i] = cy - radius * Math.sin(angle);
        }
        gc.fillPolygon(xs, ys, 3);
    }

    private static Node axesLineTypeIcon(String name) {
        Canvas canvas = new Canvas(26, 18);
        GraphicsContext gc = canvas.getGraphicsContext2D();
        gc.setStroke(Color.web("#333333"));
        gc.setLineWidth(1.4);
        gc.strokeLine(2, 13, 24, 13);
        boolean both = name.contains("TWO_ARROWS");
        boolean filled = name.contains("FILLED");
        double[] ax = both ? new double[] {2, 9} : new double[] {2};
        for (double x : ax) {
            drawArrow(gc, x, 13, filled);
        }
        if (name.contains("ARROW")) {
            drawArrow(gc, 24, 13, filled);
        }
        return canvas;
    }

    private static void drawArrow(GraphicsContext gc, double x, double y, boolean filled) {
        double dir = x < 13 ? 1 : -1;
        if (filled) {
            gc.fillPolygon(new double[] {x + dir * 6, x, x}, new double[] {y, y - 3, y + 3}, 3);
        } else {
            gc.strokePolyline(new double[] {x + dir * 6, x, x}, new double[] {y, y - 3, y + 3}, 3);
        }
    }

    private static Node tickIcon(String name) {
        Canvas canvas = new Canvas(22, 16);
        GraphicsContext gc = canvas.getGraphicsContext2D();
        gc.setStroke(Color.web("#333333"));
        gc.setLineWidth(1.4);
        gc.strokeLine(2, 12, 20, 12);
        if (!"ICON_AXIS_TICK_OFF".equals(name)) {
            gc.strokeLine(6, 7, 6, 12);
            gc.strokeLine(16, 7, 16, 12);
        }
        if ("ICON_AXIS_TICK_MAJOR_AND_MINOR".equals(name)) {
            gc.strokeLine(10, 9, 10, 12);
            gc.strokeLine(13, 9, 13, 12);
        }
        return canvas;
    }

    private static Node fillingIcon(String name) {
        Canvas canvas = new Canvas(20, 20);
        GraphicsContext gc = canvas.getGraphicsContext2D();
        gc.setFill(Color.WHITE);
        gc.fillRect(2, 2, 16, 16);
        gc.setStroke(Color.web("#555555"));
        gc.setLineWidth(1);
        gc.strokeRect(2, 2, 16, 16);
        if ("ICON_NO_FILLING".equals(name)) {
            return canvas;
        }
        gc.setFill(Color.web("#777777"));
        if (name.contains("DOTS")) {
            for (int x = 5; x < 18; x += 4) {
                for (int y = 5; y < 18; y += 4) {
                    gc.fillOval(x - 1, y - 1, 2, 2);
                }
            }
        } else if (name.contains("CROSS") || name.contains("HATCHED")) {
            gc.setStroke(Color.web("#777777"));
            for (int i = -12; i < 18; i += 5) {
                gc.strokeLine(3, 18 - i, 17, 2 - i);
            }
            if (name.contains("CROSS")) {
                for (int i = -12; i < 18; i += 5) {
                    gc.strokeLine(3, 2 + i, 17, 18 + i);
                }
            }
        } else if (name.contains("CHESS")) {
            for (int x = 0; x < 4; x++) {
                for (int y = 0; y < 4; y++) {
                    if ((x + y) % 2 == 0) {
                        gc.fillRect(3 + x * 4, 3 + y * 4, 4, 4);
                    }
                }
            }
        } else {
            gc.setStroke(Color.web("#777777"));
            gc.setLineDashes(3, 2);
            for (int y = 4; y < 18; y += 4) {
                gc.strokeLine(3, y, 17, y);
            }
        }
        return canvas;
    }

    private static Node alignmentIcon(String name) {
        Canvas canvas = new Canvas(20, 20);
        GraphicsContext gc = canvas.getGraphicsContext2D();
        gc.setFill(Color.web("#444444"));
        boolean vertical = name.contains("TOP") || name.contains("MIDDLE") || name.contains("BOTTOM");
        if (vertical) {
            double baseY = switch (name) {
                case "ICON_ALIGNMENT_TOP" -> 4;
                case "ICON_ALIGNMENT_BOTTOM" -> 12;
                default -> 8;
            };
            gc.fillRect(4, baseY, 12, 5);
            gc.setStroke(Color.web("#444444"));
            gc.strokeLine(10, 2, 10, 18);
        } else {
            double baseX = switch (name) {
                case "ICON_ALIGNMENT_LEFT" -> 4;
                case "ICON_ALIGNMENT_RIGHT" -> 8;
                default -> 6;
            };
            gc.fillRect(baseX, 4, 8, 3);
            gc.fillRect(baseX, 9, 8, 3);
            gc.fillRect(baseX, 14, 8, 3);
        }
        return canvas;
    }

    private static Node buttonIcon(String name) {
        return switch (name) {
            case "ICON_BUTTON_PLAY" -> glyph("▶");
            case "ICON_BUTTON_PAUSE" -> glyph("⏸");
            case "ICON_BUTTON_STOP" -> glyph("■");
            case "ICON_BUTTON_FAST_REWIND" -> glyph("⏪");
            case "ICON_BUTTON_FAST_FORWARD" -> glyph("⏩");
            case "ICON_BUTTON_SKIP_PREVIOUS" -> glyph("⏮");
            case "ICON_BUTTON_SKIP_NEXT" -> glyph("⏭");
            case "ICON_BUTTON_LOOP" -> glyph("↻");
            case "ICON_BUTTON_REPLAY" -> glyph("⟲");
            case "ICON_BUTTON_UNDO" -> glyph("↶");
            case "ICON_BUTTON_REDO" -> glyph("↷");
            case "ICON_BUTTON_ARROW_UP" -> glyph("↑");
            case "ICON_BUTTON_ARROW_DOWN" -> glyph("↓");
            case "ICON_BUTTON_ARROW_BACK" -> glyph("←");
            case "ICON_BUTTON_ARROW_FORWARD" -> glyph("→");
            case "ICON_BUTTON_REMOVE" -> glyph("−");
            case "ICON_BUTTON_ADD" -> glyph("+");
            case "ICON_BUTTON_CHECK_MARK" -> glyph("✓");
            case "ICON_BUTTON_CLOSE" -> glyph("✕");
            case "ICON_BUTTON_ZOOM_OUT" -> glyph("−");
            case "ICON_BUTTON_ZOOM_IN" -> glyph("+");
            case "ICON_BUTTON_ZOOM_TO_FIT" -> glyph("⛶");
            case "ICON_BUTTON_CENTER_VIEW" -> glyph("⌖");
            case "ICON_BUTTON_HELP" -> glyph("?");
            case "ICON_BUTTON_SETTINGS" -> glyph("⚙");
            default -> glyph("?");
        };
    }
}
