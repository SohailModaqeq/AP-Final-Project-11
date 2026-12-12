package client;

import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import model.shapes.Shape;

final class CanvasRenderer {
    private final Canvas canvas;
    private final GraphicsContext graphics;

    CanvasRenderer(Canvas canvas) {
        this.canvas = canvas;
        this.graphics = canvas.getGraphicsContext2D();
        graphics.setLineWidth(2);
    }

    void clear() {
        graphics.clearRect(0, 0, canvas.getWidth(), canvas.getHeight());
    }

    void draw(Shape shape) {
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
