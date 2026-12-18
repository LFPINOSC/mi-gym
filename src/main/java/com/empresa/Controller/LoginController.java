package com.empresa.Controller;

import java.io.IOException;
import java.util.concurrent.CompletableFuture;

import com.empresa.DTO.AuthResponse;
import com.empresa.Servicios.AuthApiService;
import com.empresa.Servicios.AuthApiService.AuthenticationException;
import com.empresa.Servicios.AuthSession;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

public class LoginController {

    private final AuthApiService authApiService = new AuthApiService();

    @FXML
    private TextField identifierField;

    @FXML
    private PasswordField passwordField;

    @FXML
    private Label messageLabel;

    @FXML
    private Button loginButton;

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

        setLoginDisabled(true);
        showMessage("Conectando con el servidor...");

        CompletableFuture.supplyAsync(() -> {
            try {
                return authApiService.login(identifier, password);
            } catch (IOException | InterruptedException | AuthenticationException exception) {
                if (exception instanceof InterruptedException) {
                    Thread.currentThread().interrupt();
                }
                throw new LoginException(exception);
            }
        }).whenComplete((authResponse, error) -> Platform.runLater(() -> {
            setLoginDisabled(false);
            if (error != null) {
                showMessage(loginErrorMessage(error));
                return;
            }

            try {
                openDashboard(authResponse);
            } catch (IOException exception) {
                showMessage("La sesión inició, pero no se pudo abrir el dashboard.");
            }
        }));
    }

    private void openDashboard(AuthResponse authResponse) throws IOException {
        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/com/empresa/view/Dashboard.fxml"));
        Scene scene = new Scene(loader.load());
        scene.getStylesheets().add(
                getClass().getResource("/com/empresa/css/styles.css").toExternalForm());

        AuthSession.start(authResponse);
        Stage stage = (Stage) loginButton.getScene().getWindow();
        stage.setTitle("Dashboard — Club Atlético Norte");
        stage.setScene(scene);
        stage.centerOnScreen();
    }

    private String loginErrorMessage(Throwable error) {
        Throwable cause = error;
        while (cause.getCause() != null) {
            cause = cause.getCause();
        }
        if (cause instanceof AuthApiService.AuthenticationException) {
            return cause.getMessage();
        }
        return "No se pudo conectar con el API. Verifica que el servidor esté disponible.";
    }

    private void setLoginDisabled(boolean disabled) {
        loginButton.setDisable(disabled);
        identifierField.setDisable(disabled);
        passwordField.setDisable(disabled);
    }

    private void showMessage(String message) {
        messageLabel.setText(message);
        messageLabel.setVisible(true);
        messageLabel.setManaged(true);
    }

    private static class LoginException extends RuntimeException {
        private LoginException(Throwable cause) {
            super(cause);
        }
    }
}
