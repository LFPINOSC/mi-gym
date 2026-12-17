package com.empresa.Controller;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.stage.Stage;

import java.io.IOException;

public class DashboardController {

    @FXML
    private Button logoutButton;

    @FXML
    private void handleLogout() throws IOException {
        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/com/empresa/view/Login.fxml"));
        Scene scene = new Scene(loader.load());
        scene.getStylesheets().add(
                getClass().getResource("/com/empresa/css/styles.css").toExternalForm());

        Stage stage = (Stage) logoutButton.getScene().getWindow();
        stage.setTitle("Iniciar sesión — Club Atlético Norte");
        stage.setScene(scene);
        stage.centerOnScreen();
    }
}
