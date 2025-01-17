package client.auth;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.Alert;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.io.IOException;

public class RegisterController {
    @FXML
    private TextField usernameField;

    @FXML
    private PasswordField passwordField;

    @FXML
    private PasswordField confirmPasswordField;

    private final AuthenticationManager authManager = new AuthenticationManager("users.txt");

    @FXML
    private void handleSignUp() {
        String username = usernameField.getText();
        String password = passwordField.getText();
        String confirmPassword = confirmPasswordField.getText();

        if (!password.equals(confirmPassword)) {
            showAlert("Sign-Up Failed", "Passwords do not match.", Alert.AlertType.ERROR);
            return;
        }

        if (authManager.register(username, password)) {
            showAlert("Sign-Up Successful", "Account created for " + username, Alert.AlertType.INFORMATION);
            goToLogin();
        } else {
            showAlert("Sign-Up Failed", "Username already exists.", Alert.AlertType.ERROR);
        }
    }

    @FXML
    private void goToLogin() {
        // Navigate back to the login screen
        redirectToScene("auth/login.fxml");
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
