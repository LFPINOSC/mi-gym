package com.empresa.Controller;

import java.io.IOException;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

import com.empresa.Entidades.EstadoCivil;
import com.empresa.Servicios.EstadoCivilApiService;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

public class EstadoCivilFormController {

    private final EstadoCivilApiService estadoCivilApiService = new EstadoCivilApiService();
    private Long estadoCivilId;
    private Consumer<EstadoCivil> onSaved = estadoCivil -> { };

    @FXML
    private TextField estadoCivilField;

    @FXML
    private Label messageLabel;

    @FXML
    private Button saveButton;

    public void setEstadoCivil(EstadoCivil estadoCivil) {
        if (estadoCivil == null) {
            return;
        }
        estadoCivilId = estadoCivil.getId();
        estadoCivilField.setText(estadoCivil.getEstadoCivil());
    }

    public void setOnSaved(Consumer<EstadoCivil> onSaved) {
        this.onSaved = onSaved;
    }

    @FXML
    private void handleSave() {
        String value = estadoCivilField.getText() == null
                ? ""
                : estadoCivilField.getText().trim();
        if (value.isEmpty()) {
            showMessage("El estado civil es obligatorio.");
            return;
        }

        EstadoCivil estadoCivil = new EstadoCivil(estadoCivilId, value);
        saveButton.setDisable(true);
        showMessage("Guardando...");

        CompletableFuture.supplyAsync(() -> {
            try {
                return estadoCivilId == null
                        ? estadoCivilApiService.create(estadoCivil)
                        : estadoCivilApiService.update(estadoCivilId, estadoCivil);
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

    private void showMessage(String message) {
        messageLabel.setText(message);
        messageLabel.setVisible(true);
        messageLabel.setManaged(true);
    }

    private Throwable rootCause(Throwable error) {
        Throwable cause = error;
        while (cause.getCause() != null) {
            cause = cause.getCause();
        }
        return cause;
    }

    private static class FormRequestFailure extends RuntimeException {
        private FormRequestFailure(Throwable cause) {
            super(cause);
        }
    }
}
