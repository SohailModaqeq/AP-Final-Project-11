package client.auth;


/**
 * Represents a user in the authentication system, holding the
 * username and hashed password. Provides methods to serialize
 * and deserialize user data for storage and retrieval.
 */
public class User {
    private String username;
    private String password;

    /**
     * Constructs a new User with the specified username and password.
     *
     * @param username the username of the user.
     * @param password the hashed password of the user.
     */
    public User(String username, String password) {
        this.username = username;
        this.password = password;
    }

    /**
     * Gets the username of the user.
     *
     * @return the username of the user.
     */
    public String getUsername() {
        return username;
    }

    /**
     * Sets the username of the user.
     *
     * @param username the new username for the user.
     */
    public void setUsername(String username) {
        this.username = username;
    }

    /**
     * Gets the hashed password of the user.
     *
     * @return the hashed password of the user.
     */
    public String getPassword() {
        return password;
    }

    /**
     * Provides a string representation of the user object.
     *
     * @return a string in the format: User{username='...', password='...'}.
     */
    @Override
    public String toString() {
        return String.format("User{username='%s', password='%s'}", username, password);
    }

    /**
     * Serializes the user object into a string for storage.
     *
     * @return a serialized string in the format: username:password.
     */
    public String serialize() {
        return String.format("%s:%s", username, password);
    }

    /**
     * Deserializes a string into a User object.
     *
     * @param serialized the serialized user string in the format: username:password.
     * @return a User object with the corresponding username and password.
     * @throws IllegalArgumentException if the serialized string is not in the correct format.
     */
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
