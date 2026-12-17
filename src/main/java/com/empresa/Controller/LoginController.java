package com.empresa.Controller;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

public class LoginController {

    @FXML
    private TextField identifierField;

    @FXML
    private PasswordField passwordField;

    @FXML
    private Label messageLabel;

    @FXML
    private void handleLogin() {
        String identifier = identifierField.getText() == null
                ? ""
                : identifierField.getText().trim();
        String password = passwordField.getText() == null
                ? ""
                : passwordField.getText();

        if (identifier.isEmpty() || password.isEmpty()) {
            showMessage("Ingresa tu identificador y contraseña.");
            return;
        }

        showMessage("La autenticación aún no está conectada.");
    }

    private void showMessage(String message) {
        messageLabel.setText(message);
        messageLabel.setVisible(true);
        messageLabel.setManaged(true);
    }
}
