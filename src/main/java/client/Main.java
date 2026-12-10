package client;

import client.auth.AuthController;
import client.auth.AuthenticationManager;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;
import java.nio.file.Path;

public final class Main extends Application {
    private final AuthenticationManager accounts =
            new AuthenticationManager(Path.of(".collabcanvas", "users.txt"), Path.of("users.txt"));

    private Stage stage;
    private CanvasView canvas;
    private String host;
    private int port;

    @Override
    public void start(Stage primaryStage) {
        host = System.getProperty("canvas.host", "localhost");
        port = Integer.parseInt(System.getProperty("canvas.port", "8080"));
        if (host.isBlank() || port < 1 || port > 65_535) {
            throw new IllegalArgumentException("Set canvas.host to a hostname and canvas.port to a port from 1 to 65535.");
        }

        stage = primaryStage;
        showLogin();
        stage.show();
    }

    private void showLogin() {
        showAuthForm("/auth/login.fxml", "Login");
    }

    private void showRegistration() {
        showAuthForm("/auth/register.fxml", "Sign Up");
    }

    private void showAuthForm(String resource, String title) {
        FXMLLoader loader = new FXMLLoader(Main.class.getResource(resource));
        loader.setController(new AuthController(accounts, this::showCanvas, this::showLogin, this::showRegistration));
        try {
            stage.setScene(new Scene(loader.load()));
        } catch (IOException exception) {
            throw new IllegalStateException("Could not load " + resource, exception);
        }
        stage.setTitle(title);
        stage.sizeToScene();
    }

    private void showCanvas() {
        canvas = new CanvasView();
        stage.setScene(new Scene(canvas));
        stage.setTitle("Nagashi");
        stage.sizeToScene();
        canvas.connect(host, port);
    }

    @Override
    public void stop() {
        if (canvas != null) {
            canvas.close();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
