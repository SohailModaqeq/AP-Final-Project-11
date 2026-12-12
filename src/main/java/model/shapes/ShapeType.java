package model.shapes;

public enum ShapeType {
    CIRCLE("Circle"),
    RECTANGLE("Rectangle"),
    LINE("Line");

    private final String label;

    ShapeType(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
