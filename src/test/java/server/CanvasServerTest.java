package server;

import model.CanvasCommand;
import model.shapes.Shape;
import model.shapes.ShapeType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import protocol.CanvasProtocol;
import protocol.CanvasProtocol.EditError;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.FutureTask;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class CanvasServerTest {
    @Test
    @Timeout(10)
    void keepsClientsInOrderAndInitializesLateJoiners() throws Exception {
        InetAddress loopback = InetAddress.getLoopbackAddress();
        try (ServerSocket listener = new ServerSocket(0, 10, loopback);
             CanvasServer server = new CanvasServer(listener)) {
            FutureTask<Void> serving = new FutureTask<>(() -> {
                server.serve();
                return null;
            });
            Thread.startVirtualThread(serving);

            try (Peer first = new Peer(loopback, listener.getLocalPort());
                 Peer second = new Peer(loopback, listener.getLocalPort())) {
                assertEquals(CanvasProtocol.READY, first.readLine());
                assertEquals(CanvasProtocol.READY, second.readLine());

                Shape circle = new Shape(ShapeType.CIRCLE, 50, 50, 30, 25, 0x000000FF);
                Shape rectangle = new Shape(ShapeType.RECTANGLE, 65.5, 57, 55, 13, 0xFF0000FF);
                CanvasCommand.Draw firstDraw = new CanvasCommand.Draw(UUID.randomUUID(), circle);
                CanvasCommand.Draw secondDraw = new CanvasCommand.Draw(UUID.randomUUID(), rectangle);
                first.send(firstDraw);
                second.send(secondDraw);

                List<CanvasCommand> drawOrder = List.of(first.readCommand(), first.readCommand());
                assertEquals(Set.of(firstDraw, secondDraw), Set.copyOf(drawOrder));
                assertEquals(drawOrder, List.of(second.readCommand(), second.readCommand()));

                CanvasCommand.Move move = new CanvasCommand.Move(firstDraw.id(), 3.5, -12.25);
                CanvasCommand.Recolor recolor = new CanvasCommand.Recolor(firstDraw.id(), 0x12345678);
                first.sendLine("draw incomplete");
                first.send(new CanvasCommand.Delete(UUID.randomUUID()));
                first.send(new CanvasCommand.Draw(firstDraw.id(), rectangle));
                first.send(move);
                first.send(recolor);
                assertEquals(Optional.of(EditError.INVALID_COMMAND), CanvasProtocol.decodeEditError(first.readLine()));
                assertEquals(Optional.of(EditError.SHAPE_NOT_FOUND), CanvasProtocol.decodeEditError(first.readLine()));
                assertEquals(Optional.of(EditError.DUPLICATE_SHAPE), CanvasProtocol.decodeEditError(first.readLine()));
                assertEquals(List.of(move, recolor), List.of(first.readCommand(), first.readCommand()));
                assertEquals(List.of(move, recolor), List.of(second.readCommand(), second.readCommand()));

                Shape updated = circle.moved(3.5, -12.25).recolored(recolor.rgba());
                CanvasCommand.Draw updatedDraw = new CanvasCommand.Draw(firstDraw.id(), updated);
                List<CanvasCommand> snapshot = drawOrder.stream()
                        .map(command -> command.equals(firstDraw) ? updatedDraw : command)
                        .toList();
                try (Peer late = new Peer(loopback, listener.getLocalPort())) {
                    CanvasCommand.Delete delete = new CanvasCommand.Delete(secondDraw.id());
                    assertEquals(snapshot, List.of(late.readCommand(), late.readCommand()));
                    second.send(delete);
                    assertEquals(CanvasProtocol.READY, late.readLine());
                    assertEquals(delete, late.readCommand());
                    assertEquals(delete, first.readCommand());
                    assertEquals(delete, second.readCommand());

                    CanvasCommand.Draw newDraw = new CanvasCommand.Draw(UUID.randomUUID(), rectangle);
                    late.send(newDraw);
                    assertEquals(newDraw, first.readCommand());
                    assertEquals(newDraw, second.readCommand());
                    assertEquals(newDraw, late.readCommand());

                    server.close();
                    serving.get();
                    assertNull(first.readLine());
                    assertNull(second.readLine());
                    assertNull(late.readLine());
                }
            }
        }
    }

    private static final class Peer implements AutoCloseable {
        private final Socket socket;
        private final BufferedReader reader;
        private final BufferedWriter writer;

        Peer(InetAddress host, int port) throws IOException {
            socket = new Socket(host, port);
            socket.setSoTimeout(2_000);
            reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), UTF_8));
            writer = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), UTF_8));
        }

        void send(CanvasCommand command) throws IOException {
            sendLine(CanvasProtocol.encode(command));
        }

        void sendLine(String line) throws IOException {
            CanvasProtocol.writeLine(writer, line);
            writer.flush();
        }

        String readLine() throws IOException {
            return CanvasProtocol.readLine(reader);
        }

        CanvasCommand readCommand() throws IOException {
            return CanvasProtocol.decode(readLine());
        }

        @Override
        public void close() throws IOException {
            socket.close();
        }
    }
}
