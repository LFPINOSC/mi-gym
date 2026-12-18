package com.empresa.Controller;

import java.io.IOException;
import java.util.function.Consumer;

import com.empresa.Entidades.Genero;
import com.empresa.Servicios.GeneroApiService;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

public class GeneroFormController {

    private final GeneroApiService generoApiService = new GeneroApiService();
    private Long generoId;
    private Consumer<Genero> onSaved = genero -> { };

    @FXML
    private TextField nombreField;

    @FXML
    private TextArea descripcionField;

    @FXML
    private TextField estadoField;

    @FXML
    private Label messageLabel;

    @FXML
    private Button saveButton;

    public void setGenero(Genero genero) {
        if (genero == null) {
            return;
        }
        generoId = genero.getId();
        nombreField.setText(genero.getNombre());
        descripcionField.setText(genero.getDescripcion());
        estadoField.setText(genero.getEstado());
    }

    public void setOnSaved(Consumer<Genero> onSaved) {
        this.onSaved = onSaved;
    }

    @FXML
    private void handleSave() {
        String nombre = nombreField.getText() == null ? "" : nombreField.getText().trim();
        if (nombre.isEmpty()) {
            showMessage("El nombre es obligatorio.");
            return;
        }

        Genero genero = new Genero(
                generoId,
                nombre,
                emptyToNull(descripcionField.getText()),
                emptyToNull(estadoField.getText()));
        saveButton.setDisable(true);
        showMessage("Guardando...");

        java.util.concurrent.CompletableFuture.supplyAsync(() -> {
            try {
                return generoId == null
                        ? generoApiService.create(genero)
                        : generoApiService.update(generoId, genero);
            } catch (IOException | InterruptedException exception) {
                if (exception instanceof InterruptedException) {
                    Thread.currentThread().interrupt();
                }
                throw new FormRequestFailure(exception);
            }
        }).whenComplete((saved, error) -> Platform.runLater(() -> {
            saveButton.setDisable(false);
            if (error != null) {
                Throwable cause = rootCause(error);
                showMessage(cause.getMessage() == null
                        ? "No se pudo guardar. Verifica la conexión con el API."
                        : cause.getMessage());
                return;
            }
            onSaved.accept(saved);
            ((Stage) saveButton.getScene().getWindow()).close();
        }));
    }

    @FXML
    private void handleCancel() {
        ((Stage) saveButton.getScene().getWindow()).close();
    }

    private String emptyToNull(String value) {
        String trimmed = value == null ? "" : value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private Throwable rootCause(Throwable error) {
        Throwable cause = error;
        while (cause.getCause() != null) {
            cause = cause.getCause();
        }
        return cause;
    }

    private void showMessage(String message) {
        messageLabel.setText(message);
        messageLabel.setVisible(true);
        messageLabel.setManaged(true);
    }

    private static class FormRequestFailure extends RuntimeException {
        private FormRequestFailure(Throwable cause) {
            super(cause);
        }
    }
}
