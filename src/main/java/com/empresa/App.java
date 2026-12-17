package com.empresa;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

public class App extends Application {

    @Override
    public void start(Stage stage) throws IOException {
        FXMLLoader loader = new FXMLLoader(App.class.getResource("/com/empresa/view/Login.fxml"));
        Scene scene = new Scene(loader.load());
        scene.getStylesheets().add(
                App.class.getResource("/com/empresa/css/styles.css").toExternalForm());
        stage.setTitle("Iniciar sesión — Club Atlético Norte");
        stage.setMinWidth(900);
        stage.setMinHeight(600);
        stage.setScene(scene);
        stage.centerOnScreen();
        stage.show();
    }

    public static void main(String[] args) {
        launch();
    }

}