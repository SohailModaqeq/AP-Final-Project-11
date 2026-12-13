package model.shapes;

public sealed interface CanvasItem permits Shape, Stroke {
    CanvasItem moved(double dx, double dy);

    CanvasItem recolored(int rgba);

    boolean contains(double x, double y);
}
