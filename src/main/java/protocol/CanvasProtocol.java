package protocol;

import model.CanvasCommand;
import model.shapes.Shape;
import model.shapes.ShapeType;
import model.shapes.Stroke.Point;
import model.shapes.TextLabel;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

/** UTF-8 commands, one per line. The server ends a new client's snapshot with READY. */
public final class CanvasProtocol {
    public static final String READY = "ready";
    private static final String EDIT_ERROR_PREFIX = "error ";
    private static final String JOINED_PREFIX = "joined ";
    private static final String LEFT_PREFIX = "left ";
    static final int MAX_LINE_LENGTH = 512;

    public enum EditError {
        INVALID_COMMAND("This edit contains invalid data."),
        SHAPE_NOT_FOUND("That item is no longer on the canvas."),
        NOT_SHAPE_AUTHOR("You can only delete items you created."),
        STROKE_IN_PROGRESS("Wait for the pen stroke to finish before editing it."),
        DUPLICATE_SHAPE("An item with this ID already exists.");

        private final String message;

        EditError(String message) {
            this.message = message;
        }

        public String message() {
            return message;
        }
    }

    public record Presence(String username, boolean joined) {}

    private CanvasProtocol() {
    }

    public static String encodePresence(String username, boolean joined) {
        return (joined ? JOINED_PREFIX : LEFT_PREFIX)
                + Base64.getEncoder().encodeToString(username.getBytes(StandardCharsets.UTF_8));
    }

    public static Optional<Presence> decodePresence(String line) {
        boolean joined = line.startsWith(JOINED_PREFIX);
        if (!joined && !line.startsWith(LEFT_PREFIX)) {
            return Optional.empty();
        }
        String prefix = joined ? JOINED_PREFIX : LEFT_PREFIX;
        try {
            String username = AccountProtocol.decodeField(line.substring(prefix.length()));
            if (username.isBlank()) {
                throw new IllegalArgumentException("Presence update is missing a username.");
            }
            return Optional.of(new Presence(username, joined));
        } catch (CharacterCodingException exception) {
            throw new IllegalArgumentException("Invalid username in presence update.", exception);
        }
    }

    public static String encodeEditError(EditError error) {
        return EDIT_ERROR_PREFIX + error.name();
    }

    public static Optional<EditError> decodeEditError(String line) {
        if (!line.startsWith(EDIT_ERROR_PREFIX)) {
            return Optional.empty();
        }
        return Optional.of(EditError.valueOf(line.substring(EDIT_ERROR_PREFIX.length())));
    }

    public static String encode(CanvasCommand command) {
        return switch (command) {
            case CanvasCommand.Draw draw -> {
                Shape shape = draw.shape();
                yield "draw " + draw.id() + " " + shape.type().name().toLowerCase(Locale.ROOT)
                        + " " + shape.x1() + " " + shape.y1() + " " + shape.x2() + " " + shape.y2()
                        + " " + HexFormat.of().toHexDigits(shape.rgba());
            }
            case CanvasCommand.PlaceText place -> {
                TextLabel label = place.label();
                String encodedText = Base64.getEncoder().encodeToString(label.text().getBytes(StandardCharsets.UTF_8));
                yield "place-text " + place.id() + " " + label.x() + " " + label.y()
                        + " " + HexFormat.of().toHexDigits(label.rgba()) + " " + encodedText;
            }
            case CanvasCommand.StartStroke start -> "stroke-start " + start.id() + " "
                    + HexFormat.of().toHexDigits(start.rgba()) + " " + start.point().x() + " " + start.point().y();
            case CanvasCommand.AppendStroke append -> {
                StringBuilder line = new StringBuilder("stroke-append ").append(append.id());
                for (Point point : append.points()) {
                    line.append(' ').append(point.x()).append(' ').append(point.y());
                }
                yield line.toString();
            }
            case CanvasCommand.FinishStroke finish -> "stroke-finish " + finish.id();
            case CanvasCommand.Move move -> "move " + move.id() + " " + move.dx() + " " + move.dy();
            case CanvasCommand.Recolor recolor ->
                    "recolor " + recolor.id() + " " + HexFormat.of().toHexDigits(recolor.rgba());
            case CanvasCommand.Delete delete -> "delete " + delete.id();
        };
    }

    public static CanvasCommand decode(String line) {
        String[] parts = line.strip().split("\\s+");
        return switch (parts[0]) {
            case "draw" -> {
                requireSize(parts, 8);
                ShapeType type = ShapeType.valueOf(parts[2].toUpperCase(Locale.ROOT));
                Shape shape = new Shape(type, Double.parseDouble(parts[3]), Double.parseDouble(parts[4]),
                        Double.parseDouble(parts[5]), Double.parseDouble(parts[6]), parseColor(parts[7]));
                yield new CanvasCommand.Draw(parseId(parts[1]), shape);
            }
            case "place-text" -> {
                requireSize(parts, 6);
                try {
                    TextLabel label = new TextLabel(Double.parseDouble(parts[2]), Double.parseDouble(parts[3]),
                            AccountProtocol.decodeField(parts[5]), parseColor(parts[4]));
                    yield new CanvasCommand.PlaceText(parseId(parts[1]), label);
                } catch (CharacterCodingException exception) {
                    throw new IllegalArgumentException("Canvas text is not valid UTF-8.", exception);
                }
            }
            case "stroke-start" -> {
                requireSize(parts, 5);
                yield new CanvasCommand.StartStroke(parseId(parts[1]), parsePoint(parts, 3), parseColor(parts[2]));
            }
            case "stroke-append" -> {
                if (parts.length < 4 || parts.length % 2 != 0
                        || parts.length > 2 + 2 * CanvasCommand.AppendStroke.MAX_POINTS) {
                    throw new IllegalArgumentException("Invalid stroke point batch.");
                }
                var points = new ArrayList<Point>();
                for (int index = 2; index < parts.length; index += 2) {
                    points.add(parsePoint(parts, index));
                }
                yield new CanvasCommand.AppendStroke(parseId(parts[1]), points);
            }
            case "stroke-finish" -> {
                requireSize(parts, 2);
                yield new CanvasCommand.FinishStroke(parseId(parts[1]));
            }
            case "move" -> {
                requireSize(parts, 4);
                yield new CanvasCommand.Move(parseId(parts[1]), Double.parseDouble(parts[2]),
                        Double.parseDouble(parts[3]));
            }
            case "recolor" -> {
                requireSize(parts, 3);
                yield new CanvasCommand.Recolor(parseId(parts[1]), parseColor(parts[2]));
            }
            case "delete" -> {
                requireSize(parts, 2);
                yield new CanvasCommand.Delete(parseId(parts[1]));
            }
            default -> throw new IllegalArgumentException("Unknown canvas command.");
        };
    }

    public static String readLine(BufferedReader reader) throws IOException {
        StringBuilder line = new StringBuilder();
        for (int character; (character = reader.read()) != -1; ) {
            if (character == '\n') {
                return line.toString();
            }
            if (line.length() == MAX_LINE_LENGTH) {
                throw new IOException("Canvas message exceeds the maximum length.");
            }
            line.append((char) character);
        }
        if (!line.isEmpty()) {
            throw new IOException("Connection closed during a canvas message.");
        }
        return null;
    }

    public static void writeLine(BufferedWriter writer, String line) throws IOException {
        writer.write(line);
        writer.write('\n');
    }

    private static void requireSize(String[] parts, int expected) {
        if (parts.length != expected) {
            throw new IllegalArgumentException("Wrong number of fields in canvas command.");
        }
    }

    private static UUID parseId(String token) {
        UUID id = UUID.fromString(token);
        if (!id.toString().equalsIgnoreCase(token)) {
            throw new IllegalArgumentException("Invalid canvas item ID.");
        }
        return id;
    }

    private static int parseColor(String token) {
        if (token.length() != 8) {
            throw new IllegalArgumentException("Canvas colors must use eight RGBA hex digits.");
        }
        return HexFormat.fromHexDigits(token);
    }

    private static Point parsePoint(String[] parts, int index) {
        return new Point(Double.parseDouble(parts[index]), Double.parseDouble(parts[index + 1]));
    }
}
