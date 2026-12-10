package client.auth;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.FutureTask;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthenticationManagerTest {
    @TempDir
    Path directory;

    @Test
    void verifiesPasswordsAndPreservesLegacyAccountsDuringUpgrade() throws IOException {
        Path legacy = directory.resolve("users.txt");
        Path store = directory.resolve("private/users.txt");
        String oldRecords = "legacy:" + Integer.toHexString("original password".hashCode()) + "\n"
                + "other:" + Integer.toHexString("other password".hashCode()) + "\n";
        Files.writeString(legacy, oldRecords);
        AuthenticationManager accounts = new AuthenticationManager(store, legacy);

        assertFalse(accounts.login("legacy", "wrong password"));
        assertFalse(Files.exists(store));
        assertTrue(accounts.login("legacy", "original password"));
        assertTrue(Files.readString(store).startsWith("legacy:pbkdf2-sha256$"));
        assertEquals(oldRecords, Files.readString(legacy));
        assertFalse(accounts.login("legacy", "wrong password"));
        assertTrue(accounts.login("other", "other password"));
    }

    @Test
    void persistsConcurrentRegistrationsWithDifferentSalts() throws Exception {
        Path store = directory.resolve("users.txt");
        Path legacy = directory.resolve("old-users.txt");
        AuthenticationManager first = new AuthenticationManager(store, legacy);
        AuthenticationManager second = new AuthenticationManager(store, legacy);
        String password = "رمز🔑";
        FutureTask<Boolean> alice = new FutureTask<>(() -> first.register("alice", password));
        FutureTask<Boolean> bob = new FutureTask<>(() -> second.register("bob", password));
        Thread.startVirtualThread(alice);
        Thread.startVirtualThread(bob);

        assertTrue(alice.get());
        assertTrue(bob.get());
        assertFalse(first.register("bob", "different password"));
        assertTrue(second.login("alice", password));
        assertTrue(first.login("bob", password));
        assertFalse(first.login("alice", "wrong password"));
        var records = Files.readAllLines(store);
        assertEquals(2, records.size());
        assertNotEquals(records.get(0).split("\\$")[2], records.get(1).split("\\$")[2]);
    }

    @Test
    void reportsStoreFailuresAndRejectsInputThatCannotBeSaved() throws IOException {
        Path invalidParent = Files.createFile(directory.resolve("file"));
        AuthenticationManager accounts = new AuthenticationManager(invalidParent.resolve("users.txt"),
                directory.resolve("legacy.txt"));

        assertThrows(IOException.class, () -> accounts.register("alice", "password"));
        assertThrows(IllegalArgumentException.class, () -> accounts.register("bad:name", "password"));
        assertThrows(IllegalArgumentException.class, () -> accounts.register("alice", ""));
    }
}
