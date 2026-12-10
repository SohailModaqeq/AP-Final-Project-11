package protocol;

import model.CanvasCommand;
import model.shapes.Shape;
import model.shapes.ShapeType;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CanvasProtocolTest {
    private final UUID id = UUID.randomUUID();

    @Test
    void roundTripsEveryCommandWithFractionalCoordinatesAndAlpha() {
        for (ShapeType type : ShapeType.values()) {
            assertRoundTrip(new CanvasCommand.Draw(id, new Shape(type, 12.5, 1.25, 3.75, -4.5, 0xFEDCBA42)));
        }
        for (CanvasCommand command : List.of(new CanvasCommand.Move(id, -0.75, 2.5),
                new CanvasCommand.Recolor(id, 0xFE010287), new CanvasCommand.Delete(id))) {
            assertRoundTrip(command);
        }
    }

    @Test
    void rejectsMalformedCommandsAndTruncatedOrOversizeMessages() throws IOException {
        assertThrows(IllegalArgumentException.class, () -> CanvasProtocol.decode("draw " + id + " rectangle"));
        assertThrows(IllegalArgumentException.class, () -> CanvasProtocol.decode("move " + id + " NaN 0"));
        assertThrows(IllegalArgumentException.class, () -> CanvasProtocol.decode("recolor " + id + " blue"));
        assertThrows(IllegalArgumentException.class, () -> CanvasProtocol.decode("delete not-an-id"));
        assertThrows(IOException.class, () -> CanvasProtocol.readLine(reader("x".repeat(513) + "\n")));
        assertThrows(IOException.class, () -> CanvasProtocol.readLine(reader("unfinished")));
        assertNull(CanvasProtocol.readLine(reader("")));
    }

    private void assertRoundTrip(CanvasCommand command) {
        assertEquals(command, CanvasProtocol.decode(CanvasProtocol.encode(command)));
    }

    private static BufferedReader reader(String value) {
        return new BufferedReader(new StringReader(value));
    }
}
