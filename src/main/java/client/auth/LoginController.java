package client.auth;

import client.CanvasApp;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;

import java.io.IOException;

public class LoginController {
    @FXML
    private TextField usernameField;

    @FXML
    private PasswordField passwordField;

    private final AuthenticationManager authManager = new AuthenticationManager("users.txt");

    @FXML
    private void handleLogin() {
        String username = usernameField.getText();
        String password = passwordField.getText();

        if (authManager.login(username, password)) {

//            showAlert("Login Successful", "Welcome, " + username + "!", Alert.AlertType.INFORMATION);
            // Redirect to main canvas
            launchCanvasApp();
        } else {
            showAlert("Login Failed", "Invalid username or password.", Alert.AlertType.ERROR);
        }
    }

    private boolean authenticate(String username, String password) {
        return authManager.login(username, password);
    }

    @FXML
    private void goToSignUp() {
        // Navigate to Sign-Up screen
        redirectToScene("auth/register.fxml");
    }

    private void launchCanvasApp() {
        Stage stage = (Stage) usernameField.getScene().getWindow(); // Get the current stage
        stage.close(); // Close the login window

        // Launch CanvasApp programmatically
        CanvasApp canvasApp = new CanvasApp();
        canvasApp.start(new Stage());
    }

    private void redirectToScene(String fxmlPath) {
        try {
            Stage stage = (Stage) usernameField.getScene().getWindow();
            stage.getScene().setRoot(FXMLLoader.load(getClass().getResource("/" + fxmlPath)));
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void showAlert(String title, String message, Alert.AlertType type) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
