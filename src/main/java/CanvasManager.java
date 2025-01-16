import javafx.scene.paint.Color;
import model.shapes.Shape;

import java.util.HashMap;


public class CanvasManager {
    private HashMap<String, Shape> shapes = new HashMap<>();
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

}
