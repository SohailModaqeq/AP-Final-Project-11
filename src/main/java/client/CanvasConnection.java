package client;

import model.CanvasCommand;
import protocol.AccountProtocol;
import protocol.AccountProtocol.Result;
import protocol.CanvasProtocol;
import protocol.CanvasProtocol.EditError;
import protocol.CanvasProtocol.Presence;
import protocol.CursorProtocol;
import protocol.CursorProtocol.Position;
import protocol.CursorProtocol.Update;

import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

final class CanvasConnection implements AutoCloseable {
    private static final System.Logger LOG = System.getLogger(CanvasConnection.class.getName());
    private static final int CONNECT_TIMEOUT_MS = 5_000;
    private static final int SNAPSHOT_TIMEOUT_MS = 10_000;

    private final SSLSocket socket;
    private final BufferedReader reader;
    private final BufferedWriter writer;
    private final BlockingQueue<String> outgoing = new ArrayBlockingQueue<>(256);
    private final AtomicBoolean closed = new AtomicBoolean();

    private CanvasConnection(SSLSocket socket) throws IOException {
        this.socket = socket;
        reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
        writer = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
    }

    static CanvasConnection login(String host, int port, String username, String password) throws IOException {
        return authenticate(host, port, AccountProtocol.request(false, username, password), Result.SIGNED_IN);
    }

    static void register(String host, int port, String username, String password) throws IOException {
        try (CanvasConnection ignored = authenticate(host, port,
                AccountProtocol.request(true, username, password), Result.CREATED)) {
            // Registration is complete. Sign-in will open a new connection.
        }
    }

    private static CanvasConnection authenticate(String host, int port, String request, Result expected)
            throws IOException {
        SSLSocket socket = (SSLSocket) SSLSocketFactory.getDefault().createSocket();
        try {
            var parameters = socket.getSSLParameters();
            parameters.setEndpointIdentificationAlgorithm("HTTPS");
            socket.setSSLParameters(parameters);
            socket.connect(new InetSocketAddress(host, port), CONNECT_TIMEOUT_MS);
            socket.setTcpNoDelay(true);
            socket.setSoTimeout(SNAPSHOT_TIMEOUT_MS);
            socket.startHandshake();

            CanvasConnection connection = new CanvasConnection(socket);
            CanvasProtocol.writeLine(connection.writer, request);
            connection.writer.flush();
            Result result = AccountProtocol.readReply(CanvasProtocol.readLine(connection.reader));
            if (result != expected) {
                throw new IllegalArgumentException(result.message());
            }
            return connection;
        } catch (IOException | RuntimeException exception) {
            try {
                socket.close();
            } catch (IOException closeFailure) {
                exception.addSuppressed(closeFailure);
            }
            throw exception;
        }
    }

    void start(Consumer<CanvasCommand> onCommand, Consumer<Presence> onPresence, Consumer<Update> onCursor,
               Consumer<EditError> onEditError, Runnable onReady, Consumer<String> onDisconnected) {
        Thread.startVirtualThread(() -> receive(onCommand, onPresence, onCursor, onEditError, onReady, onDisconnected));
    }

    boolean send(CanvasCommand command) {
        return sendLine(CanvasProtocol.encode(command));
    }

    boolean sendCursor(Optional<Position> position) {
        return sendLine(CursorProtocol.encodePosition(position));
    }

    private boolean sendLine(String line) {
        if (!socket.isClosed() && outgoing.offer(line)) {
            return true;
        }
        closeSocket();
        return false;
    }

    private void receive(Consumer<CanvasCommand> onCommand, Consumer<Presence> onPresence, Consumer<Update> onCursor,
                         Consumer<EditError> onEditError, Runnable onReady, Consumer<String> onDisconnected) {
        Thread writerThread = null;
        String status = "Disconnected from the canvas server.";
        try {
            writerThread = Thread.startVirtualThread(() -> writeEdits(writer));

            boolean ready = false;
            for (String line; (line = CanvasProtocol.readLine(reader)) != null; ) {
                if (!ready && line.equals(CanvasProtocol.READY)) {
                    ready = true;
                    socket.setSoTimeout(0);
                    onReady.run();
                    continue;
                }
                if (CursorProtocol.isCursorMessage(line)) {
                    onCursor.accept(CursorProtocol.decodeUpdate(line));
                    continue;
                }
                var presence = CanvasProtocol.decodePresence(line);
                if (presence.isPresent()) {
                    onPresence.accept(presence.get());
                    continue;
                }
                if (ready) {
                    var error = CanvasProtocol.decodeEditError(line);
                    if (error.isPresent()) {
                        onEditError.accept(error.get());
                        continue;
                    }
                }
                CanvasCommand command = CanvasProtocol.decode(line);
                if (!ready && !(command instanceof CanvasCommand.Draw || command instanceof CanvasCommand.PlaceText
                        || command instanceof CanvasCommand.StartStroke
                        || command instanceof CanvasCommand.AppendStroke || command instanceof CanvasCommand.FinishStroke)) {
                    throw new IOException("Unexpected command in the initial canvas snapshot.");
                }
                onCommand.accept(command);
            }
        } catch (IOException | IllegalArgumentException exception) {
            status = "The canvas connection was lost.";
            LOG.log(System.Logger.Level.DEBUG, status, exception);
        } finally {
            closeSocket();
            if (writerThread != null) {
                writerThread.interrupt();
            }
            if (closed.compareAndSet(false, true)) {
                onDisconnected.accept(status);
            }
        }
    }

    private void writeEdits(BufferedWriter writer) {
        try {
            while (!socket.isClosed()) {
                CanvasProtocol.writeLine(writer, outgoing.take());
                writer.flush();
            }
        } catch (IOException exception) {
            LOG.log(System.Logger.Level.DEBUG, "Could not send canvas edit.", exception);
            closeSocket();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
    }

    @Override
    public void close() {
        closed.set(true);
        closeSocket();
    }

    private void closeSocket() {
        try {
            socket.close();
        } catch (IOException exception) {
            LOG.log(System.Logger.Level.DEBUG, "Could not close the canvas connection.", exception);
        }
    }
}
