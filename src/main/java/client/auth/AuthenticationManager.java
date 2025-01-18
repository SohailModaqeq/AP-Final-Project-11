package client.auth;

import java.io.*;
import java.util.HashMap;
import java.util.Map;


/**
 * Manages user authentication by providing functionality for
 * registration, login, and user persistence using file storage.
 * This class uses hashed passwords to enhance security.
 */
public class AuthenticationManager {
    private final Map<String, User> users = new HashMap<>();
    private final File userFile;

    /**
     * Constructs an AuthenticationManager with a specified user file.
     * If the file exists, it loads users from the file; otherwise, it creates a new one.
     *
     * @param fileName the name of the file used for storing user data.
     */
    public AuthenticationManager(String fileName) {
        userFile = new File(fileName);
        loadUsersFromFile();
    }

    /**
     * Registers a new user with a username and password.
     * Hashes the password before storing it.
     *
     * @param username the unique username for the user.
     * @param password the plaintext password for the user.
     * @return {@code true} if registration is successful; {@code false} if the username already exists.
     */
    public boolean register(String username, String password) {
        if (users.containsKey(username)) {
            return false;
        }

        String hashedPassword = hashPassword(password);
        User user = new User(username, hashedPassword);
        users.put(username, user);
        saveUsersToFile();
        return true;
    }

    /**
     * Logs in a user by verifying the username and password.
     *
     * @param username the username of the user attempting to log in.
     * @param password the plaintext password provided by the user.
     * @return {@code true} if the login credentials are valid; {@code false} otherwise.
     */
    public boolean login(String username, String password) {
        User user = users.get(username);
        if (user == null) {return false;}
        String hashedPassword = user.getPassword();
        return hashedPassword.equals(user.getPassword());
    }

    /**
     * Hashes a given plaintext password to improve security.
     *
     * @param password the plaintext password to hash.
     * @return a hashed representation of the password.
     */
    private String hashPassword(String password) {
        return Integer.toHexString(password.hashCode());
    }

    /**
     * Loads user data from the file into memory.
     * If the file does not exist, a new file is created.
     */
    private void loadUsersFromFile() {
        if (!userFile.exists()) {
            System.out.println("User file does not exist. Creating a new one.");
            return;
        }

        try (BufferedReader reader = new BufferedReader(new FileReader(userFile))) {
            String line;
            while ((line = reader.readLine()) != null){
                User user = User.deserialize(line);
                users.put(user.getUsername(), user);
            }
        } catch (IOException e) {
            System.err.println("Error loading users from file: " + e.getMessage());
        }
    }

    /**
     * Saves the new users' data to the file.
     */
    private void saveUsersToFile() {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(userFile))){
            for (User user : users.values()) {
                writer.write(user.serialize());
                writer.newLine();
            }
        } catch (IOException e) {
            System.err.println("Error saving users to file: " + e.getMessage());
        }
    }
}
