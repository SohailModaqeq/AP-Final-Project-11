package model.shapes;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
/**
 * Represents a Circle shape on a canvas.
 * This class implements the Shape interface and provides methods to manipulate and render the circle.
 */
public class Circle implements Shape {
    private double x1,y1,x2, y2;// Coordinates of the circle's bounding box
    private Color color;// Color of the circle

    /**
     * Constructs a circle using two corner points: (x1, y1) and (x2, y2).
     * These two points define the bounds of the circle.
     *
     * @param x1 the x-coordinate of the first corner
     * @param y1 the y-coordinate of the first corner
     * @param x2 the x-coordinate of the second corner
     * @param y2 the y-coordinate of the second corner
     * @param color the color of the circle
     */
    public Circle(double x1, double y1, double x2, double y2, Color color) {
        this.x1 = x1;
        this.y1 = y1;
        this.x2 = x2;
        this.y2 = y2;
        this.color = color;
    }

    /**
     * Moves the circle by a specified distance.
     * The circle's coordinates are adjusted based on the movement.
     *
     * @param dx the distance to move in the x-direction
     * @param dy the distance to move in the y-direction
     */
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

    /**
     * Returns the color of the circle.
     *
     * @return the current color of the circle
     */
    @Override
    public Color getColor() {
        return color;
    }

    /**
     * Sets the color of the circle.
     *
     * @param color the new color to set for the circle
     */
    @Override
    public void setColor(Color color) {
        this.color = color;
    }

    /**
     * Draws the circle on the canvas using the provided GraphicsContext.
     * The circle is drawn as an oval using the current coordinates and color.
     *
     * @param gc the GraphicsContext used to draw the circle
     */
    @Override
    public void draw(GraphicsContext gc) {
       gc.setFill(color);
        gc.fillOval(x1, y1, x2 - x1, y2 - y1);



    }
    /**
     * Returns a string representation of the circle.
     * The string includes the circle's type, coordinates, and color.
     *
     * @return a string representation of the circle
     */
    @Override
    public String toString() {
        return "Circle " + x1 + " " + y1 + " " + x2 + " " + y2 + " " + color.toString();
    }

    /**
     * Updates the second corner of the circle, which adjusts the size of the circle.
     * This method is typically called when dragging the circle to resize it.
     *
     * @param endX the new x-coordinate for the second corner
     * @param endY the new y-coordinate for the second corner
     */
    @Override
    public void update(double endX, double endY) {
        this.x2 = endX;
        this.y2 = endY;
    }

}
