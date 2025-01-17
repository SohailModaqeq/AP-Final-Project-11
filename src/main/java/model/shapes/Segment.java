package model.shapes;


import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

public class Segment implements Shape{
    private double x1, y1, x2, y2;
    private Color color;

    public Segment(double x1, double y1, Color color) {
        this.x1 = x1;
        this.y1 = y1;
        this.x2 = x1;
        this.y2 = y1;
        this.color = color;
    }

    public Segment(double x1, double y1, double x2, double y2, Color color) {
        this.x1 = x1;
        this.y1 = y1;
        this.x2 = x2;
        this.y2 = y2;
        this.color = color;
    }

    public void setStart(int x1, int y1) {
        this.x1 = x1;
        this.y1 = y1;
    }

    public void setEnd(int x2, int y2) {
        this.x2 = x2;
        this.y2 = y2;
    }

    public void setCorners(double x1, double y1, double x2, double y2) {
        this.x1 = x1;
        this.y1 = y1;
        this.x2 = x2;
        this.y2 = y2;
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

    public double getX1() {
        return x1;
    }

    public double getY1() {
        return y1;
    }

    public double getX2(){
        return this.x2;
    }

    public double getY2(){
        return this.y2;
    }

    @Override
    public boolean contains(double x, double y) {
        return pointToSegmentDistance(x, y, x1,y1, x2, y2) <= 3;
    }

    public static double pointToSegmentDistance(double x, double y, double x1, double y1, double x2, double y2){
        double l2 = dist2(x1,y1,x2,y2);
        if (l2 == 0) return Math.sqrt(dist2(x,y,x1,y1));
        double t = ((x-x1)*(x2-x1) + (y-y1)*(y2-y1))/l2;
        t = Math.max(0, Math.min(1, t));
        return Math.sqrt(dist2(x,y,x1+t*(x2-x1), y1+t*(y2-y1)));
    }

    public static double dist2(double x1, double y1, double x2, double y2){
        return (x2 - x1) * (x2 - x1) + (y2 - y1) * (y2 - y1);
    }

    @Override
    public void draw(GraphicsContext gc) {
        gc.setStroke(color);
        gc.setLineWidth(2);
        gc.strokeLine(x1, y1, x2, y2);
    }

    @Override
    public String toString() {
        return "segment " + x1 + " " + y1 + " " + x2 + " " + y2 + " " + color.toString();
    }


    @Override
    public void update(double endX, double endY) {
        this.x2 = endX;
        this.y2 = endY;
    }
}
