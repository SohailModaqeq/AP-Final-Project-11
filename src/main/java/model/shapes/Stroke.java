package model.shapes;

import java.util.ArrayList;
import java.util.List;

public record Stroke(List<Point> points, int rgba, boolean finished) implements CanvasItem {
    public record Point(double x, double y) {
        public Point {
            if (!Double.isFinite(x) || !Double.isFinite(y)) {
                throw new IllegalArgumentException("Stroke coordinates must be finite.");
            }
        }
    }

    public Stroke {
        points = List.copyOf(points);
        if (points.isEmpty()) {
            throw new IllegalArgumentException("A stroke needs at least one point.");
        }
    }

    public Stroke append(List<Point> newPoints) {
        List<Point> extended = new ArrayList<>(points.size() + newPoints.size());
        extended.addAll(points);
        extended.addAll(newPoints);
        return new Stroke(extended, rgba, false);
    }

    public Stroke finish() {
        return new Stroke(points, rgba, true);
    }

    @Override
    public Stroke moved(double dx, double dy) {
        return new Stroke(points.stream().map(point -> new Point(point.x + dx, point.y + dy)).toList(),
                rgba, finished);
    }

    @Override
    public Stroke recolored(int color) {
        return new Stroke(points, color, finished);
    }

    @Override
    public boolean contains(double x, double y) {
        Point previous = points.getFirst();
        for (Point point : points) {
            if (Shape.hitsLine(x, y, previous.x, previous.y, point.x, point.y)) {
                return true;
            }
            previous = point;
        }
        return false;
    }
}
