package server;

import auth.AuthenticationManager;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

final class AccountRegistration {
    private static final String COMMAND = "register";
    private static final String REPLY = "registration ";
    private static final System.Logger LOG = System.getLogger(AccountRegistration.class.getName());

    private final AuthenticationManager accounts;

    AccountRegistration(AuthenticationManager accounts) {
        this.accounts = accounts;
    }

    static boolean accepts(String line) {
        return line.equals(COMMAND) || line.startsWith(COMMAND + " ");
    }

    String reply(String line, boolean encrypted) {
        if (!encrypted) {
            return REPLY + "TLS_REQUIRED";
        }

        String[] parts = line.split(" ", -1);
        if (parts.length != 3) {
            return REPLY + "INVALID_INPUT";
        }

        try {
            boolean created = accounts.register(decode(parts[1]), decode(parts[2]));
            return REPLY + (created ? "CREATED" : "USERNAME_TAKEN");
        } catch (IllegalArgumentException | CharacterCodingException exception) {
            return REPLY + "INVALID_INPUT";
        } catch (IOException exception) {
            LOG.log(System.Logger.Level.ERROR, "Could not write the server account store.", exception);
            return REPLY + "STORE_UNAVAILABLE";
        }
    }

    private static String decode(String field) throws CharacterCodingException {
        byte[] bytes = Base64.getDecoder().decode(field);
        return StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString();
    }
}
