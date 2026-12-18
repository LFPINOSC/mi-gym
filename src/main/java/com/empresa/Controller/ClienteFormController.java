package com.empresa.Controller;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

import com.empresa.DTO.ClienteRequest;
import com.empresa.Entidades.Cliente;
import com.empresa.Entidades.EstadoCivil;
import com.empresa.Entidades.Genero;
import com.empresa.Servicios.ApiRequestException;
import com.empresa.Servicios.ClienteApiService;
import com.empresa.Servicios.EstadoCivilApiService;
import com.empresa.Servicios.GeneroApiService;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import javafx.util.StringConverter;

public class ClienteFormController {

    private final ClienteApiService clienteApiService = new ClienteApiService();
    private final GeneroApiService generoApiService = new GeneroApiService();
    private final EstadoCivilApiService estadoCivilApiService = new EstadoCivilApiService();
    private Consumer<Cliente> onSaved = cliente -> { };

    @FXML
    private TextField cedulaField;

    @FXML
    private TextField nombreField;

    @FXML
    private TextField apellidoField;

    @FXML
    private TextField correoField;

    @FXML
    private TextField direccionField;

    @FXML
    private TextField telefonoField;

    @FXML
    private DatePicker fechaNacimientoPicker;

    @FXML
    private ComboBox<Genero> generoComboBox;

    @FXML
    private ComboBox<EstadoCivil> estadoCivilComboBox;

    @FXML
    private Label messageLabel;

    @FXML
    private Button saveButton;

    public void setOnSaved(Consumer<Cliente> onSaved) {
        this.onSaved = onSaved;
    }

    @FXML
    private void initialize() {
        saveButton.setDisable(true);
        generoComboBox.setConverter(new StringConverter<Genero>() {
            @Override
            public String toString(Genero genero) {
                return genero == null ? "" : genero.getNombre();
            }

            @Override
            public Genero fromString(String value) {
                return null;
            }
        });
        estadoCivilComboBox.setConverter(new StringConverter<EstadoCivil>() {
            @Override
            public String toString(EstadoCivil estadoCivil) {
                return estadoCivil == null ? "" : estadoCivil.getEstadoCivil();
            }

            @Override
            public EstadoCivil fromString(String value) {
                return null;
            }
        });
        loadCatalogs();
    }

    @FXML
    private void handleSave() {
        String cedula = trim(cedulaField.getText());
        String nombre = trim(nombreField.getText());
        String apellido = trim(apellidoField.getText());
        String correo = trim(correoField.getText());
        LocalDate fechaNacimiento = fechaNacimientoPicker.getValue();
        Genero genero = generoComboBox.getValue();
        EstadoCivil estadoCivil = estadoCivilComboBox.getValue();

        if (cedula.isEmpty() || nombre.isEmpty() || apellido.isEmpty() || correo.isEmpty()) {
            showMessage("Cédula, nombre, apellido y correo son obligatorios.");
            return;
        }
        if (fechaNacimiento == null) {
            showMessage("Selecciona la fecha de nacimiento.");
            return;
        }
        if (genero == null || estadoCivil == null) {
            showMessage("Selecciona un género y un estado civil.");
            return;
        }

        ClienteRequest request = new ClienteRequest(
                cedula,
                nombre,
                apellido,
                correo,
                nullable(direccionField.getText()),
                nullable(telefonoField.getText()),
                fechaNacimiento.toString(),
                estadoCivil.getId(),
                genero.getId());

        saveButton.setDisable(true);
        showMessage("Registrando cliente...");
        CompletableFuture.supplyAsync(() -> {
            try {
                return clienteApiService.create(request);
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
                        : "No se pudo registrar el cliente. Verifica la conexión con el API.");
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

    private void loadCatalogs() {
        CompletableFuture<List<Genero>> generos = CompletableFuture.supplyAsync(() -> {
            try {
                return generoApiService.getAll();
            } catch (IOException | InterruptedException exception) {
                if (exception instanceof InterruptedException) {
                    Thread.currentThread().interrupt();
                }
                throw new FormRequestFailure(exception);
            }
        });
        CompletableFuture<List<EstadoCivil>> estadosCiviles = CompletableFuture.supplyAsync(() -> {
            try {
                return estadoCivilApiService.getAll();
            } catch (IOException | InterruptedException exception) {
                if (exception instanceof InterruptedException) {
                    Thread.currentThread().interrupt();
                }
                throw new FormRequestFailure(exception);
            }
        });

        CompletableFuture.allOf(generos, estadosCiviles).whenComplete((ignored, error) ->
                Platform.runLater(() -> {
                    if (error != null) {
                        Throwable cause = rootCause(error);
                        String message = cause instanceof ApiRequestException
                                ? cause.getMessage()
                                : "No se pudieron cargar los catálogos. Verifica la conexión con el API.";
                        showMessage(message);
                        showCatalogAlert(message);
                        return;
                    }

                    List<Genero> generoOptions = generos.join();
                    List<EstadoCivil> estadoCivilOptions = estadosCiviles.join();
                    generoComboBox.setItems(FXCollections.observableArrayList(generoOptions));
                    estadoCivilComboBox.setItems(FXCollections.observableArrayList(estadoCivilOptions));

                    if (generoOptions.isEmpty() || estadoCivilOptions.isEmpty()) {
                        StringBuilder missing = new StringBuilder();
                        if (generoOptions.isEmpty()) {
                            missing.append("Género");
                        }
                        if (estadoCivilOptions.isEmpty()) {
                            if (missing.length() > 0) {
                                missing.append(" y ");
                            }
                            missing.append("Estado civil");
                        }
                        String message = "No hay datos de " + missing
                                + ". Registra al menos una opción en cada catálogo antes de crear clientes.";
                        showMessage(message);
                        showCatalogAlert(message);
                        return;
                    }

                    saveButton.setDisable(false);
                    showMessage("Completa los datos para registrar el cliente.");
                }));
    }

    private void showCatalogAlert(String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle("Catálogos requeridos");
        alert.setHeaderText("No se puede registrar el cliente todavía");
        alert.setContentText(message);
        if (saveButton.getScene() != null && saveButton.getScene().getWindow() != null) {
            alert.initOwner(saveButton.getScene().getWindow());
        }
        alert.showAndWait();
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
