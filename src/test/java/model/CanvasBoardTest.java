package model;

import model.shapes.Shape;
import model.shapes.ShapeType;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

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

        assertTrue(board.apply(new CanvasCommand.Draw(bottomId, bottom)));
        assertTrue(board.apply(new CanvasCommand.Draw(topId, top)));
        assertFalse(board.apply(new CanvasCommand.Draw(topId, bottom)));
        assertEquals(topId, board.findShape(20, 20).orElseThrow());

        assertTrue(board.apply(new CanvasCommand.Move(topId, 0.25, 0.5)));
        assertTrue(board.apply(new CanvasCommand.Recolor(topId, 0xFF0000FF)));
        assertEquals(List.of(new CanvasCommand.Draw(bottomId, bottom),
                new CanvasCommand.Draw(topId, top.moved(0.25, 0.5).recolored(0xFF0000FF))), board.snapshot());

        assertTrue(board.apply(new CanvasCommand.Delete(topId)));
        assertFalse(board.apply(new CanvasCommand.Move(topId, 1, 1)));
        assertEquals(bottomId, board.findShape(20, 20).orElseThrow());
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
