package client.auth;

import java.io.*;
import java.util.HashMap;
import java.util.Map;

public class AuthenticationManager {
    private final Map<String, String> users = new HashMap<String, String>();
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
        users.put(username, hashedPassword);
        saveUsersToFile();
        return true;
    }

    public boolean login(String username, String password) {
        String hashedPassword = users.get(username);
        return hashedPassword != null && hashedPassword.equals(hashPassword(password));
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
                String[] parts = line.split(":");
                if (parts.length == 2) {
                    users.put(parts[0], parts[1]);
                }
            }
        } catch (IOException e) {
            System.err.println("Error loading users from file: " + e.getMessage());
        }
    }

    private void saveUsersToFile() {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(userFile))){
            for (Map.Entry<String, String> entry : users.entrySet()) {
                writer.write(entry.getKey() + ":" + entry.getValue());
                writer.newLine();
            }
        } catch (IOException e) {
            System.err.println("Error saving users to file: " + e.getMessage());
        }
    }
}
