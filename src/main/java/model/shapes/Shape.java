package model.shapes;

import java.util.Objects;

public record Shape(ShapeType type, double x1, double y1, double x2, double y2, int rgba) implements CanvasItem {
    private static final double LINE_HIT_TOLERANCE = 3;

    public Shape {
        Objects.requireNonNull(type, "type");
        if (!Double.isFinite(x1) || !Double.isFinite(y1) || !Double.isFinite(x2) || !Double.isFinite(y2)) {
            throw new IllegalArgumentException("Shape coordinates must be finite.");
        }
    }

    public Shape withEndpoint(double x, double y) {
        return new Shape(type, x1, y1, x, y, rgba);
    }

    @Override
    public Shape moved(double dx, double dy) {
        return new Shape(type, x1 + dx, y1 + dy, x2 + dx, y2 + dy, rgba);
    }

    @Override
    public Shape recolored(int color) {
        return new Shape(type, x1, y1, x2, y2, color);
    }

    public double left() {
        return Math.min(x1, x2);
    }

    public double top() {
        return Math.min(y1, y2);
    }

    public double width() {
        return Math.abs(x2 - x1);
    }

    public double height() {
        return Math.abs(y2 - y1);
    }

    @Override
    public boolean contains(double x, double y) {
        return switch (type) {
            case RECTANGLE -> x >= left() && x <= Math.max(x1, x2)
                    && y >= top() && y <= Math.max(y1, y2);
            case CIRCLE -> containsOval(x, y);
            case LINE -> hitsLine(x, y, x1, y1, x2, y2);
        };
    }

    private boolean containsOval(double x, double y) {
        double radiusX = width() / 2;
        double radiusY = height() / 2;
        if (radiusX == 0 || radiusY == 0) {
            return hitsLine(x, y, x1, y1, x2, y2);
        }
        double dx = (x - left() - radiusX) / radiusX;
        double dy = (y - top() - radiusY) / radiusY;
        return dx * dx + dy * dy <= 1;
    }

    static boolean hitsLine(double x, double y, double x1, double y1, double x2, double y2) {
        double dx = x2 - x1;
        double dy = y2 - y1;
        double length = Math.hypot(dx, dy);
        if (length == 0) {
            return Math.hypot(x - x1, y - y1) <= LINE_HIT_TOLERANCE;
        }
        double offset = (x - x1) * (dx / length) + (y - y1) * (dy / length);
        double t = Math.clamp(offset / length, 0, 1);
        return Math.hypot(x - (x1 + t * dx), y - (y1 + t * dy)) <= LINE_HIT_TOLERANCE;
    }
}
