package client;

import javafx.scene.canvas.Canvas;
import javafx.scene.paint.Color;
import protocol.CursorProtocol.Update;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

final class CursorOverlay extends Canvas {
    private final Map<UUID, Update> visible = new LinkedHashMap<>();

    CursorOverlay(Canvas board) {
        setMouseTransparent(true);
        widthProperty().bind(board.widthProperty());
        heightProperty().bind(board.heightProperty());
        widthProperty().addListener((property, previous, current) -> redraw());
        heightProperty().addListener((property, previous, current) -> redraw());
    }

    void update(Update cursor) {
        if (cursor.position().isPresent()) {
            visible.put(cursor.sessionId(), cursor);
        } else {
            visible.remove(cursor.sessionId());
        }
        redraw();
    }

    void clear() {
        visible.clear();
        redraw();
    }

    private void redraw() {
        double width = getWidth();
        double height = getHeight();
        if (width <= 0 || height <= 0) {
            return;
        }
        var graphics = getGraphicsContext2D();
        graphics.clearRect(0, 0, width, height);
        for (Update cursor : visible.values()) {
            var point = cursor.position().orElseThrow();
            double x = point.x() * width;
            double y = point.y() * height;
            Color color = Color.hsb(Math.floorMod(cursor.sessionId().hashCode(), 360), 0.8, 0.65);
            graphics.setStroke(Color.WHITE);
            graphics.setLineWidth(2);
            graphics.setFill(color);
            graphics.fillOval(x - 4, y - 4, 8, 8);
            graphics.strokeOval(x - 4, y - 4, 8, 8);

            double labelX = Math.min(x + 8, Math.max(0, width - 95));
            double labelY = y < 18 ? y + 16 : y - 7;
            graphics.strokeText(cursor.username(), labelX, labelY, width - labelX);
            graphics.fillText(cursor.username(), labelX, labelY, width - labelX);
        }
    }
}
