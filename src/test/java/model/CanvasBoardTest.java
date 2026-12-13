package model;

import model.shapes.CanvasItem;
import model.shapes.Shape;
import model.shapes.ShapeType;
import model.shapes.Stroke;
import model.shapes.Stroke.Point;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CanvasBoardTest {
    @Test
    void preservesDrawOrderAndSelectsTopmostShapeAfterEdits() {
        CanvasBoard board = new CanvasBoard();
        UUID bottomId = UUID.randomUUID();
        UUID topId = UUID.randomUUID();
        Shape bottom = new Shape(ShapeType.RECTANGLE, 0, 0, 40, 40, 0x000000FF);
        Shape top = new Shape(ShapeType.CIRCLE, 30, 30, 10, 10, 0x0000FFFF);
        Predicate<CanvasItem> hitsCenter = item -> item instanceof Shape shape && shape.contains(20, 20);

        assertTrue(board.apply(new CanvasCommand.Draw(bottomId, bottom)));
        assertTrue(board.apply(new CanvasCommand.Draw(topId, top)));
        assertFalse(board.apply(new CanvasCommand.Draw(topId, bottom)));
        assertEquals(topId, board.findItem(hitsCenter).orElseThrow());

        assertTrue(board.apply(new CanvasCommand.Move(topId, 0.25, 0.5)));
        assertTrue(board.apply(new CanvasCommand.Recolor(topId, 0xFF0000FF)));
        assertEquals(List.of(new CanvasCommand.Draw(bottomId, bottom),
                new CanvasCommand.Draw(topId, top.moved(0.25, 0.5).recolored(0xFF0000FF))), board.snapshot());

        assertTrue(board.apply(new CanvasCommand.Delete(topId)));
        assertFalse(board.apply(new CanvasCommand.Move(topId, 1, 1)));
        assertEquals(bottomId, board.findItem(hitsCenter).orElseThrow());
    }

    @Test
    void selectsThePathOfAFinishedStrokeAfterMovingIt() {
        CanvasBoard board = new CanvasBoard();
        UUID id = UUID.randomUUID();
        assertTrue(board.apply(new CanvasCommand.StartStroke(id, new Point(10, 10), 0x000000FF)));
        assertTrue(board.apply(new CanvasCommand.AppendStroke(id, List.of(new Point(40, 10), new Point(40, 40)))));
        assertTrue(findStroke(board, 20, 10).isEmpty());
        assertTrue(board.apply(new CanvasCommand.FinishStroke(id)));
        assertTrue(board.apply(new CanvasCommand.Move(id, 5, 5)));
        assertEquals(id, findStroke(board, 35, 16).orElseThrow());
        assertEquals(id, findStroke(board, 44, 35).orElseThrow());
        assertTrue(findStroke(board, 25, 30).isEmpty());
    }

    private static Optional<UUID> findStroke(CanvasBoard board, double x, double y) {
        return board.findItem(item -> item instanceof Stroke stroke && stroke.contains(x, y));
    }

    @Test
    void handlesReverseDragsAndLineEndpoints() {
        Shape rectangle = new Shape(ShapeType.RECTANGLE, 40.75, 35, 10.25, 15, 0);
        Shape line = new Shape(ShapeType.LINE, 10, 10, 50, 10, 0);
        assertEquals(30.5, rectangle.width());
        assertTrue(rectangle.contains(15, 20));
        assertFalse(rectangle.contains(10, 20));
        assertTrue(line.contains(50, 12));
        assertFalse(line.contains(54, 10));
    }
}
