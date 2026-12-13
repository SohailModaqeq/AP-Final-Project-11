package server;

import auth.AuthenticationManager;
import model.CanvasCommand;
import model.shapes.Shape;
import model.shapes.ShapeType;
import model.shapes.Stroke.Point;
import model.shapes.TextLabel;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;
import protocol.AccountProtocol;
import protocol.AccountProtocol.Result;
import protocol.CanvasProtocol;
import protocol.CanvasProtocol.EditError;
import protocol.CanvasProtocol.Presence;
import protocol.CursorProtocol;
import protocol.CursorProtocol.Position;
import protocol.CursorProtocol.Update;

import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLServerSocket;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.TrustManagerFactory;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.InetAddress;
import java.net.SocketTimeoutException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyStore;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CanvasServerTest {
    private static final String USERNAME = "سحر نوری";
    private static final String SECOND_USERNAME = "darya";
    private static final String PASSWORD = "رمز پیشنهادی";
    private static final InetAddress LOOPBACK = InetAddress.getLoopbackAddress();
    private static SSLContext serverTls;
    private static SSLContext clientTls;

    @BeforeAll
    static void configureTls(@TempDir Path directory) throws Exception {
        Path storeFile = directory.resolve("test-identity.p12");
        String storePassword = "test-only";
        String keytool = System.getProperty("os.name").startsWith("Windows") ? "keytool.exe" : "keytool";
        Process generate = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", keytool).toString(),
                "-genkeypair", "-alias", "test-canvas", "-keyalg", "EC", "-dname", "CN=localhost",
                "-ext", "SAN=ip:" + LOOPBACK.getHostAddress(), "-validity", "2",
                "-keystore", storeFile.toString(), "-storepass", storePassword)
                .redirectErrorStream(true).start();
        if (!generate.waitFor(15, TimeUnit.SECONDS)) {
            generate.destroyForcibly();
            throw new IOException("Timed out creating the test TLS identity.");
        }
        assertEquals(0, generate.exitValue(), new String(generate.getInputStream().readAllBytes(), UTF_8));

        KeyStore identity = KeyStore.getInstance(storeFile.toFile(), storePassword.toCharArray());
        KeyManagerFactory keys = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
        keys.init(identity, storePassword.toCharArray());
        serverTls = SSLContext.getInstance("TLS");
        serverTls.init(keys.getKeyManagers(), null, null);

        KeyStore trusted = KeyStore.getInstance(KeyStore.getDefaultType());
        trusted.load(null);
        trusted.setCertificateEntry("test-canvas", identity.getCertificate("test-canvas"));
        TrustManagerFactory trust = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        trust.init(trusted);
        clientTls = SSLContext.getInstance("TLS");
        clientTls.init(null, trust.getTrustManagers(), null);
    }

    @Test
    @Timeout(15)
    void synchronizesTextEditsAndKeepsTheOriginalAuthor(@TempDir Path directory) throws Exception {
        AuthenticationManager accounts = new AuthenticationManager(directory.resolve("server-users.txt"));
        assertTrue(accounts.register(USERNAME, PASSWORD));
        assertTrue(accounts.register(SECOND_USERNAME, PASSWORD));
        try (SSLServerSocket listener = listen(); CanvasServer server = new CanvasServer(listener, accounts)) {
            serve(server);
            try (Peer author = new Peer(listener.getLocalPort()); Peer observer = new Peer(listener.getLocalPort())) {
                author.signIn(USERNAME);
                author.expectPresence(USERNAME, true);
                assertEquals(CanvasProtocol.READY, author.readLine());
                observer.signIn(SECOND_USERNAME);
                expectBothUsers(observer);
                author.expectPresence(SECOND_USERNAME, true);

                UUID id = UUID.randomUUID();
                var label = new TextLabel(18.5, 24.75, "سلام 🌷", 0x000000FF);
                var place = new CanvasCommand.PlaceText(id, label);
                author.send(place);
                assertEquals(place, author.readCommand());
                assertEquals(place, observer.readCommand());

                var move = new CanvasCommand.Move(id, 50.25, 20.5);
                var recolor = new CanvasCommand.Recolor(id, 0xAB112280);
                var delete = new CanvasCommand.Delete(id);
                observer.send(move);
                observer.send(recolor);
                observer.send(delete);
                assertEquals(List.of(move, recolor), List.of(author.readCommand(), author.readCommand()));
                assertEquals(List.of(move, recolor), List.of(observer.readCommand(), observer.readCommand()));
                assertEquals(Optional.of(EditError.NOT_SHAPE_AUTHOR), CanvasProtocol.decodeEditError(observer.readLine()));

                try (Peer late = new Peer(listener.getLocalPort())) {
                    late.signIn(USERNAME);
                    var editedLabel = new TextLabel(68.75, 45.25, label.text(), recolor.rgba());
                    assertEquals(new CanvasCommand.PlaceText(id, editedLabel), late.readCommand());
                    expectBothUsers(late);
                    late.send(delete);
                    assertEquals(delete, author.readCommand());
                    assertEquals(delete, observer.readCommand());
                    assertEquals(delete, late.readCommand());
                }
            }
        }
    }

    @Test
    @Timeout(15)
    void sharesStrokesDuringDrawingAndInSnapshotsAndEnforcesOwnership(@TempDir Path directory) throws Exception {
        AuthenticationManager accounts = new AuthenticationManager(directory.resolve("server-users.txt"));
        assertTrue(accounts.register(USERNAME, PASSWORD));
        assertTrue(accounts.register(SECOND_USERNAME, PASSWORD));
        try (SSLServerSocket listener = listen(); CanvasServer server = new CanvasServer(listener, accounts)) {
            serve(server);
            try (Peer author = new Peer(listener.getLocalPort()); Peer observer = new Peer(listener.getLocalPort())) {
                author.signIn(USERNAME);
                author.expectPresence(USERNAME, true);
                assertEquals(CanvasProtocol.READY, author.readLine());
                observer.signIn(SECOND_USERNAME);
                expectBothUsers(observer);
                author.expectPresence(SECOND_USERNAME, true);

                UUID id = UUID.randomUUID();
                var start = new CanvasCommand.StartStroke(id, new Point(10, 10), 0xEB128780);
                var append = new CanvasCommand.AppendStroke(id, List.of(new Point(42, 12), new Point(27, 24)));
                author.send(start);
                author.send(append);
                assertEquals(List.of(start, append), List.of(observer.readCommand(), observer.readCommand()));
                assertEquals(List.of(start, append), List.of(author.readCommand(), author.readCommand()));

                var finish = new CanvasCommand.FinishStroke(id);
                var delete = new CanvasCommand.Delete(id);
                observer.send(append);
                observer.send(finish);
                assertEquals(Optional.of(EditError.INVALID_COMMAND), CanvasProtocol.decodeEditError(observer.readLine()));
                assertEquals(Optional.of(EditError.INVALID_COMMAND), CanvasProtocol.decodeEditError(observer.readLine()));
                observer.send(new CanvasCommand.Move(id, 1, 1));
                assertEquals(Optional.of(EditError.STROKE_IN_PROGRESS), CanvasProtocol.decodeEditError(observer.readLine()));

                try (Peer joinedDuringStroke = new Peer(listener.getLocalPort())) {
                    joinedDuringStroke.signIn(SECOND_USERNAME);
                    assertEquals(List.of(start, append), List.of(joinedDuringStroke.readCommand(), joinedDuringStroke.readCommand()));
                    expectBothUsers(joinedDuringStroke);

                    author.send(finish);
                    assertEquals(finish, author.readCommand());
                    assertEquals(finish, observer.readCommand());
                    assertEquals(finish, joinedDuringStroke.readCommand());
                }

                observer.send(delete);
                assertEquals(Optional.of(EditError.NOT_SHAPE_AUTHOR), CanvasProtocol.decodeEditError(observer.readLine()));
                try (Peer late = new Peer(listener.getLocalPort())) {
                    late.signIn(USERNAME);
                    assertEquals(List.of(start, append, finish),
                            List.of(late.readCommand(), late.readCommand(), late.readCommand()));
                    expectBothUsers(late);
                    late.send(delete);
                    assertEquals(delete, author.readCommand());
                    assertEquals(delete, observer.readCommand());
                    assertEquals(delete, late.readCommand());
                }

                author.send(start);
                assertEquals(start, observer.readCommand());
                author.close();
                assertEquals(finish, observer.readCommand());
                observer.expectPresence(USERNAME, false);
            }
        }
    }

    @Test
    @Timeout(15)
    void sharesSessionCursorsAndClearsThemWhenTheyLeave(@TempDir Path directory) throws Exception {
        AuthenticationManager accounts = new AuthenticationManager(directory.resolve("server-users.txt"));
        assertTrue(accounts.register(USERNAME, PASSWORD));
        assertTrue(accounts.register(SECOND_USERNAME, PASSWORD));
        try (SSLServerSocket listener = listen(); CanvasServer server = new CanvasServer(listener, accounts)) {
            serve(server);
            try (Peer first = new Peer(listener.getLocalPort()); Peer second = new Peer(listener.getLocalPort())) {
                first.signIn(USERNAME);
                first.expectPresence(USERNAME, true);
                assertEquals(CanvasProtocol.READY, first.readLine());
                second.signIn(SECOND_USERNAME);
                expectBothUsers(second);
                first.expectPresence(SECOND_USERNAME, true);

                first.sendLine("cursor NaN,0.5");
                assertEquals(Optional.of(EditError.INVALID_COMMAND), CanvasProtocol.decodeEditError(first.readLine()));
                var firstPosition = Optional.of(new Position(0.25, 0.5));
                first.sendLine(CursorProtocol.encodePosition(firstPosition));
                Update firstCursor = CursorProtocol.decodeUpdate(second.readLine());
                assertEquals(USERNAME, firstCursor.username());
                assertEquals(firstPosition, firstCursor.position());
                first.expectNoUpdate();

                var secondPosition = Optional.of(new Position(0.75, 0.4));
                second.sendLine(CursorProtocol.encodePosition(secondPosition));
                Update secondCursor = CursorProtocol.decodeUpdate(first.readLine());
                assertEquals(SECOND_USERNAME, secondCursor.username());
                assertEquals(secondPosition, secondCursor.position());

                try (Peer late = new Peer(listener.getLocalPort())) {
                    late.signIn(SECOND_USERNAME);
                    late.expectPresence(SECOND_USERNAME, true);
                    late.expectPresence(USERNAME, true);
                    assertEquals(Set.of(firstCursor, secondCursor),
                            Set.of(CursorProtocol.decodeUpdate(late.readLine()), CursorProtocol.decodeUpdate(late.readLine())));
                    assertEquals(CanvasProtocol.READY, late.readLine());

                    first.sendLine(CursorProtocol.encodePosition(Optional.empty()));
                    Update hiddenFirst = new Update(firstCursor.sessionId(), USERNAME, Optional.empty());
                    assertEquals(hiddenFirst, CursorProtocol.decodeUpdate(second.readLine()));
                    assertEquals(hiddenFirst, CursorProtocol.decodeUpdate(late.readLine()));

                    second.close();
                    Update hiddenSecond = new Update(secondCursor.sessionId(), SECOND_USERNAME, Optional.empty());
                    assertEquals(hiddenSecond, CursorProtocol.decodeUpdate(first.readLine()));
                    assertEquals(hiddenSecond, CursorProtocol.decodeUpdate(late.readLine()));
                }
            }
        }
    }

    @Test
    @Timeout(15)
    void showsOnePresenceEntryUntilAnAccountsLastSessionLeaves(@TempDir Path directory) throws Exception {
        AuthenticationManager accounts = new AuthenticationManager(directory.resolve("server-users.txt"));
        assertTrue(accounts.register(USERNAME, PASSWORD));
        assertTrue(accounts.register(SECOND_USERNAME, PASSWORD));
        try (SSLServerSocket listener = listen(); CanvasServer server = new CanvasServer(listener, accounts)) {
            serve(server);
            try (Peer observer = new Peer(listener.getLocalPort());
                 Peer original = new Peer(listener.getLocalPort());
                 Peer duplicate = new Peer(listener.getLocalPort())) {
                observer.signIn(USERNAME);
                observer.expectPresence(USERNAME, true);
                assertEquals(CanvasProtocol.READY, observer.readLine());

                original.signIn(SECOND_USERNAME);
                expectBothUsers(original);
                observer.expectPresence(SECOND_USERNAME, true);

                duplicate.signIn(SECOND_USERNAME);
                expectBothUsers(duplicate);
                original.close();
                observer.expectNoUpdate();

                duplicate.close();
                observer.expectPresence(SECOND_USERNAME, false);
            }
        }
    }

    @Test
    @Timeout(15)
    void registersOneAccountOnTheServer(@TempDir Path directory) throws Exception {
        Path accountFile = directory.resolve("server-users.txt");
        AuthenticationManager accounts = new AuthenticationManager(accountFile);
        try (SSLServerSocket listener = listen(); CanvasServer server = new CanvasServer(listener, accounts)) {
            serve(server);
            assertAccountReplyAndClose(listener, "register ?? ??", Result.INVALID_INPUT);
            assertTrue(Files.notExists(accountFile));
            String request = AccountProtocol.request(true, USERNAME, PASSWORD);
            assertAccountReplyAndClose(listener, request, Result.CREATED);
            assertAccountReplyAndClose(listener, request, Result.USERNAME_TAKEN);
            assertTrue(new AuthenticationManager(accountFile).login(USERNAME, PASSWORD));
        }
    }

    @Test
    @Timeout(15)
    void synchronizesSignedInClientsAndRestrictsDeletionToAuthors(@TempDir Path directory) throws Exception {
        AuthenticationManager accounts = new AuthenticationManager(directory.resolve("server-users.txt"));
        assertTrue(accounts.register(USERNAME, PASSWORD));
        assertTrue(accounts.register(SECOND_USERNAME, PASSWORD));
        try (SSLServerSocket listener = listen(); CanvasServer server = new CanvasServer(listener, accounts)) {
            FutureTask<Void> serving = serve(server);

            try (Peer first = new Peer(listener.getLocalPort());
                 Peer second = new Peer(listener.getLocalPort())) {
                first.signIn(USERNAME);
                first.expectPresence(USERNAME, true);
                assertEquals(CanvasProtocol.READY, first.readLine());
                second.signIn(SECOND_USERNAME);
                expectBothUsers(second);
                first.expectPresence(SECOND_USERNAME, true);

                Shape circle = new Shape(ShapeType.CIRCLE, 50, 50, 30, 25, 0x000000FF);
                Shape rectangle = new Shape(ShapeType.RECTANGLE, 65.5, 57, 55, 13, 0xFF0000FF);
                CanvasCommand.Draw firstDraw = new CanvasCommand.Draw(UUID.randomUUID(), circle);
                CanvasCommand.Draw secondDraw = new CanvasCommand.Draw(UUID.randomUUID(), rectangle);
                first.send(firstDraw);
                second.send(secondDraw);

                List<CanvasCommand> drawOrder = List.of(first.readCommand(), first.readCommand());
                assertEquals(Set.of(firstDraw, secondDraw), Set.copyOf(drawOrder));
                assertEquals(drawOrder, List.of(second.readCommand(), second.readCommand()));
                assertAccountReplyAndClose(listener, AccountProtocol.request(false, USERNAME, "wrong"),
                        Result.INVALID_CREDENTIALS);
                assertAccountReplyAndClose(listener, CanvasProtocol.encode(new CanvasCommand.Delete(firstDraw.id())),
                        Result.SIGN_IN_REQUIRED);

                CanvasCommand.Move move = new CanvasCommand.Move(firstDraw.id(), 3.5, -12.25);
                CanvasCommand.Recolor recolor = new CanvasCommand.Recolor(firstDraw.id(), 0x12345678);
                first.sendLine("draw incomplete");
                first.send(new CanvasCommand.Delete(UUID.randomUUID()));
                assertEquals(Optional.of(EditError.INVALID_COMMAND), CanvasProtocol.decodeEditError(first.readLine()));
                assertEquals(Optional.of(EditError.SHAPE_NOT_FOUND), CanvasProtocol.decodeEditError(first.readLine()));

                second.send(new CanvasCommand.Draw(firstDraw.id(), rectangle));
                second.send(move);
                second.send(recolor);
                second.send(new CanvasCommand.Delete(firstDraw.id()));
                assertEquals(Optional.of(EditError.DUPLICATE_SHAPE), CanvasProtocol.decodeEditError(second.readLine()));
                assertEquals(List.of(move, recolor), List.of(first.readCommand(), first.readCommand()));
                assertEquals(List.of(move, recolor), List.of(second.readCommand(), second.readCommand()));
                assertEquals(Optional.of(EditError.NOT_SHAPE_AUTHOR), CanvasProtocol.decodeEditError(second.readLine()));

                Shape updated = circle.moved(3.5, -12.25).recolored(recolor.rgba());
                CanvasCommand.Draw updatedDraw = new CanvasCommand.Draw(firstDraw.id(), updated);
                List<CanvasCommand> snapshot = drawOrder.stream()
                        .map(command -> command.equals(firstDraw) ? updatedDraw : command)
                        .toList();
                try (Peer late = new Peer(listener.getLocalPort())) {
                    late.signIn(USERNAME);
                    CanvasCommand.Delete delete = new CanvasCommand.Delete(secondDraw.id());
                    assertEquals(snapshot, List.of(late.readCommand(), late.readCommand()));
                    second.send(delete);
                    expectBothUsers(late);
                    assertEquals(delete, late.readCommand());
                    assertEquals(delete, first.readCommand());
                    assertEquals(delete, second.readCommand());

                    CanvasCommand.Delete deleteOwn = new CanvasCommand.Delete(firstDraw.id());
                    late.send(deleteOwn);
                    assertEquals(deleteOwn, late.readCommand());
                    assertEquals(deleteOwn, first.readCommand());
                    assertEquals(deleteOwn, second.readCommand());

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

    private static void expectBothUsers(Peer peer) throws IOException {
        peer.expectPresence(SECOND_USERNAME, true);
        peer.expectPresence(USERNAME, true);
        assertEquals(CanvasProtocol.READY, peer.readLine());
    }

    private static SSLServerSocket listen() throws IOException {
        return (SSLServerSocket) serverTls.getServerSocketFactory().createServerSocket(0, 10, LOOPBACK);
    }

    private static FutureTask<Void> serve(CanvasServer server) {
        FutureTask<Void> serving = new FutureTask<>(() -> {
            server.serve();
            return null;
        });
        Thread.startVirtualThread(serving);
        return serving;
    }

    private static void assertAccountReplyAndClose(SSLServerSocket listener, String request, Result result)
            throws IOException {
        try (Peer peer = new Peer(listener.getLocalPort())) {
            peer.sendLine(request);
            assertEquals(result, AccountProtocol.readReply(peer.readLine()));
            assertNull(peer.readLine());
        }
    }

    private static final class Peer implements AutoCloseable {
        private final SSLSocket socket;
        private final BufferedReader reader;
        private final BufferedWriter writer;

        Peer(int port) throws IOException {
            socket = (SSLSocket) clientTls.getSocketFactory().createSocket(LOOPBACK.getHostAddress(), port);
            socket.setSoTimeout(4_000);
            var parameters = socket.getSSLParameters();
            parameters.setEndpointIdentificationAlgorithm("HTTPS");
            socket.setSSLParameters(parameters);
            reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), UTF_8));
            writer = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), UTF_8));
        }

        void signIn(String username) throws IOException {
            sendLine(AccountProtocol.request(false, username, PASSWORD));
            assertEquals(Result.SIGNED_IN, AccountProtocol.readReply(readLine()));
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

        void expectPresence(String username, boolean joined) throws IOException {
            assertEquals(Optional.of(new Presence(username, joined)), CanvasProtocol.decodePresence(readLine()));
        }

        void expectNoUpdate() throws IOException {
            int previousTimeout = socket.getSoTimeout();
            socket.setSoTimeout(350);
            try {
                assertThrows(SocketTimeoutException.class, this::readLine);
            } finally {
                socket.setSoTimeout(previousTimeout);
            }
        }

        @Override
        public void close() throws IOException {
            socket.close();
        }
    }
}
