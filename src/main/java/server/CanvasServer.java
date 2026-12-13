package server;

import auth.AuthenticationManager;
import model.CanvasBoard;
import model.CanvasCommand;
import protocol.CanvasProtocol;
import protocol.CanvasProtocol.EditError;
import protocol.CursorProtocol;
import protocol.CursorProtocol.Position;

import javax.net.ssl.SSLServerSocket;
import javax.net.ssl.SSLServerSocketFactory;
import javax.net.ssl.SSLSocket;
import java.io.IOException;
import java.net.InetAddress;
import java.net.SocketException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

public final class CanvasServer implements AutoCloseable {
    private static final System.Logger LOG = System.getLogger(CanvasServer.class.getName());

    private final SSLServerSocket listener;
    private final AccountAccess accounts;
    private final CanvasBoard board = new CanvasBoard();
    private final Map<UUID, String> shapeAuthors = new HashMap<>();
    private final Set<ClientHandler> connections = new HashSet<>();
    private final Map<ClientHandler, String> clients = new HashMap<>();
    private final Map<ClientHandler, Position> cursors = new HashMap<>();

    CanvasServer(SSLServerSocket listener, AuthenticationManager accounts) {
        this.listener = listener;
        this.accounts = new AccountAccess(accounts);
    }

    public void serve() throws IOException {
        while (!listener.isClosed()) {
            try {
                startClient((SSLSocket) listener.accept());
            } catch (SocketException exception) {
                if (!listener.isClosed()) {
                    throw exception;
                }
            }
        }
    }

    private synchronized void startClient(SSLSocket socket) throws IOException {
        if (listener.isClosed()) {
            socket.close();
            return;
        }
        ClientHandler client = new ClientHandler(socket, this, accounts);
        connections.add(client);
        Thread.startVirtualThread(client);
    }

    // Queue the complete snapshot before admitting the client to the live update stream.
    synchronized boolean join(ClientHandler client, String username) {
        if (listener.isClosed()) {
            return false;
        }
        List<String> snapshot = new ArrayList<>();
        for (CanvasCommand.Draw draw : board.snapshot()) {
            snapshot.add(CanvasProtocol.encode(draw));
        }
        Stream.concat(clients.values().stream(), Stream.of(username)).distinct().sorted()
                .map(name -> CanvasProtocol.encodePresence(name, true))
                .forEach(snapshot::add);
        cursors.forEach((owner, position) -> snapshot.add(CursorProtocol.encodeUpdate(
                new CursorProtocol.Update(owner.sessionId(), clients.get(owner), Optional.of(position)))));
        snapshot.add(CanvasProtocol.READY);
        if (!client.enqueue(snapshot)) {
            return false;
        }
        boolean firstConnection = !clients.containsValue(username);
        clients.put(client, username);
        if (firstConnection) {
            broadcast(CanvasProtocol.encodePresence(username, true), client);
        }
        return true;
    }

    // Applying an edit and queueing its broadcast are one operation.
    synchronized void apply(ClientHandler sender, CanvasCommand command) {
        String username = clients.get(sender);
        if (listener.isClosed() || username == null || sender.isClosed()) {
            return;
        }
        if (command instanceof CanvasCommand.Delete) {
            String author = shapeAuthors.get(command.id());
            if (!username.equals(author)) {
                sender.sendEditError(author == null ? EditError.SHAPE_NOT_FOUND : EditError.NOT_SHAPE_AUTHOR);
                return;
            }
        }
        if (!board.apply(command)) {
            sender.sendEditError(command instanceof CanvasCommand.Draw
                    ? EditError.DUPLICATE_SHAPE : EditError.SHAPE_NOT_FOUND);
            return;
        }

        if (command instanceof CanvasCommand.Draw) {
            shapeAuthors.put(command.id(), username);
        } else if (command instanceof CanvasCommand.Delete) {
            shapeAuthors.remove(command.id());
        }

        broadcast(CanvasProtocol.encode(command), null);
    }

    private void broadcast(String line, ClientHandler excluded) {
        List<String> update = List.of(line);
        for (ClientHandler client : clients.keySet()) {
            if (client != excluded && !client.enqueue(update)) {
                client.close();
            }
        }
    }

    synchronized void updateCursor(ClientHandler client, Optional<Position> position) {
        String username = clients.get(client);
        if (listener.isClosed() || username == null || client.isClosed()) {
            return;
        }
        if (position.isPresent()) {
            Position previous = cursors.put(client, position.get());
            if (position.get().equals(previous)) {
                return;
            }
        } else if (cursors.remove(client) == null) {
            return;
        }
        broadcastCursor(client, username, position);
    }

    private void broadcastCursor(ClientHandler client, String username, Optional<Position> position) {
        broadcast(CursorProtocol.encodeUpdate(new CursorProtocol.Update(client.sessionId(), username, position)),
                client);
    }

    synchronized void leave(ClientHandler client) {
        String username = clients.remove(client);
        connections.remove(client);
        if (cursors.remove(client) != null && !listener.isClosed()) {
            broadcastCursor(client, username, Optional.empty());
        }
        if (username != null && !listener.isClosed() && !clients.containsValue(username)) {
            broadcast(CanvasProtocol.encodePresence(username, false), null);
        }
    }

    @Override
    public synchronized void close() throws IOException {
        try {
            listener.close();
        } finally {
            connections.forEach(ClientHandler::close);
            connections.clear();
            clients.clear();
            cursors.clear();
        }
    }

    public static void main(String[] args) throws IOException {
        if (args.length > 2) {
            throw new IllegalArgumentException("Usage: java -cp target/classes server.CanvasServer [port] [bind-address]");
        }
        int port = args.length >= 1 ? Integer.parseInt(args[0]) : 8080;
        InetAddress address = InetAddress.getByName(args.length == 2 ? args[1] : "127.0.0.1");
        if (System.getProperty("javax.net.ssl.keyStore", "").isBlank()) {
            throw new IllegalArgumentException("Set javax.net.ssl.keyStore to the server's TLS key store.");
        }
        SSLServerSocket listener = (SSLServerSocket) SSLServerSocketFactory.getDefault()
                .createServerSocket(port, 50, address);
        AuthenticationManager accounts = new AuthenticationManager(Path.of(".collabcanvas", "server-users.txt"));
        try (CanvasServer server = new CanvasServer(listener, accounts)) {
            LOG.log(System.Logger.Level.INFO, "Canvas server listening on {0}", server.listener.getLocalSocketAddress());
            server.serve();
        }
    }
}
