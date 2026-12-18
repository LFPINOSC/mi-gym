package com.empresa.Controller;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import com.empresa.Entidades.Plan;
import com.empresa.Entidades.Servicios;
import com.empresa.Servicios.ApiRequestException;
import com.empresa.Servicios.PlanApiService;
import com.empresa.Servicios.ServicioApiService;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class PlanFormController {

    private final PlanApiService planApiService = new PlanApiService();
    private final ServicioApiService servicioApiService = new ServicioApiService();
    private final Map<Long, CheckBox> serviceCheckBoxes = new LinkedHashMap<>();
    private final Set<Long> assignedServiceIds = new java.util.HashSet<>();
    private Consumer<Plan> onSaved = plan -> { };
    private Plan savedPlan;
    private boolean loadingServices = true;

    @FXML
    private TextField nombreField;

    @FXML
    private TextArea descripcionField;

    @FXML
    private TextField precioField;

    @FXML
    private TextField duracionField;

    @FXML
    private TextField estadoField;

    @FXML
    private GridPane servicesGrid;

    @FXML
    private Label messageLabel;

    @FXML
    private Label servicesMessageLabel;

    @FXML
    private Button saveButton;

    @FXML
    private Button cancelButton;

    @FXML
    private void initialize() {
        saveButton.setDisable(true);
        showMessage("Cargando servicios...");
        loadServices();
    }

    public void setOnSaved(Consumer<Plan> onSaved) {
        this.onSaved = onSaved;
    }

    @FXML
    private void handleSave() {
        List<Servicios> selectedServices = selectedUnassignedServices();
        if (selectedServices.isEmpty()) {
            showMessage("Selecciona al menos un servicio para el plan.");
            return;
        }

        if (savedPlan != null) {
            assignServices(selectedServices);
            return;
        }

        Plan plan;
        try {
            plan = createPlanFromForm();
        } catch (IllegalArgumentException exception) {
            showMessage(exception.getMessage());
            return;
        }

        saveButton.setDisable(true);
        cancelButton.setDisable(true);
        setPlanFieldsDisabled(true);
        showMessage("Guardando plan...");

        java.util.concurrent.CompletableFuture.supplyAsync(() -> {
            try {
                return planApiService.create(plan);
            } catch (IOException | InterruptedException exception) {
                if (exception instanceof InterruptedException) {
                    Thread.currentThread().interrupt();
                }
                throw new FormRequestFailure(exception);
            }
        }).whenComplete((saved, error) -> Platform.runLater(() -> {
            if (error != null) {
                saveButton.setDisable(false);
                cancelButton.setDisable(false);
                setPlanFieldsDisabled(false);
                showMessage(errorMessage(error, "No se pudo guardar el plan."));
                return;
            }
            if (saved == null || saved.getId() == null) {
                cancelButton.setDisable(false);
                showMessage("El API no devolvió el id del plan; no se pueden asignar servicios.");
                return;
            }

            savedPlan = saved;
            onSaved.accept(savedPlan);
            cancelButton.setDisable(false);
            setPlanFieldsDisabled(true);
            saveButton.setText("Asignar servicios");
            assignServices(selectedUnassignedServices());
        }));
    }

    @FXML
    private void handleCancel() {
        if (savedPlan != null && !selectedUnassignedServices().isEmpty()) {
            Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
            confirmation.setTitle("Servicios pendientes");
            confirmation.setHeaderText("El plan ya fue creado");
            confirmation.setContentText(
                    "Hay servicios pendientes de asignar. ¿Quieres cerrar el formulario?");
            confirmation.initOwner(saveButton.getScene().getWindow());
            if (confirmation.showAndWait().filter(ButtonType.OK::equals).isEmpty()) {
                return;
            }
        }
        ((Stage) cancelButton.getScene().getWindow()).close();
    }

    private void loadServices() {
        java.util.concurrent.CompletableFuture.supplyAsync(() -> {
            try {
                return servicioApiService.getAll();
            } catch (IOException | InterruptedException exception) {
                if (exception instanceof InterruptedException) {
                    Thread.currentThread().interrupt();
                }
                throw new FormRequestFailure(exception);
            }
        }).whenComplete((services, error) -> Platform.runLater(() -> {
            loadingServices = false;
            if (error != null) {
                showServicesMessage(errorMessage(error, "No se pudieron cargar los servicios."));
                updateSaveButton();
                return;
            }

            servicesGrid.getChildren().clear();
            serviceCheckBoxes.clear();
            int serviceIndex = 0;
            for (Servicios servicio : services) {
                if (servicio.getId() == null) {
                    continue;
                }
                String name = servicio.getNombre() == null || servicio.getNombre().isBlank()
                        ? "Servicio " + servicio.getId()
                        : servicio.getNombre();
                CheckBox checkBox = new CheckBox(name);
                checkBox.setWrapText(true);
                checkBox.setMaxWidth(Double.MAX_VALUE);
                checkBox.selectedProperty().addListener(
                        (observable, oldValue, selected) -> updateSaveButton());
                serviceCheckBoxes.put(servicio.getId(), checkBox);
                servicesGrid.add(checkBox, serviceIndex % 3, serviceIndex / 3);
                serviceIndex++;
            }

            if (serviceCheckBoxes.isEmpty()) {
                showServicesMessage("No hay servicios disponibles para seleccionar.");
            } else {
                showServicesMessage("Marca uno o más servicios que incluirá el plan.");
            }
            updateSaveButton();
        }));
    }

    private Plan createPlanFromForm() {
        String nombre = trim(nombreField.getText());
        if (nombre.isEmpty()) {
            throw new IllegalArgumentException("El nombre es obligatorio.");
        }

        BigDecimal precio;
        try {
            precio = new BigDecimal(trim(precioField.getText()).replace(',', '.'));
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Ingresa un precio válido.");
        }

        Integer duracion;
        try {
            duracion = Integer.valueOf(trim(duracionField.getText()));
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("La duración debe ser un número entero.");
        }

        Integer estado;
        String estadoValue = trim(estadoField.getText());
        try {
            estado = estadoValue.isEmpty() ? null : Integer.valueOf(estadoValue);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("El estado debe ser un número entero.");
        }

        return new Plan(null, nombre, nullable(descripcionField.getText()),
                precio, duracion, estado);
    }

    private void assignServices(List<Servicios> services) {
        if (services.isEmpty()) {
            showMessage("Selecciona al menos un servicio pendiente.");
            updateSaveButton();
            return;
        }

        saveButton.setDisable(true);
        cancelButton.setDisable(true);
        showMessage("Asignando servicios al plan...");

        java.util.concurrent.CompletableFuture.supplyAsync(() -> {
            List<Servicios> assigned = new ArrayList<>();
            Throwable failure = null;
            for (Servicios servicio : services) {
                try {
                    planApiService.agregarServicio(savedPlan.getId(), servicio.getId());
                    assigned.add(servicio);
                } catch (IOException | InterruptedException | RuntimeException exception) {
                    if (exception instanceof InterruptedException) {
                        Thread.currentThread().interrupt();
                    }
                    failure = exception;
                    break;
                }
            }
            return new AssignmentResult(assigned, failure);
        }).whenComplete((result, error) -> Platform.runLater(() -> {
            cancelButton.setDisable(false);
            if (error != null) {
                saveButton.setDisable(false);
                showMessage(errorMessage(error, "No se pudieron asignar los servicios."));
                return;
            }

            for (Servicios servicio : result.assigned) {
                assignedServiceIds.add(servicio.getId());
                CheckBox checkBox = serviceCheckBoxes.get(servicio.getId());
                if (checkBox != null) {
                    checkBox.setSelected(false);
                    checkBox.setDisable(true);
                    checkBox.setText(checkBox.getText() + " (asignado)");
                }
            }

            if (result.failure != null) {
                showMessage("El plan se creó, pero faltan servicios por asignar. "
                        + message(result.failure)
                        + " Revisa las selecciones y vuelve a intentar.");
                updateSaveButton();
                return;
            }

            showMessage("Plan creado con sus servicios.");
            ((Stage) saveButton.getScene().getWindow()).close();
        }));
    }

    private List<Servicios> selectedUnassignedServices() {
        return serviceCheckBoxes.entrySet().stream()
                .filter(entry -> entry.getValue().isSelected()
                        && !assignedServiceIds.contains(entry.getKey()))
                .map(entry -> new Servicios(entry.getKey(), null, null, null))
                .collect(Collectors.toList());
    }

    private void updateSaveButton() {
        saveButton.setDisable(loadingServices || selectedUnassignedServices().isEmpty());
    }

    private void setPlanFieldsDisabled(boolean disabled) {
        nombreField.setDisable(disabled);
        descripcionField.setDisable(disabled);
        precioField.setDisable(disabled);
        duracionField.setDisable(disabled);
        estadoField.setDisable(disabled);
    }

    private String errorMessage(Throwable error, String fallback) {
        Throwable cause = rootCause(error);
        return cause instanceof ApiRequestException || cause.getMessage() != null
                ? message(cause)
                : fallback;
    }

    private String message(Throwable error) {
        String message = error.getMessage();
        return message == null || message.isBlank()
                ? "Verifica la conexión con el API."
                : message;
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

    private void showServicesMessage(String message) {
        servicesMessageLabel.setText(message);
        servicesMessageLabel.setVisible(true);
        servicesMessageLabel.setManaged(true);
    }

    private Throwable rootCause(Throwable error) {
        Throwable cause = error;
        while (cause.getCause() != null) {
            cause = cause.getCause();
        }
        return cause;
    }

    private static class AssignmentResult {
        private final List<Servicios> assigned;
        private final Throwable failure;

        private AssignmentResult(List<Servicios> assigned, Throwable failure) {
            this.assigned = assigned;
            this.failure = failure;
        }
    }

    private static class FormRequestFailure extends RuntimeException {
        private FormRequestFailure(Throwable cause) {
            super(cause);
        }
    }
}
