package model;

import model.shapes.CanvasItem;
import model.shapes.Shape;
import model.shapes.Stroke;
import model.shapes.Stroke.Point;
import model.shapes.TextLabel;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Predicate;

/** Canvas contents in drawing order. The caller owns access to the board. */
public final class CanvasBoard {
    private final LinkedHashMap<UUID, CanvasItem> items = new LinkedHashMap<>();

    public boolean apply(CanvasCommand command) {
        return switch (command) {
            case CanvasCommand.Draw draw -> items.putIfAbsent(draw.id(), draw.shape()) == null;
            case CanvasCommand.PlaceText place -> items.putIfAbsent(place.id(), place.label()) == null;
            case CanvasCommand.StartStroke start ->
                    items.putIfAbsent(start.id(), new Stroke(List.of(start.point()), start.rgba(), false)) == null;
            case CanvasCommand.AppendStroke append -> isDrawing(append.id())
                    && items.replace(append.id(), ((Stroke) items.get(append.id())).append(append.points())) != null;
            case CanvasCommand.FinishStroke finish -> isDrawing(finish.id())
                    && items.replace(finish.id(), ((Stroke) items.get(finish.id())).finish()) != null;
            case CanvasCommand.Move move ->
                    items.computeIfPresent(move.id(), (id, item) -> item.moved(move.dx(), move.dy())) != null;
            case CanvasCommand.Recolor recolor ->
                    items.computeIfPresent(recolor.id(), (id, item) -> item.recolored(recolor.rgba())) != null;
            case CanvasCommand.Delete delete -> items.remove(delete.id()) != null;
        };
    }

    public boolean isDrawing(UUID id) {
        return items.get(id) instanceof Stroke stroke && !stroke.finished();
    }

    public Optional<UUID> findItem(Predicate<CanvasItem> hitTest) {
        return items.reversed().entrySet().stream()
                .filter(entry -> !isDrawing(entry.getKey()) && hitTest.test(entry.getValue()))
                .map(Map.Entry::getKey)
                .findFirst();
    }

    public void forEach(BiConsumer<UUID, CanvasItem> consumer) {
        items.forEach(consumer);
    }

    public List<CanvasCommand> snapshot() {
        List<CanvasCommand> commands = new ArrayList<>();
        items.forEach((id, item) -> {
            switch (item) {
                case Shape shape -> commands.add(new CanvasCommand.Draw(id, shape));
                case TextLabel label -> commands.add(new CanvasCommand.PlaceText(id, label));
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
