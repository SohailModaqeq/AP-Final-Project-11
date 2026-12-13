package server;

import auth.AuthenticationManager;
import model.CanvasBoard;
import model.CanvasCommand;
import protocol.CanvasProtocol;
import protocol.CanvasProtocol.EditError;

import javax.net.ServerSocketFactory;
import javax.net.ssl.SSLServerSocketFactory;
import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class CanvasServer implements AutoCloseable {
    private static final System.Logger LOG = System.getLogger(CanvasServer.class.getName());

    private final ServerSocket listener;
    private final AccountRegistration registration;
    private final CanvasBoard board = new CanvasBoard();
    private final Set<ClientHandler> clients = new HashSet<>();

    public CanvasServer(ServerSocket listener) {
        this.listener = listener;
        this.registration = new AccountRegistration(
                new AuthenticationManager(Path.of(".collabcanvas", "server-users.txt")));
    }

    public void serve() throws IOException {
        while (!listener.isClosed()) {
            try {
                Socket socket = listener.accept();
                Thread.startVirtualThread(new ClientHandler(socket, this, registration));
            } catch (SocketException exception) {
                if (!listener.isClosed()) {
                    throw exception;
                }
            }
        }
    }

    // Queue the complete snapshot before admitting the client to the live update stream.
    synchronized boolean join(ClientHandler client) {
        if (listener.isClosed()) {
            return false;
        }
        List<String> snapshot = new ArrayList<>();
        for (CanvasCommand.Draw draw : board.snapshot()) {
            snapshot.add(CanvasProtocol.encode(draw));
        }
        snapshot.add(CanvasProtocol.READY);
        client.enqueue(snapshot);
        clients.add(client);
        return true;
    }

    // Applying an edit and queueing its broadcast are one operation.
    synchronized void apply(ClientHandler sender, CanvasCommand command) {
        if (listener.isClosed() || !clients.contains(sender)) {
            return;
        }
        if (!board.apply(command)) {
            sender.sendEditError(command instanceof CanvasCommand.Draw
                    ? EditError.DUPLICATE_SHAPE : EditError.SHAPE_NOT_FOUND);
            return;
        }

        List<String> update = List.of(CanvasProtocol.encode(command));
        clients.removeIf(client -> {
            if (client.enqueue(update)) {
                return false;
            }
            client.close();
            return true;
        });
    }

    synchronized void leave(ClientHandler client) {
        clients.remove(client);
    }

    @Override
    public synchronized void close() throws IOException {
        try {
            listener.close();
        } finally {
            clients.forEach(ClientHandler::close);
            clients.clear();
        }
    }

    public static void main(String[] args) throws IOException {
        if (args.length > 2) {
            throw new IllegalArgumentException("Usage: java -cp target/classes server.CanvasServer [port] [bind-address]");
        }
        int port = args.length >= 1 ? Integer.parseInt(args[0]) : 8080;
        InetAddress address = InetAddress.getByName(args.length == 2 ? args[1] : "127.0.0.1");
        boolean tlsEnabled = Boolean.getBoolean("canvas.tls");
        if (tlsEnabled && System.getProperty("javax.net.ssl.keyStore", "").isBlank()) {
            throw new IllegalArgumentException("Set javax.net.ssl.keyStore to the server's TLS key store.");
        }
        ServerSocketFactory sockets = tlsEnabled ? SSLServerSocketFactory.getDefault()
                : ServerSocketFactory.getDefault();
        try (CanvasServer server = new CanvasServer(sockets.createServerSocket(port, 50, address))) {
            LOG.log(System.Logger.Level.INFO, "Canvas server listening on {0}", server.listener.getLocalSocketAddress());
            server.serve();
        }
    }
}
