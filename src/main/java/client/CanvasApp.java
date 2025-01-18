package client;

import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.*;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import main.java.CanvasManager;
import model.shapes.Shape;
//import model.shapes.Shape;

import java.util.Optional;

public class CanvasApp extends Application {
    private static final int WIDTH = 800; // Canvas width
    private static final int HEIGHT = 600;// Canvas height
    private static final String SERVER_IP = "localhost"; // Server IP
    private static final int SERVER_PORT = 8080; // Server port

    public enum Mode {
        DRAW, MOVE, RECOLOR, DELETE  // Possible modes for the app
    }
   // variables
    private Mode mode = Mode.DRAW; // Current mode (default is DRAW)
    private String shapeType = "circle"; // Shape type (circle by default)
    private Color currentColor = Color.BLACK; // Current color for shapes

    private Shape currentShape = null; // The current shape being drawn or modified
    private Shape selectedShape = null;// The shape selected for modification
    private String selectedShapeId = null;// The ID of the selected shape
    private Canvas canvas;// The canvas where shapes are drawn

    private CanvasManager canvasManager = new CanvasManager();// Manages the canvas shapes
    private CanvasCommunicator communicator; // Communicates with the server

    // Mouse coordinates for drawing/moving shapes
    private double startX, startY, endX, endY;

    @Override
    public void start(Stage primaryStage) {
        try {
            communicator = new CanvasCommunicator(SERVER_IP, SERVER_PORT, this);// Initialize the communicator
            communicator.start(); // Start communication with the server

            BorderPane root = new BorderPane(); // Set up the root layout
            canvas = setupCanvas(); // Set up the canvas
            ToolBar toolBar = setupToolbar();// Set up the toolbar

            root.setCenter(canvas); // Add the canvas to the center of the layout
            root.setTop(toolBar);// Add the toolbar to the top of the layout

            Scene scene = new Scene(root, WIDTH, HEIGHT); // Set up the scene
            primaryStage.setTitle("Nagashi"); // Set the window title
            primaryStage.setScene(scene);  // Set the scene for the primary stage
            primaryStage.show();// Show the window
        } catch (Exception e) {
            System.err.println("Error initializing the application.");
            e.printStackTrace();
        }
    }
    /**
     * Sets up the canvas where shapes will be drawn.
     *
     * @return the configured Canvas object
     */
    private Canvas setupCanvas(){
        Canvas canvas = new Canvas(WIDTH, HEIGHT);  // Create a new canvas
        // Get the graphics context for drawing
        GraphicsContext gc = canvas.getGraphicsContext2D();
        // Set up mouse event handlers
        canvas.setOnMousePressed(e -> handlePress(e, gc));
        canvas.setOnMouseDragged(e -> handleDrag(e, gc));
        canvas.setOnMouseReleased(e -> handleRelease(e, gc));

        return canvas;
    }

    /**
     * Sets up the toolbar with UI controls like shape selector, color picker, and mode buttons.
     *
     * @return the configured ToolBar object
     */

    private ToolBar setupToolbar(){
        ComboBox<String> shapeSelector = new ComboBox<>();// ComboBox for selecting shape type
        shapeSelector.getItems().addAll("Circle", "rectangle", "Line");
        shapeSelector.setValue("Circle");// Set default value to "Circle"
        shapeSelector.setOnAction(e -> shapeType = shapeSelector.getValue()); // Update shape type

        ColorPicker colorPicker = new ColorPicker(Color.BLACK);// Color picker for selecting the shape color
        colorPicker.setOnAction(e-> currentColor = colorPicker.getValue()); // Update the current color

        // Create buttons for selecting different modes
        ToggleGroup modeGroup = new ToggleGroup();
        RadioButton drawButton = createModeButton("Draw", Mode.DRAW, modeGroup, true);
        RadioButton moveButton = createModeButton("Move", Mode.MOVE, modeGroup, false);
        RadioButton recolorButton = createModeButton("Recolor", Mode.RECOLOR, modeGroup, false);
        RadioButton deleteButton = createModeButton("Delete", Mode.DELETE, modeGroup, false);
        // Arrange mode buttons in a horizontal box
        HBox modeBox = new HBox(10, drawButton, moveButton, recolorButton,deleteButton);
        modeBox.setPadding(new Insets(5));

        // Create the toolbar and add controls
        ToolBar toolbar = new ToolBar(
                new Label("Shape:"), shapeSelector,
                new Label("Color:"), colorPicker,
                new Separator(), modeBox
        );
        return toolbar; // Return the configured toolbar
    }

    /**
     * Creates a radio button for selecting a mode (Draw, Move, Recolor, Delete).
     *
     * @param text the label for the button
     * @param targetMode the mode associated with the button
     * @param group the ToggleGroup to group the buttons
     * @param selected whether the button should be selected by default
     * @return the created RadioButton
     */
    private RadioButton createModeButton(String text, Mode targetMode, ToggleGroup group, boolean selected) {
        RadioButton radioButton = new RadioButton(text); // Create the radio button
        radioButton.setToggleGroup(group);// Add the button to the group
        radioButton.setSelected(selected);// Set whether the button is selected by default
        radioButton.setOnAction(e -> mode = targetMode);// Set the mode when the button is clicked
        return radioButton;// Return the created button
    }

    /**
     * Handles the mouse press event.
     * Depending on the current mode, either starts drawing a shape or selects an existing shape.
     *
     * @param e the MouseEvent
     * @param gc the GraphicsContext for drawing
     */

    private void handlePress(MouseEvent e, GraphicsContext gc) {
        startX = e.getX();
        startY = e.getY();

        switch (mode) {
            // Start drawing a new shape
            case DRAW -> {
                currentShape = canvasManager.createShape(shapeType, startX, startY, currentColor);
            }
            // Find a shape at the clicked position
            case MOVE, RECOLOR, DELETE -> {
                Optional<Shape> shape = canvasManager.findShape(startX, startY);
                shape.ifPresent(s -> {
                    selectedShape = s;// Select the shape
                    selectedShapeId = canvasManager.getShapeId(s);// Get the ID of the selected shape
                });
            }
        }
    }

    /**
     * Handles the mouse drag event. Depending on the current mode,
     * either updates the shape being drawn or moves a selected shape.
     *
     *
     * @param e the MouseEvent
     * @param gc the GraphicsContext for drawing
     */

    private void handleDrag(MouseEvent e, GraphicsContext gc) {
        endX = e.getX();
        endY = e.getY();

        if (mode == Mode.DRAW && currentShape != null) {
            currentShape.update(endX, endY); // Update the shape being drawn
            redraw(gc); // Redraw the canvas
        }

        if (mode == Mode.MOVE && selectedShape != null) {// Move the selected shape
            selectedShape.moveBy(endX - startX, endY - startY);
            startX = endX;// Update the starting position for the next drag
            startY = endY;
            redraw(gc);
        }
    }

    /**
     * Handles mouse release events on the canvas.
     * Depending on the current mode, the method performs the appropriate action:
     * - In DRAW mode, adds the current shape to the canvas and sends it to the server.
     * - In RECOLOR mode, changes the color of the selected shape and sends the update to the server.
     * - In DELETE mode, removes the selected shape from the canvas and sends the instruction to the server.
     *
     * @param event the MouseEvent triggered by mouse release
     * @param gc the GraphicsContext used to draw on the canvas
     */
    private void handleRelease(MouseEvent event, GraphicsContext gc) {
        if (mode == Mode.DRAW && currentShape != null) {
            String instruction = canvasManager.addShape(currentShape);
            communicator.send(instruction);
            currentShape = null;
            redraw(gc);
        }

        if (mode == Mode.RECOLOR && selectedShape != null) {
            selectedShape.setColor(currentColor);
            String instruction = "recolor " + selectedShapeId + " " + currentColor.toString();
            communicator.send(instruction);
            redraw(gc);
        }

        if (mode == Mode.DELETE && selectedShape != null) {
            String instruction = canvasManager.removeShape(selectedShapeId);
            communicator.send(instruction);
            redraw(gc);
        }
    }
    /**
     * Redraws the canvas by clearing the current canvas and re-rendering all shapes.
     * This method takes a GraphicsContext as a parameter to draw on the canvas.
     *
     * @param gc the GraphicsContext used to redraw the canvas
     */
    private void redraw(GraphicsContext gc) {
        gc.clearRect(0, 0, WIDTH, HEIGHT); // Clear the canvas
        canvasManager.getShapes().forEach(shape -> shape.draw(gc));// Redraw all shapes from server
    }

    private void redraw() {
        GraphicsContext gc = canvas.getGraphicsContext2D();
        gc.clearRect(0, 0, canvas.getWidth(), canvas.getHeight());
        canvasManager.getShapes().forEach(shape -> shape.draw(gc));
    }
    /**
     * Processes messages received from the server and triggers a redraw of the canvas.
     * The message is passed to the CanvasManager to handle the action.
     *
     * @param message the message received from the server
     */
    public void processServerMessage(String message) {
        try {
            // Delegate to the CanvasManager to handle the message
            canvasManager.processClientStep(message);

            // Trigger a canvas redraw
            redraw();
        } catch (Exception e) {
            System.err.println("Error processing server message: " + message);
            e.printStackTrace();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
