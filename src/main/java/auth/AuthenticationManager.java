package auth;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.locks.ReentrantLock;

public final class AuthenticationManager {
    private static final ReentrantLock PROCESS_LOCK = new ReentrantLock();

    private final Path userFile;
    private final Path legacyFile;

    public AuthenticationManager(Path userFile) {
        this(userFile, userFile);
    }

    public AuthenticationManager(Path userFile, Path legacyFile) {
        this.userFile = userFile.toAbsolutePath().normalize();
        this.legacyFile = legacyFile.toAbsolutePath().normalize();
    }

    public boolean register(String username, String password) throws IOException {
        if (username.isBlank() || username.indexOf(':') >= 0 || username.chars().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("Enter a username without colons or control characters.");
        }
        if (password.isEmpty()) {
            throw new IllegalArgumentException("Enter a password.");
        }

        return withAccounts(accounts -> {
            if (accounts.containsKey(username)) {
                return false;
            }
            accounts.put(username, PasswordHash.create(password));
            save(accounts);
            return true;
        });
    }

    public boolean login(String username, String password) throws IOException {
        return withAccounts(accounts -> {
            String stored = accounts.get(username);
            if (stored == null || !PasswordHash.matches(password, stored)) {
                return false;
            }
            if (PasswordHash.isLegacy(stored)) {
                accounts.put(username, PasswordHash.create(password));
                save(accounts);
            }
            return true;
        });
    }

    private boolean withAccounts(AccountAction action) throws IOException {
        Files.createDirectories(userFile.getParent());
        Path lockFile = userFile.resolveSibling(userFile.getFileName() + ".lock");

        // The JVM lock prevents overlapping file locks across controllers in the same process.
        PROCESS_LOCK.lock();
        try (FileChannel channel = FileChannel.open(lockFile, StandardOpenOption.CREATE, StandardOpenOption.WRITE);
             FileLock ignored = channel.lock()) {
            return action.apply(load());
        } finally {
            PROCESS_LOCK.unlock();
        }
    }

    private Map<String, String> load() throws IOException {
        Path source = Files.notExists(userFile) ? legacyFile : userFile;
        Map<String, String> accounts = new LinkedHashMap<>();
        if (Files.notExists(source)) {
            return accounts;
        }

        try (BufferedReader reader = Files.newBufferedReader(source)) {
            for (String line; (line = reader.readLine()) != null; ) {
                if (line.isBlank()) {
                    continue;
                }
                int separator = line.indexOf(':');
                if (separator < 0 || separator == line.length() - 1) {
                    throw new IOException("Invalid entry in the local account store.");
                }
                accounts.put(line.substring(0, separator), line.substring(separator + 1));
            }
        }
        return accounts;
    }

    private void save(Map<String, String> accounts) throws IOException {
        Path temporaryFile = Files.createTempFile(userFile.getParent(), "accounts-", ".tmp");
        try {
            try (BufferedWriter writer = Files.newBufferedWriter(temporaryFile)) {
                for (Map.Entry<String, String> account : accounts.entrySet()) {
                    writer.write(account.getKey());
                    writer.write(':');
                    writer.write(account.getValue());
                    writer.newLine();
                }
            }
            Files.move(temporaryFile, userFile, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temporaryFile);
        }
    }

    @FunctionalInterface
    private interface AccountAction {
        boolean apply(Map<String, String> accounts) throws IOException;
    }
}
