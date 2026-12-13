package server;

import protocol.CanvasProtocol;
import protocol.CanvasProtocol.EditError;

import javax.net.ssl.SSLSocket;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;

final class ClientHandler implements Runnable {
    private static final System.Logger LOG = System.getLogger(ClientHandler.class.getName());
    private static final int MAX_PENDING_BATCHES = 256;

    private final Socket socket;
    private final CanvasServer server;
    private final AccountRegistration registration;
    private final BlockingQueue<List<String>> outgoing = new ArrayBlockingQueue<>(MAX_PENDING_BATCHES);

    ClientHandler(Socket socket, CanvasServer server, AccountRegistration registration) {
        this.socket = socket;
        this.server = server;
        this.registration = registration;
    }

    boolean enqueue(List<String> batch) {
        return !socket.isClosed() && outgoing.offer(batch);
    }

    void sendEditError(EditError error) {
        sendReply(CanvasProtocol.encodeEditError(error));
    }

    private void sendReply(String message) {
        if (!enqueue(List.of(message))) {
            close();
        }
    }

    @Override
    public void run() {
        Thread writerThread = null;
        try (socket) {
            socket.setTcpNoDelay(true);
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            BufferedWriter writer = new BufferedWriter(
                    new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));

            if (!server.join(this)) {
                return;
            }
            writerThread = Thread.startVirtualThread(() -> writeUpdates(writer));
            readEdits(reader);
        } catch (IOException exception) {
            LOG.log(System.Logger.Level.DEBUG, "Canvas client connection ended.", exception);
        } finally {
            if (writerThread != null) {
                writerThread.interrupt();
            }
            server.leave(this);
        }
    }

    private void readEdits(BufferedReader reader) throws IOException {
        for (String line; (line = CanvasProtocol.readLine(reader)) != null; ) {
            if (AccountRegistration.accepts(line)) {
                sendReply(registration.reply(line, socket instanceof SSLSocket));
                continue;
            }
            try {
                server.apply(this, CanvasProtocol.decode(line));
            } catch (IllegalArgumentException exception) {
                LOG.log(System.Logger.Level.DEBUG, "Rejected canvas command: {0}", exception.getMessage());
                sendEditError(EditError.INVALID_COMMAND);
            }
        }
    }

    private void writeUpdates(BufferedWriter writer) {
        try {
            while (!socket.isClosed()) {
                for (String line : outgoing.take()) {
                    CanvasProtocol.writeLine(writer, line);
                }
                writer.flush();
            }
        } catch (IOException exception) {
            LOG.log(System.Logger.Level.DEBUG, "Could not send canvas updates.", exception);
            close();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
    }

    void close() {
        try {
            socket.close();
        } catch (IOException exception) {
            LOG.log(System.Logger.Level.DEBUG, "Could not close canvas client socket.", exception);
        }
    }
}
