package project.clique.problem;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;
import java.io.IOException;

// main class to run the visualizer app
public class CliqueApplication extends Application {

    @Override
    public void start(Stage stage) throws IOException {
        // load the fxml file for the ui
        FXMLLoader fxmlLoader = new FXMLLoader(
                CliqueApplication.class.getResource("clique-view.fxml"));

        // create the scene and show the window
        Scene scene = new Scene(fxmlLoader.load(), 950, 650);
        stage.setTitle("Clique Problem Visualizer - Team 5 | AUK SDT 202");
        stage.setResizable(false);
        stage.setScene(scene);
        stage.show();
    }

    // launch the application
    public static void main(String[] args) {
        launch();
    }
}