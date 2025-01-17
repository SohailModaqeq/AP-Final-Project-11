package model.shapes;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

public class Rectangle implements Shape{
    private double x1,y1,x2,y2;
    private Color color;

    public Rectangle(double x1, double y1, Color color) {
        this.x1 = x1;
        this.y1 = y1;
        this.x2 = x1;
        this.y2 = y1;
        this.color = color;
    }

    public Rectangle(double x1, double y1, double x2, double y2, Color color) {
        setCorners(x1, y1, x2, y2);
        this.color = color;
    }

    public void setCorners(double x1, double y1, double x2, double y2) {
        this.x1 = (int) Math.min(x1, x2);
        this.y1 = (int) Math.min(y1, y2);
        this.x2 = (int) Math.max(x1, x2);
        this.y2 = (int) Math.max(y1, y2);
    }

    @Override
    public boolean contains(double x, double y) {
        return x >= x1 && x <= x2 && y >= y1 && y <= y2;
    }

    @Override
    public void moveBy(double dx, double dy) {
        x1 += dx;
        y1 += dy;
        x2 += dx;
        y2 += dy;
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
        gc.fillRect(x1, y1, getWidth(), getHeight());
    }

    public double getX1() {
        return x1;
    }

    public double getY1() {
        return y1;
    }

    public double getWidth(){
        return x2-x1;
    }

    public double getHeight(){
        return y2-y1;
    }

    @Override
    public String toString() {
        return "rectangle " + x1 + " " + y1 + " " + x2 + " " + y2 + " " + color.toString();
    }

    @Override
    public void update(double endX, double endY) {
        this.x2 = endX;
        this.y2 = endY;
    }
}
