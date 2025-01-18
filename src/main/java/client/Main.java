package client;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * The entry point of the JavaFX application for the Collaborative Canvas project.
 * This class initializes and launches the application, starting with the login screen.
 */
public class Main extends Application {

    /**
     * Starts the JavaFX application by loading the login screen from an FXML file.
     *
     * @param primaryStage the primary stage for this application.
     * @throws Exception if there is an issue loading the FXML file.
     */
    @Override
    public void start(Stage primaryStage) throws Exception {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/auth/login.fxml"));
        Scene loginScene = new Scene(loader.load());
        primaryStage.setScene(loginScene);
        primaryStage.setTitle("Login");
        primaryStage.show();
    }

    /**
     * The main entry point for the application.
     *
     * @param args command-line arguments passed to the application.
     */
    public static void main(String[] args) {
        launch(args);
    }
}
