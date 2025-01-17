package main.java;

import javafx.scene.paint.Color;
import model.shapes.*;

//import javax.swing.text.Segment;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static java.lang.Double.parseDouble;
import static java.lang.Float.parseFloat;
import static java.lang.Integer.parseInt;


public class CanvasManager {
    private HashMap<String, Shape> shapes = new HashMap<>();


    public Shape createShape(String shapeType, double startX, double startY, Color color) {
        switch (shapeType.toLowerCase()) {
            case "circle":
                return new Circle(startX, startY, startX, startY, color); // Temporary same end coordinates
            case "rectangle":
                return new Rectangle(startX, startY, startX, startY, color); // Temporary same end coordinates
            case "segment":
                return new Segment(startX, startY, startX, startY, color); // Temporary same end coordinates
            case "polyline":
                return new Polyline(startX, startY, color);
            default:
                throw new IllegalArgumentException("Unsupported shape type: " + shapeType);
        }
    }

    public void processClientStep(String instruction) {
        String[] steps = instruction.split(" ");
        System.out.println(steps[0]);
        Shape newShape;

        if (steps[0].equals("draw")) {
            if (steps[2].equalsIgnoreCase("circle")) {
                newShape = new Circle(parseDouble(steps[3]),
                        parseDouble(steps[4]), parseDouble(steps[5]),
                        parseDouble(steps[6]), parseColor(steps[7]));                      // Alpha (fully opaque
                shapes.put(steps[1], newShape);
            } else if (steps[2].equalsIgnoreCase("rectangle")) {
                newShape = new Rectangle(parseDouble(steps[3]),
                        parseDouble(steps[4]), parseDouble(steps[5]),
                        parseDouble(steps[6]), parseColor(steps[7]));                      // Alpha (fully opaque
                shapes.put(steps[1], newShape);
            } else if (steps[2].equalsIgnoreCase("polyline")) {
                newShape = new Polyline(parseInt(steps[3]),
                        parseInt(steps[4]),
                        parseColor(steps[7]));                      // Alpha (fully opaque
                shapes.put(steps[1], newShape);
            } else if (steps[2].equalsIgnoreCase("segment")) {
                newShape = new Segment(Double.parseDouble(steps[3]),
                        Double.parseDouble(steps[4]),
                        Double.parseDouble(steps[5]),
                        Double.parseDouble(steps[6]), parseColor(steps[7]));                      // Alpha (fully opaque                     // Alpha (fully opaque
                shapes.put(steps[1], newShape);
            }
        } else if (steps[0].equalsIgnoreCase("move")) {
            Shape toMove = shapes.get(steps[1]);
            toMove.moveBy(parseInt(steps[2]), parseInt(steps[3]));
            shapes.put(steps[1], toMove);
        } else if (steps[0].equalsIgnoreCase("delete")) {
            shapes.remove(steps[1]);
        } else if (steps[0].equalsIgnoreCase("recolor")) {
            shapes.get(steps[1]).setColor(parseColor(steps[1]));                      // Alpha (fully opaque
        }
    }


    public String addShape(Shape shape) {
        String id = "shape" + (shapes.size() + 1);
        shapes.put(id, shape);
        return "draw " + id + " " + shape.toString();
    }

    public String removeShape(String id) {
        if (shapes.containsKey(id)) {
            shapes.remove(id);
            return "delete " + id;
        }
        return null;
    }

    public Optional<Shape> findShape(double x, double y) {
        return shapes.values().stream().filter(shape -> shape.contains(x, y)).findFirst();
    }

    public String getShapeId(Shape shape) {
        return shapes.entrySet().stream().filter(entry -> entry.getValue().equals(shape)).map(Map.Entry::getKey).findFirst().orElse(null);
    }

    public ArrayList<Shape> getShapes(){
        return new ArrayList<>(shapes.values());
    }



    public void updateShape(String id, Shape shape) {
        if (shapes.containsKey(id)) {
            shapes.put(id, shape);
        }
    }


    public void recolorShape(String id, Color newColor){
        if (shapes.containsKey(id)) {
            Shape shape = shapes.get(id);
            shape.setColor(newColor);
        }
    }

    public void moveShape(String id, double dx, double dy) {
        if (shapes.containsKey(id)) {
            Shape shape = shapes.get(id);
            shape.moveBy(dx, dy);
        }
    }

    public String getCanvasState(){
        StringBuilder state = new StringBuilder();
        for (String id : shapes.keySet()) {
            Shape shape = shapes.get(id);
            state.append("draw ").append(id).append(" ").append(shape.toString()).append("\n");
        }
        return state.toString();
    }

    public void clear() {
        shapes.clear();
    }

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

//    private Color parseColor(String red, String green, String blue) {
//        return Color.color(parseInt(red) / 255.0, parseInt(green) / 255.0, parseInt(blue) / 255.0);
//    }

    private Color parseColor(String hexColor) {
        if (hexColor.startsWith("0x")) {
            hexColor = hexColor.substring(2);  // Remove the '0x' prefix
        }
        return Color.web("#" + hexColor);  // Convert the cleaned-up hex string to a Color object
    }

}
