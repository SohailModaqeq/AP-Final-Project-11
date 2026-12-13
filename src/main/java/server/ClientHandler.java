package server;

import protocol.AccountProtocol;
import protocol.AccountProtocol.Result;
import protocol.CanvasProtocol;
import protocol.CanvasProtocol.EditError;
import protocol.CursorProtocol;

import javax.net.ssl.SSLSocket;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;

final class ClientHandler implements Runnable {
    private static final System.Logger LOG = System.getLogger(ClientHandler.class.getName());
    private static final int MAX_PENDING_BATCHES = 256;
    private static final int SIGN_IN_TIMEOUT_MS = 10_000;

    private final SSLSocket socket;
    private final UUID sessionId = UUID.randomUUID();
    private final CanvasServer server;
    private final AccountAccess accounts;
    private final BlockingQueue<List<String>> outgoing = new ArrayBlockingQueue<>(MAX_PENDING_BATCHES);

    ClientHandler(SSLSocket socket, CanvasServer server, AccountAccess accounts) {
        this.socket = socket;
        this.server = server;
        this.accounts = accounts;
    }

    boolean enqueue(List<String> batch) {
        return !isClosed() && outgoing.offer(batch);
    }

    boolean isClosed() {
        return socket.isClosed();
    }

    UUID sessionId() {
        return sessionId;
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
            socket.setSoTimeout(SIGN_IN_TIMEOUT_MS);
            socket.startHandshake();
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            BufferedWriter writer = new BufferedWriter(
                    new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));

            String request = CanvasProtocol.readLine(reader);
            if (request == null) {
                return;
            }
            AccountAccess.Outcome outcome = accounts.handle(request);
            CanvasProtocol.writeLine(writer, AccountProtocol.reply(outcome.result()));
            writer.flush();
            if (outcome.result() != Result.SIGNED_IN || !server.join(this, outcome.username())) {
                return;
            }
            socket.setSoTimeout(0);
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
            try {
                if (CursorProtocol.isCursorMessage(line)) {
                    server.updateCursor(this, CursorProtocol.decodePosition(line));
                } else {
                    server.apply(this, CanvasProtocol.decode(line));
                }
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
