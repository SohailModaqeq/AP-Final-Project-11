package client;

import javafx.geometry.Point2D;
import javafx.scene.canvas.Canvas;
import javafx.scene.layout.Pane;

/** Fits the shared board into the space between the toolbar, sidebar, and status area. */
final class BoardViewport extends Pane {
    private static final double BOARD_WIDTH = 800;
    private static final double BOARD_HEIGHT = 600;

    private final Canvas canvas;
    private final Pane surface;
    private final Runnable onBoundsChanged;
    private double scale;

    BoardViewport(Canvas canvas, CursorOverlay cursors, Runnable onBoundsChanged) {
        this.canvas = canvas;
        this.onBoundsChanged = onBoundsChanged;
        surface = new Pane(canvas, cursors);
        surface.setManaged(false);
        surface.setStyle("-fx-background-color: -fx-control-inner-background;");
        getChildren().add(surface);

        setMinSize(0, 0);
        setPrefSize(BOARD_WIDTH, BOARD_HEIGHT);
    }

    double scale() {
        return scale;
    }

    Point2D toBoard(double x, double y) {
        return new Point2D(x / scale, y / scale);
    }

    @Override
    protected void layoutChildren() {
        double fittedScale = Math.min(getWidth() / BOARD_WIDTH, getHeight() / BOARD_HEIGHT);
        double width = BOARD_WIDTH * fittedScale;
        double height = BOARD_HEIGHT * fittedScale;
        double left = (getWidth() - width) / 2;
        double top = (getHeight() - height) / 2;
        if (fittedScale == scale && left == surface.getLayoutX() && top == surface.getLayoutY()) {
            return;
        }

        scale = fittedScale;
        canvas.setWidth(width);
        canvas.setHeight(height);
        surface.resizeRelocate(left, top, width, height);
        onBoundsChanged.run();
    }
}
