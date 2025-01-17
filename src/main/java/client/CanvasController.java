package client;

import javafx.fxml.FXML;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ColorPicker;
import javafx.scene.control.RadioButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.input.MouseEvent;
import javafx.scene.paint.Color;
import main.java.CanvasManager;
import model.shapes.Shape;

import java.util.Optional;

public class CanvasController {
    @FXML
    private Canvas canvas;
    @FXML
    private ComboBox<String> shapeSelector;
    @FXML
    private ColorPicker colorPicker;
    @FXML
    private ToggleGroup modeGroup;
    @FXML
    private RadioButton drawButton, moveButton, recolorButton, deleteButton;

    private CanvasCommunicator communicator;
    private CanvasManager canvasManager = new CanvasManager();
    private Shape currentShape = null;
    private Shape selectedShape = null;
    private String shapeType = "Circle";
    private Color currentColor = Color.BLACK;

    private double startX, startY;

    public void setCommunicator(CanvasCommunicator communicator) {
        this.communicator = communicator;
    }

    @FXML
    private void initialize() {
        GraphicsContext gc = canvas.getGraphicsContext2D();

        canvas.setOnMousePressed(this::handlePress);
        canvas.setOnMouseDragged(this::handleDrag);
        canvas.setOnMouseReleased(this::handleRelease);

        shapeSelector.getItems().addAll("Circle", "Rectangle", "Segment", "Polyline");
        shapeSelector.setValue("Circle");
        shapeSelector.setOnAction(e -> shapeType = shapeSelector.getValue());

        colorPicker.setValue(Color.BLACK);
        colorPicker.setOnAction(e -> currentColor = colorPicker.getValue());
    }

    private void handlePress(MouseEvent e) {
        startX = e.getX();
        startY = e.getY();

        switch (getMode()) {
            case "DRAW" -> currentShape = canvasManager.createShape(shapeType, startX, startY, currentColor);
            case "MOVE", "RECOLOR", "DELETE" -> canvasManager.findShape(startX, startY).ifPresent(shape -> selectedShape = shape);
        }
    }

    private void handleDrag(MouseEvent e) {
        if (getMode().equals("MOVE") && selectedShape != null) {
            double deltaX = e.getX() - startX;
            double deltaY = e.getY() - startY;
            selectedShape.moveBy(deltaX, deltaY);
            startX = e.getX();
            startY = e.getY();
            redraw();
        }
    }

    private void handleRelease(MouseEvent e) {
        if (getMode().equals("DRAW") && currentShape != null) {
            canvasManager.addShape(currentShape);
            communicator.send("add " + currentShape.toString());
            currentShape = null;
            redraw();
        } else if (getMode().equals("RECOLOR") && selectedShape != null) {
            selectedShape.setColor(currentColor);
            communicator.send("recolor " + selectedShape.toString());
            redraw();
        }
    }

    private String getMode() {
        if (drawButton.isSelected()) return "DRAW";
        if (moveButton.isSelected()) return "MOVE";
        if (recolorButton.isSelected()) return "RECOLOR";
        if (deleteButton.isSelected()) return "DELETE";
        return "DRAW"; // Default
    }

    private void redraw() {
        GraphicsContext gc = canvas.getGraphicsContext2D();
        gc.clearRect(0, 0, canvas.getWidth(), canvas.getHeight());
        canvasManager.getShapes().forEach(shape -> shape.draw(gc));
    }

//    @FXML
//    private void clearCanvas() {
//        canvas.getGraphicsContext2D().clearRect(0, 0, canvas.getWidth(), canvas.getHeight());
//        canvasManager.clearShapes();
//    }
//
//    @FXML
//    private void undoAction() {
//        canvasManager.undo();
//        redraw();
//    }
//
//    @FXML
//    private void redoAction() {
//        canvasManager.redo();
//        redraw();
//    }

}
