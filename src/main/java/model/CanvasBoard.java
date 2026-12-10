package model;

import model.shapes.Shape;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BiConsumer;

/** Canvas contents in drawing order. The caller owns access to the board. */
public final class CanvasBoard {
    private final LinkedHashMap<UUID, Shape> shapes = new LinkedHashMap<>();

    public boolean apply(CanvasCommand command) {
        return switch (command) {
            case CanvasCommand.Draw draw -> shapes.putIfAbsent(draw.id(), draw.shape()) == null;
            case CanvasCommand.Move move ->
                    shapes.computeIfPresent(move.id(), (id, shape) -> shape.moved(move.dx(), move.dy())) != null;
            case CanvasCommand.Recolor recolor ->
                    shapes.computeIfPresent(recolor.id(), (id, shape) -> shape.recolored(recolor.rgba())) != null;
            case CanvasCommand.Delete delete -> shapes.remove(delete.id()) != null;
        };
    }

    public Optional<UUID> findShape(double x, double y) {
        return shapes.reversed().entrySet().stream()
                .filter(entry -> entry.getValue().contains(x, y))
                .map(Map.Entry::getKey)
                .findFirst();
    }

    public void forEach(BiConsumer<UUID, Shape> consumer) {
        shapes.forEach(consumer);
    }

    public List<CanvasCommand.Draw> snapshot() {
        return shapes.entrySet().stream()
                .map(entry -> new CanvasCommand.Draw(entry.getKey(), entry.getValue()))
                .toList();
    }
}
