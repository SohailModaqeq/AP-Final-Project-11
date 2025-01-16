package com.example.collabcanvas.gui;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

public interface Shape {

    void moveBy(double dx, double dy);

    boolean contains(double x, double y);

    Color getColor();

    void setColor(Color color);

    void draw(GraphicsContext gc);

    void setCorners(double x1, double y1, double x2, double y2);
}
