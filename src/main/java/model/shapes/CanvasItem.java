package model.shapes;

public sealed interface CanvasItem permits Shape, Stroke, TextLabel {
    CanvasItem moved(double dx, double dy);

    CanvasItem recolored(int rgba);
}
