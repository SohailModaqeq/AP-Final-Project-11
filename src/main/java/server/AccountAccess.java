package server;

import auth.AuthenticationManager;
import protocol.AccountProtocol;
import protocol.AccountProtocol.Result;

import java.io.IOException;
import java.nio.charset.CharacterCodingException;

final class AccountAccess {
    private static final System.Logger LOG = System.getLogger(AccountAccess.class.getName());

    private final AuthenticationManager accounts;

    AccountAccess(AuthenticationManager accounts) {
        this.accounts = accounts;
    }

    Result handle(String line) {
        String[] parts = line.split(" ", -1);
        boolean register = parts[0].equals("register");
        if (!register && !parts[0].equals("login")) {
            return Result.SIGN_IN_REQUIRED;
        }
        if (parts.length != 3) {
            return Result.INVALID_INPUT;
        }

        try {
            String username = AccountProtocol.decodeField(parts[1]);
            String password = AccountProtocol.decodeField(parts[2]);
            if (register) {
                return accounts.register(username, password) ? Result.CREATED : Result.USERNAME_TAKEN;
            }
            return accounts.login(username, password) ? Result.SIGNED_IN : Result.INVALID_CREDENTIALS;
        } catch (IllegalArgumentException | CharacterCodingException exception) {
            return Result.INVALID_INPUT;
        } catch (IOException exception) {
            LOG.log(System.Logger.Level.ERROR, "Could not access the server account store.", exception);
            return Result.STORE_UNAVAILABLE;
        }
    }
}
