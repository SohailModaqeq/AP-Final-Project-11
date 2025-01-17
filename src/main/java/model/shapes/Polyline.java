package model.shapes;

//import javax.swing.text.Segment;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

import java.util.ArrayList;

public class Polyline implements Shape{
    private ArrayList<Segment> segments = new ArrayList<>();
    private Color color;
    private double startX, startY;

    public Polyline(ArrayList<Segment> segments, Color color) {
        this.segments = segments;
        this.color = color;
    }

    public Polyline(double x, double y, Color color) {
        this.segments = new ArrayList<>();
        this.color = color;
        this.startX = x;
        this.startY = y;
        System.out.println("Polyline created with start (" + x + ", " + y + ")");
    }

    public void setEnd(double x, double y) {
        if (!segments.isEmpty()) {
            Segment lastSegment = segments.get(segments.size() - 1);
            segments.add(new Segment(lastSegment.getX2(), lastSegment.getY2(), x, y, color));
        } else {
            segments.add(new Segment(startX, startY, x, y, color));
        }
        System.out.println("Set end to (" + x + ", " + y + ")");
    }

    @Override
    public void setCorners(double x1, double y1, double x2, double y2) {
        Segment segment = new Segment(x1, y1, x2, y2, color);
        segments.add(segment);
        System.out.println("Added segment with corners (" + x1 + ", " + y1 + ", " + x2 + ", " + y2 + ") and (" + x2 + ", " + y2 + ")");
    }

    public ArrayList<Segment> getSegments() {
        return segments;
    }

    public void setSegments(ArrayList<Segment> segments) {
        this.segments = segments;
    }

    public void addSegment(Segment segment) {
        segments.add(segment);
    }

    @Override
    public void moveBy(double x, double y) {
        for (Segment segment : segments) {
            segment.moveBy(x, y);
        }
        System.out.println("Polyline moved by (" + x + ", " + y + ")");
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
    public boolean contains(double x, double y) {
        for (Segment segment : segments) {
            if (segment.contains(x, y)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void draw(GraphicsContext gc) {
        gc.setStroke(color);
        gc.setLineWidth(2);
        for (Segment segment : segments) {
            gc.strokeLine(segment.getX1(), segment.getY1(), segment.getX2(), segment.getY2());
        }
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder("polyline");
        for (Segment segment : segments) {
            sb.append(" ").append(segment);
        }
        return sb.toString();
    }


    @Override
    public void update(double endX, double endY) {
        if (!segments.isEmpty()) {
            Segment lastSegment = segments.get(segments.size() - 1);
            lastSegment.update(endX, endY);
        } else {
            segments.add(new Segment(endX, endY, endX, endY, color));
        }
    }
}
