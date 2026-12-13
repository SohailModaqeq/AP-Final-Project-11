package client;

import javafx.animation.Animation.Status;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Point2D;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ColorPicker;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.RadioButton;
import javafx.scene.control.Separator;
import javafx.scene.control.TextInputDialog;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.ToolBar;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.Modality;
import javafx.util.Duration;
import model.CanvasBoard;
import model.CanvasCommand;
import model.CanvasCommand.AppendStroke;
import model.shapes.Shape;
import model.shapes.ShapeType;
import model.shapes.Stroke.Point;
import model.shapes.TextLabel;
import protocol.CanvasProtocol.Presence;
import protocol.CursorProtocol.Position;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

final class CanvasView extends BorderPane implements AutoCloseable {
    private enum Tool {
        DRAW, PEN, TEXT, MOVE, RECOLOR, DELETE
    }

    private final Canvas canvas = new Canvas();
    private final CursorOverlay cursors = new CursorOverlay(canvas);
    private final PauseTransition cursorTimer = new PauseTransition(Duration.millis(33));
    private final PauseTransition penTimer = new PauseTransition(Duration.millis(16));
    private final List<Point> pendingPenPoints = new ArrayList<>();
    private final CanvasRenderer renderer = new CanvasRenderer(canvas);
    private final CanvasBoard board = new CanvasBoard();
    private final CanvasConnection connection;
    private final ComboBox<ShapeType> shapePicker = new ComboBox<>();
    private final ColorPicker colorPicker = new ColorPicker(Color.BLACK);
    private final Label connectionStatus = new Label("Connecting to the canvas server…");
    private final Label editError = new Label();
    private final ListView<String> connectedUsers = new ListView<>();
    private final ToolBar tools;
    private final BoardViewport viewport;

    private Tool tool = Tool.DRAW;
    private Tool gestureTool;
    private Point2D start;
    private Point2D end;
    private Shape draft;
    private UUID selectedId;
    private UUID strokeId;
    private Point lastPenPoint;
    private Position pendingCursor;
    private Point2D cursorOnScreen;
    private boolean localCursorVisible;
    private boolean ready;

    CanvasView(CanvasConnection connection) {
        this.connection = connection;
        tools = buildTools();
        setTop(tools);
        viewport = new BoardViewport(canvas, cursors, this::viewportChanged);
        setCenter(viewport);
        Label userListLabel = new Label("Connected users");
        userListLabel.setLabelFor(connectedUsers);
        connectedUsers.setId("connected-users");
        connectedUsers.setPrefWidth(165);
        connectedUsers.setPlaceholder(new Label("No users connected"));
        VBox userPanel = new VBox(6, userListLabel, connectedUsers);
        userPanel.setPadding(new Insets(8));
        VBox.setVgrow(connectedUsers, Priority.ALWAYS);
        setRight(userPanel);
        editError.setWrapText(true);
        editError.setVisible(false);
        editError.managedProperty().bind(editError.visibleProperty());
        VBox status = new VBox(4, connectionStatus, editError);
        setBottom(status);
        setMargin(status, new Insets(5, 8, 5, 8));

        canvas.setId("drawing-canvas");
        canvas.setOnMousePressed(this::press);
        canvas.setOnMouseDragged(this::drag);
        canvas.setOnMouseReleased(this::release);
        canvas.setOnMouseEntered(this::trackCursor);
        canvas.setOnMouseMoved(this::trackCursor);
        canvas.setOnMouseExited(event -> hideCursor());
        cursorTimer.setOnFinished(event -> localCursorVisible = connection.sendCursor(Optional.of(pendingCursor)));
        penTimer.setOnFinished(event -> flushPenPoints());
        setConnected(false);
    }

    void connect(String host, int port) {
        connection.start(
                command -> Platform.runLater(() -> apply(command)),
                presence -> Platform.runLater(() -> updatePresence(presence)),
                cursor -> Platform.runLater(() -> cursors.update(cursor)),
                error -> Platform.runLater(() -> {
                    editError.setText("Edit rejected: " + error.message());
                    editError.setVisible(true);
                    redraw();
                }),
                () -> Platform.runLater(() -> {
                    setConnected(true);
                    connectionStatus.setText("Connected to " + host + ":" + port);
                    redraw();
                }),
                message -> Platform.runLater(() -> {
                    setConnected(false);
                    resetGesture();
                    connectedUsers.getItems().clear();
                    cursorTimer.stop();
                    cursorOnScreen = null;
                    localCursorVisible = false;
                    cursors.clear();
                    editError.setVisible(false);
                    connectionStatus.setText(message);
                    redraw();
                }));
    }

    private void trackCursor(MouseEvent event) {
        if (!ready) {
            return;
        }
        cursorOnScreen = new Point2D(event.getScreenX(), event.getScreenY());
        updateCursor(event.getX(), event.getY());
    }

    private void updateCursor(double localX, double localY) {
        if (viewport.scale() == 0) {
            hideCursor();
            return;
        }
        double x = localX / canvas.getWidth();
        double y = localY / canvas.getHeight();
        if (!(x >= 0 && x <= 1 && y >= 0 && y <= 1)) {
            hideCursor();
            return;
        }
        pendingCursor = new Position(x, y);
        if (cursorTimer.getStatus() != Status.RUNNING) {
            cursorTimer.playFromStart();
        }
    }

    private void hideCursor() {
        cursorTimer.stop();
        cursorOnScreen = null;
        if (localCursorVisible) {
            connection.sendCursor(Optional.empty());
            localCursorVisible = false;
        }
    }

    private void viewportChanged() {
        if (viewport.scale() == 0) {
            if (gestureTool == Tool.PEN) {
                finishPenStroke();
            }
            resetGesture();
            hideCursor();
            return;
        }
        redraw();
        if (cursorOnScreen != null) {
            Point2D local = canvas.screenToLocal(cursorOnScreen);
            if (local == null) {
                hideCursor();
            } else {
                updateCursor(local.getX(), local.getY());
            }
        }
    }

    private void updatePresence(Presence presence) {
        var users = connectedUsers.getItems();
        if (!presence.joined()) {
            users.remove(presence.username());
        } else if (!users.contains(presence.username())) {
            users.add(presence.username());
            FXCollections.sort(users);
        }
    }

    private ToolBar buildTools() {
        shapePicker.getItems().setAll(ShapeType.values());
        shapePicker.setValue(ShapeType.CIRCLE);
        shapePicker.setAccessibleText("Shape");
        colorPicker.setAccessibleText("Color");

        ToggleGroup group = new ToggleGroup();
        RadioButton draw = toolButton("Draw", Tool.DRAW, group);
        draw.setSelected(true);
        return new ToolBar(new Label("Shape:"), shapePicker, new Label("Color:"), colorPicker,
                new Separator(), draw, toolButton("Pen", Tool.PEN, group), toolButton("Text", Tool.TEXT, group),
                toolButton("Move", Tool.MOVE, group), toolButton("Recolor", Tool.RECOLOR, group),
                toolButton("Delete", Tool.DELETE, group));
    }

    private RadioButton toolButton(String label, Tool value, ToggleGroup group) {
        RadioButton button = new RadioButton(label);
        button.setToggleGroup(group);
        button.setOnAction(event -> button.setSelected(true));
        button.selectedProperty().addListener((property, previous, selected) -> {
            if (selected) {
                tool = value;
            }
        });
        return button;
    }

    private void press(MouseEvent event) {
        if (!ready || viewport.scale() == 0 || gestureTool != null || event.getButton() != MouseButton.PRIMARY) {
            return;
        }
        editError.setVisible(false);
        gestureTool = tool;
        start = viewport.toBoard(event.getX(), event.getY());
        end = start;
        if (gestureTool == Tool.PEN) {
            strokeId = UUID.randomUUID();
            lastPenPoint = new Point(start.getX(), start.getY());
            if (!connection.send(new CanvasCommand.StartStroke(strokeId, lastPenPoint,
                    CanvasRenderer.fromColor(colorPicker.getValue())))) {
                resetGesture();
            }
            return;
        }
        if (gestureTool == Tool.DRAW) {
            draft = new Shape(shapePicker.getValue(), start.getX(), start.getY(), start.getX(), start.getY(),
                    CanvasRenderer.fromColor(colorPicker.getValue()));
        } else if (gestureTool != Tool.TEXT) {
            selectedId = board.findItem(item -> renderer.contains(item, start.getX(), start.getY())).orElse(null);
        }
    }

    private void drag(MouseEvent event) {
        trackCursor(event);
        if (gestureTool == Tool.PEN) {
            addPenPoint(event);
        } else if (gestureTool == Tool.DRAW || gestureTool == Tool.MOVE) {
            end = viewport.toBoard(event.getX(), event.getY());
            redraw();
        }
    }

    private void release(MouseEvent event) {
        if (gestureTool == null || event.getButton() != MouseButton.PRIMARY) {
            return;
        }
        if (gestureTool == Tool.PEN) {
            if (addPenPoint(event)) {
                finishPenStroke();
            }
            resetGesture();
            return;
        }
        if (gestureTool == Tool.TEXT) {
            Point2D anchor = start;
            resetGesture();
            if (event.isStillSincePress()) {
                placeText(anchor);
            }
            return;
        }
        end = viewport.toBoard(event.getX(), event.getY());
        CanvasCommand command = finishGesture();
        resetGesture();
        if (command == null || !connection.send(command)) {
            redraw();
        }
    }

    private CanvasCommand finishGesture() {
        if (gestureTool == Tool.DRAW) {
            return new CanvasCommand.Draw(UUID.randomUUID(), draft.withEndpoint(end.getX(), end.getY()));
        }
        if (selectedId == null) {
            return null;
        }
        return switch (gestureTool) {
            case MOVE -> new CanvasCommand.Move(selectedId, end.getX() - start.getX(), end.getY() - start.getY());
            case RECOLOR -> new CanvasCommand.Recolor(selectedId, CanvasRenderer.fromColor(colorPicker.getValue()));
            case DELETE -> new CanvasCommand.Delete(selectedId);
            case DRAW, PEN, TEXT -> throw new IllegalStateException("Drawing gestures have no selected item.");
        };
    }

    private void placeText(Point2D anchor) {
        int rgba = CanvasRenderer.fromColor(colorPicker.getValue());
        TextInputDialog dialog = new TextInputDialog();
        dialog.initOwner(getScene().getWindow());
        dialog.initModality(Modality.WINDOW_MODAL);
        dialog.setTitle("Add text");
        dialog.setHeaderText(null);
        dialog.setContentText("Text");

        Button add = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        add.setText("Add");
        add.setDisable(true);
        dialog.getEditor().textProperty().addListener((property, previous, text) -> {
            try {
                TextLabel.validateText(text);
                dialog.setHeaderText(null);
                add.setDisable(false);
            } catch (IllegalArgumentException exception) {
                dialog.setHeaderText(text.isEmpty() ? null : exception.getMessage());
                add.setDisable(true);
            }
        });
        dialog.showAndWait().filter(text -> ready).ifPresent(text -> connection.send(
                new CanvasCommand.PlaceText(UUID.randomUUID(), new TextLabel(anchor.getX(), anchor.getY(), text, rgba))));
    }

    private boolean addPenPoint(MouseEvent event) {
        Point2D position = viewport.toBoard(event.getX(), event.getY());
        Point point = new Point(position.getX(), position.getY());
        if (point.equals(lastPenPoint)) {
            return true;
        }
        pendingPenPoints.add(point);
        lastPenPoint = point;
        if (pendingPenPoints.size() == AppendStroke.MAX_POINTS) {
            return flushPenPoints();
        }
        if (penTimer.getStatus() != Status.RUNNING) {
            penTimer.playFromStart();
        }
        return true;
    }

    private void finishPenStroke() {
        if (flushPenPoints()) {
            connection.send(new CanvasCommand.FinishStroke(strokeId));
        }
    }

    private boolean flushPenPoints() {
        penTimer.stop();
        if (pendingPenPoints.isEmpty()) {
            return true;
        }
        boolean sent = connection.send(new AppendStroke(strokeId, pendingPenPoints));
        pendingPenPoints.clear();
        return sent;
    }

    private void resetGesture() {
        penTimer.stop();
        pendingPenPoints.clear();
        strokeId = null;
        lastPenPoint = null;
        gestureTool = null;
        draft = null;
        selectedId = null;
    }

    private void apply(CanvasCommand command) {
        board.apply(command);
        if (command instanceof CanvasCommand.Delete && command.id().equals(selectedId)) {
            resetGesture();
        }
        if (ready) {
            redraw();
        }
    }

    private void redraw() {
        if (viewport.scale() == 0) {
            return;
        }
        renderer.beginFrame(viewport.scale());
        board.forEach((id, item) -> {
            if (gestureTool == Tool.MOVE && id.equals(selectedId)) {
                renderer.draw(item.moved(end.getX() - start.getX(), end.getY() - start.getY()));
            } else {
                renderer.draw(item);
            }
        });
        if (draft != null) {
            renderer.draw(draft.withEndpoint(end.getX(), end.getY()));
        }
    }

    private void setConnected(boolean connected) {
        ready = connected;
        tools.setDisable(!connected);
    }

    @Override
    public void close() {
        cursorTimer.stop();
        penTimer.stop();
        connection.close();
    }
}
