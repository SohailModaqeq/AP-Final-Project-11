package client.auth;

import auth.AuthenticationManager;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.Pane;

import java.util.concurrent.Callable;

public final class AuthController {
    private static final System.Logger LOG = System.getLogger(AuthController.class.getName());

    private final AuthenticationManager accounts;
    private final Runnable openCanvas;
    private final Runnable openLogin;
    private final Runnable openRegistration;

    @FXML private Pane form;
    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private PasswordField confirmPasswordField;

    public AuthController(AuthenticationManager accounts, Runnable openCanvas, Runnable openLogin,
                          Runnable openRegistration) {
        this.accounts = accounts;
        this.openCanvas = openCanvas;
        this.openLogin = openLogin;
        this.openRegistration = openRegistration;
    }

    @FXML
    private void login() {
        String username = usernameField.getText();
        String password = passwordField.getText();
        submit(() -> accounts.login(username, password), openCanvas, "Invalid username or password.");
    }

    @FXML
    private void register() {
        String username = usernameField.getText();
        String password = passwordField.getText();
        if (!password.equals(confirmPasswordField.getText())) {
            showError("Passwords do not match.");
            return;
        }
        submit(() -> accounts.register(username, password), openLogin, "That username already exists.");
    }

    @FXML
    private void showLogin() {
        openLogin.run();
    }

    @FXML
    private void showRegistration() {
        openRegistration.run();
    }

    private void submit(Callable<Boolean> action, Runnable onSuccess, String failureMessage) {
        form.setDisable(true);
        Task<Boolean> task = new Task<>() {
            @Override
            protected Boolean call() throws Exception {
                return action.call();
            }
        };
        task.setOnSucceeded(event -> {
            form.setDisable(false);
            if (task.getValue()) {
                onSuccess.run();
            } else {
                showError(failureMessage);
            }
        });
        task.setOnFailed(event -> {
            form.setDisable(false);
            Throwable exception = task.getException();
            if (exception instanceof IllegalArgumentException) {
                showError(exception.getMessage());
            } else {
                LOG.log(System.Logger.Level.ERROR, "Local account operation failed.", exception);
                showError("The local account store could not be accessed.");
            }
        });
        Thread.startVirtualThread(task);
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR, message);
        alert.initOwner(form.getScene().getWindow());
        alert.setHeaderText(null);
        alert.showAndWait();
    }
}
