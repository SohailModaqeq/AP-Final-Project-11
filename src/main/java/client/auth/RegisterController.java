package client.auth;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.Alert;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import java.io.IOException;

/**
 * @author
 * Habibullah Nabizada
 */

public class RegisterController {
    @FXML
    private TextField usernameField;
    @FXML
    private PasswordField passwordField;
    @FXML
    private PasswordField confirmPasswordField;
   // created a object of class ... and store the user proparties on user.txt
    private final AuthenticationManager authManager = new AuthenticationManager("users.txt");

    /**
     * Handles the sign-up action process when the user clicks the sign-up button.
     */
    @FXML
    private void handleSignUp() {
        String username = usernameField.getText();
        String password = passwordField.getText();
        String confirmPassword = confirmPasswordField.getText();
        // Check if the password and confirm password match
        if (!password.equals(confirmPassword)) {
            showAlert("Sign-Up Failed", "Passwords do not match.", Alert.AlertType.ERROR);
            return; // Exit the method if passwords don't match
        }
        // Attempt to register the user
        if (authManager.register(username, password)) {
            showAlert("Sign-Up Successful", "Account created for " + username, Alert.AlertType.INFORMATION);
            goToLogin(); // Redirect to the login page if it would be successful
        } else {
            showAlert("Sign-Up Failed", "Username already exists.", Alert.AlertType.ERROR);
        }
    }

    /**
     * a mothod to redirect to the login page after a successful sign-up.
     */
    @FXML
    private void goToLogin() {

        redirectToScene("auth/login.fxml");
    }

    /**
     * Redirects to a new scene based on the provided FXML path.
     *
     * @param fxmlPath The path to the FXML file to load
     */

    private void redirectToScene(String fxmlPath) {// Method for redirecting to a new scene
        try {
            // Get the current window (stage)
            Stage stage = (Stage) usernameField.getScene().getWindow();
            // Load and set the new scene
            stage.getScene().setRoot(FXMLLoader.load(getClass().getResource("/" + fxmlPath)));
        } catch (IOException e) {
            e.printStackTrace();// print the details of error on console
        }
    }
    /**
     * Shows an alert with a specified title, message, and alert type.
     *
     * @param title The title of the alert
     * @param message The message content of the alert
     * @param type The type of alert (e.g., INFORMATION, ERROR)
     */

    private void showAlert(String title, String message, Alert.AlertType type) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setContentText(message);
        alert.showAndWait(); // Show the alert and wait for the user to close it
    }
}
