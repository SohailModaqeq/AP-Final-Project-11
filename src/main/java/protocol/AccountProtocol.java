package protocol;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

public final class AccountProtocol {
    private static final String REPLY = "account ";

    public enum Result {
        CREATED("Account created."),
        SIGNED_IN("Signed in."),
        USERNAME_TAKEN("That username already exists."),
        INVALID_CREDENTIALS("Invalid username or password."),
        INVALID_INPUT("Enter a nonblank username without colons or control characters and a password."),
        STORE_UNAVAILABLE("The server could not access its account store."),
        SIGN_IN_REQUIRED("Sign in before joining the canvas.");

        private final String message;

        Result(String message) {
            this.message = message;
        }

        public String message() {
            return message;
        }
    }

    private AccountProtocol() {
    }

    public static String request(boolean register, String username, String password) {
        Base64.Encoder encoder = Base64.getEncoder();
        String command = (register ? "register " : "login ")
                + encoder.encodeToString(username.getBytes(StandardCharsets.UTF_8)) + " "
                + encoder.encodeToString(password.getBytes(StandardCharsets.UTF_8));
        if (command.length() > CanvasProtocol.MAX_LINE_LENGTH) {
            throw new IllegalArgumentException("The username and password are too long.");
        }
        return command;
    }

    public static String decodeField(String field) throws CharacterCodingException {
        byte[] bytes = Base64.getDecoder().decode(field);
        return StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString();
    }

    public static String reply(Result result) {
        return REPLY + result.name();
    }

    public static Result readReply(String line) throws IOException {
        if (line != null && line.startsWith(REPLY)) {
            try {
                return Result.valueOf(line.substring(REPLY.length()));
            } catch (IllegalArgumentException ignored) {
                // An unsupported reply cannot authorize the connection.
            }
        }
        throw new IOException("Unexpected account reply from the canvas server.");
    }
}
