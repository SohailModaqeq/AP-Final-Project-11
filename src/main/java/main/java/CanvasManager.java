package main.java;

import javafx.scene.paint.Color;
import model.shapes.*;


import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static java.lang.Double.parseDouble;
import static java.lang.Integer.parseInt;


/**
 * The {@code CanvasManager} class handles the management of shapes on the canvas.
 * It supports operations like creating, modifying, deleting, and retrieving shapes,
 * and it provides utilities to synchronize the canvas state across clients.
 */
public class CanvasManager {
    private HashMap<String, Shape> shapes = new HashMap<>();


    /**
     * Creates a new shape of the specified type.
     *
     * @param shapeType the type of the shape (e.g., "circle", "rectangle", "line").
     * @param startX    the starting X coordinate.
     * @param startY    the starting Y coordinate.
     * @param color     the color of the shape.
     * @return the created shape instance.
     */
    public Shape createShape(String shapeType, double startX, double startY, Color color) {
        switch (shapeType.toLowerCase()) {
            case "circle":
                return new Circle(startX, startY, startX, startY, color); // Temporary same end coordinates
            case "rectangle":
                return new Rectangle(startX, startY, startX, startY, color); // Temporary same end coordinates
            case "line":
                return new Line(startX, startY, startX, startY, color); // Temporary same end coordinates
            default:
                throw new IllegalArgumentException("Unsupported shape type: " + shapeType);
        }
    }

    /**
     * Processes a client instruction and updates the canvas accordingly.
     *
     * @param instruction the client instruction string (e.g., "draw", "move").
     */
    public void processClientStep(String instruction) {
        String[] steps = instruction.split(" ");
        System.out.println(steps[0]);
        Shape newShape;

        if (steps[0].equals("draw")) {
            if (steps[2].equalsIgnoreCase("circle")) {
                newShape = new Circle(parseDouble(steps[3]),
                        parseDouble(steps[4]), parseDouble(steps[5]),
                        parseDouble(steps[6]), parseColor(steps[7]));
                shapes.put(steps[1], newShape);
            } else if (steps[2].equalsIgnoreCase("rectangle")) {
                newShape = new Rectangle(parseDouble(steps[3]),
                        parseDouble(steps[4]), parseDouble(steps[5]),
                        parseDouble(steps[6]), parseColor(steps[7]));
                shapes.put(steps[1], newShape);
            } else if (steps[2].equalsIgnoreCase("line")) {
                newShape = new Line(Double.parseDouble(steps[3]),
                        Double.parseDouble(steps[4]),
                        Double.parseDouble(steps[5]),
                        Double.parseDouble(steps[6]), parseColor(steps[7]));
                shapes.put(steps[1], newShape);
            }
        } else if (steps[0].equalsIgnoreCase("move")) {
            Shape toMove = shapes.get(steps[1]);
            toMove.moveBy(parseInt(steps[2]), parseInt(steps[3]));
            shapes.put(steps[1], toMove);
        } else if (steps[0].equalsIgnoreCase("delete")) {
            shapes.remove(steps[1]);
        } else if (steps[0].equalsIgnoreCase("recolor")) {
            shapes.get(steps[1]).setColor(parseColor(steps[1]));
        }
    }

    /**
     * Adds a shape to the canvas.
     *
     * @param shape the shape to add.
     * @return the instruction string to draw the shape.
     */
    public String addShape(Shape shape) {
        String id = "shape" + (shapes.size() + 1);
        shapes.put(id, shape);
        return "draw " + id + " " + shape.toString();
    }

    /**
     * Removes a shape from the canvas by its ID.
     *
     * @param id the ID of the shape to remove.
     * @return the instruction string to delete the shape.
     */
    public String removeShape(String id) {
        if (shapes.containsKey(id)) {
            shapes.remove(id);
            return "delete " + id;
        }
        return null;
    }

    /**
     * Finds the first shape that contains the given coordinates.
     *
     * @param x the X coordinate.
     * @param y the Y coordinate.
     * @return an {@code Optional} containing the found shape or empty if no shape matches.
     */
    public Optional<Shape> findShape(double x, double y) {
        return shapes.values().stream().filter(shape -> shape.contains(x, y)).findFirst();
    }

    /**
     * Gets the ID of the specified shape.
     *
     * @param shape the shape to look for.
     * @return the ID of the shape, or {@code null} if not found.
     */
    public String getShapeId(Shape shape) {
        return shapes.entrySet().stream().filter(entry -> entry.getValue().equals(shape)).map(Map.Entry::getKey).findFirst().orElse(null);
    }

    /**
     * Creates a list of all shapes currently on the canvas.
     *
     * @return a list of all shapes.
     */
    public ArrayList<Shape> getShapes(){
        return new ArrayList<>(shapes.values());
    }

    /**
     * Creates the entire canvas state as a string.
     *
     * @return the current canvas state.
     */
    public String getCanvasState(){
        StringBuilder state = new StringBuilder();
        for (String id : shapes.keySet()) {
            Shape shape = shapes.get(id);
            state.append("draw ").append(id).append(" ").append(shape.toString()).append("\n");
        }
        return state.toString();
    }

    /**
     * Clears all shapes from the canvas.
     */
    public void clear() {
        shapes.clear();
    }

    /**
     * Retrieves the current canvas state as a list of instruction strings.
     *
     * @return the list of instructions representing the current canvas state.
     */
    public ArrayList<String> getCurrentCanvasState() {
        ArrayList<String> allStringInstruction = new ArrayList<>();
        if (shapes.isEmpty()) {
            return allStringInstruction;
        }
        for (String key : shapes.keySet()) {
            allStringInstruction.add("draw " + key + shapes.get(key).toString());
        }
        return allStringInstruction;
    }

    /**
     * Parses a color string in hex format to a {@code Color} object.
     *
     * @param hexColor the hex color string (e.g., "0xFF0000").
     * @return the {@code Color} object.
     */
    private Color parseColor(String hexColor) {
        if (hexColor.startsWith("0x")) {
            hexColor = hexColor.substring(2);  // Remove the '0x' prefix
        }
        return Color.web("#" + hexColor);  // Convert the cleaned-up hex string to a Color object
    }

}
