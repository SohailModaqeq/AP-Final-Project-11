package model;

import model.shapes.Shape;
import model.shapes.Stroke.Point;
import model.shapes.TextLabel;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

public sealed interface CanvasCommand {
    UUID id();

    record Draw(UUID id, Shape shape) implements CanvasCommand {
        public Draw {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(shape, "shape");
        }
    }

    record PlaceText(UUID id, TextLabel label) implements CanvasCommand {
        public PlaceText {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(label, "label");
        }
    }

    record StartStroke(UUID id, Point point, int rgba) implements CanvasCommand {
        public StartStroke {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(point, "point");
        }
    }

    record AppendStroke(UUID id, List<Point> points) implements CanvasCommand {
        public static final int MAX_POINTS = 8;

        public AppendStroke {
            Objects.requireNonNull(id, "id");
            points = List.copyOf(points);
            if (points.isEmpty() || points.size() > MAX_POINTS) {
                throw new IllegalArgumentException("A stroke update must contain between 1 and " + MAX_POINTS + " points.");
            }
        }
    }

    record FinishStroke(UUID id) implements CanvasCommand {
        public FinishStroke {
            Objects.requireNonNull(id, "id");
        }
    }

    record Move(UUID id, double dx, double dy) implements CanvasCommand {
        public Move {
            Objects.requireNonNull(id, "id");
            if (!Double.isFinite(dx) || !Double.isFinite(dy)) {
                throw new IllegalArgumentException("Move offsets must be finite.");
            }
        }
    }

    record Recolor(UUID id, int rgba) implements CanvasCommand {
        public Recolor {
            Objects.requireNonNull(id, "id");
        }
    }

    record Delete(UUID id) implements CanvasCommand {
        public Delete {
            Objects.requireNonNull(id, "id");
        }
    }
}
