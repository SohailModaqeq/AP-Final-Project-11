package model;

import model.shapes.CanvasItem;
import model.shapes.Shape;
import model.shapes.Stroke;
import model.shapes.Stroke.Point;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BiConsumer;

/** Canvas contents in drawing order. The caller owns access to the board. */
public final class CanvasBoard {
    private final LinkedHashMap<UUID, CanvasItem> shapes = new LinkedHashMap<>();

    public boolean apply(CanvasCommand command) {
        return switch (command) {
            case CanvasCommand.Draw draw -> shapes.putIfAbsent(draw.id(), draw.shape()) == null;
            case CanvasCommand.StartStroke start ->
                    shapes.putIfAbsent(start.id(), new Stroke(List.of(start.point()), start.rgba(), false)) == null;
            case CanvasCommand.AppendStroke append -> isDrawing(append.id())
                    && shapes.replace(append.id(), ((Stroke) shapes.get(append.id())).append(append.points())) != null;
            case CanvasCommand.FinishStroke finish -> isDrawing(finish.id())
                    && shapes.replace(finish.id(), ((Stroke) shapes.get(finish.id())).finish()) != null;
            case CanvasCommand.Move move ->
                    shapes.computeIfPresent(move.id(), (id, shape) -> shape.moved(move.dx(), move.dy())) != null;
            case CanvasCommand.Recolor recolor ->
                    shapes.computeIfPresent(recolor.id(), (id, shape) -> shape.recolored(recolor.rgba())) != null;
            case CanvasCommand.Delete delete -> shapes.remove(delete.id()) != null;
        };
    }

    public boolean isDrawing(UUID id) {
        return shapes.get(id) instanceof Stroke stroke && !stroke.finished();
    }

    public Optional<UUID> findShape(double x, double y) {
        return shapes.reversed().entrySet().stream()
                .filter(entry -> !isDrawing(entry.getKey()) && entry.getValue().contains(x, y))
                .map(Map.Entry::getKey)
                .findFirst();
    }

    public void forEach(BiConsumer<UUID, CanvasItem> consumer) {
        shapes.forEach(consumer);
    }

    public List<CanvasCommand> snapshot() {
        List<CanvasCommand> commands = new ArrayList<>();
        shapes.forEach((id, item) -> {
            switch (item) {
                case Shape shape -> commands.add(new CanvasCommand.Draw(id, shape));
                case Stroke stroke -> {
                    List<Point> points = stroke.points();
                    commands.add(new CanvasCommand.StartStroke(id, points.getFirst(), stroke.rgba()));
                    for (int index = 1; index < points.size(); index += CanvasCommand.AppendStroke.MAX_POINTS) {
                        int end = Math.min(points.size(), index + CanvasCommand.AppendStroke.MAX_POINTS);
                        commands.add(new CanvasCommand.AppendStroke(id, points.subList(index, end)));
                    }
                    if (stroke.finished()) {
                        commands.add(new CanvasCommand.FinishStroke(id));
                    }
                }
            }
        });
        return List.copyOf(commands);
    }
}
