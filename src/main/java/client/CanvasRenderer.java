package client;

import javafx.geometry.VPos;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;
import javafx.scene.text.Font;
import javafx.scene.text.Text;
import model.shapes.CanvasItem;
import model.shapes.Shape;
import model.shapes.Stroke;
import model.shapes.Stroke.Point;
import model.shapes.TextLabel;

final class CanvasRenderer {
    private static final Font LABEL_FONT = Font.font(20);

    private final Canvas canvas;
    private final GraphicsContext graphics;

    CanvasRenderer(Canvas canvas) {
        this.canvas = canvas;
        this.graphics = canvas.getGraphicsContext2D();
        graphics.setLineWidth(2);
        graphics.setFont(LABEL_FONT);
        graphics.setTextBaseline(VPos.TOP);
    }

    void beginFrame(double scale) {
        graphics.setTransform(1, 0, 0, 1, 0, 0);
        graphics.clearRect(0, 0, canvas.getWidth(), canvas.getHeight());
        graphics.setTransform(scale, 0, 0, scale, 0, 0);
    }

    void draw(CanvasItem item) {
        switch (item) {
            case Shape shape -> drawShape(shape);
            case Stroke stroke -> drawStroke(stroke);
            case TextLabel label -> {
                graphics.setFill(toColor(label.rgba()));
                graphics.fillText(label.text(), label.x(), label.y());
            }
        }
    }

    boolean contains(CanvasItem item, double x, double y) {
        return switch (item) {
            case Shape shape -> shape.contains(x, y);
            case Stroke stroke -> stroke.contains(x, y);
            case TextLabel label -> {
                Text layout = new Text(label.text());
                layout.setFont(LABEL_FONT);
                layout.setTextOrigin(VPos.TOP);
                yield layout.getLayoutBounds().contains(x - label.x(), y - label.y());
            }
        };
    }

    private void drawShape(Shape shape) {
        Color color = toColor(shape.rgba());
        switch (shape.type()) {
            case CIRCLE -> {
                graphics.setFill(color);
                graphics.fillOval(shape.left(), shape.top(), shape.width(), shape.height());
            }
            case RECTANGLE -> {
                graphics.setFill(color);
                graphics.fillRect(shape.left(), shape.top(), shape.width(), shape.height());
            }
            case LINE -> {
                graphics.setStroke(color);
                graphics.strokeLine(shape.x1(), shape.y1(), shape.x2(), shape.y2());
            }
        }
    }

    private void drawStroke(Stroke stroke) {
        Point start = stroke.points().getFirst();
        Color color = toColor(stroke.rgba());
        if (stroke.points().size() == 1) {
            double width = graphics.getLineWidth();
            graphics.setFill(color);
            graphics.fillOval(start.x() - width / 2, start.y() - width / 2, width, width);
            return;
        }
        graphics.save();
        graphics.setStroke(color);
        graphics.setLineCap(StrokeLineCap.ROUND);
        graphics.setLineJoin(StrokeLineJoin.ROUND);
        graphics.beginPath();
        graphics.moveTo(start.x(), start.y());
        for (Point point : stroke.points().subList(1, stroke.points().size())) {
            graphics.lineTo(point.x(), point.y());
        }
        graphics.stroke();
        graphics.restore();
    }

    static int fromColor(Color color) {
        return (int) Math.round(color.getRed() * 255) << 24
                | (int) Math.round(color.getGreen() * 255) << 16
                | (int) Math.round(color.getBlue() * 255) << 8
                | (int) Math.round(color.getOpacity() * 255);
    }

    private static Color toColor(int rgba) {
        return Color.rgb((rgba >>> 24) & 0xFF, (rgba >>> 16) & 0xFF, (rgba >>> 8) & 0xFF, (rgba & 0xFF) / 255.0);
    }
}
