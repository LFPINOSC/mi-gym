package com.empresa.Controller;

import java.io.IOException;
import java.util.function.Consumer;

import com.empresa.Entidades.Servicios;
import com.empresa.Servicios.ApiRequestException;
import com.empresa.Servicios.ServicioApiService;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

public class ServicioFormController {

    private final ServicioApiService servicioApiService = new ServicioApiService();
    private Long servicioId;
    private Consumer<Servicios> onSaved = servicio -> { };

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

    public void setServicio(Servicios servicio) {
        if (servicio == null) {
            return;
        }
        servicioId = servicio.getId();
        nombreField.setText(servicio.getNombre());
        descripcionField.setText(servicio.getDescripcion());
        estadoField.setText(servicio.getEstado() == null ? "" : servicio.getEstado().toString());
    }

    public void setOnSaved(Consumer<Servicios> onSaved) {
        this.onSaved = onSaved;
    }

    @FXML
    private void handleSave() {
        String nombre = trim(nombreField.getText());
        if (nombre.isEmpty()) {
            showMessage("El nombre es obligatorio.");
            return;
        }

        Integer estado;
        String estadoValue = trim(estadoField.getText());
        try {
            estado = estadoValue.isEmpty() ? null : Integer.valueOf(estadoValue);
        } catch (NumberFormatException exception) {
            showMessage("El estado debe ser un número entero.");
            return;
        }

        Servicios servicio = new Servicios(
                servicioId,
                nombre,
                nullable(descripcionField.getText()),
                estado);
        saveButton.setDisable(true);
        showMessage("Guardando...");

        java.util.concurrent.CompletableFuture.supplyAsync(() -> {
            try {
                return servicioId == null
                        ? servicioApiService.create(servicio)
                        : servicioApiService.update(servicioId, servicio);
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
                showMessage(cause instanceof ApiRequestException
                        ? cause.getMessage()
                        : "No se pudo guardar. Verifica la conexión con el API.");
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

    private String trim(String value) {
        return value == null ? "" : value.trim();
    }

    private String nullable(String value) {
        String trimmed = trim(value);
        return trimmed.isEmpty() ? null : trimmed;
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
