package client;

import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.Pane;

import javax.net.ssl.SSLException;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

public final class AuthController {
    private static final System.Logger LOG = System.getLogger(AuthController.class.getName());

    private final String host;
    private final int port;
    private final Consumer<CanvasConnection> openCanvas;
    private final Runnable openLogin;
    private final Runnable openRegistration;

    @FXML private Pane form;
    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private PasswordField confirmPasswordField;

    AuthController(String host, int port, Consumer<CanvasConnection> openCanvas, Runnable openLogin,
                   Runnable openRegistration) {
        this.host = host;
        this.port = port;
        this.openCanvas = openCanvas;
        this.openLogin = openLogin;
        this.openRegistration = openRegistration;
    }

    @FXML
    private void login() {
        String username = usernameField.getText();
        String password = passwordField.getText();
        submit(() -> CanvasConnection.login(host, port, username, password), connection -> {
            if (form.getScene().getWindow().isShowing()) {
                openCanvas.accept(connection);
            } else {
                connection.close();
            }
        });
    }

    @FXML
    private void register() {
        String username = usernameField.getText();
        String password = passwordField.getText();
        if (!password.equals(confirmPasswordField.getText())) {
            showError("Passwords do not match.");
            return;
        }
        submit(() -> {
            CanvasConnection.register(host, port, username, password);
            return null;
        }, ignored -> openLogin.run());
    }

    @FXML
    private void showLogin() {
        openLogin.run();
    }

    @FXML
    private void showRegistration() {
        openRegistration.run();
    }

    private <T> void submit(Callable<T> action, Consumer<T> onSuccess) {
        form.setDisable(true);
        Task<T> task = new Task<>() {
            @Override
            protected T call() throws Exception {
                return action.call();
            }
        };
        task.setOnSucceeded(event -> {
            form.setDisable(false);
            onSuccess.accept(task.getValue());
        });
        task.setOnFailed(event -> {
            form.setDisable(false);
            Throwable exception = task.getException();
            if (exception instanceof IllegalArgumentException) {
                showError(exception.getMessage());
            } else if (exception instanceof SSLException) {
                showError("Could not establish a trusted TLS connection to the server.");
            } else {
                LOG.log(System.Logger.Level.DEBUG, "Server account request failed.", exception);
                showError("Could not complete the account request at " + host + ":" + port + ".");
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
