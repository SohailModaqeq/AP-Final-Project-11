package client;

import javafx.geometry.Point2D;
import javafx.scene.canvas.Canvas;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BoardViewportTest {
    @Test
    void fitsBothLayersAndKeepsInputInTheSameBoardCoordinates() {
        Canvas canvas = new Canvas();
        CursorOverlay cursors = new CursorOverlay(canvas);
        BoardViewport viewport = new BoardViewport(canvas, cursors, () -> { });

        viewport.resize(400, 500);
        viewport.layout();
        assertEquals(400, canvas.getWidth());
        assertEquals(300, canvas.getHeight());
        assertEquals(400, cursors.getWidth());
        assertEquals(300, cursors.getHeight());
        assertEquals(100, canvas.getParent().getLayoutY());
        assertEquals(new Point2D(240, 160), viewport.toBoard(120, 80));

        viewport.resize(1500, 900);
        viewport.layout();
        assertEquals(1200, canvas.getWidth());
        assertEquals(900, canvas.getHeight());
        assertEquals(1200, cursors.getWidth());
        assertEquals(900, cursors.getHeight());
        assertEquals(150, canvas.getParent().getLayoutX());
        assertEquals(new Point2D(240, 160), viewport.toBoard(360, 240));
    }
}
