package client;

import model.CanvasCommand;
import protocol.CanvasProtocol;
import protocol.CanvasProtocol.EditError;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

final class CanvasConnection implements AutoCloseable {
    private static final System.Logger LOG = System.getLogger(CanvasConnection.class.getName());
    private static final int CONNECT_TIMEOUT_MS = 5_000;
    private static final int SNAPSHOT_TIMEOUT_MS = 10_000;

    private final Socket socket = new Socket();
    private final BlockingQueue<CanvasCommand> outgoing = new ArrayBlockingQueue<>(256);
    private final AtomicBoolean closed = new AtomicBoolean();

    void start(String host, int port, Consumer<CanvasCommand> onCommand,
               Consumer<EditError> onEditError, Runnable onReady, Consumer<String> onDisconnected) {
        Thread.startVirtualThread(() -> receive(host, port, onCommand, onEditError, onReady, onDisconnected));
    }

    boolean send(CanvasCommand command) {
        if (!socket.isClosed() && outgoing.offer(command)) {
            return true;
        }
        closeSocket();
        return false;
    }

    private void receive(String host, int port, Consumer<CanvasCommand> onCommand,
                         Consumer<EditError> onEditError, Runnable onReady, Consumer<String> onDisconnected) {
        Thread writerThread = null;
        String status = "Disconnected from the canvas server.";
        try {
            socket.connect(new InetSocketAddress(host, port), CONNECT_TIMEOUT_MS);
            socket.setTcpNoDelay(true);
            socket.setSoTimeout(SNAPSHOT_TIMEOUT_MS);

            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            BufferedWriter writer = new BufferedWriter(
                    new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
            writerThread = Thread.startVirtualThread(() -> writeEdits(writer));

            boolean ready = false;
            for (String line; (line = CanvasProtocol.readLine(reader)) != null; ) {
                if (!ready && line.equals(CanvasProtocol.READY)) {
                    ready = true;
                    socket.setSoTimeout(0);
                    onReady.run();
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
                if (!ready && !(command instanceof CanvasCommand.Draw)) {
                    throw new IOException("Unexpected command in the initial canvas snapshot.");
                }
                onCommand.accept(command);
            }
        } catch (IOException | IllegalArgumentException exception) {
            status = socket.isConnected()
                    ? "The canvas connection was lost."
                    : "Could not connect to " + host + ":" + port + ".";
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
                CanvasProtocol.writeLine(writer, CanvasProtocol.encode(outgoing.take()));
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
