package client.auth;

import client.CanvasApp;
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

public class LoginController {
    @FXML
    private TextField usernameField; // The text field for username input

    @FXML
    private PasswordField passwordField;// The password field for password input
    // Authentication manager for user login and file handling
    private final AuthenticationManager authManager = new AuthenticationManager("users.txt");

    /**
     * Handles the login action when the user clicks the login button.
     * when the username and password is valid and launches the CanvasApp if successful.
     */
    @FXML
    private void handleLogin() {
        String username = usernameField.getText(); // Get the entered username
        String password = passwordField.getText(); // Get the entered password

        if (authManager.login(username, password)) {  // Check if the login is successful
            launchCanvasApp(); // Launch the CanvasApp if login is successful
        } else {
            showAlert("Login Failed", "Invalid username or password.", Alert.AlertType.ERROR);
        }
    }

    /**
     * Navigates to the Sign-Up screen when the user wants to create an account.
     */
    @FXML
    private void goToSignUp() {
        redirectToScene("auth/register.fxml"); // Load the register FXML page
    }

    /**
     * Launches the CanvasApp and closes the login window.
     */
    private void launchCanvasApp() {
        Stage stage = (Stage) usernameField.getScene().getWindow(); // Get the current stage
        stage.close(); // Close the login window

        // Launch CanvasApp
        CanvasApp canvasApp = new CanvasApp();
        canvasApp.start(new Stage());// Start the CanvasApp in a new stage
    }
    /**
     * Redirects to a new scene based on the provided FXML path.
     *
     * @param fxmlPath The path to the FXML file to load
     */
   private void redirectToScene(String fxmlPath) {
        try {
            Stage stage = (Stage) usernameField.getScene().getWindow(); // Get the current window
            // Load the new scene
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
        alert.showAndWait();
    }
}
