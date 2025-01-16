package main.java;

import javafx.scene.paint.Color;
import model.shapes.*;

//import javax.swing.text.Segment;
import java.util.ArrayList;
import java.util.HashMap;

import static java.lang.Double.parseDouble;
import static java.lang.Float.parseFloat;
import static java.lang.Integer.parseInt;


public class CanvasManager {
    private HashMap<String, Shape> shapes = new HashMap<>();

    public void processClientStep(String instruction) {
        String[] steps = instruction.split(" ");
        Shape newShape;

        if (steps[0].equals("draw")) {
            if (steps[2].equals("circle")) {
                newShape = new Circle(parseDouble(steps[3]),
                        parseDouble(steps[4]), parseDouble(steps[5]),
                        parseDouble(steps[6]), new Color(parseInt(steps[7]) / 255.0, // Read
                        parseInt(steps[8]) / 255.0,   // Green
                        parseInt(steps[9]) / 255.0,   // Blue
                        1.0));                      // Alpha (fully opaque
                shapes.put(steps[1], newShape);
            } else if (steps[2].equals("rectangle")) {
                newShape = new Rectangle(parseInt(steps[3]),
                        parseInt(steps[4]), parseInt(steps[5]),
                        parseInt(steps[6]), new Color(parseInt(steps[7]) / 255.0, // Read
                        parseInt(steps[8]) / 255.0,   // Green
                        parseInt(steps[9]) / 255.0,   // Blue
                        1.0));                      // Alpha (fully opaque
                shapes.put(steps[1], newShape);
            } else if (steps[2].equals("polyline")) {
                newShape = new Polyline(parseInt(steps[3]),
                        parseInt(steps[4]),
                         new Color(parseInt(steps[7]) / 255.0, // Read
                        parseInt(steps[8]) / 255.0,   // Green
                        parseInt(steps[9]) / 255.0,   // Blue
                        1.0));                      // Alpha (fully opaque
                shapes.put(steps[1], newShape);
            } else if (steps[2].equals("segment")) {
                newShape = new Segment(Double.parseDouble(steps[3]),
                        Double.parseDouble(steps[4]),
                        Double.parseDouble(steps[5]),
                        Double.parseDouble(steps[6]), new Color(parseInt(steps[7]) / 255.0, // Read
                        parseInt(steps[8]) / 255.0,   // Green
                        parseInt(steps[9]) / 255.0,   // Blue
                        1.0));                      // Alpha (fully opaque                     // Alpha (fully opaque
                shapes.put(steps[1], newShape);
            }
        } else if (steps[0].equals("move")) {
            Shape toMove = shapes.get(steps[1]);
            toMove.moveBy(parseInt(steps[2]), parseInt(steps[3]));
            shapes.put(steps[1], toMove);
        } else if (steps[0].equals("delete")) {
            shapes.remove(steps[1]);
        } else if (steps[0].equals("recolor")) {
            shapes.get(steps[1]).setColor(new Color(Integer.parseInt(steps[7]) / 255.0, // Read
                    Integer.parseInt(steps[8]) / 255.0,   // Green
                    Integer.parseInt(steps[9]) / 255.0,   // Blue
                    1.0));                      // Alpha (fully opaque
        }
    }


    public void addShape(String id, Shape shape) {
        shapes.put(id, shape);
    }

    public void removeShape(String id) {
        shapes.remove(id);
    }

    public void updateShape(String id, Shape shape) {
        if (shapes.containsKey(id)) {
            shapes.put(id, shape);
        }
    }

    public HashMap<String, Shape> getShapes() {
        return shapes;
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
        if (shapes.isEmpty()) return null;
        for (String key : shapes.keySet()) {
            allStringInstruction.add("draw " + key + shapes.get(key).toString());
        }
        return allStringInstruction;
    }

}
