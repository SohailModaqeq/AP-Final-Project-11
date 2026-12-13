package protocol;

import model.CanvasCommand;
import model.shapes.Shape;
import model.shapes.ShapeType;
import model.shapes.Stroke.Point;
import model.shapes.TextLabel;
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
    void roundTripsUnicodeTextWithinTheLineLimit() throws IOException {
        assertRoundTrip(new CanvasCommand.PlaceText(id, new TextLabel(12.5, 23.75, "  یادداشت 🌷 test  ", 0xFEDCBA42)));

        String text = "🌷".repeat(75);
        var maximum = new CanvasCommand.PlaceText(id,
                new TextLabel(-Double.MAX_VALUE, -Double.MIN_NORMAL, text, 0x123456FF));
        assertEquals(maximum, CanvasProtocol.decode(CanvasProtocol.readLine(reader(CanvasProtocol.encode(maximum) + "\n"))));
        assertThrows(IllegalArgumentException.class, () -> new TextLabel(0, 0, text + "x", 0));

        String prefix = "place-text " + id + " 0 0 000000ff ";
        assertThrows(IllegalArgumentException.class, () -> CanvasProtocol.decode(prefix + "??"));
        assertThrows(IllegalArgumentException.class, () -> CanvasProtocol.decode(prefix + "/w=="));
        assertThrows(IllegalArgumentException.class, () -> CanvasProtocol.decode(prefix + "IA=="));
        assertThrows(IllegalArgumentException.class, () -> CanvasProtocol.decode(prefix + "YQpi"));
    }

    @Test
    void roundTripsStrokeCommandsWithinTheLineLimit() throws IOException {
        Point start = new Point(12.5, -4.25);
        assertRoundTrip(new CanvasCommand.StartStroke(id, start, 0xFEDCBA42));

        Point largePoint = new Point(-Double.MAX_VALUE, -Double.MIN_NORMAL);
        var append = new CanvasCommand.AppendStroke(id,
                java.util.Collections.nCopies(CanvasCommand.AppendStroke.MAX_POINTS, largePoint));
        String encoded = CanvasProtocol.encode(append);
        assertEquals(append, CanvasProtocol.decode(CanvasProtocol.readLine(reader(encoded + "\n"))));
        assertRoundTrip(new CanvasCommand.FinishStroke(id));

        assertThrows(IllegalArgumentException.class, () -> CanvasProtocol.decode("stroke-append " + id + " 1"));
        assertThrows(IllegalArgumentException.class, () -> CanvasProtocol.decode("stroke-append " + id + " 1 NaN"));
        assertThrows(IllegalArgumentException.class, () -> CanvasProtocol.decode("stroke-append " + id
                + " 1 1".repeat(CanvasCommand.AppendStroke.MAX_POINTS + 1)));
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
