//package client;
//
//import javafx.application.Application;
//import javafx.geometry.Insets;
//import javafx.scene.Scene;
//import javafx.scene.canvas.Canvas;
//import javafx.scene.canvas.GraphicsContext;
//import javafx.scene.control.*;
//import javafx.scene.input.MouseEvent;
//import javafx.scene.layout.BorderPane;
//import javafx.scene.layout.HBox;
//import javafx.scene.paint.Color;
//import javafx.stage.Stage;
//import main.java.CanvasManager;
//import model.shapes.Shape;
////import model.shapes.Shape;
//
//import java.util.Optional;
//
//public class CanvasApp extends Application {
//    private static final int WIDTH = 800;
//    private static final int HEIGHT = 600;
//    private static final String SERVER_IP = "localhost";
//    private static final int SERVER_PORT = 8080;
//
//    public enum Mode {
//        DRAW, MOVE, RECOLOR, DELETE
//    }
//
//    private Mode mode = Mode.DRAW;
//    private String shapeType = "circle";
//    private Color currentColor = Color.BLACK;
//
//    private Shape currentShape = null;
//    private Shape selectedShape = null;
//    private String selectedShapeId = null;
//    private Canvas canvas;
//
//    private CanvasManager canvasManager = new CanvasManager();
//    private CanvasCommunicator communicator;
//
//    private double startX, startY, endX, endY;
//
//    @Override
//    public void start(Stage primaryStage) {
//        try {
//            communicator = new CanvasCommunicator(SERVER_IP, SERVER_PORT, this);
//            communicator.start();
//
//            BorderPane root = new BorderPane();
//            canvas = setupCanvas();
//            ToolBar toolBar = setupToolbar();
//
//            root.setCenter(canvas);
//            root.setTop(toolBar);
//
//            Scene scene = new Scene(root, WIDTH, HEIGHT);
//            primaryStage.setTitle("Collaborative Canvas");
//            primaryStage.setScene(scene);
//            primaryStage.show();
//        } catch (Exception e) {
//            System.err.println("Error initializing the application.");
//            e.printStackTrace();
//        }
//    }
//
//    private Canvas setupCanvas(){
//        Canvas canvas = new Canvas(WIDTH, HEIGHT);
//        GraphicsContext gc = canvas.getGraphicsContext2D();
//
//        canvas.setOnMousePressed(e -> handlePress(e, gc));
//        canvas.setOnMouseDragged(e -> handleDrag(e, gc));
//        canvas.setOnMouseReleased(e -> handleRelease(e, gc));
//
//        return canvas;
//    }
//
//    private ToolBar setupToolbar(){
//        ComboBox<String> shapeSelector = new ComboBox<>();
//        shapeSelector.getItems().addAll("Circle", "rectangle", "segment", "polyline");
//        shapeSelector.setValue("Circle");
//        shapeSelector.setOnAction(e -> shapeType = shapeSelector.getValue());
//
//        ColorPicker colorPicker = new ColorPicker(Color.BLACK);
//        colorPicker.setOnAction(e-> currentColor = colorPicker.getValue());
//
//        ToggleGroup modeGroup = new ToggleGroup();
//        RadioButton drawButton = createModeButton("Draw", Mode.DRAW, modeGroup, true);
//        RadioButton moveButton = createModeButton("Move", Mode.MOVE, modeGroup, false);
//        RadioButton recolorButton = createModeButton("Recolor", Mode.RECOLOR, modeGroup, false);
//        RadioButton deleteButton = createModeButton("Delete", Mode.DELETE, modeGroup, false);
//
//        HBox modeBox = new HBox(10, drawButton, moveButton, recolorButton,deleteButton);
//        modeBox.setPadding(new Insets(5));
//
//        ToolBar toolbar = new ToolBar(
//                new Label("Shape:"), shapeSelector,
//                new Label("Color:"), colorPicker,
//                new Separator(), modeBox
//        );
//        return toolbar;
//    }
//
//    private RadioButton createModeButton(String text, Mode targetMode, ToggleGroup group, boolean selected) {
//        RadioButton radioButton = new RadioButton(text);
//        radioButton.setToggleGroup(group);
//        radioButton.setSelected(selected);
//        radioButton.setOnAction(e -> mode = targetMode);
//        return radioButton;
//    }
//
//    private void handlePress(MouseEvent e, GraphicsContext gc) {
//        startX = e.getX();
//        startY = e.getY();
//
//        switch (mode) {
//            case DRAW -> {
//                currentShape = canvasManager.createShape(shapeType, startX, startY, currentColor);
//            }
//            case MOVE, RECOLOR, DELETE -> {
//                Optional<Shape> shape = canvasManager.findShape(startX, startY);
//                shape.ifPresent(s -> {
//                    selectedShape = s;
//                    selectedShapeId = canvasManager.getShapeId(s);
//                });
//            }
//        }
//    }
//
//    private void handleDrag(MouseEvent e, GraphicsContext gc) {
//        endX = e.getX();
//        endY = e.getY();
//
//        if (mode == Mode.DRAW && currentShape != null) {
//            currentShape.update(endX, endY);
//            redraw(gc);
//        }
//
//        if (mode == Mode.MOVE && selectedShape != null) {
//            selectedShape.moveBy(endX - startX, endY - startY);
//            startX = endX;
//            startY = endY;
//            redraw(gc);
//        }
//    }
//
//    /**
//     * Handles mouse release events on the canvas.
//     */
//    private void handleRelease(MouseEvent event, GraphicsContext gc) {
//        if (mode == Mode.DRAW && currentShape != null) {
//            String instruction = canvasManager.addShape(currentShape);
//            communicator.send(instruction);
//            currentShape = null;
//            redraw(gc);
//        }
//
//        if (mode == Mode.RECOLOR && selectedShape != null) {
//            selectedShape.setColor(currentColor);
//            String instruction = "recolor " + selectedShapeId + " " + currentColor.toString();
//            communicator.send(instruction);
//            redraw(gc);
//        }
//
//        if (mode == Mode.DELETE && selectedShape != null) {
//            String instruction = canvasManager.removeShape(selectedShapeId);
//            communicator.send(instruction);
//            redraw(gc);
//        }
//    }
//
//    private void redraw(GraphicsContext gc) {
//        gc.clearRect(0, 0, WIDTH, HEIGHT);
//        canvasManager.getShapes().forEach(shape -> shape.draw(gc));
//    }
//
//    private void redraw() {
//        GraphicsContext gc = canvas.getGraphicsContext2D();
//        gc.clearRect(0, 0, canvas.getWidth(), canvas.getHeight());
//        canvasManager.getShapes().forEach(shape -> shape.draw(gc));
//    }
//
//    public void processServerMessage(String message) {
//        try {
//            // Delegate to the CanvasManager to handle the message
//            canvasManager.processClientStep(message);
//
//            // Trigger a canvas redraw
//            redraw();
//        } catch (Exception e) {
//            System.err.println("Error processing server message: " + message);
//            e.printStackTrace();
//        }
//    }
//
//    public static void main(String[] args) {
//        launch(args);
//    }
//}
//
//



package client;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.layout.AnchorPane;
import javafx.stage.Stage;

public class CanvasApp extends Application {
    private static final String SERVER_IP = "localhost";
    private static final int SERVER_PORT = 8080;

    private CanvasCommunicator communicator;

    @Override
    public void start(Stage primaryStage) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/ui/canvas.fxml"));
            AnchorPane root = loader.load();

            CanvasController controller = loader.getController();

            // Initialize communicator and pass controller reference
            communicator = new CanvasCommunicator(SERVER_IP, SERVER_PORT, this);
            communicator.start();

            // Pass the communicator to the controller
            controller.setCommunicator(communicator);

            Scene scene = new Scene(root);
            primaryStage.setTitle("Collaborative Canvas");
            primaryStage.setScene(scene);
            primaryStage.show();
        } catch (Exception e) {
            System.err.println("Error initializing the application.");
            e.printStackTrace();
        }
    }

    public void processServerMessage(String message) {
        // Delegate processing to the CanvasController
        try {
            System.out.println("Received from server: " + message);
            // Logic to process the server message can be added here or passed to other components
        } catch (Exception e) {
            System.err.println("Error processing server message: " + message);
            e.printStackTrace();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
