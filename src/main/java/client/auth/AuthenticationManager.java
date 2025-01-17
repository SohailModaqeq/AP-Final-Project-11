package client.auth;

import java.io.*;
import java.util.HashMap;
import java.util.Map;

public class AuthenticationManager {
    private final Map<String, User> users = new HashMap<>();
    private final File userFile;

    public AuthenticationManager(String fileName) {
        userFile = new File(fileName);
        loadUsersFromFile();
    }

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

    public boolean login(String username, String password) {
        User user = users.get(username);
        if (user == null) {return false;}
        String hashedPassword = user.getPassword();
        return hashedPassword.equals(user.getPassword());
    }

    private String hashPassword(String password) {
        return Integer.toHexString(password.hashCode());
    }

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
