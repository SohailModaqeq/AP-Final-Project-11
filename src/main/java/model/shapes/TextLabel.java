package model.shapes;

import java.nio.charset.StandardCharsets;

public record TextLabel(double x, double y, String text, int rgba) implements CanvasItem {
    // Leaves room for coordinates, color, and ID when the UTF-8 is Base64-encoded on the wire.
    private static final int MAX_UTF8_BYTES = 300;

    public TextLabel {
        if (!Double.isFinite(x) || !Double.isFinite(y)) {
            throw new IllegalArgumentException("Text coordinates must be finite.");
        }
        validateText(text);
    }

    public static void validateText(String text) {
        if (text == null || text.codePoints().allMatch(c -> Character.isWhitespace(c) || Character.isSpaceChar(c))) {
            throw new IllegalArgumentException("Enter text to place on the canvas.");
        }
        if (text.codePoints().anyMatch(c -> Character.isISOControl(c) || c == '\u2028' || c == '\u2029')
                || !StandardCharsets.UTF_8.newEncoder().canEncode(text)) {
            throw new IllegalArgumentException("Enter a single line of text.");
        }
        if (text.getBytes(StandardCharsets.UTF_8).length > MAX_UTF8_BYTES) {
            throw new IllegalArgumentException("The text is too long. Shorten it to place it on the canvas.");
        }
    }

    @Override
    public TextLabel moved(double dx, double dy) {
        return new TextLabel(x + dx, y + dy, text, rgba);
    }

    @Override
    public TextLabel recolored(int color) {
        return new TextLabel(x, y, text, color);
    }
}
