package protocol;

import java.util.Optional;
import java.util.UUID;

public final class CursorProtocol {
    private static final String PREFIX = "cursor ";
    private static final String HIDDEN = "off";

    public record Position(double x, double y) {
        public Position {
            if (!(x >= 0 && x <= 1 && y >= 0 && y <= 1)) {
                throw new IllegalArgumentException("Cursor coordinates must be within the canvas.");
            }
        }
    }

    public record Update(UUID sessionId, String username, Optional<Position> position) {}

    private CursorProtocol() {
    }

    public static boolean isCursorMessage(String line) {
        return line.startsWith(PREFIX);
    }

    public static String encodePosition(Optional<Position> position) {
        return PREFIX + coordinates(position);
    }

    public static Optional<Position> decodePosition(String line) {
        return parseCoordinates(line.substring(PREFIX.length()));
    }

    public static String encodeUpdate(Update update) {
        return PREFIX + update.sessionId() + " " + coordinates(update.position()) + " " + update.username();
    }

    public static Update decodeUpdate(String line) {
        String[] parts = line.substring(PREFIX.length()).split(" ", 3);
        if (parts.length != 3 || parts[2].isBlank() || parts[2].chars().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("Invalid remote cursor update.");
        }
        return new Update(UUID.fromString(parts[0]), parts[2], parseCoordinates(parts[1]));
    }

    private static String coordinates(Optional<Position> position) {
        return position.map(point -> point.x() + "," + point.y()).orElse(HIDDEN);
    }

    private static Optional<Position> parseCoordinates(String value) {
        if (value.equals(HIDDEN)) {
            return Optional.empty();
        }
        String[] parts = value.split(",", -1);
        if (parts.length != 2) {
            throw new IllegalArgumentException("A cursor update requires two coordinates.");
        }
        return Optional.of(new Position(Double.parseDouble(parts[0]), Double.parseDouble(parts[1])));
    }
}
