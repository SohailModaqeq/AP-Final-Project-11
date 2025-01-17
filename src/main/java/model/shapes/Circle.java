package model.shapes;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

public class Circle implements Shape {
    private double x1,y1,x2, y2;
    private Color color;

    public Circle(double x1, double y1, Color color) {
        this.x1 = x1;
        this.y1 = y1;
        this.x2 = x1;
        this.y2 = y1;
        this.color = color;
    }

    public Circle(double x1, double y1, double x2, double y2, Color color) {
        this.x1 = x1;
        this.y1 = y1;
        this.x2 = x2;
        this.y2 = y2;
        this.color = color;
    }

    @Override
    public void setCorners(double x1, double y1, double x2, double y2) {
        this.x1 = Math.min(x1, x2);
        this.y1 = Math.min(y1, y2);
        this.x2 = Math.max(x1, x2);
        this.y2 = Math.max(y1, y2);
    }

    @Override
    public void moveBy(double dx, double dy) {
        x1 += dx;
        y1 += dy;
        x2 += dx;
        y2 += dy;
    }

    @Override
    public boolean contains(double x, double y) {
        double a = (x2 - x1) / 2.0;
        double b = (y2 - y1) / 2.0;
        double centerX = x1 + a;
        double centerY = y1 + b;
        double dx = x - centerX;
        double dy = y - centerY;

        return Math.pow(dx / a, 2) + Math.pow(dy / b, 2) <= 1;
    }


    @Override
    public Color getColor() {
        return color;
    }

    @Override
    public void setColor(Color color) {
        this.color = color;
    }

    @Override
    public void draw(GraphicsContext gc) {
        gc.setFill(color);
        gc.fillOval(x1, y1, x2 - x1, y2 - y1);
    }

    @Override
    public String toString() {
        return "Ellipse [x1=" + x1 + ", y1=" + y1 + ", x2=" + x2 + ", y2=" + y2 + ", color=" + color.toString() + "]";
    }


    @Override
    public void update(double endX, double endY) {
        this.x2 = endX;
        this.y2 = endY;
    }

}
