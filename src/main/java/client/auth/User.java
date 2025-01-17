package client.auth;

public class User {
    private String username;
    private String password;

    public User(String username, String password) {
        this.username = username;
        this.password = password;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    @Override
    public String toString() {
        return String.format("User{username='%s', password='%s'}", username, password);
    }

    public String serialize() {
        return String.format("%s:%s", username, password);
    }

    public static User deserialize(String serialized) {
        String[] parts = serialized.split(":");
        if (parts.length >= 2) {
            String username = parts[0];
            String password = parts[1];
            return new User(username, password);
        }
        throw new IllegalArgumentException("Username or password is incorrect");
    }
}
