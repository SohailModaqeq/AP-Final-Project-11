package model;

import model.shapes.Shape;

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
